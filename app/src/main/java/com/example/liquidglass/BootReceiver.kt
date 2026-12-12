package com.example.liquidglass

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.ContextCompat

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val sp = context.getSharedPreferences("liquid_glass", Context.MODE_PRIVATE)
        if (sp.getBoolean("overlayOn", false) && Settings.canDrawOverlays(context)) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, OverlayService::class.java))
            } catch (e: Exception) {
            }
        }
    }
}
