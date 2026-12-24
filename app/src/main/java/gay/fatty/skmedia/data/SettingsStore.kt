package gay.fatty.skmedia.data

import android.content.Context
import android.os.Environment
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.settingsDataStore by preferencesDataStore(name = "skmedia_settings")

data class AppSettings(
    val sources: List<String>,
    val albumRoot: String,
    val blurMedia: Boolean = false,
    val simulatedMediaEnabled: Boolean = false,
) {
    companion object {
        const val ROOT_FOLDER_NAME = "skMedia"

        fun defaults(storageRoot: String): AppSettings {
            val base = storageRoot.trimEnd('/').ifEmpty { "/storage/emulated/0" }
            return AppSettings(
                sources = listOf(
                    "$base/Download/X",
                    "$base/Pictures/x",
                    "$base/Pictures/ytdlnis",
                    "$base/Pictures/PiliPlus",
                ),
                albumRoot = "$base/$ROOT_FOLDER_NAME",
            )
        }
    }
}

class SettingsStore(private val context: Context) {
    private val sourcesKey = stringPreferencesKey("sources")
    private val albumRootKey = stringPreferencesKey("album_root")
    private val blurMediaKey = booleanPreferencesKey("blur_media")
    private val simulatedMediaEnabledKey = booleanPreferencesKey("simulated_media_enabled")

    private val defaults = AppSettings.defaults(
        runCatching { Environment.getExternalStorageDirectory().absolutePath }.getOrNull()
            ?: "/storage/emulated/0",
    )

    suspend fun load(): AppSettings {
        val prefs = runCatching { context.settingsDataStore.data.first() }.getOrNull() ?: return defaults
        val sources = prefs[sourcesKey]?.let { raw ->
            if (raw.isEmpty()) emptyList() else raw.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        } ?: defaults.sources
        val albumRoot = prefs[albumRootKey]?.takeIf { it.isNotBlank() } ?: defaults.albumRoot
        val blurMedia = prefs[blurMediaKey] ?: defaults.blurMedia
        val simulatedMediaEnabled =
            prefs[simulatedMediaEnabledKey] ?: defaults.simulatedMediaEnabled
        return AppSettings(
            sources = sources,
            albumRoot = albumRoot,
            blurMedia = blurMedia,
            simulatedMediaEnabled = simulatedMediaEnabled,
        )
    }

    suspend fun saveSources(sources: List<String>) {
        context.settingsDataStore.edit { preferences ->
            preferences[sourcesKey] = sources.joinToString("\n")
        }
    }

    suspend fun saveAlbumRoot(albumRoot: String) {
        context.settingsDataStore.edit { preferences ->
            preferences[albumRootKey] = albumRoot
        }
    }

    suspend fun saveBlurMedia(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[blurMediaKey] = enabled
        }
    }

    suspend fun saveSimulatedMediaEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[simulatedMediaEnabledKey] = enabled
        }
    }
}
