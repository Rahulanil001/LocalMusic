package com.example.localmusic

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SortOrder(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    DURATION("Duration"),
    RECENT("Recent")
}

data class PersistedEqSettings(
    val enabled: Boolean = false,
    val selectedPreset: Int = 0,
    val bandLevels: List<Int> = emptyList(),
    val bassBoost: Int = 0,
    val virtualizer: Int = 0
)

object AppPreferences {
    private const val PREFS_NAME = "local_music_prefs"
    private const val KEY_FAVORITES = "favorite_song_ids"
    private const val KEY_SORT_ORDER = "sort_order"
    private const val KEY_EQ_ENABLED = "eq_enabled"
    private const val KEY_EQ_PRESET = "eq_preset"
    private const val KEY_EQ_BANDS = "eq_bands"
    private const val KEY_BASS_BOOST = "eq_bass_boost"
    private const val KEY_VIRTUALIZER = "eq_virtualizer"
    private const val KEY_SLEEP_FADE = "sleep_fade_out"

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _favorites = MutableStateFlow<Set<Long>>(emptySet())
    val favorites: StateFlow<Set<Long>> = _favorites.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.TITLE)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            val rawFavs = sp.getStringSet(KEY_FAVORITES, emptySet()).orEmpty()
            _favorites.value = rawFavs.mapNotNull { it.toLongOrNull() }.toSet()
            val savedSort = sp.getString(KEY_SORT_ORDER, SortOrder.TITLE.name)
            _sortOrder.value = SortOrder.entries.firstOrNull { it.name == savedSort } ?: SortOrder.TITLE
        }
    }

    fun toggleFavorite(songId: Long) {
        val current = _favorites.value
        val updated = if (songId in current) current - songId else current + songId
        _favorites.value = updated
        prefs?.edit()?.putStringSet(KEY_FAVORITES, updated.map { it.toString() }.toSet())?.apply()
    }

    fun setSortOrder(order: SortOrder) {
        _sortOrder.value = order
        prefs?.edit()?.putString(KEY_SORT_ORDER, order.name)?.apply()
    }

    fun loadEqSettings(): PersistedEqSettings {
        val sp = prefs ?: return PersistedEqSettings()
        val bandsStr = sp.getString(KEY_EQ_BANDS, "").orEmpty()
        val bands = if (bandsStr.isBlank()) {
            emptyList()
        } else {
            bandsStr.split(',').mapNotNull { it.toIntOrNull() }
        }
        return PersistedEqSettings(
            enabled = sp.getBoolean(KEY_EQ_ENABLED, false),
            selectedPreset = sp.getInt(KEY_EQ_PRESET, 0),
            bandLevels = bands,
            bassBoost = sp.getInt(KEY_BASS_BOOST, 0),
            virtualizer = sp.getInt(KEY_VIRTUALIZER, 0)
        )
    }

    fun saveEqSettings(settings: PersistedEqSettings) {
        prefs?.edit()
            ?.putBoolean(KEY_EQ_ENABLED, settings.enabled)
            ?.putInt(KEY_EQ_PRESET, settings.selectedPreset)
            ?.putString(KEY_EQ_BANDS, settings.bandLevels.joinToString(","))
            ?.putInt(KEY_BASS_BOOST, settings.bassBoost)
            ?.putInt(KEY_VIRTUALIZER, settings.virtualizer)
            ?.apply()
    }

    fun loadSleepFadeOut(): Boolean = prefs?.getBoolean(KEY_SLEEP_FADE, true) ?: true

    fun saveSleepFadeOut(enabled: Boolean) {
        prefs?.edit()?.putBoolean(KEY_SLEEP_FADE, enabled)?.apply()
    }
}
