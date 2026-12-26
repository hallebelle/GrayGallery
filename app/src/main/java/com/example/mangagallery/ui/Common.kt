package com.example.mangagallery.ui

import android.app.Activity
import android.net.Uri
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Scale
import androidx.compose.ui.graphics.FilterQuality

/** Saturation 0 = grayscale. Applied at render time; files are never modified. */
val GrayFilter: ColorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/**
 * maxPx = null: Coil decodes at the displayed size (good for thumbnails).
 * maxPx = N: decode at original resolution, only downscaling if the long edge exceeds N.
 */
@Composable
fun imageModel(uri: Uri?, maxPx: Int? = null): ImageRequest? =
    uri?.let {
        val b = ImageRequest.Builder(LocalContext.current).data(it).crossfade(true)
        if (maxPx != null) b.size(maxPx, maxPx).scale(Scale.FIT)
        b.build()
    }

@Composable
fun Thumb(uri: Uri?, gray: Boolean, modifier: Modifier = Modifier) {
    AsyncImage(
        model = imageModel(uri),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        colorFilter = if (gray) GrayFilter else null,
        filterQuality = FilterQuality.Medium,
        modifier = modifier
            .aspectRatio(0.7f)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

/** Hides the status bar of the current window (screen or dialog). A swipe from the top shows it briefly. */
@Composable
fun HideStatusBar() {
    val view = LocalView.current
    val focused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(focused) {
        val window = (view.parent as? DialogWindowProvider)?.window ?: (view.context as? Activity)?.window
        if (window != null) {
            val controller = WindowInsetsControllerCompat(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.statusBars())
        }
    }
}
