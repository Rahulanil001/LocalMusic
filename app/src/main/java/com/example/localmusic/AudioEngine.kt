package com.example.localmusic

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import androidx.media3.common.C
import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class EqualizerUiState(
    val enabled: Boolean = false,
    val bandCount: Int = 5,
    val minBandLevel: Int = -1500,
    val maxBandLevel: Int = 1500,
    val centerFreqsHz: List<Int> = listOf(60, 230, 910, 3600, 14000),
    val bandLevels: List<Int> = listOf(0, 0, 0, 0, 0),
    val presetNames: List<String> = DEFAULT_EQ_PRESETS.map { it.first },
    val selectedPreset: Int = 0, // -1 = Custom
    val bassBoostStrength: Int = 0, // 0..1000
    val virtualizerStrength: Int = 0, // 0..1000
    val sessionActive: Boolean = false
)

data class SleepTimerUiState(
    val isActive: Boolean = false,
    val remainingMs: Long = 0L,
    val totalMs: Long = 0L,
    val endOfTrack: Boolean = false,
    val fadeOut: Boolean = true
)

private val DEFAULT_EQ_PRESETS: List<Pair<String, List<Int>>> = listOf(
    "Normal" to listOf(300, 0, 0, 0, 300),
    "Classical" to listOf(500, 300, -200, 400, 400),
    "Dance" to listOf(600, 0, 200, 400, 100),
    "Flat" to listOf(0, 0, 0, 0, 0),
    "Folk" to listOf(300, 0, 0, 200, -100),
    "Heavy Metal" to listOf(400, 100, 900, 300, 0),
    "Hip Hop" to listOf(500, 300, 0, 100, 300),
    "Jazz" to listOf(400, 200, -200, 200, 500),
    "Pop" to listOf(-100, 200, 500, 100, -200),
    "Rock" to listOf(500, 300, -100, 300, 500)
)

/**
 * Manages Android audio effects (Equalizer, BassBoost, Virtualizer) and the background
 * Sleep Timer directly alongside PlaybackService so effects and timers survive screen off.
 */
object AudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    @Suppress("DEPRECATION")
    private var virtualizer: Virtualizer? = null
    private var currentSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var initialized = false

    private var attachedPlayer: Player? = null
    private var timerJob: Job? = null

    private val _eqState = MutableStateFlow(EqualizerUiState())
    val eqState: StateFlow<EqualizerUiState> = _eqState.asStateFlow()

    private val _sleepTimerState = MutableStateFlow(SleepTimerUiState())
    val sleepTimerState: StateFlow<SleepTimerUiState> = _sleepTimerState.asStateFlow()

    fun init(context: Context) {
        AppPreferences.init(context)
        if (initialized) return
        initialized = true
        val saved = AppPreferences.loadEqSettings()
        val initialBands = if (saved.bandLevels.size == 5) saved.bandLevels else List(5) { 0 }
        _eqState.value = _eqState.value.copy(
            enabled = saved.enabled,
            selectedPreset = saved.selectedPreset,
            bandLevels = initialBands,
            bassBoostStrength = saved.bassBoost.coerceIn(0, 1000),
            virtualizerStrength = saved.virtualizer.coerceIn(0, 1000)
        )
        _sleepTimerState.value = _sleepTimerState.value.copy(
            fadeOut = AppPreferences.loadSleepFadeOut()
        )
    }

    fun attachPlayer(player: Player?) {
        attachedPlayer = player
    }

    fun attachToAudioSession(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) return
        if (audioSessionId == currentSessionId && equalizer != null) {
            applyEffectsToHardware()
            return
        }
        releaseEffects()
        currentSessionId = audioSessionId

        var eqCreated: Equalizer? = null
        try {
            eqCreated = Equalizer(0, audioSessionId)
            equalizer = eqCreated
        } catch (_: Exception) {
            equalizer = null
        }

        try {
            bassBoost = BassBoost(0, audioSessionId)
        } catch (_: Exception) {
            bassBoost = null
        }

        try {
            @Suppress("DEPRECATION")
            virtualizer = Virtualizer(0, audioSessionId)
        } catch (_: Exception) {
            virtualizer = null
        }

        if (eqCreated != null) {
            try {
                val bands = eqCreated.numberOfBands.toInt().coerceAtLeast(1)
                val range = eqCreated.bandLevelRange
                val minLvl = range.getOrNull(0)?.toInt() ?: -1500
                val maxLvl = range.getOrNull(1)?.toInt() ?: 1500
                val freqs = (0 until bands).map { band ->
                    (eqCreated.getCenterFreq(band.toShort()) / 1000).coerceAtLeast(1)
                }
                val numPresets = eqCreated.numberOfPresets.toInt().coerceAtLeast(0)
                val presets = if (numPresets > 0) {
                    (0 until numPresets).map { eqCreated.getPresetName(it.toShort()) }
                } else {
                    DEFAULT_EQ_PRESETS.map { it.first }
                }
                val current = _eqState.value
                val adjustedLevels = if (current.bandLevels.size == bands) {
                    current.bandLevels.map { it.coerceIn(minLvl, maxLvl) }
                } else {
                    List(bands) { band -> eqCreated.getBandLevel(band.toShort()).toInt() }
                }
                _eqState.value = current.copy(
                    bandCount = bands,
                    minBandLevel = minLvl,
                    maxBandLevel = maxLvl,
                    centerFreqsHz = freqs,
                    bandLevels = adjustedLevels,
                    presetNames = presets,
                    selectedPreset = if (current.selectedPreset in presets.indices) current.selectedPreset else -1,
                    sessionActive = true
                )
            } catch (_: Exception) {
                _eqState.value = _eqState.value.copy(sessionActive = false)
            }
        }
        applyEffectsToHardware()
    }

    fun setEqEnabled(enabled: Boolean) {
        _eqState.value = _eqState.value.copy(enabled = enabled)
        applyEffectsToHardware()
        persistEq()
    }

    fun setBandLevel(band: Int, levelMb: Int) {
        val state = _eqState.value
        if (band !in 0 until state.bandCount) return
        val clamped = levelMb.coerceIn(state.minBandLevel, state.maxBandLevel)
        val newLevels = state.bandLevels.toMutableList().apply { this[band] = clamped }
        _eqState.value = state.copy(
            bandLevels = newLevels,
            selectedPreset = -1 // Custom
        )
        try {
            equalizer?.setBandLevel(band.toShort(), clamped.toShort())
        } catch (_: Exception) {
        }
        persistEq()
    }

    fun selectPreset(presetIndex: Int) {
        val state = _eqState.value
        if (presetIndex !in state.presetNames.indices) return

        val eq = equalizer
        val newLevels: List<Int> = if (eq != null) {
            try {
                if (presetIndex < eq.numberOfPresets.toInt()) {
                    eq.usePreset(presetIndex.toShort())
                    (0 until state.bandCount).map { b ->
                        eq.getBandLevel(b.toShort()).toInt().coerceIn(state.minBandLevel, state.maxBandLevel)
                    }
                } else {
                    fallbackPresetLevels(presetIndex, state)
                }
            } catch (_: Exception) {
                fallbackPresetLevels(presetIndex, state)
            }
        } else {
            fallbackPresetLevels(presetIndex, state)
        }

        _eqState.value = state.copy(
            selectedPreset = presetIndex,
            bandLevels = newLevels
        )
        applyEffectsToHardware()
        persistEq()
    }

    private fun fallbackPresetLevels(presetIndex: Int, state: EqualizerUiState): List<Int> {
        val target = DEFAULT_EQ_PRESETS.getOrNull(presetIndex)?.second ?: List(state.bandCount) { 0 }
        return (0 until state.bandCount).map { i ->
            target.getOrElse(i) { 0 }.coerceIn(state.minBandLevel, state.maxBandLevel)
        }
    }

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        _eqState.value = _eqState.value.copy(bassBoostStrength = clamped)
        applyEffectsToHardware()
        persistEq()
    }

    fun setVirtualizer(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        _eqState.value = _eqState.value.copy(virtualizerStrength = clamped)
        applyEffectsToHardware()
        persistEq()
    }

    fun resetToFlat() {
        val state = _eqState.value
        val flatIndex = state.presetNames.indexOfFirst { it.equals("Flat", ignoreCase = true) }
        val flatLevels = List(state.bandCount) { 0 }
        _eqState.value = state.copy(
            bandLevels = flatLevels,
            selectedPreset = if (flatIndex >= 0) flatIndex else -1,
            bassBoostStrength = 0,
            virtualizerStrength = 0
        )
        applyEffectsToHardware()
        persistEq()
    }

    private fun applyEffectsToHardware() {
        val state = _eqState.value
        try {
            equalizer?.let { eq ->
                eq.enabled = state.enabled
                val count = eq.numberOfBands.toInt().coerceAtMost(state.bandLevels.size)
                for (i in 0 until count) {
                    eq.setBandLevel(i.toShort(), state.bandLevels[i].toShort())
                }
            }
        } catch (_: Exception) {
        }

        try {
            bassBoost?.let { bb ->
                val active = state.enabled && state.bassBoostStrength > 0
                bb.enabled = active
                if (bb.strengthSupported) {
                    bb.setStrength(state.bassBoostStrength.toShort())
                }
            }
        } catch (_: Exception) {
        }

        try {
            virtualizer?.let { virt ->
                val active = state.enabled && state.virtualizerStrength > 0
                virt.enabled = active
                if (virt.strengthSupported) {
                    virt.setStrength(state.virtualizerStrength.toShort())
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun persistEq() {
        val s = _eqState.value
        AppPreferences.saveEqSettings(
            PersistedEqSettings(
                enabled = s.enabled,
                selectedPreset = s.selectedPreset,
                bandLevels = s.bandLevels,
                bassBoost = s.bassBoostStrength,
                virtualizer = s.virtualizerStrength
            )
        )
    }

    fun releaseEffects() {
        try { equalizer?.release() } catch (_: Exception) {}
        try { bassBoost?.release() } catch (_: Exception) {}
        try { virtualizer?.release() } catch (_: Exception) {}
        equalizer = null
        bassBoost = null
        virtualizer = null
        currentSessionId = C.AUDIO_SESSION_ID_UNSET
        _eqState.value = _eqState.value.copy(sessionActive = false)
    }

    // --- Sleep Timer ---

    fun setSleepFadeOut(enabled: Boolean) {
        AppPreferences.saveSleepFadeOut(enabled)
        _sleepTimerState.value = _sleepTimerState.value.copy(fadeOut = enabled)
    }

    fun startSleepTimer(minutes: Int) {
        val durationMs = minutes.coerceAtLeast(1) * 60_000L
        timerJob?.cancel()
        attachedPlayer?.volume = 1f
        val fadeOut = _sleepTimerState.value.fadeOut
        _sleepTimerState.value = SleepTimerUiState(
            isActive = true,
            remainingMs = durationMs,
            totalMs = durationMs,
            endOfTrack = false,
            fadeOut = fadeOut
        )
        launchCountdownLoop()
    }

    fun startEndOfTrackTimer() {
        timerJob?.cancel()
        attachedPlayer?.volume = 1f
        _sleepTimerState.value = SleepTimerUiState(
            isActive = true,
            remainingMs = 0L,
            totalMs = 0L,
            endOfTrack = true,
            fadeOut = _sleepTimerState.value.fadeOut
        )
    }

    fun addSleepMinutes(minutes: Int) {
        val current = _sleepTimerState.value
        if (!current.isActive || current.endOfTrack) return
        val extraMs = minutes * 60_000L
        val exactNewRemainingMs = (current.remainingMs + extraMs).coerceAtLeast(60_000L)
        val exactNewTotalMs = (current.totalMs + extraMs).coerceAtLeast(exactNewRemainingMs)
        timerJob?.cancel()
        attachedPlayer?.volume = 1f
        _sleepTimerState.value = current.copy(
            remainingMs = exactNewRemainingMs,
            totalMs = exactNewTotalMs
        )
        launchCountdownLoop()
    }

    private fun launchCountdownLoop(fadeWindowMs: Long = 10_000L) {
        timerJob = scope.launch {
            var remaining = _sleepTimerState.value.remainingMs
            while (remaining > 0L) {
                val step = if (remaining <= fadeWindowMs) 250L else 1_000L
                delay(step)
                remaining = (remaining - step).coerceAtLeast(0L)
                _sleepTimerState.value = _sleepTimerState.value.copy(remainingMs = remaining)
                val p = attachedPlayer
                if (p != null && _sleepTimerState.value.fadeOut && remaining in 1L..fadeWindowMs && p.isPlaying) {
                    p.volume = (remaining.toFloat() / fadeWindowMs.toFloat()).coerceIn(0.05f, 1f)
                }
            }
            attachedPlayer?.let { p ->
                p.pause()
                p.volume = 1f
            }
            _sleepTimerState.value = SleepTimerUiState(
                isActive = false,
                remainingMs = 0L,
                totalMs = 0L,
                endOfTrack = false,
                fadeOut = _sleepTimerState.value.fadeOut
            )
        }
    }

    fun cancelSleepTimer() {
        timerJob?.cancel()
        timerJob = null
        attachedPlayer?.volume = 1f
        _sleepTimerState.value = SleepTimerUiState(
            isActive = false,
            remainingMs = 0L,
            totalMs = 0L,
            endOfTrack = false,
            fadeOut = _sleepTimerState.value.fadeOut
        )
    }

    fun onTrackEndedOrTransitioned() {
        val current = _sleepTimerState.value
        if (current.isActive && current.endOfTrack) {
            attachedPlayer?.let { p ->
                p.pause()
                p.volume = 1f
            }
            _sleepTimerState.value = current.copy(
                isActive = false,
                remainingMs = 0L,
                totalMs = 0L,
                endOfTrack = false
            )
        }
    }
}
