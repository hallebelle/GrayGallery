package com.example.mangagallery.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("settings")

data class Settings(
    val grayscale: Boolean = false,
    val oled: Boolean = false, // pure black backgrounds, forces dark theme
    val accent: Int = 0, // position in ui.Accent
    val colsPortrait: Int = 3,
    val colsLandscape: Int = 5,
    val galleryPortrait: Int = 3,
    val galleryLandscape: Int = 5,
    val tapZone: Int = 15, // height of each reader tap area, percent of screen
    val lockBars: Boolean = false, // pin the screen while reading
    val rtl: Boolean = true,
    val doublePage: Boolean = true,
    val coverAlone: Boolean = true,
    val hiRes: Boolean = true,
    val roots: List<String> = emptyList(), // imported tree URIs, in import order
    val hidden: Set<String> = emptySet(), // subfolder URIs removed from the app
)

object Keys {
    val gray = booleanPreferencesKey("grayscale")
    val oled = booleanPreferencesKey("oled_black")
    val accent = intPreferencesKey("accent")
    val colsP = intPreferencesKey("cols_portrait")
    val colsL = intPreferencesKey("cols_landscape")
    val galP = intPreferencesKey("gallery_cols_portrait")
    val galL = intPreferencesKey("gallery_cols_landscape")
    val tapZone = intPreferencesKey("tap_zone")
    val lockBars = booleanPreferencesKey("lock_bars")
    val rtl = booleanPreferencesKey("rtl")
    val double = booleanPreferencesKey("double_page")
    val cover = booleanPreferencesKey("cover_alone")
    val hiRes = booleanPreferencesKey("hi_res")
    val root = stringPreferencesKey("root_uri") // pre-0.5 single folder, read for migration
    val roots = stringPreferencesKey("root_uris")
    val hidden = stringSetPreferencesKey("hidden_folders")
    fun progress(folderId: String) = intPreferencesKey("p_${folderId.hashCode()}")
}

class SettingsStore(private val ctx: Context) {
    val flow: Flow<Settings> = ctx.dataStore.data.map { p ->
        Settings(
            grayscale = p[Keys.gray] ?: false,
            oled = p[Keys.oled] ?: false,
            accent = p[Keys.accent] ?: 0,
            colsPortrait = p[Keys.colsP] ?: 3,
            colsLandscape = p[Keys.colsL] ?: 5,
            // Until set, the gallery uses the size that was shared before 0.6.
            galleryPortrait = p[Keys.galP] ?: p[Keys.colsP] ?: 3,
            galleryLandscape = p[Keys.galL] ?: p[Keys.colsL] ?: 5,
            tapZone = p[Keys.tapZone] ?: 15,
            lockBars = p[Keys.lockBars] ?: false,
            rtl = p[Keys.rtl] ?: true,
            doublePage = p[Keys.double] ?: true,
            coverAlone = p[Keys.cover] ?: true,
            hiRes = p[Keys.hiRes] ?: true,
            roots = readRoots(p),
            hidden = p[Keys.hidden] ?: emptySet(),
        )
    }

    private fun readRoots(p: Preferences): List<String> =
        (p[Keys.roots] ?: p[Keys.root] ?: "").split('\n').filter { it.isNotEmpty() }

    /** Adds a folder. Importing again also restores subfolders removed from it. */
    suspend fun addRoot(uri: String) {
        ctx.dataStore.edit { p ->
            val roots = readRoots(p)
            if (uri !in roots) p[Keys.roots] = (roots + uri).joinToString("\n")
            p[Keys.hidden] = (p[Keys.hidden] ?: emptySet()).filterNot { it.startsWith("$uri/document/") }.toSet()
        }
    }

    suspend fun removeRoot(uri: String) {
        ctx.dataStore.edit { p ->
            p[Keys.roots] = (readRoots(p) - uri).joinToString("\n")
            p[Keys.hidden] = (p[Keys.hidden] ?: emptySet()).filterNot { it.startsWith("$uri/document/") }.toSet()
        }
    }

    suspend fun hide(folderUri: String) {
        ctx.dataStore.edit { it[Keys.hidden] = (it[Keys.hidden] ?: emptySet()) + folderUri }
    }

    /** Sets a main screen column count, first pinning the gallery's so that it doesn't follow. */
    suspend fun setMainCols(main: Preferences.Key<Int>, gallery: Preferences.Key<Int>, default: Int, value: Int) {
        ctx.dataStore.edit {
            if (it[gallery] == null) it[gallery] = it[main] ?: default
            it[main] = value
        }
    }

    suspend fun <T> set(key: Preferences.Key<T>, value: T) {
        ctx.dataStore.edit { it[key] = value }
    }

    suspend fun getProgress(folderId: String): Int =
        ctx.dataStore.data.first()[Keys.progress(folderId)] ?: 0
}
