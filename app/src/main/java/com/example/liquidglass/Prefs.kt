package com.example.liquidglass

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class Prefs(private val sp: SharedPreferences) {
    var dockAlpha by mutableFloatStateOf(sp.getFloat("dockAlpha", 0.22f))
    var dockBlur by mutableFloatStateOf(sp.getFloat("dockBlur", 24f))
    var dockRadius by mutableFloatStateOf(sp.getFloat("dockRadius", 34f))
    var iconSize by mutableFloatStateOf(sp.getFloat("iconSize", 56f))
    var spacing by mutableFloatStateOf(sp.getFloat("spacing", 8f))
    var columns by mutableIntStateOf(sp.getInt("columns", 4))
    var dockCount by mutableIntStateOf(sp.getInt("dockCount", 4))
    var tint by mutableIntStateOf(sp.getInt("tint", 0))
    var theme by mutableIntStateOf(sp.getInt("theme", 0)) // 0 системна, 1 світла, 2 темна
    var wallVer by mutableIntStateOf(sp.getInt("wallVer", 0))
    var dockPkgs by mutableStateOf(sp.getString("dockPkgs", "") ?: "")
    var dockInit by mutableStateOf(sp.getBoolean("dockInit", false))
    var overlayOn by mutableStateOf(sp.getBoolean("overlayOn", false))
    var overlayBottom by mutableFloatStateOf(sp.getFloat("overlayBottom", 24f))

    fun save() {
        sp.edit()
            .putFloat("dockAlpha", dockAlpha)
            .putFloat("dockBlur", dockBlur)
            .putFloat("dockRadius", dockRadius)
            .putFloat("iconSize", iconSize)
            .putFloat("spacing", spacing)
            .putInt("columns", columns)
            .putInt("dockCount", dockCount)
            .putInt("tint", tint)
            .putInt("theme", theme)
            .putInt("wallVer", wallVer)
            .putString("dockPkgs", dockPkgs)
            .putBoolean("dockInit", dockInit)
            .putBoolean("overlayOn", overlayOn)
            .putFloat("overlayBottom", overlayBottom)
            .apply()
    }

    fun dockList(): List<String> = dockPkgs.split(",").filter { it.isNotBlank() }

    fun addToDock(pkg: String) {
        val l = dockList().filter { it != pkg } + pkg
        dockPkgs = l.takeLast(dockCount).joinToString(",")
        save()
    }

    fun removeFromDock(pkg: String) {
        dockPkgs = dockList().filter { it != pkg }.joinToString(",")
        save()
    }
}
