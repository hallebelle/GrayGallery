package com.example.mangagallery.ui

import android.content.res.Configuration
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mangagallery.MainViewModel
import com.example.mangagallery.data.Entry
import com.example.mangagallery.data.Settings
import kotlinx.coroutines.flow.first

// Solid white frame between dark lines, so it shows on light and dark backgrounds and pages.
private val LastViewedBorder = Modifier
    .border(1.dp, Color.Black.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
    .border(5.dp, Color.White, RoundedCornerShape(6.dp))
    .border(7.dp, Color.Black.copy(alpha = 0.6f), RoundedCornerShape(6.dp))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserScreen(vm: MainViewModel, s: Settings, onImport: () -> Unit) {
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var showOptions by remember { mutableStateOf(false) }
    val depth = vm.crumbs.size
    val cols = when {
        depth == 1 -> if (landscape) s.colsLandscape else s.colsPortrait
        else -> if (landscape) s.galleryLandscape else s.galleryPortrait
    }
    var toRemove by remember { mutableStateOf<Entry?>(null) }
    BackHandler(enabled = depth > 1) { vm.up() }

    val images = remember(vm.entries) { vm.entries.filter { !it.isDir } }
    val pageIndex = remember(images) { images.withIndex().associate { it.value.docId to it.index } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(vm.crumbs.lastOrNull()?.name ?: "", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    if (depth > 1) IconButton(onClick = { vm.up() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (images.isNotEmpty() && vm.savedPage > 0) {
                        TextButton(onClick = { vm.openPage(vm.savedPage) }) { Text("Resume p.${vm.savedPage + 1}") }
                    }
                    TextButton(onClick = { showOptions = true }) { Text("Options") }
                },
            )
        },
        floatingActionButton = {
            if (depth == 1) ExtendedFloatingActionButton(
                onClick = onImport,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Import") },
            )
        },
    ) { pad ->
        if (depth == 1 && s.roots.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(pad).padding(32.dp), contentAlignment = Alignment.Center) {
                Text("Tap Import to add a folder of manga (JPG/PNG/WebP).")
            }
        }
        val grid = vm.gridState(vm.entriesKey)

        // After reading, bring the last viewed image into view if it's off screen.
        LaunchedEffect(vm.scrollTarget) {
            val target = vm.scrollTarget ?: return@LaunchedEffect
            val index = vm.entries.indexOfFirst { it.uri == target }
            if (index >= 0) {
                val info = snapshotFlow { grid.layoutInfo }.first { it.visibleItemsInfo.isNotEmpty() }
                val item = info.visibleItemsInfo.firstOrNull { it.index == index }
                val visible = item != null && item.offset.y >= 0 &&
                    item.offset.y + item.size.height <= info.viewportEndOffset - info.afterContentPadding
                if (!visible) grid.scrollToItem(index)
            }
            vm.scrolledToTarget()
        }

        LazyVerticalGrid(
            state = grid,
            columns = GridCells.Fixed(cols),
            contentPadding = PaddingValues(
                start = 8.dp, end = 8.dp,
                top = pad.calculateTopPadding() + 8.dp,
                bottom = pad.calculateBottomPadding() + if (depth == 1) 88.dp else 8.dp, // clear the Import button
            ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(vm.entries, key = { it.uri.toString() }) { e ->
                if (e.isDir) FolderCard(vm, e, s.grayscale, onLongPress = { toRemove = e })
                else Thumb(
                    uri = e.uri, gray = s.grayscale,
                    modifier = Modifier
                        .then(if (e.uri in vm.lastViewed) LastViewedBorder else Modifier)
                        .clickable { vm.openPage(pageIndex[e.docId] ?: 0) },
                )
            }
        }
    }

    if (showOptions) OptionsDialog(vm, s) { showOptions = false }

    toRemove?.let { e ->
        AlertDialog(
            onDismissRequest = { toRemove = null },
            title = { HideStatusBar(); Text("Remove folder?") },
            text = { Text("\"${e.name}\" will be removed from the app. Files on your device are not deleted.") },
            confirmButton = { TextButton(onClick = { vm.removeFolder(e); toRemove = null }) { Text("Remove") } },
            dismissButton = { TextButton(onClick = { toRemove = null }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderCard(vm: MainViewModel, e: Entry, gray: Boolean, onLongPress: () -> Unit) {
    val hidden = vm.settings.collectAsState().value?.hidden
    val cover by produceState<Uri?>(null, e.uri, hidden) { value = vm.cover(e) }
    Column(Modifier.combinedClickable(onClick = { vm.open(e) }, onLongClick = onLongPress)) {
        Thumb(cover, gray, Modifier.fillMaxWidth())
        Text(
            e.name, style = MaterialTheme.typography.labelMedium,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
