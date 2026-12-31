package com.example.audio

import com.example.data.local.SerializationHelper
import com.example.security.SecurityGuards
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

enum class ChipWaveform(val label: String) {
    SQUARE("Square"),
    TRIANGLE("Triangle"),
    SAWTOOTH("Saw"),
    NOISE("Noise")
}

enum class ChipSfxSlot(val label: String, val shortLabel: String, val isMusic: Boolean = false) {
    MUSIC("Day / Main Music", "Day", isMusic = true),
    MUSIC_NIGHT("Night Music", "Night", isMusic = true),
    MUSIC_INDOOR("Indoor Music", "Indoor", isMusic = true),
    POP("Tap / Pop", "Pop"),
    PLACE("Place Item", "Place"),
    COIN("Shell / Coin", "Shell"),
    HEART("Heart / Gift", "Heart"),
    ERROR("Soft Error", "Oops")
}

/**
 * A custom 8-bit step-sequencer track or sound effect.
 * Rows 0..7 map to C-major scale pitches descending from high C to low C.
 * Row 8 (optional) is a crisp retro noise percussion tick.
 * [steps] holds the lead/melody + percussion channel; [bassSteps] holds an optional
 * second channel rendered one octave lower with [bassWaveform].
 */
data class ChipTrack(
    val id: String = "chip_${UUID.randomUUID().toString().take(8)}",
    val name: String,
    val waveform: ChipWaveform = ChipWaveform.SQUARE,
    val bassWaveform: ChipWaveform = ChipWaveform.TRIANGLE,
    val bpm: Int = 128,
    val octaveShift: Int = 0, // -1 (Low), 0 (Mid), +1 (High)
    val stepCount: Int = 16,
    val isSfx: Boolean = false,
    val steps: List<Set<Int>> = List(16) { emptySet() },
    val bassSteps: List<Set<Int>> = List(16) { emptySet() },
    val isPreset: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun normalizedSteps(): List<Set<Int>> =
        List(stepCount.coerceIn(4, 32)) { idx ->
            steps.getOrNull(idx)?.filter { it in 0..8 }?.toSet() ?: emptySet()
        }

    fun normalizedBassSteps(): List<Set<Int>> =
        List(stepCount.coerceIn(4, 32)) { idx ->
            bassSteps.getOrNull(idx)?.filter { it in 0..7 }?.toSet() ?: emptySet()
        }

    fun toggleCell(step: Int, row: Int, isBass: Boolean = false): ChipTrack {
        if (step !in 0 until stepCount) return this
        if (isBass) {
            if (row !in 0..7) return this
            val copy = normalizedBassSteps().toMutableList()
            val cur = copy[step].toMutableSet()
            if (!cur.add(row)) cur.remove(row)
            copy[step] = cur
            return copy(bassSteps = copy, updatedAt = System.currentTimeMillis())
        }
        if (row !in 0..8) return this
        val copy = normalizedSteps().toMutableList()
        val cur = copy[step].toMutableSet()
        if (!cur.add(row)) cur.remove(row)
        copy[step] = cur
        return copy(steps = copy, updatedAt = System.currentTimeMillis())
    }

    fun withStepCount(newCount: Int): ChipTrack {
        val clamped = when {
            newCount <= 8 -> 8
            newCount <= 16 -> 16
            else -> 32
        }
        val updatedLead = List(clamped) { idx -> steps.getOrNull(idx) ?: emptySet() }
        val updatedBass = List(clamped) { idx -> bassSteps.getOrNull(idx) ?: emptySet() }
        return copy(
            stepCount = clamped,
            steps = updatedLead,
            bassSteps = updatedBass,
            updatedAt = System.currentTimeMillis()
        )
    }

    fun cleared(): ChipTrack =
        copy(
            steps = List(stepCount) { emptySet() },
            bassSteps = List(stepCount) { emptySet() },
            updatedAt = System.currentTimeMillis()
        )

    fun toJsonString(): String = SerializationHelper.moshi.adapter(SerializedChipTrack::class.java).toJson(
        SerializedChipTrack(
            id = id,
            name = name,
            waveform = waveform.name,
            bassWaveform = bassWaveform.name,
            bpm = bpm,
            octaveShift = octaveShift,
            stepCount = stepCount,
            isSfx = isSfx,
            isPreset = isPreset,
            updatedAt = updatedAt,
            steps = normalizedSteps().map { it.sorted() },
            bassSteps = normalizedBassSteps().map { it.sorted() }
        )
    )

    companion object {
        fun fromJsonString(json: String): ChipTrack? = runCatching {
            val dto = SerializationHelper.moshi.adapter(SerializedChipTrack::class.java).fromJson(json) ?: return null
            dto.toModel()
        }.getOrNull()
    }
}

data class SerializedChipTrack(
    val id: String,
    val name: String,
    val waveform: String = "SQUARE",
    val bassWaveform: String = "TRIANGLE",
    val bpm: Int = 128,
    val octaveShift: Int = 0,
    val stepCount: Int = 16,
    val isSfx: Boolean = false,
    val isPreset: Boolean = false,
    val updatedAt: Long = 0L,
    val steps: List<List<Int>> = emptyList(),
    val bassSteps: List<List<Int>> = emptyList()
) {
    fun toModel(): ChipTrack {
        val count = stepCount.coerceIn(4, 32)
        return ChipTrack(
            id = id,
            name = name,
            waveform = runCatching { ChipWaveform.valueOf(waveform) }.getOrDefault(ChipWaveform.SQUARE),
            bassWaveform = runCatching { ChipWaveform.valueOf(bassWaveform) }.getOrDefault(ChipWaveform.TRIANGLE),
            bpm = bpm.coerceIn(60, 220),
            octaveShift = octaveShift.coerceIn(-1, 1),
            stepCount = count,
            isSfx = isSfx,
            steps = List(count) { idx -> steps.getOrNull(idx)?.filter { it in 0..8 }?.toSet() ?: emptySet() },
            bassSteps = List(count) { idx -> bassSteps.getOrNull(idx)?.filter { it in 0..7 }?.toSet() ?: emptySet() },
            isPreset = isPreset,
            updatedAt = if (updatedAt > 0L) updatedAt else System.currentTimeMillis()
        )
    }
}

data class SerializedChipLibrary(
    val tracks: List<SerializedChipTrack> = emptyList(),
    val assignments: Map<String, String> = emptyMap()
)

object ChipPresets {
    // Rows: 0=C5, 1=B4, 2=A4, 3=G4, 4=F4, 5=E4, 6=D4, 7=C4, 8=Beat (Noise)
    val breezyShore = ChipTrack(
        id = "preset_breezy_shore",
        name = "Breezy Shore",
        waveform = ChipWaveform.SQUARE,
        bassWaveform = ChipWaveform.TRIANGLE,
        bpm = 122,
        octaveShift = 0,
        stepCount = 16,
        isSfx = false,
        isPreset = true,
        steps = listOf(
            setOf(7, 8), setOf(5), setOf(3), setOf(5),
            setOf(0, 8), setOf(), setOf(3), setOf(5),
            setOf(6, 8), setOf(4), setOf(2), setOf(4),
            setOf(3, 8), setOf(), setOf(5), setOf()
        ),
        bassSteps = listOf(
            setOf(7), setOf(), setOf(3), setOf(),
            setOf(7), setOf(), setOf(5), setOf(),
            setOf(6), setOf(), setOf(2), setOf(),
            setOf(3), setOf(), setOf(7), setOf()
        )
    )

    val starlightLullaby = ChipTrack(
        id = "preset_starlight",
        name = "Starlight Lullaby",
        waveform = ChipWaveform.TRIANGLE,
        bassWaveform = ChipWaveform.TRIANGLE,
        bpm = 96,
        octaveShift = 0,
        stepCount = 16,
        isSfx = false,
        isPreset = true,
        steps = listOf(
            setOf(7), setOf(), setOf(5), setOf(),
            setOf(3), setOf(), setOf(1), setOf(),
            setOf(0), setOf(), setOf(3), setOf(),
            setOf(2), setOf(), setOf(4), setOf(5)
        ),
        bassSteps = listOf(
            setOf(7), setOf(), setOf(), setOf(),
            setOf(4), setOf(), setOf(), setOf(),
            setOf(2), setOf(), setOf(), setOf(),
            setOf(3), setOf(), setOf(), setOf()
        )
    )

    val shellSparkleSfx = ChipTrack(
        id = "preset_shell_sparkle",
        name = "Shell Sparkle",
        waveform = ChipWaveform.SQUARE,
        bpm = 200,
        octaveShift = 1,
        stepCount = 8,
        isSfx = true,
        isPreset = true,
        steps = listOf(
            setOf(5), setOf(3), setOf(0), setOf(),
            setOf(), setOf(), setOf(), setOf()
        )
    )

    val cozyHeartbeatSfx = ChipTrack(
        id = "preset_heart_pop",
        name = "Cozy Heart Pop",
        waveform = ChipWaveform.TRIANGLE,
        bpm = 180,
        octaveShift = 1,
        stepCount = 8,
        isSfx = true,
        isPreset = true,
        steps = listOf(
            setOf(6), setOf(4), setOf(2), setOf(),
            setOf(), setOf(), setOf(), setOf()
        )
    )

    val all: List<ChipTrack> = listOf(breezyShore, starlightLullaby, shellSparkleSfx, cozyHeartbeatSfx)
}

/**
 * Pure Kotlin 8-bit chiptune PCM synthesizer and WAV encoder.
 * Zero external audio libraries, 100% offline.
 */
object ChipSynth {
    const val SAMPLE_RATE = 22050
    const val PERCUSSION_ROW = 8

    // Descending C-major scale (MIDI note numbers: C5 down to C4)
    private val SCALE_MIDI = intArrayOf(72, 71, 69, 67, 65, 64, 62, 60)

    fun rowLabel(row: Int, octaveShift: Int = 0): String {
        if (row == PERCUSSION_ROW) return "🥁"
        val names = arrayOf("C", "B", "A", "G", "F", "E", "D", "C")
        val baseOctave = 4 + octaveShift.coerceIn(-2, 2)
        val oct = if (row == 0) baseOctave + 1 else baseOctave
        return "${names.getOrElse(row) { "C" }}$oct"
    }

    fun rowFrequencyHz(row: Int, octaveShift: Int = 0): Double {
        if (row !in SCALE_MIDI.indices) return 0.0
        val midi = SCALE_MIDI[row] + (octaveShift.coerceIn(-2, 2) * 12)
        return 440.0 * 2.0.pow((midi - 69) / 12.0)
    }

    /** Milliseconds per 16th/8th step for the given BPM. */
    fun stepDurationMs(bpm: Int): Int {
        val safeBpm = bpm.coerceIn(60, 220)
        // Treat each column as an 8th note for snappy, musical loops
        return ((60_000.0 / safeBpm) / 2.0).toInt().coerceIn(90, 600)
    }

    /** Samples an oscillator waveform at phase [0.0, 1.0). */
    fun sampleWaveform(waveform: ChipWaveform, phase: Double, noiseVal: Double): Double {
        val p = phase - floor(phase)
        return when (waveform) {
            ChipWaveform.SQUARE -> if (p < 0.5) 0.72 else -0.72
            ChipWaveform.TRIANGLE -> 2.0 * kotlin.math.abs(2.0 * p - 1.0) - 1.0
            ChipWaveform.SAWTOOTH -> (2.0 * p - 1.0) * 0.75
            ChipWaveform.NOISE -> noiseVal
        }
    }

    /** Renders a single short preview tone (for tapping a cell in the sequencer). */
    fun renderCellPreviewPcm(
        row: Int,
        waveform: ChipWaveform,
        octaveShift: Int,
        durationMs: Int = 110,
        volume: Double = 0.16
    ): ShortArray {
        val numSamples = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(numSamples)
        val isDrum = row == PERCUSSION_ROW
        val freq = if (isDrum) 190.0 else rowFrequencyHz(row, octaveShift)
        val rng = Random(42)
        var noiseHold = 0.0
        for (i in 0 until numSamples) {
            if (i % 6 == 0) noiseHold = rng.nextDouble(-1.0, 1.0)
            val env = envelope(i, numSamples, isDrum)
            val raw = if (isDrum) {
                noiseHold * 0.65 + sin(2.0 * PI * (180.0 - 110.0 * i / numSamples) * i / SAMPLE_RATE) * 0.5
            } else {
                sampleWaveform(waveform, (freq * i) / SAMPLE_RATE, noiseHold)
            }
            out[i] = toPcm16(raw * volume * env)
        }
        return out
    }

    /** Renders an entire [ChipTrack] into one continuous gap-free 16-bit mono PCM buffer. */
    fun renderTrackPcm(
        track: ChipTrack,
        volume: Double = 0.16,
        trimTrailingSilenceForSfx: Boolean = false
    ): ShortArray {
        val stepMs = stepDurationMs(track.bpm)
        val normalized = track.normalizedSteps()
        val normalizedBass = track.normalizedBassSteps()
        val effectiveSteps = if (trimTrailingSilenceForSfx && track.isSfx) {
            val lastLead = normalized.indexOfLast { it.isNotEmpty() }
            val lastBass = normalizedBass.indexOfLast { it.isNotEmpty() }
            val lastActive = maxOf(lastLead, lastBass)
            if (lastActive < 0) return ShortArray(0)
            (lastActive + 1).coerceIn(1, normalized.size)
        } else {
            normalized.size
        }

        val samplesPerStep = (SAMPLE_RATE * stepMs) / 1000
        val totalSamples = samplesPerStep * effectiveSteps
        val out = ShortArray(totalSamples)
        val rng = Random(1337)
        var noiseHold = 0.0
        val bassOctave = (track.octaveShift - 1).coerceIn(-2, 1)

        for (stepIdx in 0 until effectiveSteps) {
            val activeRows = normalized[stepIdx]
            val activeBass = normalizedBass.getOrElse(stepIdx) { emptySet() }
            if (activeRows.isEmpty() && activeBass.isEmpty()) continue
            val melodicRows = activeRows.filter { it in 0..7 }
            val hasDrum = PERCUSSION_ROW in activeRows
            val gainScale = when {
                melodicRows.size >= 4 -> 0.42
                melodicRows.size == 3 -> 0.52
                melodicRows.size == 2 -> 0.68
                else -> 1.0
            }
            val bassScale = when {
                activeBass.size >= 3 -> 0.45
                activeBass.size == 2 -> 0.65
                else -> 1.0
            }
            val startOffset = stepIdx * samplesPerStep
            // Note sounds slightly shorter than the full step for crisp 8-bit articulation
            val noteSamples = if (track.isSfx) (samplesPerStep * 0.92).toInt() else (samplesPerStep * 0.86).toInt()

            for (i in 0 until noteSamples) {
                if (i % 5 == 0) noiseHold = rng.nextDouble(-1.0, 1.0)
                var mix = 0.0
                if (melodicRows.isNotEmpty()) {
                    val env = envelope(i, noteSamples, isShort = false)
                    var sum = 0.0
                    for (r in melodicRows) {
                        val freq = rowFrequencyHz(r, track.octaveShift)
                        sum += sampleWaveform(track.waveform, (freq * i) / SAMPLE_RATE, noiseHold)
                    }
                    mix += (sum * gainScale) * env
                }
                if (activeBass.isNotEmpty()) {
                    val bEnv = envelope(i, noteSamples, isShort = false)
                    var bSum = 0.0
                    for (r in activeBass) {
                        val bFreq = rowFrequencyHz(r, bassOctave)
                        bSum += sampleWaveform(track.bassWaveform, (bFreq * i) / SAMPLE_RATE, noiseHold)
                    }
                    mix += (bSum * bassScale) * bEnv * 0.58
                }
                if (hasDrum) {
                    val drumLen = (samplesPerStep * 0.45).toInt().coerceAtLeast(1)
                    if (i < drumLen) {
                        val dEnv = envelope(i, drumLen, isShort = true)
                        val kickFreq = 160.0 - 95.0 * (i.toDouble() / drumLen)
                        val drum = noiseHold * 0.45 + sin(2.0 * PI * kickFreq * i / SAMPLE_RATE) * 0.45
                        mix += drum * dEnv * 0.85
                    }
                }
                out[startOffset + i] = toPcm16(mix * volume)
            }
        }
        return out
    }

    /** Generates a cozy randomized 8-bit melody (with bassline) or SFX motif in C major. */
    fun randomizeTrack(base: ChipTrack, seed: Long = System.currentTimeMillis()): ChipTrack {
        val rng = Random(seed)
        val count = base.stepCount
        val steps = MutableList(count) { mutableSetOf<Int>() }
        val bassSteps = MutableList(count) { mutableSetOf<Int>() }
        if (base.isSfx) {
            val activeLen = rng.nextInt(2, minOf(5, count))
            val ascending = rng.nextBoolean()
            var r = if (ascending) rng.nextInt(4, 8) else rng.nextInt(0, 4)
            for (i in 0 until activeLen) {
                steps[i].add(r.coerceIn(0, 7))
                r += if (ascending) -rng.nextInt(1, 3) else rng.nextInt(1, 3)
            }
        } else {
            // Cozy pentatonic-leaning motif (C, D, E, G, A, high C)
            val cozyRows = listOf(0, 2, 3, 5, 6, 7)
            val bassRoots = listOf(7, 5, 4, 3, 2, 6)
            var currentRoot = bassRoots.random(rng)
            for (i in 0 until count) {
                if (i % 4 == 0) {
                    currentRoot = bassRoots.random(rng)
                    bassSteps[i].add(currentRoot)
                    steps[i].add(cozyRows.random(rng))
                    if (rng.nextFloat() < 0.7f) steps[i].add(PERCUSSION_ROW)
                } else {
                    if (i % 4 == 2 && rng.nextFloat() < 0.55f) {
                        bassSteps[i].add((currentRoot - 2).coerceIn(0, 7))
                    }
                    if (rng.nextFloat() < 0.55f) {
                        steps[i].add(cozyRows.random(rng))
                    }
                }
            }
        }
        return base.copy(steps = steps, bassSteps = bassSteps, updatedAt = System.currentTimeMillis())
    }

    /** Encodes a 16-bit mono PCM [ShortArray] into a standard RIFF/WAVE byte array. */
    fun encodeWavBytes(pcm: ShortArray, sampleRate: Int = SAMPLE_RATE): ByteArray {
        val dataBytes = pcm.size * 2
        val byteRate = sampleRate * 2
        val out = ByteArrayOutputStream(44 + dataBytes)
        fun writeAscii(s: String) = s.forEach { out.write(it.code) }
        fun writeIntLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
            out.write((v shr 16) and 0xFF)
            out.write((v shr 24) and 0xFF)
        }
        fun writeShortLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
        }

        writeAscii("RIFF")
        writeIntLE(36 + dataBytes)
        writeAscii("WAVE")
        writeAscii("fmt ")
        writeIntLE(16) // PCM chunk size
        writeShortLE(1) // PCM format
        writeShortLE(1) // Mono
        writeIntLE(sampleRate)
        writeIntLE(byteRate)
        writeShortLE(2) // Block align
        writeShortLE(16) // Bits per sample
        writeAscii("data")
        writeIntLE(dataBytes)
        for (sample in pcm) {
            writeShortLE(sample.toInt())
        }
        return out.toByteArray()
    }

    private fun envelope(i: Int, total: Int, isShort: Boolean): Double {
        if (total <= 0) return 0.0
        val attack = (total * if (isShort) 0.04 else 0.07).coerceAtLeast(1.0)
        val releaseStart = total * if (isShort) 0.35 else 0.65
        return when {
            i < attack -> i / attack
            i > releaseStart -> ((total - i) / (total - releaseStart).coerceAtLeast(1.0)).coerceIn(0.0, 1.0)
            else -> 1.0
        }
    }

    private fun toPcm16(value: Double): Short =
        (value * Short.MAX_VALUE).toInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
}

data class ChipLibraryState(
    val tracks: List<ChipTrack> = ChipPresets.all,
    val assignments: Map<ChipSfxSlot, String> = emptyMap()
)

/**
 * Lightweight zero-migration local JSON persistence for custom 8-bit tracks & SFX bindings.
 */
object ChipTrackStore {
    private const val FILE_NAME = "chiptune_tracks.json"
    private val adapter = SerializationHelper.moshi.adapter(SerializedChipLibrary::class.java)

    fun exportJson(state: ChipLibraryState): String {
        val customOnly = state.tracks.filter { !it.isPreset }.map { t ->
            SerializedChipTrack(
                id = t.id,
                name = t.name,
                waveform = t.waveform.name,
                bassWaveform = t.bassWaveform.name,
                bpm = t.bpm,
                octaveShift = t.octaveShift,
                stepCount = t.stepCount,
                isSfx = t.isSfx,
                isPreset = false,
                updatedAt = t.updatedAt,
                steps = t.normalizedSteps().map { it.sorted() },
                bassSteps = t.normalizedBassSteps().map { it.sorted() }
            )
        }
        val dto = SerializedChipLibrary(
            tracks = customOnly,
            assignments = state.assignments.mapKeys { it.key.name }
        )
        return adapter.toJson(dto)
    }

    fun importJson(json: String): ChipLibraryState? {
        if (json.isBlank() || json.length > SecurityGuards.MAX_LOCAL_STORE_BYTES) return null
        return runCatching {
            val dto = adapter.fromJson(json) ?: return null
            val savedTracks = dto.tracks.take(200).map { it.toModel() }
            val presetIds = ChipPresets.all.map { it.id }.toSet()
            val merged = ChipPresets.all + savedTracks.filter { it.id !in presetIds }
            val assignMap = mutableMapOf<ChipSfxSlot, String>()
            dto.assignments.forEach { (slotName, trackId) ->
                val slot = runCatching { ChipSfxSlot.valueOf(slotName) }.getOrNull()
                if (slot != null && merged.any { it.id == trackId }) {
                    assignMap[slot] = trackId
                }
            }
            ChipLibraryState(tracks = merged, assignments = assignMap)
        }.getOrNull()
    }

    fun load(filesDir: File): ChipLibraryState {
        val file = SecurityGuards.resolveConfinedFile(filesDir, FILE_NAME) ?: return ChipLibraryState()
        val text = SecurityGuards.readLocalTextSafely(file, SecurityGuards.MAX_LOCAL_STORE_BYTES) ?: return ChipLibraryState()
        return importJson(text) ?: ChipLibraryState()
    }

    fun save(filesDir: File, state: ChipLibraryState): Boolean {
        val file = SecurityGuards.resolveConfinedFile(filesDir, FILE_NAME) ?: return false
        return SecurityGuards.writeTextAtomic(file, exportJson(state))
    }
}
