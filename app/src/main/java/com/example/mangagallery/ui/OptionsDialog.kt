package com.example.mangagallery.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.mangagallery.MainViewModel
import com.example.mangagallery.data.Settings
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OptionsDialog(vm: MainViewModel, s: Settings, landscape: Boolean, onDismiss: () -> Unit) {
    var p by remember { mutableFloatStateOf(s.colsPortrait.toFloat()) }
    var l by remember { mutableFloatStateOf(s.colsLandscape.toFloat()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        title = { Text("Options") },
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

                Section("Grid size (columns)")
                Text("Portrait: ${p.roundToInt()}" + if (!landscape) "  (current)" else "")
                Slider(
                    value = p, valueRange = 1f..8f, steps = 6,
                    onValueChange = { p = it; vm.setColsPortrait(it.roundToInt()) },
                )
                Text("Landscape: ${l.roundToInt()}" + if (landscape) "  (current)" else "")
                Slider(
                    value = l, valueRange = 2f..12f, steps = 9,
                    onValueChange = { l = it; vm.setColsLandscape(it.roundToInt()) },
                )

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
