package com.example.liquidglass

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Home(
    prefs: Prefs,
    apps: List<AppInfo>,
    onLaunch: (AppInfo) -> Unit,
    onAbout: (AppInfo) -> Unit,
    onSettings: () -> Unit
) {
    val dark = LocalDark.current
    val wall = LocalWall.current
    val labelColor = if (dark || wall != null) Color.White else Color(0xFF1C1C1E)

    var query by remember { mutableStateOf("") }
    BackHandler { query = "" }

    val filtered = remember(apps, query) {
        val q = query.trim()
        if (q.isEmpty()) apps else apps.filter { it.label.contains(q, ignoreCase = true) }
    }
    val dockApps = prefs.dockList()
        .mapNotNull { p -> apps.firstOrNull { it.pkg == p } }
        .take(prefs.dockCount)

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassPanel(prefs, RoundedCornerShape(24.dp), Modifier.weight(1f).height(48.dp)) {
                    Box(
                        Modifier.fillMaxSize().padding(horizontal = 18.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(color = labelColor, fontSize = 16.sp),
                            cursorBrush = SolidColor(labelColor),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {
                                filtered.firstOrNull()?.let(onLaunch)
                            }),
                            modifier = Modifier.fillMaxWidth(),
                            decorationBox = { inner ->
                                if (query.isEmpty()) {
                                    Text("Пошук програм", color = labelColor.copy(alpha = 0.6f), fontSize = 16.sp)
                                }
                                inner()
                            }
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                GlassPanel(prefs, CircleShape, Modifier.size(48.dp).clickable(onClick = onSettings)) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("⚙️", fontSize = 20.sp)
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(prefs.columns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 160.dp),
                verticalArrangement = Arrangement.spacedBy(prefs.spacing.dp)
            ) {
                items(filtered, key = { it.pkg }) { app ->
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        AppIcon(
                            app = app,
                            size = prefs.iconSize.dp,
                            showLabel = true,
                            labelColor = labelColor,
                            onClick = { onLaunch(app) },
                            actions = listOf<Pair<String, () -> Unit>>(
                                "Додати в Dock" to { prefs.addToDock(app.pkg) },
                                "Про програму" to { onAbout(app) }
                            )
                        )
                    }
                }
            }
        }

        if (dockApps.isNotEmpty() && !prefs.overlayOn) {
            GlassPanel(
                prefs,
                RoundedCornerShape(prefs.dockRadius.dp),
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(prefs.spacing.dp + 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dockApps.forEach { app ->
                        AppIcon(
                            app = app,
                            size = prefs.iconSize.dp,
                            showLabel = false,
                            labelColor = labelColor,
                            onClick = { onLaunch(app) },
                            actions = listOf<Pair<String, () -> Unit>>(
                                "Прибрати з Dock" to { prefs.removeFromDock(app.pkg) },
                                "Про програму" to { onAbout(app) }
                            )
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIcon(
    app: AppInfo,
    size: Dp,
    showLabel: Boolean,
    labelColor: Color,
    onClick: () -> Unit,
    actions: List<Pair<String, () -> Unit>>
) {
    var menu by remember { mutableStateOf(false) }
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.84f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "iconScale"
    )

    Column(
        Modifier
            .combinedClickable(
                interactionSource = source,
                indication = null,
                onLongClick = { menu = true },
                onClick = onClick
            )
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            Image(
                bitmap = app.icon,
                contentDescription = app.label,
                modifier = Modifier.size(size).graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
            )
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                actions.forEach { (title, action) ->
                    DropdownMenuItem(
                        text = { Text(title) },
                        onClick = { menu = false; action() }
                    )
                }
            }
        }
        if (showLabel) {
            Text(
                text = app.label,
                color = labelColor,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                style = LocalTextStyle.current.copy(
                    shadow = Shadow(Color.Black.copy(alpha = 0.35f), blurRadius = 4f)
                ),
                modifier = Modifier.padding(top = 4.dp).width(size + 16.dp)
            )
        }
    }
}
