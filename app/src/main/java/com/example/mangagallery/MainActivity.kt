package com.example.mangagallery

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mangagallery.ui.Accent
import com.example.mangagallery.ui.BrowserScreen
import com.example.mangagallery.ui.HideStatusBar
import com.example.mangagallery.ui.ReaderScreen
import com.example.mangagallery.ui.withAccent
import com.example.mangagallery.ui.withNeutralBackground

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val ctx = LocalContext.current
            val vm: MainViewModel = viewModel()
            val s = vm.settings.collectAsStateWithLifecycle().value
            val accent = Accent.entries.getOrElse(s?.accent ?: 0) { Accent.System }
            val oled = s?.oled == true
            val dark = oled || isSystemInDarkTheme()
            // Keeps the system bar icons readable when OLED black is on while the tablet is in light mode.
            LaunchedEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            val scheme = if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
            MaterialTheme(colorScheme = scheme.withNeutralBackground(dark, oled).withAccent(accent, dark)) {
                Surface(Modifier.fillMaxSize()) { App(vm) }
            }
        }
    }
}

@Composable
fun App(vm: MainViewModel = viewModel()) {
    val s = vm.settings.collectAsStateWithLifecycle().value
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let { vm.importFolder(it) }
    }
    HideStatusBar()
    if (s == null) { Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black)); return }
    val r = vm.reader
    if (r != null) ReaderScreen(vm, r, s)
    else BrowserScreen(vm, s, onImport = { launcher.launch(null) })
}
