package com.example.liquidglass

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    private val homeTick = mutableIntStateOf(0)
    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        prefs = Prefs(getSharedPreferences("liquid_glass", MODE_PRIVATE))
        setContent { LauncherRoot(prefs, homeTick.intValue) }
    }

    // Натискання кнопки «Додому» повертає на головний екран
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        homeTick.intValue++
    }
}

private fun loadWallpaper(ctx: Context): ImageBitmap? {
    val f = File(ctx.filesDir, "wall.bin")
    if (!f.exists()) return null
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(f.path, o)
    var s = 1
    while (o.outWidth / (s * 2) >= 1200) s *= 2
    val d = BitmapFactory.Options().apply { inSampleSize = s }
    return BitmapFactory.decodeFile(f.path, d)?.asImageBitmap()
}

@androidx.compose.runtime.Composable
fun LauncherRoot(prefs: Prefs, homeTick: Int) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val dark = when (prefs.theme) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }

    var screen by remember { mutableStateOf(IntSize.Zero) }
    var wall by remember { mutableStateOf<ImageBitmap?>(null) }
    var settings by remember { mutableStateOf(false) }
    var apps by remember { mutableStateOf(emptyList<AppInfo>()) }
    val reload = remember { mutableIntStateOf(0) }

    LaunchedEffect(homeTick) { settings = false }

    LaunchedEffect(prefs.wallVer) {
        wall = withContext(Dispatchers.IO) { loadWallpaper(ctx) }
    }

    LaunchedEffect(reload.intValue) {
        apps = withContext(Dispatchers.Default) { Apps.load(ctx) }
    }

    // перший запуск: заповнюємо Dock телефоном, SMS, браузером, камерою
    LaunchedEffect(apps) {
        if (!prefs.dockInit && apps.isNotEmpty()) {
            prefs.dockPkgs = Apps.defaultDock(ctx, apps).joinToString(",")
            prefs.dockInit = true
            prefs.save()
        }
    }

    // оновлюємо список, коли програму встановили / видалили
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) {
                reload.intValue++
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= 33) {
            ctx.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            ctx.registerReceiver(receiver, filter)
        }
        onDispose { ctx.unregisterReceiver(receiver) }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                withContext(Dispatchers.IO) {
                    try {
                        ctx.contentResolver.openInputStream(uri)?.use { input ->
                            File(ctx.filesDir, "wall.bin").outputStream().use { input.copyTo(it) }
                        }
                    } catch (e: Exception) {
                    }
                }
                prefs.wallVer++
                prefs.save()
            }
        }
    }

    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    // якщо панель була увімкнена — піднімаємо службу при відкритті застосунку
    LaunchedEffect(Unit) {
        if (prefs.overlayOn && Settings.canDrawOverlays(ctx)) {
            try {
                ContextCompat.startForegroundService(ctx, Intent(ctx, OverlayService::class.java))
            } catch (e: Exception) {
            }
        }
    }

    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        CompositionLocalProvider(
            LocalScreen provides screen,
            LocalWall provides wall,
            LocalDark provides dark
        ) {
            Box(Modifier.fillMaxSize().onSizeChanged { screen = it }) {
                Wallpaper(Modifier.fillMaxSize())

                Home(
                    prefs = prefs,
                    apps = apps,
                    onLaunch = { Apps.launch(ctx, it.pkg) },
                    onAbout = { Apps.details(ctx, it.pkg) },
                    onSettings = { settings = true }
                )

                AnimatedVisibility(
                    visible = settings,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut()
                ) {
                    SettingsScreen(
                        prefs = prefs,
                        onClose = { settings = false },
                        onPickWallpaper = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onToggleOverlay = { on ->
                            if (on) {
                                if (!Settings.canDrawOverlays(ctx)) {
                                    ctx.startActivity(
                                        Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:" + ctx.packageName)
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                } else {
                                    if (Build.VERSION.SDK_INT >= 33) {
                                        notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    prefs.overlayOn = true
                                    prefs.save()
                                    try {
                                        ContextCompat.startForegroundService(
                                            ctx, Intent(ctx, OverlayService::class.java)
                                        )
                                    } catch (e: Exception) {
                                    }
                                }
                            } else {
                                prefs.overlayOn = false
                                prefs.save()
                                ctx.stopService(Intent(ctx, OverlayService::class.java))
                            }
                        },
                        onClearWallpaper = {
                            File(ctx.filesDir, "wall.bin").delete()
                            prefs.wallVer++
                            prefs.save()
                        }
                    )
                }
            }
        }
    }
}
