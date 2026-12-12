package com.example.liquidglass

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import kotlin.math.roundToInt

/** Плаваюча скляна панель поверх усіх програм і будь-якого лаунчера. */
class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private lateinit var sp: SharedPreferences
    private var view: View? = null
    private val handler = Handler(Looper.getMainLooper())
    private val rebuild = Runnable { show() }

    // слухач має зберігатися в полі, інакше його збере сміттяр
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        handler.removeCallbacks(rebuild)
        handler.postDelayed(rebuild, 150)
    }

    private val tints = intArrayOf(
        0xFFFFFFFF.toInt(), 0xFF9BD1FF.toInt(), 0xFFFFB3D1.toInt(),
        0xFFB8F0C8.toInt(), 0xFF1C1C1E.toInt()
    )

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        sp = getSharedPreferences("liquid_glass", MODE_PRIVATE)
        sp.registerOnSharedPreferenceChangeListener(listener)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        show()
        return START_STICKY
    }

    private fun startAsForeground() {
        val channel = "dock_overlay"
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(channel, "Скляна панель", NotificationManager.IMPORTANCE_LOW)
        )
        val n = Notification.Builder(this, channel)
            .setContentTitle("Liquid Glass Dock")
            .setContentText("Скляна панель активна")
            .setSmallIcon(R.drawable.ic_launcher)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, n)
        }
    }

    private fun remove() {
        view?.let {
            try {
                wm.removeView(it)
            } catch (e: Exception) {
            }
        }
        view = null
    }

    private fun show() {
        remove()
        val d = resources.displayMetrics.density
        fun dp(v: Float) = (v * d).roundToInt()

        val alpha = sp.getFloat("dockAlpha", 0.22f)
        val blur = sp.getFloat("dockBlur", 24f)
        val radius = sp.getFloat("dockRadius", 34f)
        val iconSize = sp.getFloat("iconSize", 56f)
        val spacing = sp.getFloat("spacing", 8f)
        val tint = tints[sp.getInt("tint", 0).coerceIn(0, tints.lastIndex)]
        val count = sp.getInt("dockCount", 4)
        val bottom = sp.getFloat("overlayBottom", 24f)
        val pkgs = (sp.getString("dockPkgs", "") ?: "")
            .split(",").filter { it.isNotBlank() }.take(count)
        if (pkgs.isEmpty()) return

        val pm = packageManager
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18f), dp(12f), dp(18f), dp(12f))
        }

        var added = 0
        for (p in pkgs) {
            val icon = runCatching { pm.getApplicationIcon(p) }.getOrNull() ?: continue
            val launch = pm.getLaunchIntentForPackage(p) ?: continue
            val iv = ImageView(this).apply {
                setImageDrawable(icon)
                layoutParams = LinearLayout.LayoutParams(dp(iconSize), dp(iconSize)).apply {
                    if (added > 0) leftMargin = dp(spacing + 6f)
                }
                setOnClickListener {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    try {
                        startActivity(launch)
                    } catch (e: Exception) {
                    }
                }
                setOnTouchListener { v, ev ->
                    when (ev.action) {
                        MotionEvent.ACTION_DOWN ->
                            v.animate().scaleX(0.84f).scaleY(0.84f).setDuration(90).start()
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                            v.animate().scaleX(1f).scaleY(1f).setDuration(140).start()
                    }
                    false
                }
            }
            row.addView(iv)
            added++
        }
        if (added == 0) return

        val r = dp(radius).toFloat()
        val base = GradientDrawable().apply {
            setColor((tint and 0x00FFFFFF) or ((alpha * 255).roundToInt() shl 24))
            cornerRadius = r
        }
        val sheen = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(0x47FFFFFF, 0x08FFFFFF, 0x1AFFFFFF)
        ).apply { cornerRadius = r }
        val stroke = GradientDrawable().apply {
            setColor(Color.TRANSPARENT)
            setStroke(dp(1f), 0x99FFFFFF.toInt())
            cornerRadius = r
        }
        row.background = LayerDrawable(arrayOf(base, sheen, stroke))

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(bottom)
        }
        // справжнє розмиття того, що під панеллю (Android 12+, якщо прошивка дозволяє)
        if (Build.VERSION.SDK_INT >= 31 && blur > 0f && wm.isCrossWindowBlurEnabled) {
            lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            lp.blurBehindRadius = dp(blur)
        }

        try {
            wm.addView(row, lp)
            view = row
        } catch (e: Exception) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        sp.unregisterOnSharedPreferenceChangeListener(listener)
        remove()
        super.onDestroy()
    }
}
