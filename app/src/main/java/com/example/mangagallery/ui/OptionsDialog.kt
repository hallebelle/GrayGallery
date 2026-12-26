package com.example.mangagallery.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.mangagallery.MainViewModel
import com.example.mangagallery.data.Settings
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OptionsDialog(vm: MainViewModel, s: Settings, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        title = { HideStatusBar(); Text("Options") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Section("Color mode")
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !s.grayscale, onClick = { vm.setGrayscale(false) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                    ) { Text("Color") }
                    SegmentedButton(
                        selected = s.grayscale, onClick = { vm.setGrayscale(true) },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                    ) { Text("Grayscale") }
                }

                Section("Accent color: ${Accent.entries.getOrElse(s.accent) { Accent.System }.label}")
                AccentPicker(s.accent, s.oled || isSystemInDarkTheme()) { vm.setAccent(it) }

                Section("Background")
                SwitchRow("OLED black", s.oled) { vm.setOled(it) }

                Section("Main screen grid (columns)")
                ColumnSlider("Portrait", s.colsPortrait, 1..8) { vm.setColsPortrait(it) }
                ColumnSlider("Landscape", s.colsLandscape, 2..12) { vm.setColsLandscape(it) }

                Section("Gallery grid (columns)")
                ColumnSlider("Portrait", s.galleryPortrait, 1..8) { vm.setGalleryPortrait(it) }
                ColumnSlider("Landscape", s.galleryLandscape, 2..12) { vm.setGalleryLandscape(it) }

                Section("Reading direction")
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = s.rtl, onClick = { vm.setRtl(true) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                    ) { Text("Right to left") }
                    SegmentedButton(
                        selected = !s.rtl, onClick = { vm.setRtl(false) },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                    ) { Text("Left to right") }
                }

                Section("Landscape reading")
                SwitchRow("Two-page spread", s.doublePage) { vm.setDoublePage(it) }
                SwitchRow("Show first page (cover) alone", s.coverAlone) { vm.setCoverAlone(it) }

                Section("Reader tap areas")
                var zone by remember { mutableFloatStateOf(s.tapZone.toFloat()) }
                Text("Height of each: ${zone.roundToInt()}% of screen")
                Slider(
                    value = zone, valueRange = 5f..35f, steps = 5,
                    onValueChange = { zone = it; vm.setTapZone(it.roundToInt()) },
                )
                TapZonePreview(zone.roundToInt() / 100f)
                Text(
                    "Tap a highlighted area while reading to return to the gallery.",
                    style = MaterialTheme.typography.bodySmall,
                )

                Section("Status bar")
                SwitchRow("Block notification shade while reading", s.lockBars) { vm.setLockBars(it) }
                Text(
                    "Uses Android screen pinning, which asks you to confirm each time you open the reader.",
                    style = MaterialTheme.typography.bodySmall,
                )

                Section("Image quality")
                SwitchRow("Original-resolution pages", s.hiRes) { vm.setHiRes(it) }
                Text(
                    "Sharper reading. Uses more memory; turn off if pages stutter.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
    )
}

@Composable
private fun AccentPicker(selected: Int, dark: Boolean, onSelect: (Int) -> Unit) {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Accent.entries.forEach { accent ->
            val color = (if (dark) accent.dark else accent.light)
                ?: (if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)).primary
            val ring = if (accent.ordinal == selected) MaterialTheme.colorScheme.onSurface else Color.Transparent
            Box(
                Modifier.size(32.dp)
                    .border(2.dp, ring, CircleShape)
                    .padding(4.dp)
                    .background(color, CircleShape)
                    .selectable(selected = accent.ordinal == selected) { onSelect(accent.ordinal) }
                    .semantics { contentDescription = accent.label },
            )
        }
    }
}

@Composable
private fun Section(title: String) {
    Text(
        title, style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
    )
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ColumnSlider(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    var v by remember { mutableFloatStateOf(value.toFloat()) }
    Text("$label: ${v.roundToInt()}")
    Slider(
        value = v, valueRange = range.first.toFloat()..range.last.toFloat(),
        steps = range.last - range.first - 1,
        onValueChange = { v = it; onChange(it.roundToInt()) },
    )
}

/** Miniature of the screen in its current orientation with both tap areas highlighted. */
@Composable
private fun TapZonePreview(fraction: Float) {
    val config = LocalConfiguration.current
    val ratio = config.screenWidthDp.toFloat() / config.screenHeightDp
    val zoneColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.height(160.dp).aspectRatio(ratio).background(Color.Black)) {
            Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().fillMaxHeight(fraction).background(zoneColor))
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(fraction).background(zoneColor))
        }
    }
}
