package com.example.liquidglass

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

val LocalScreen = compositionLocalOf { IntSize.Zero }
val LocalWall = compositionLocalOf<ImageBitmap?> { null }
val LocalDark = compositionLocalOf { false }

val Tints = listOf(
    Color.White,
    Color(0xFF9BD1FF),
    Color(0xFFFFB3D1),
    Color(0xFFB8F0C8),
    Color(0xFF1C1C1E)
)

@Composable
fun Wallpaper(modifier: Modifier = Modifier) {
    val wall = LocalWall.current
    if (wall != null) {
        Image(
            bitmap = wall,
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        val colors = if (LocalDark.current)
            listOf(Color(0xFF141E30), Color(0xFF243B55), Color(0xFF5B3A8C))
        else
            listOf(Color(0xFFFFD6A5), Color(0xFFFFADAD), Color(0xFFA0C4FF))
        Box(modifier.background(Brush.linearGradient(colors)))
    }
}

/**
 * М'яке скло: розмита копія шпалер під панеллю (справжній backdrop-blur,
 * працює на Android 12+), тонування, світловий градієнт, відблиск і тонка біла обводка.
 */
@Composable
fun GlassPanel(
    prefs: Prefs,
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val screen = LocalScreen.current
    var pos by remember { mutableStateOf(Offset.Zero) }
    val tint = Tints[prefs.tint.coerceIn(0, Tints.lastIndex)]

    Box(
        modifier
            .shadow(
                16.dp, shape,
                ambientColor = Color.Black.copy(alpha = 0.15f),
                spotColor = Color.Black.copy(alpha = 0.20f)
            )
            .clip(shape)
            .onGloballyPositioned { pos = it.positionInRoot() }
    ) {
        // 1. розмита копія шпалер, вирівняна з реальними шпалерами
        Box(
            Modifier
                .matchParentSize()
                .layout { m, c ->
                    val p = m.measure(Constraints.fixed(screen.width, screen.height))
                    layout(c.maxWidth, c.maxHeight) {
                        p.place(-pos.x.roundToInt(), -pos.y.roundToInt())
                    }
                }
                .blur(prefs.dockBlur.dp, BlurredEdgeTreatment.Unbounded)
        ) {
            Wallpaper(Modifier.fillMaxSize())
        }
        // 2. тонування
        Box(Modifier.matchParentSize().background(tint.copy(alpha = prefs.dockAlpha)))
        // 3. м'яка світлотінь зверху вниз
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.28f),
                        Color.White.copy(alpha = 0.03f),
                        Color.White.copy(alpha = 0.10f)
                    )
                )
            )
        )
        // 4. відблиск у лівому верхньому куті
        Box(
            Modifier.matchParentSize().background(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.30f), Color.Transparent),
                    center = Offset(40f, 0f),
                    radius = 420f
                )
            )
        )
        // 5. біла обводка з градієнтом
        Box(
            Modifier.matchParentSize().border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.75f),
                        Color.White.copy(alpha = 0.10f),
                        Color.White.copy(alpha = 0.40f)
                    )
                ),
                shape
            )
        )
        content()
    }
}
