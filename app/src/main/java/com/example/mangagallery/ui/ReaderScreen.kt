package com.example.mangagallery.ui

import android.app.Activity
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil3.compose.AsyncImage
import com.example.mangagallery.MainViewModel
import com.example.mangagallery.ReaderState
import com.example.mangagallery.data.Settings

fun buildSpreads(n: Int, double: Boolean, coverAlone: Boolean): List<List<Int>> {
    if (!double) return (0 until n).map { listOf(it) }
    val res = mutableListOf<List<Int>>()
    var i = 0
    if (coverAlone && n > 0) { res += listOf(0); i = 1 }
    while (i < n) {
        res += if (i + 1 < n) listOf(i, i + 1) else listOf(i)
        i += 2
    }
    return res
}

@Composable
fun ReaderScreen(vm: MainViewModel, r: ReaderState, s: Settings) {
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val double = landscape && s.doublePage
    val spreads = remember(r.pages.size, double, s.coverAlone) {
        buildSpreads(r.pages.size, double, s.coverAlone)
    }
    var current by remember { mutableIntStateOf(r.start) }
    var showBars by remember { mutableStateOf(true) }
    var showOptions by remember { mutableStateOf(false) }
    val pager = rememberPagerState(initialPage = spreads.indexOfFirst { r.start in it }.coerceAtLeast(0)) { spreads.size }

    BackHandler { vm.closeReader() }

    // Keep position when layout changes (rotation / two-page toggle), and save progress.
    LaunchedEffect(spreads) {
        pager.scrollToPage(spreads.indexOfFirst { current in it }.coerceAtLeast(0))
        snapshotFlow { pager.currentPage }.collect { idx ->
            spreads.getOrNull(idx)?.let { current = it.first(); vm.saveProgress(r.key, current) }
        }
    }

    // Fullscreen reader: system bars stay hidden. Tapping only toggles the app's own top bar.
    // (A deliberate swipe from the screen edge can still reveal them temporarily; that is Android's standard behavior.)
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowInsetsControllerCompat(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { controller?.show(WindowInsetsCompat.Type.systemBars()) }
    }

    val filter = if (s.grayscale) GrayFilter else null

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(
            state = pager,
            reverseLayout = s.rtl,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize(),
        ) { idx ->
            val pages = spreads.getOrNull(idx) ?: emptyList()
            // Row order follows reading direction, so RTL puts the first page on the right.
            CompositionLocalProvider(
                LocalLayoutDirection provides if (s.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                Row(
                    Modifier.fillMaxSize().pointerInput(Unit) {
                        detectTapGestures(onTap = { showBars = !showBars })
                    }
                ) {
                    pages.forEachIndexed { i, p ->
                        AsyncImage(
                            model = imageModel(r.pages[p].uri, if (s.hiRes) 4096 else null),
                            contentDescription = null,
                            contentScale = ContentScale.Fit, // fits the screen
                            colorFilter = filter,
                            filterQuality = FilterQuality.High,
                            alignment = when {
                                pages.size == 1 -> Alignment.Center
                                i == 0 -> Alignment.CenterEnd
                                else -> Alignment.CenterStart
                            },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showBars,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = fadeIn(), exit = fadeOut(),
        ) {
            Row(
                Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.65f))
                    .statusBarsPadding().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { vm.closeReader() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                }
                Text(
                    "${r.title}   ${current + 1} / ${r.pages.size}",
                    color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = { showOptions = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                ) { Text("Options") }
            }
        }
    }

    if (showOptions) OptionsDialog(vm, s, landscape) { showOptions = false }
}
