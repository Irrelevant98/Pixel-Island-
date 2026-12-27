package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.ChipSfxSlot
import com.example.audio.ChipSynth
import com.example.audio.ChipTrack
import com.example.audio.ChipWaveform
import com.example.graphics.ShareUtils
import com.example.ui.components.CozyCard
import com.example.ui.theme.SunlitGold
import com.example.viewmodel.PixelIslandViewModel
import kotlin.math.roundToInt

/**
 * 8-bit Music & Sound Effects library tab inside Studio.
 * Lets players compose custom retro loops and SFX, assign them to real game events,
 * and save/share offline WAV files with zero permissions.
 */
@Composable
fun ChipMusicLibraryTab(
    vm: PixelIslandViewModel,
    editingTrack: ChipTrack?,
    onEditTrack: (ChipTrack?) -> Unit,
    modifier: Modifier = Modifier
) {
    val library by vm.chipLibrary.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    var playingTrackId by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { vm.sound.stopPreview() }
    }

    if (editingTrack != null) {
        ChipTrackEditorScreen(
            vm = vm,
            initialTrack = editingTrack,
            onBack = {
                vm.sound.stopPreview()
                onEditTrack(null)
            },
            onSavedTrack = { saved -> onEditTrack(saved) },
            modifier = modifier
        )
        return
    }

    val byId = remember(library.tracks) { library.tracks.associateBy { it.id } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Sound Slots Dashboard
        item {
            CozyCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            if (settings.musicEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text("Island Music & SFX", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Assign any 8-bit track to real game sounds.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = settings.musicEnabled,
                        onCheckedChange = { vm.updateSettings { s -> s.copy(musicEnabled = it) } },
                        modifier = Modifier.testTag("music_toggle_switch")
                    )
                }
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ChipSfxSlot.entries) { slot ->
                        val assignedId = library.assignments[slot]
                        val assignedName = assignedId?.let { byId[it]?.name } ?: "Default"
                        Surface(
                            onClick = {
                                val track = assignedId?.let { byId[it] }
                                if (track != null) {
                                    playingTrackId = track.id
                                    vm.sound.previewTrack(
                                        track = track,
                                        loop = false,
                                        onFinished = { playingTrackId = null }
                                    )
                                } else {
                                    when (slot) {
                                        ChipSfxSlot.POP -> vm.sound.playPop()
                                        ChipSfxSlot.PLACE -> vm.sound.playPlace()
                                        ChipSfxSlot.COIN -> vm.sound.playCoin()
                                        ChipSfxSlot.HEART -> vm.sound.playHeart()
                                        ChipSfxSlot.ERROR -> vm.sound.playSoftError()
                                        ChipSfxSlot.MUSIC,
                                        ChipSfxSlot.MUSIC_NIGHT,
                                        ChipSfxSlot.MUSIC_INDOOR -> vm.emitToast("Enable Island Music to hear ${slot.label.lowercase()}!")
                                    }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (assignedId != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (assignedId != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(slot.shortLabel, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    assignedName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Create buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onEditTrack(
                            ChipTrack(
                                name = "Cozy Loop",
                                waveform = ChipWaveform.SQUARE,
                                bpm = 124,
                                stepCount = 16,
                                isSfx = false
                            )
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("music_new_song_btn")
                ) {
                    Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Song", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        onEditTrack(
                            ChipTrack(
                                name = "Retro SFX",
                                waveform = ChipWaveform.SQUARE,
                                bpm = 190,
                                octaveShift = 1,
                                stepCount = 8,
                                isSfx = true
                            )
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("music_new_sfx_btn")
                ) {
                    Icon(Icons.Rounded.GraphicEq, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New SFX", maxLines = 1)
                }
            }
        }

        // Saved & Preset Track Cards
        items(library.tracks, key = { it.id }) { track ->
            val isPlaying = playingTrackId == track.id
            val assignedSlots = library.assignments.filterValues { it == track.id }.keys
            CozyCard(
                onClick = { onEditTrack(track) },
                modifier = Modifier.testTag("music_track_${track.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (isPlaying) {
                                vm.sound.stopPreview()
                                playingTrackId = null
                            } else {
                                playingTrackId = track.id
                                vm.sound.previewTrack(
                                    track = track,
                                    loop = false,
                                    onFinished = { if (playingTrackId == track.id) playingTrackId = null }
                                )
                            }
                        },
                        modifier = Modifier.testTag("music_play_${track.id}")
                    ) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Stop ${track.name}" else "Play ${track.name}",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${if (track.isSfx) "SFX" else "Loop"} • ${track.waveform.label} • ${track.bpm} BPM • ${track.stepCount} steps",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (assignedSlots.isNotEmpty()) {
                            Text(
                                "Used for: ${assignedSlots.joinToString { it.shortLabel }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(onClick = { vm.duplicateChipTrack(track) }) {
                        Icon(Icons.Rounded.ContentCopy, "Duplicate ${track.name}", Modifier.size(18.dp))
                    }
                    if (!track.isPreset) {
                        IconButton(onClick = { vm.deleteChipTrack(track.id) }) {
                            Icon(Icons.Rounded.Delete, "Delete ${track.name}", Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipTrackEditorScreen(
    vm: PixelIslandViewModel,
    initialTrack: ChipTrack,
    onBack: () -> Unit,
    onSavedTrack: (ChipTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val library by vm.chipLibrary.collectAsStateWithLifecycle()

    var track by remember(initialTrack.id) { mutableStateOf(initialTrack) }
    var editingBass by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var playheadStep by remember { mutableIntStateOf(-1) }
    var pendingWavBytes by remember { mutableStateOf<ByteArray?>(null) }

    val saveWavLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("audio/wav")
    ) { uri ->
        val bytes = pendingWavBytes
        if (uri != null && bytes != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                vm.emitToast("Saved 8-bit WAV locally!")
            }.onFailure {
                vm.emitToast("Could not export WAV file.")
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { vm.sound.stopPreview() }
    }

    fun startPlayback(loop: Boolean) {
        isPlaying = true
        vm.sound.previewTrack(
            track = track,
            loop = loop,
            onStep = { step -> playheadStep = step },
            onFinished = {
                isPlaying = false
                playheadStep = -1
            }
        )
    }

    fun stopPlayback() {
        vm.sound.stopPreview()
        isPlaying = false
        playheadStep = -1
    }

    fun saveAndGetTrack(): ChipTrack {
        vm.saveChipTrack(track)
        // If editing a built-in preset, switch editor to the newly saved custom copy so assignments point to it
        return if (track.isPreset) {
            val saved = vm.chipLibrary.value.tracks.lastOrNull { !it.isPreset } ?: track
            track = saved
            onSavedTrack(saved)
            saved
        } else {
            track
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Editor Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Music library")
                }
                Icon(Icons.Rounded.MusicNote, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(6.dp))
                Text(
                    if (track.isSfx) "8-Bit SFX Maker" else "8-Bit Music Maker",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(
                    onClick = { saveAndGetTrack() },
                    modifier = Modifier.testTag("music_editor_save_btn")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = "Save track", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Track Name + Mode + Step Length
            OutlinedTextField(
                value = track.name,
                onValueChange = { track = track.copy(name = it.take(32)) },
                label = { Text("Track Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("music_name_input")
            )

            // Transport & Pattern Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { if (isPlaying) stopPlayback() else startPlayback(loop = !track.isSfx) },
                    modifier = Modifier.weight(1f).testTag("music_editor_play_btn")
                ) {
                    Icon(if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isPlaying) "Stop" else if (track.isSfx) "Test" else "Play")
                }
                IconButton(
                    onClick = {
                        stopPlayback()
                        track = ChipSynth.randomizeTrack(track)
                    },
                    modifier = Modifier.testTag("music_editor_random_btn")
                ) {
                    Icon(Icons.Rounded.Casino, contentDescription = "Randomize melody")
                }
                IconButton(
                    onClick = {
                        stopPlayback()
                        track = track.cleared()
                    },
                    modifier = Modifier.testTag("music_editor_clear_btn")
                ) {
                    Icon(Icons.Rounded.ClearAll, contentDescription = "Clear grid")
                }
            }

            // Channel Toggle: Lead vs Bass
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val leadCount = remember(track.steps, track.stepCount) { track.normalizedSteps().sumOf { it.size } }
                val bassCount = remember(track.bassSteps, track.stepCount) { track.normalizedBassSteps().sumOf { it.size } }
                FilterChip(
                    selected = !editingBass,
                    onClick = { editingBass = false },
                    label = { Text("Lead + Beat ($leadCount)") },
                    modifier = Modifier.testTag("music_channel_lead")
                )
                FilterChip(
                    selected = editingBass,
                    onClick = { editingBass = true },
                    label = { Text("Bass Line ($bassCount)") },
                    modifier = Modifier.testTag("music_channel_bass")
                )
            }

            // Interactive 8-Bit Step Sequencer Grid (48dp touch targets!)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
            ) {
                val normalizedLead = track.normalizedSteps()
                val normalizedBass = track.normalizedBassSteps()
                val activeRows = if (editingBass) normalizedBass else normalizedLead
                val ghostRows = if (editingBass) normalizedLead else normalizedBass
                val rowRange = if (editingBass) 0..7 else 0..8
                val labelOctave = if (editingBass) (track.octaveShift - 1).coerceIn(-2, 1) else track.octaveShift
                Row(modifier = Modifier.fillMaxWidth().padding(6.dp)) {
                    // Pinned Note Labels column
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(modifier = Modifier.size(width = 36.dp, height = 18.dp))
                        for (row in rowRange) {
                            Box(
                                modifier = Modifier.size(width = 36.dp, height = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = ChipSynth.rowLabel(row, labelOctave),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = if (row == 0 || row == 7 || row == 8) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        row == ChipSynth.PERCUSSION_ROW -> MaterialTheme.colorScheme.secondary
                                        editingBass -> MaterialTheme.colorScheme.tertiary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    // Scrollable step columns
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (step in 0 until track.stepCount) {
                            val isBeat = step % 4 == 0
                            val isHead = step == playheadStep
                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Step number header
                                Box(
                                    modifier = Modifier
                                        .size(width = 48.dp, height = 18.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (isHead) SunlitGold else if (isBeat) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "${step + 1}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        fontWeight = if (isBeat || isHead) FontWeight.Bold else FontWeight.Normal,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                for (row in rowRange) {
                                    val active = row in activeRows[step]
                                    val hasGhost = row in ghostRows[step]
                                    val isDrum = !editingBass && row == ChipSynth.PERCUSSION_ROW
                                    val bg = when {
                                        active && isDrum -> MaterialTheme.colorScheme.secondary
                                        active && editingBass -> MaterialTheme.colorScheme.tertiary
                                        active -> MaterialTheme.colorScheme.primary
                                        isHead -> SunlitGold.copy(alpha = 0.25f)
                                        isBeat -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(width = 48.dp, height = 48.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(bg)
                                            .border(
                                                width = if (isHead) 2.dp else 1.dp,
                                                color = when {
                                                    isHead -> SunlitGold
                                                    active -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.35f)
                                                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                },
                                                shape = RoundedCornerShape(6.dp)
                                            )
                                            .clickable {
                                                val wasActive = active
                                                track = track.toggleCell(step, row, isBass = editingBass)
                                                if (!wasActive) {
                                                    val wf = if (editingBass) track.bassWaveform else track.waveform
                                                    val oct = if (editingBass) (track.octaveShift - 1).coerceIn(-2, 1) else track.octaveShift
                                                    vm.sound.previewCell(row, wf, oct)
                                                }
                                            }
                                            .testTag("seq_cell_${if (editingBass) "bass_" else ""}${step}_$row"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (active) {
                                            Text(
                                                when {
                                                    isDrum -> "•"
                                                    editingBass -> "♭"
                                                    else -> "♪"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = when {
                                                    isDrum -> MaterialTheme.colorScheme.onSecondary
                                                    editingBass -> MaterialTheme.colorScheme.onTertiary
                                                    else -> MaterialTheme.colorScheme.onPrimary
                                                }
                                            )
                                        } else if (hasGhost) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(
                                                        (if (editingBass) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary)
                                                            .copy(alpha = 0.35f)
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Synth Settings: Mode, Steps, Waveform, Octave, BPM
            CozyCard {
                Text("Synth Settings", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = !track.isSfx,
                        onClick = { stopPlayback(); track = track.copy(isSfx = false) },
                        label = { Text("Loop Song") }
                    )
                    FilterChip(
                        selected = track.isSfx,
                        onClick = { stopPlayback(); track = track.copy(isSfx = true) },
                        label = { Text("One-Shot SFX") }
                    )
                    FilterChip(
                        selected = track.stepCount == 8,
                        onClick = { stopPlayback(); track = track.withStepCount(8) },
                        label = { Text("8 steps") }
                    )
                    FilterChip(
                        selected = track.stepCount == 16,
                        onClick = { stopPlayback(); track = track.withStepCount(16) },
                        label = { Text("16 steps") }
                    )
                    FilterChip(
                        selected = track.stepCount == 32,
                        onClick = { stopPlayback(); track = track.withStepCount(32) },
                        label = { Text("32 steps") },
                        modifier = Modifier.testTag("music_steps_32")
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(if (editingBass) "Bass Waveform" else "Lead Waveform", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val selectedWf = if (editingBass) track.bassWaveform else track.waveform
                    val previewOct = if (editingBass) (track.octaveShift - 1).coerceIn(-2, 1) else track.octaveShift
                    ChipWaveform.entries.forEach { wf ->
                        FilterChip(
                            selected = selectedWf == wf,
                            onClick = {
                                track = if (editingBass) track.copy(bassWaveform = wf) else track.copy(waveform = wf)
                                vm.sound.previewCell(3, wf, previewOct)
                            },
                            label = { Text(wf.label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Pitch Octave", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(-1 to "Low", 0 to "Mid", 1 to "High").forEach { (shift, label) ->
                        FilterChip(
                            selected = track.octaveShift == shift,
                            onClick = {
                                track = track.copy(octaveShift = shift)
                                vm.sound.previewCell(5, track.waveform, shift)
                            },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Tempo", style = MaterialTheme.typography.labelMedium)
                    Text("${track.bpm} BPM", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = track.bpm.toFloat(),
                    onValueChange = { track = track.copy(bpm = it.roundToInt()) },
                    valueRange = 60f..220f
                )
            }

            // Assign to Real Game Sound Slots
            CozyCard {
                Text("Use in Game", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Tap a slot to use this sound in Pixel Island (saves automatically).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ChipSfxSlot.entries) { slot ->
                        val isAssigned = library.assignments[slot] == track.id
                        FilterChip(
                            selected = isAssigned,
                            onClick = {
                                if (isAssigned) {
                                    vm.assignChipTrackToSlot(slot, null)
                                } else {
                                    val saved = saveAndGetTrack()
                                    vm.assignChipTrackToSlot(slot, saved.id)
                                }
                            },
                            label = { Text(slot.label) },
                            modifier = Modifier.testTag("music_assign_${slot.name}")
                        )
                    }
                }
            }

            // Export / Share WAV
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val pcm = ChipSynth.renderTrackPcm(track, volume = 0.25, trimTrailingSilenceForSfx = track.isSfx)
                        if (pcm.isEmpty()) {
                            vm.emitToast("Tap some notes first before exporting!")
                        } else {
                            pendingWavBytes = ChipSynth.encodeWavBytes(pcm)
                            val safeName = track.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "pixel_chip" }
                            saveWavLauncher.launch("$safeName.wav")
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("music_export_wav_btn")
                ) {
                    Icon(Icons.Rounded.FileDownload, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save WAV", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        val pcm = ChipSynth.renderTrackPcm(track, volume = 0.25, trimTrailingSilenceForSfx = track.isSfx)
                        if (pcm.isEmpty()) {
                            vm.emitToast("Tap some notes first before sharing!")
                        } else {
                            val bytes = ChipSynth.encodeWavBytes(pcm)
                            val safeName = track.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "pixel_chip" }
                            val ok = ShareUtils.shareBytes(
                                context = context,
                                fileName = "$safeName.wav",
                                mimeType = "audio/wav",
                                bytes = bytes,
                                title = "Share 8-Bit Sound"
                            )
                            if (!ok) vm.emitToast("Could not open share sheet.")
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("music_share_wav_btn")
                ) {
                    Icon(Icons.Rounded.Share, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share WAV", maxLines = 1)
                }
            }
            TextButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Back to Music Library")
            }
        }
    }
}
