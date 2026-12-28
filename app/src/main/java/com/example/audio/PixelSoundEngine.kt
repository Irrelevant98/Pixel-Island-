package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Lightweight 100% offline synthesized cozy retro sound effects & looping 8-bit music engine.
 * Supports custom tracks created in the 8-bit Music Maker for Day, Night, and Indoor music
 * plus all SFX slots, with live music volume control.
 */
class PixelSoundEngine(private val scope: CoroutineScope) {

    @Volatile
    var sfxEnabled: Boolean = true

    @Volatile
    var musicVolume: Float = 0.75f
        set(value) {
            val clamped = value.coerceIn(0f, 1f)
            field = clamped
            runCatching { activeMusicAudioTrack?.setVolume(clamped) }
        }

    @Volatile
    var musicEnabled: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            if (value) startMusicLoop() else stopMusicLoop()
        }

    private val customMusicTracks = mutableMapOf<ChipSfxSlot, ChipTrack>()
    private val customMusicPcms = mutableMapOf<ChipSfxSlot, ShortArray>()
    private val customSfxPcm = mutableMapOf<ChipSfxSlot, ShortArray>()

    @Volatile
    private var isNightContext: Boolean = false

    @Volatile
    private var isIndoorContext: Boolean = false

    @Volatile
    private var currentMusicKey: String? = null

    @Volatile
    private var activeMusicAudioTrack: AudioTrack? = null

    private var musicJob: Job? = null
    private var previewJob: Job? = null

    fun setMusicContext(isNight: Boolean, isIndoor: Boolean) {
        if (isNightContext == isNight && isIndoorContext == isIndoor) return
        isNightContext = isNight
        isIndoorContext = isIndoor
        val nextKey = resolveActiveMusicSlotAndPcm().first
        if (nextKey != currentMusicKey && musicEnabled) {
            stopMusicLoop()
            startMusicLoop()
        }
    }

    private fun resolveActiveMusicSlotAndPcm(): Pair<String, ShortArray?> {
        synchronized(customMusicPcms) {
            val slot = when {
                isIndoorContext && customMusicPcms.containsKey(ChipSfxSlot.MUSIC_INDOOR) -> ChipSfxSlot.MUSIC_INDOOR
                isNightContext && customMusicPcms.containsKey(ChipSfxSlot.MUSIC_NIGHT) -> ChipSfxSlot.MUSIC_NIGHT
                customMusicPcms.containsKey(ChipSfxSlot.MUSIC) -> ChipSfxSlot.MUSIC
                else -> null
            }
            val track = slot?.let { customMusicTracks[it] }
            val key = if (slot != null && track != null) "${slot.name}:${track.id}:${track.updatedAt}" else if (isNightContext) "default_night" else "default_day"
            return key to slot?.let { customMusicPcms[it] }
        }
    }

    fun applyAssignments(library: ChipLibraryState) {
        val byId = library.tracks.associateBy { it.id }
        val prevKey = resolveActiveMusicSlotAndPcm().first
        synchronized(customMusicPcms) {
            ChipSfxSlot.entries.filter { it.isMusic }.forEach { slot ->
                val track = library.assignments[slot]?.let { byId[it] }
                val existing = customMusicTracks[slot]
                if (track == null) {
                    customMusicTracks.remove(slot)
                    customMusicPcms.remove(slot)
                } else if (track.id != existing?.id || track.updatedAt != existing.updatedAt) {
                    customMusicTracks[slot] = track
                    val pcm = ChipSynth.renderTrackPcm(track, volume = 0.14)
                    if (pcm.isNotEmpty()) customMusicPcms[slot] = pcm else customMusicPcms.remove(slot)
                }
            }
        }
        val nextKey = resolveActiveMusicSlotAndPcm().first
        if (nextKey != prevKey && musicEnabled) {
            stopMusicLoop()
            startMusicLoop()
        }
        synchronized(customSfxPcm) {
            customSfxPcm.clear()
            ChipSfxSlot.entries.filter { !it.isMusic }.forEach { slot ->
                val track = library.assignments[slot]?.let { byId[it] }
                if (track != null) {
                    val pcm = ChipSynth.renderTrackPcm(
                        track.copy(isSfx = true),
                        volume = 0.16,
                        trimTrailingSilenceForSfx = true
                    )
                    if (pcm.isNotEmpty()) customSfxPcm[slot] = pcm
                }
            }
        }
    }

    fun playPop() {
        if (!playCustomSfxIfAssigned(ChipSfxSlot.POP)) {
            playToneAsync(523.25, 65, 0.14)
        }
    }

    fun playPlace() {
        if (!playCustomSfxIfAssigned(ChipSfxSlot.PLACE)) {
            playToneAsync(440.0, 80, 0.15)
        }
    }

    fun playCoin() {
        if (!sfxEnabled) return
        if (playCustomSfxIfAssigned(ChipSfxSlot.COIN)) return
        scope.launch(Dispatchers.Default) {
            playTone(659.25, 70, 0.13)
            delay(55)
            playTone(987.77, 120, 0.13)
        }
    }

    fun playHeart() {
        if (!sfxEnabled) return
        if (playCustomSfxIfAssigned(ChipSfxSlot.HEART)) return
        scope.launch(Dispatchers.Default) {
            playTone(587.33, 80, 0.12)
            delay(65)
            playTone(739.99, 120, 0.12)
        }
    }

    fun playSoftError() {
        if (!playCustomSfxIfAssigned(ChipSfxSlot.ERROR)) {
            playToneAsync(220.0, 110, 0.12)
        }
    }

    /** Soft water plip when casting a fishing line or when a fish nibbles. */
    fun playSplash() {
        if (!sfxEnabled) return
        scope.launch(Dispatchers.Default) {
            playTone(392.0, 45, 0.11)
            delay(38)
            playTone(293.66, 75, 0.10)
        }
    }

    /** Gentle double chirp alerting the player that a fish is biting the bobber. */
    fun playBiteAlert() {
        if (!sfxEnabled) return
        scope.launch(Dispatchers.Default) {
            playTone(783.99, 55, 0.14)
            delay(45)
            playTone(1046.5, 95, 0.15)
        }
    }

    private fun playCustomSfxIfAssigned(slot: ChipSfxSlot): Boolean {
        if (!sfxEnabled) return true
        val pcm = synchronized(customSfxPcm) { customSfxPcm[slot] } ?: return false
        scope.launch(Dispatchers.Default) {
            playPcm(pcm)
        }
        return true
    }

    /** Plays an instant single-note preview when tapping a grid cell in the 8-bit Music Maker. */
    fun previewCell(row: Int, waveform: ChipWaveform, octaveShift: Int) {
        scope.launch(Dispatchers.Default) {
            val pcm = ChipSynth.renderCellPreviewPcm(row, waveform, octaveShift, durationMs = 110, volume = 0.16)
            playPcm(pcm)
        }
    }

    /** Plays a full track once or in a loop with optional per-step playhead callback for the UI editor. */
    fun previewTrack(
        track: ChipTrack,
        loop: Boolean = false,
        onStep: (Int) -> Unit = {},
        onFinished: () -> Unit = {}
    ) {
        stopPreview()
        val pcm = ChipSynth.renderTrackPcm(
            track = track,
            volume = if (track.isSfx) 0.18 else 0.14,
            trimTrailingSilenceForSfx = false
        )
        if (pcm.isEmpty()) {
            onFinished()
            return
        }
        val stepMs = ChipSynth.stepDurationMs(track.bpm).toLong()
        val count = track.stepCount.coerceAtLeast(1)
        previewJob = scope.launch(Dispatchers.Default) {
            try {
                do {
                    val audioPlay = launch { playPcm(pcm) }
                    for (step in 0 until count) {
                        if (!isActive) break
                        onStep(step)
                        delay(stepMs)
                    }
                    audioPlay.join()
                } while (loop && isActive)
            } finally {
                onStep(-1)
                onFinished()
            }
        }
    }

    fun stopPreview() {
        previewJob?.cancel()
        previewJob = null
    }

    private fun playToneAsync(freqHz: Double, durationMs: Int, volume: Double) {
        if (!sfxEnabled) return
        scope.launch(Dispatchers.Default) {
            playTone(freqHz, durationMs, volume)
        }
    }

    private fun startMusicLoop() {
        if (musicJob?.isActive == true) return
        val defaultNotes = doubleArrayOf(261.63, 329.63, 392.00, 493.88, 392.00, 329.63, 293.66, 349.23, 440.00, 392.00)
        val nightNotes = doubleArrayOf(220.00, 261.63, 329.63, 392.00, 329.63, 261.63, 246.94, 293.66)
        musicJob = scope.launch(Dispatchers.Default) {
            var idx = 0
            while (isActive && musicEnabled) {
                val (key, custom) = resolveActiveMusicSlotAndPcm()
                currentMusicKey = key
                if (musicVolume <= 0.01f) {
                    delay(200)
                    continue
                }
                if (custom != null && custom.isNotEmpty()) {
                    playPcm(custom, isMusic = true)
                    delay(100)
                } else {
                    val palette = if (isNightContext) nightNotes else defaultNotes
                    playTone(palette[idx % palette.size], 280, 0.06, isMusic = true)
                    delay(520)
                    idx++
                }
            }
        }
    }

    private fun stopMusicLoop() {
        musicJob?.cancel()
        musicJob = null
        runCatching {
            activeMusicAudioTrack?.stop()
            activeMusicAudioTrack?.release()
        }
        activeMusicAudioTrack = null
    }

    fun release() {
        stopMusicLoop()
        stopPreview()
    }

    private fun playTone(freqHz: Double, durationMs: Int, volume: Double, isMusic: Boolean = false) {
        val sampleRate = ChipSynth.SAMPLE_RATE
        val numSamples = (sampleRate * durationMs) / 1000
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val env = when {
                i < numSamples * 0.1 -> i / (numSamples * 0.1)
                i > numSamples * 0.7 -> ((numSamples - i) / (numSamples * 0.3)).coerceAtLeast(0.0)
                else -> 1.0
            }
            val sample = sin(2.0 * PI * freqHz * i / sampleRate) * volume * env
            buffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        playPcm(buffer, isMusic = isMusic)
    }

    private fun playPcm(buffer: ShortArray, isMusic: Boolean = false) {
        if (buffer.isEmpty()) return
        var track: AudioTrack? = null
        try {
            val sampleRate = ChipSynth.SAMPLE_RATE
            val durationMs = ((buffer.size * 1000L) / sampleRate).coerceAtLeast(25L)
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(maxOf(minBuf, buffer.size * 2))
                .build()
            if (isMusic) {
                track.setVolume(musicVolume.coerceIn(0f, 1f))
                activeMusicAudioTrack = track
            }
            track.write(buffer, 0, buffer.size)
            track.play()
            Thread.sleep(durationMs + 25L)
            track.stop()
        } catch (_: Exception) {
            // Audio device unavailable or cancelled; fail silently
        } finally {
            if (isMusic && activeMusicAudioTrack === track) {
                activeMusicAudioTrack = null
            }
            runCatching { track?.release() }
        }
    }
}
