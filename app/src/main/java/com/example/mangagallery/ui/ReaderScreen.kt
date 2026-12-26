package com.example.mangagallery.ui

import android.app.Activity
import android.app.ActivityManager
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.LayoutDirection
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
    val pager = rememberPagerState(initialPage = spreads.indexOfFirst { r.start in it }.coerceAtLeast(0)) { spreads.size }

    BackHandler { vm.closeReader() }

    // Keep position when layout changes (rotation / two-page toggle), and save progress.
    LaunchedEffect(spreads) {
        pager.scrollToPage(spreads.indexOfFirst { current in it }.coerceAtLeast(0))
        snapshotFlow { pager.currentPage }.collect { idx ->
            spreads.getOrNull(idx)?.let { current = it.first(); vm.saveProgress(r.key, it) }
        }
    }

    // Fullscreen reader: no app controls, system bars stay hidden.
    // (A deliberate swipe from the screen edge can still reveal them temporarily; that is Android's standard behavior.)
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowInsetsControllerCompat(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        onDispose { controller?.show(WindowInsetsCompat.Type.navigationBars()) }
    }

    // Hide on entry, and again whenever the window regains focus (app switch, notification shade).
    val focused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(focused) {
        val window = (view.context as? Activity)?.window
        if (focused && window != null) {
            WindowInsetsControllerCompat(window, view).hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Optional: screen pinning is the only way a normal app can keep the notification shade closed.
    // Android asks the user to confirm each time. Leaving the reader unpins.
    DisposableEffect(s.lockBars) {
        val activity = view.context as? Activity
        val manager = activity?.getSystemService(ActivityManager::class.java)
        val pin = s.lockBars && manager?.lockTaskModeState == ActivityManager.LOCK_TASK_MODE_NONE
        if (pin) runCatching { activity?.startLockTask() }
        onDispose { if (pin) runCatching { activity?.stopLockTask() } }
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
                Row(Modifier.fillMaxSize()) {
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

        // Exit areas sit on top of the pager, so touches here never reach it: swiping only turns
        // pages in the middle of the screen.
        val zone = Modifier.fillMaxWidth().fillMaxHeight(s.tapZone / 100f).exitOnTap { vm.closeReader() }
        Box(zone.align(Alignment.TopCenter))
        Box(zone.align(Alignment.BottomCenter))
    }
}

/** Calls [onTap] for a touch that stays in place. A swipe does nothing. */
private fun Modifier.exitOnTap(onTap: () -> Unit) = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown()
        var moved = false
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
            if (!change.pressed) {
                // A gesture taken over by the system arrives already consumed.
                if (!moved && !change.isConsumed) onTap()
                break
            }
        }
    }
}
