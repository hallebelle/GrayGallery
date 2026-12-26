package com.example.mangagallery

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mangagallery.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/** uri = null is the main screen listing the imported folders. */
data class Crumb(val uri: Uri?, val docId: String, val name: String)
data class ReaderState(val key: String, val title: String, val pages: List<Entry>, val start: Int)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SettingsStore(app)
    val settings: StateFlow<Settings?> =
        store.flow.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    var crumbs by mutableStateOf(listOf(Crumb(null, "", "Library"))); private set
    var entries by mutableStateOf<List<Entry>>(emptyList()); private set
    var reader by mutableStateOf<ReaderState?>(null); private set
    var savedPage by mutableIntStateOf(0); private set

    private val coverCache = ConcurrentHashMap<String, Uri>() // Uri.EMPTY = no cover
    private var loading: Job? = null

    /** Folder that [entries] belongs to; each folder keeps its own scroll position. */
    var entriesKey by mutableStateOf(""); private set
    private val gridStates = HashMap<String, LazyGridState>()
    fun gridState(key: String) = gridStates.getOrPut(key) { LazyGridState() }

    /** Images on screen when the reader was last used, highlighted in the gallery. */
    var lastViewed by mutableStateOf<Set<Uri>>(emptySet()); private set
    var scrollTarget by mutableStateOf<Uri?>(null); private set
    fun scrolledToTarget() { scrollTarget = null }

    init {
        viewModelScope.launch {
            settings.filterNotNull()
                .distinctUntilChanged { a, b -> a.roots == b.roots && a.hidden == b.hidden }
                .collect { coverCache.clear(); reload() }
        }
    }

    fun importFolder(uri: Uri) {
        runCatching {
            getApplication<Application>().contentResolver
                .takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        viewModelScope.launch { store.addRoot(uri.toString()) }
    }

    /** Removes a folder card from the app. Files on the device are never touched. */
    fun removeFolder(e: Entry) {
        viewModelScope.launch {
            if (crumbs.size > 1) { store.hide(e.uri.toString()); return@launch }
            val root = settings.value?.roots?.firstOrNull {
                val t = Uri.parse(it)
                DocumentsContract.buildDocumentUriUsingTree(t, DocumentsContract.getTreeDocumentId(t)) == e.uri
            } ?: return@launch
            store.removeRoot(root)
            runCatching {
                getApplication<Application>().contentResolver
                    .releasePersistableUriPermission(Uri.parse(root), Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    private fun reload() {
        val s = settings.value ?: return
        val c = crumbs.last()
        loading?.cancel()
        loading = viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val app = getApplication<Application>()
                if (c.uri == null) s.roots.map { Library.rootEntry(app, Uri.parse(it)) }
                else runCatching { Library.list(app, c.uri, c.docId) }.getOrDefault(emptyList())
                    .filterNot { it.isDir && it.uri.toString() in s.hidden }
            }
            entries = loaded
            entriesKey = c.uri?.toString() ?: ""
            savedPage = store.getProgress(c.docId)
        }
    }

    fun open(e: Entry) { crumbs = crumbs + Crumb(e.uri, e.docId, e.name); reload() }

    fun up() { if (crumbs.size > 1) { crumbs = crumbs.dropLast(1); reload() } }

    fun openPage(index: Int) {
        val pages = entries.filter { !it.isDir }
        val c = crumbs.last()
        reader = ReaderState(c.docId, c.name, pages, index.coerceIn(0, (pages.size - 1).coerceAtLeast(0)))
    }

    fun closeReader() {
        scrollTarget = entries.firstOrNull { it.uri in lastViewed }?.uri
        reader = null
        viewModelScope.launch { savedPage = store.getProgress(crumbs.last().docId) }
    }

    fun saveProgress(key: String, visible: List<Int>) {
        val pages = reader?.pages ?: return
        lastViewed = visible.mapNotNull { pages.getOrNull(it)?.uri }.toSet()
        val page = visible.first()
        viewModelScope.launch { store.set(Keys.progress(key), page) }
    }

    suspend fun cover(e: Entry): Uri? = withContext(Dispatchers.IO) {
        val cached = coverCache[e.uri.toString()]
        val r = cached ?: (runCatching {
            Library.findCover(getApplication(), e.uri, e.docId, settings.value?.hidden.orEmpty())
        }.getOrNull() ?: Uri.EMPTY).also { coverCache[e.uri.toString()] = it }
        if (r == Uri.EMPTY) null else r
    }

    fun setAccent(v: Int) = viewModelScope.launch { store.set(Keys.accent, v) }
    fun setOled(v: Boolean) = viewModelScope.launch { store.set(Keys.oled, v) }
    fun setGrayscale(v: Boolean) = viewModelScope.launch { store.set(Keys.gray, v) }
    fun setColsPortrait(v: Int) = viewModelScope.launch { store.setMainCols(Keys.colsP, Keys.galP, 3, v) }
    fun setColsLandscape(v: Int) = viewModelScope.launch { store.setMainCols(Keys.colsL, Keys.galL, 5, v) }
    fun setGalleryPortrait(v: Int) = viewModelScope.launch { store.set(Keys.galP, v) }
    fun setGalleryLandscape(v: Int) = viewModelScope.launch { store.set(Keys.galL, v) }
    fun setLockBars(v: Boolean) = viewModelScope.launch { store.set(Keys.lockBars, v) }
    fun setTapZone(v: Int) = viewModelScope.launch { store.set(Keys.tapZone, v) }
    fun setRtl(v: Boolean) = viewModelScope.launch { store.set(Keys.rtl, v) }
    fun setDoublePage(v: Boolean) = viewModelScope.launch { store.set(Keys.double, v) }
    fun setCoverAlone(v: Boolean) = viewModelScope.launch { store.set(Keys.cover, v) }
    fun setHiRes(v: Boolean) = viewModelScope.launch { store.set(Keys.hiRes, v) }
}
