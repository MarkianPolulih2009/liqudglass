package com.example.liquidglass

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    prefs: Prefs,
    onClose: () -> Unit,
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    onToggleOverlay: (Boolean) -> Unit
) {
    BackHandler(onBack = onClose)
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onClose) { Text("← Назад") }
            }
            Text("Налаштування", style = MaterialTheme.typography.headlineMedium)

            Section("Скляна панель поверх усього")
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Плаваючий Dock")
                Switch(checked = prefs.overlayOn, onCheckedChange = onToggleOverlay)
            }
            Text(
                "Потрібен дозвіл «Поверх інших програм». Якщо відкрилися налаштування — дозволь і повернись, потім увімкни ще раз.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SliderRow("Висота від низу екрана", prefs.overlayBottom, 0f..160f, "${prefs.overlayBottom.roundToInt()} dp") {
                prefs.overlayBottom = it; prefs.save()
            }

            Section("Dock (вигляд)")
            SliderRow("Прозорість тонування", prefs.dockAlpha, 0f..0.8f, "${(prefs.dockAlpha * 100).roundToInt()}%") {
                prefs.dockAlpha = it; prefs.save()
            }
            SliderRow("Розмиття (Android 12+)", prefs.dockBlur, 0f..60f, "${prefs.dockBlur.roundToInt()} dp") {
                prefs.dockBlur = it; prefs.save()
            }
            SliderRow("Радіус заокруглення", prefs.dockRadius, 0f..48f, "${prefs.dockRadius.roundToInt()} dp") {
                prefs.dockRadius = it; prefs.save()
            }
            Text("Кількість іконок у Dock")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(4, 5).forEach { n ->
                    FilterChip(
                        selected = prefs.dockCount == n,
                        onClick = { prefs.dockCount = n; prefs.save() },
                        label = { Text("$n") }
                    )
                }
            }
            Text("Колір скла")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Tints.forEachIndexed { i, c ->
                    Spacer(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(
                                if (prefs.tint == i) 3.dp else 1.dp,
                                if (prefs.tint == i) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline,
                                CircleShape
                            )
                            .clickable { prefs.tint = i; prefs.save() }
                    )
                }
            }

            Section("Робочий стіл")
            SliderRow("Розмір іконок", prefs.iconSize, 40f..76f, "${prefs.iconSize.roundToInt()} dp") {
                prefs.iconSize = it; prefs.save()
            }
            SliderRow("Відступи", prefs.spacing, 0f..28f, "${prefs.spacing.roundToInt()} dp") {
                prefs.spacing = it; prefs.save()
            }
            Text("Колонки")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (3..6).forEach { n ->
                    FilterChip(
                        selected = prefs.columns == n,
                        onClick = { prefs.columns = n; prefs.save() },
                        label = { Text("$n") }
                    )
                }
            }

            Section("Тема")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Системна", "Світла", "Темна").forEachIndexed { i, t ->
                    FilterChip(
                        selected = prefs.theme == i,
                        onClick = { prefs.theme = i; prefs.save() },
                        label = { Text(t) }
                    )
                }
            }

            Section("Шпалери")
            Button(onClick = onPickWallpaper, modifier = Modifier.fillMaxWidth()) {
                Text("Вибрати зображення")
            }
            OutlinedButton(onClick = onClearWallpaper, modifier = Modifier.fillMaxWidth()) {
                Text("Скинути до стандартних")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(12.dp))
    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    onChange: (Float) -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Text(valueText, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Slider(value = value, onValueChange = onChange, valueRange = range)
}
