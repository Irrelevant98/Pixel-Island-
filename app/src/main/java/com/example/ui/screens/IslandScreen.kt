package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Phishing
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.CharacterEntity
import com.example.security.SecurityGuards
import com.example.data.local.IslandExtrasStore
import com.example.data.local.PlacedObjectEntity
import com.example.data.model.AnimationCategory
import com.example.data.model.AssetCategory
import com.example.data.model.CozyGift
import com.example.data.model.DailyTasksCatalog
import com.example.data.model.DayLightingMode
import com.example.data.model.GameMode
import com.example.data.model.IslandShapePreset
import com.example.data.model.IslandSizePreset
import com.example.data.model.PersonalityTrait
import com.example.data.model.PixelAsset
import com.example.data.model.SeasonMode
import com.example.data.model.TerraformBrush
import com.example.data.model.TileType
import com.example.data.model.WeatherMode
import com.example.data.model.isBedItem
import com.example.data.model.isLampItem
import com.example.data.model.isTableItem
import com.example.graphics.PixelBitmapUtils
import com.example.graphics.PostcardRenderer
import com.example.graphics.ShareUtils
import com.example.data.model.VillagerJob
import com.example.simulation.CozyActivitiesEngine
import com.example.simulation.LifeSimulationEngine
import com.example.ui.components.AssetCategoryDropdown
import com.example.ui.components.AssetThumbnailTile
import com.example.ui.components.BulletinBoardDialog
import com.example.ui.components.CookingCraftingDialog
import com.example.ui.components.CozyCard
import com.example.ui.components.FishingMiniGameDialog
import com.example.ui.components.GardenPlotDialog
import com.example.ui.components.IslandSlotsDialog
import com.example.ui.components.LayeredCharacterSprite
import com.example.ui.components.MeterBar
import com.example.ui.components.PixelSpriteImage
import com.example.ui.components.ShellsModeBadge
import com.example.ui.theme.IslandPalette
import com.example.ui.theme.LocalAccessibilityPrefs
import com.example.ui.theme.SunlitGold
import com.example.viewmodel.PixelIslandViewModel
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

private enum class IslandToolMode { INSPECT, TERRAIN, PLACE_ASSET, MOVE, ERASE, GARDEN }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslandScreen(
    vm: PixelIslandViewModel,
    onEnterHouse: (String) -> Unit,
    onJumpToCharacters: () -> Unit,
    onJumpToModes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val tiles by vm.tiles.collectAsStateWithLifecycle()
    val objects by vm.placedObjects.collectAsStateWithLifecycle()
    val assets by vm.assets.collectAsStateWithLifecycle()
    val animations by vm.animations.collectAsStateWithLifecycle()
    val characters by vm.characters.collectAsStateWithLifecycle()
    val relationships by vm.relationships.collectAsStateWithLifecycle()
    val charPositions by vm.charPositions.collectAsStateWithLifecycle()
    val petBubbles by vm.petBubbles.collectAsStateWithLifecycle()
    val petPositions by vm.petPositions.collectAsStateWithLifecycle()
    val beachShells by vm.beachShells.collectAsStateWithLifecycle()
    val islandExtras by vm.islandExtras.collectAsStateWithLifecycle()
    val sleepingMap by vm.sleepingMap.collectAsStateWithLifecycle()
    val unlocked by vm.unlockedItems.collectAsStateWithLifecycle()
    val canUndoTerraform by vm.canUndoTerraform.collectAsStateWithLifecycle()
    val undoTerraformCount by vm.undoTerraformCount.collectAsStateWithLifecycle()
    val canRedoTerraform by vm.canRedoTerraform.collectAsStateWithLifecycle()
    val redoTerraformCount by vm.redoTerraformCount.collectAsStateWithLifecycle()
    val followingCharId by vm.followingCharacterId.collectAsStateWithLifecycle()
    val a11yPrefs = LocalAccessibilityPrefs.current
    val context = LocalContext.current
    val reducedMotion = a11yPrefs.reducedMotion
    val highContrast = a11yPrefs.highContrast

    val gameMode = runCatching { GameMode.valueOf(settings.gameMode) }.getOrDefault(GameMode.HYBRID)
    var waveTick by remember { mutableIntStateOf(0) }
    var weatherPhase by remember { mutableFloatStateOf(0f) }
    val lightingPref = DayLightingMode.entries.firstOrNull { it.id == settings.lightingMode } ?: DayLightingMode.AUTO
    val seasonPref = SeasonMode.entries.firstOrNull { it.id == settings.seasonMode } ?: SeasonMode.AUTO
    val weatherPref = WeatherMode.entries.firstOrNull { it.id == settings.weatherMode } ?: WeatherMode.AUTO
    val activeLightingPhase = remember(lightingPref, waveTick) {
        if (lightingPref != DayLightingMode.AUTO) lightingPref
        else {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            when (hour) {
                in 7..16 -> DayLightingMode.DAY
                in 17..19 -> DayLightingMode.SUNSET
                else -> DayLightingMode.EVENING
            }
        }
    }
    val activeSeason = remember(seasonPref) { IslandAtmosphere.resolveSeason(seasonPref) }
    val activeWeather = remember(weatherPref, activeSeason, activeLightingPhase) {
        IslandAtmosphere.resolveWeather(weatherPref, activeSeason, activeLightingPhase)
    }
    val tileMap = remember(tiles) { tiles.associateBy { it.x to it.y } }
    val assetMap = remember(assets) { assets.associateBy { it.id } }
    val animMap = remember(animations) { animations.associateBy { it.id } }

    var toolMode by remember { mutableStateOf(IslandToolMode.INSPECT) }
    var selectedTerraformBrush by remember { mutableStateOf(TerraformBrush.PATH_STONE) }
    var terraformBrushSize by remember { mutableIntStateOf(1) }
    var pendingShapePreset by remember { mutableStateOf<IslandShapePreset?>(null) }
    var pendingSizePreset by remember { mutableStateOf<IslandSizePreset?>(null) }
    var selectedAssetId by remember { mutableStateOf("asset_plant_flowers") }
    var selectedPlaceCategory by remember { mutableStateOf<AssetCategory?>(null) }
    var movingObjectId by remember { mutableStateOf<String?>(null) }
    var tileSizeDp by remember { mutableFloatStateOf(38f) }

    val outdoorBedIds = remember(objects) {
        objects.filter { !it.isBuilding && isBedItem(it.name, it.assetId) }.map { it.id }.toSet()
    }
    val sortedStaticObjects = remember(objects) {
        objects.filter { it.category != AssetCategory.PET.name }.sortedBy { it.tileY + it.spanY }
    }
    val petObjects = remember(objects) {
        objects.filter { it.category == AssetCategory.PET.name }
    }
    val objectsById = remember(objects) {
        objects.associateBy { it.id }
    }
    var inspectedChar by remember { mutableStateOf<CharacterEntity?>(null) }
    var inspectedBed by remember { mutableStateOf<PlacedObjectEntity?>(null) }
    var lastSpokenLine by remember { mutableStateOf<String?>(null) }
    var showGiftPicker by remember { mutableStateOf(false) }
    var inspectedBuilding by remember { mutableStateOf<PlacedObjectEntity?>(null) }
    var showPostcardDialog by remember { mutableStateOf(false) }
    var showPhotoAlbum by remember { mutableStateOf(false) }
    var showDailyTasks by remember { mutableStateOf(false) }
    var showMusicVolumeBar by remember { mutableStateOf(false) }
    var showCookingDialog by remember { mutableStateOf(false) }
    var showBulletinBoard by remember { mutableStateOf(false) }
    var showIslandSlots by remember { mutableStateOf(false) }
    var fishingTile by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var gardenTargetTile by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var postcardCaption by remember { mutableStateOf("") }
    var postcardBytes by remember { mutableStateOf<ByteArray?>(null) }

    val savePostcardLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val bytes = postcardBytes
        if (uri != null && bytes != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                vm.emitToast("Saved island postcard PNG!")
            }.onFailure {
                vm.emitToast("Could not save postcard.")
            }
        }
    }

    // Available placeable assets: all custom player-made assets + unlocked starter shop items + starter buildings/trees
    val placeableAssets = remember(assets, unlocked, gameMode) {
        val shopByAsset = vm.getUnlockedShopItems().associateBy { it.assetId }
        assets.filter { asset ->
            com.example.data.model.canPlaceEaselOnIsland(asset.id) &&
                asset.category in listOf(
                    AssetCategory.BUILDING,
                    AssetCategory.PLANT,
                    AssetCategory.FURNITURE,
                    AssetCategory.DECORATION,
                    AssetCategory.PET,
                    AssetCategory.VEHICLE,
                    AssetCategory.ENVIRONMENT
                ) && (
                    !asset.isStarter ||
                        gameMode == GameMode.SANDBOX ||
                        shopByAsset[asset.id] == null ||
                        shopByAsset[asset.id]?.id in unlocked ||
                        shopByAsset[asset.id]?.price == 0
                    )
        }
    }

    val isEditingMode = toolMode != IslandToolMode.INSPECT
    LaunchedEffect(isEditingMode) {
        vm.setIslandEditingMode(isEditingMode)
    }
    DisposableEffect(Unit) {
        onDispose { vm.setIslandEditingMode(false) }
    }

    LaunchedEffect(reducedMotion, isEditingMode) {
        if (!reducedMotion && !isEditingMode) {
            var ticks = 0
            while (true) {
                delay(80L)
                weatherPhase += 0.04f
                ticks++
                if (ticks % 8 == 0) {
                    waveTick = (waveTick + 1) % 4
                }
            }
        }
    }

    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()
    val density = LocalDensity.current
    val tilePx = with(density) { tileSizeDp.dp.toPx() }
    val mapW = settings.islandWidth
    val mapH = settings.islandHeight
    val pondRippleTiles = remember(tiles, mapW, mapH, tileMap) {
        tiles.filter {
            it.tileType == TileType.WATER.name &&
                !CozyActivitiesEngine.isOceanTile(it.x, it.y, mapW, mapH, tileMap)
        }.take(3).map { it.x to it.y }
    }

    // Gently follow the selected favorite villager when Tap-to-Follow camera mode is active
    val followedPos = followingCharId?.let { charPositions[it] }
    LaunchedEffect(followingCharId, followedPos?.x, followedPos?.y, tilePx, isEditingMode) {
        if (!isEditingMode && followingCharId != null && followedPos != null) {
            val targetX = ((followedPos.x * tilePx) - 240f).roundToInt().coerceIn(0, hScroll.maxValue)
            val targetY = ((followedPos.y * tilePx) - 260f).roundToInt().coerceIn(0, vScroll.maxValue)
            hScroll.animateScrollTo(targetX)
            vScroll.animateScrollTo(targetY)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Top HUD Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settings.islandName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${characters.size} islanders • ${activeSeason.emoji} ${activeSeason.label} • ${activeWeather.emoji} ${activeWeather.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    ShellsModeBadge(
                        shells = settings.shells,
                        gameMode = gameMode,
                        onClick = onJumpToModes,
                        modifier = Modifier.testTag("hud_mode_shells_badge")
                    )
                }

                // Compact quick controls row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = toolMode == IslandToolMode.INSPECT,
                        onClick = { toolMode = IslandToolMode.INSPECT },
                        label = { Text("Explore") },
                        leadingIcon = { Icon(Icons.Rounded.TouchApp, null, Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("island_mode_explore")
                    )
                    FilterChip(
                        selected = toolMode != IslandToolMode.INSPECT,
                        onClick = {
                            toolMode = if (toolMode == IslandToolMode.INSPECT) IslandToolMode.PLACE_ASSET else IslandToolMode.INSPECT
                        },
                        label = { Text("Build") },
                        leadingIcon = { Icon(Icons.Rounded.Build, null, Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("island_mode_build")
                    )
                    IconButton(
                        onClick = { vm.updateSettings { it.copy(simulationRunning = !it.simulationRunning) } },
                        modifier = Modifier.testTag("island_sim_toggle")
                    ) {
                        Icon(
                            if (settings.simulationRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (settings.simulationRunning) "Pause life simulation" else "Resume life simulation"
                        )
                    }
                    IconButton(
                        onClick = {
                            vm.updateSettings { it.copy(simulationSpeed = if (it.simulationSpeed == 1) 2 else 1) }
                        },
                        modifier = Modifier.testTag("island_sim_speed")
                    ) {
                        Icon(
                            Icons.Rounded.FastForward,
                            contentDescription = "Simulation speed ${settings.simulationSpeed}x",
                            tint = if (settings.simulationSpeed == 2) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            val next = (settings.lightingMode + 1) % DayLightingMode.entries.size
                            vm.updateSettings { it.copy(lightingMode = next) }
                        },
                        modifier = Modifier.testTag("island_lighting_toggle")
                    ) {
                        Icon(
                            imageVector = when (lightingPref) {
                                DayLightingMode.AUTO -> Icons.Rounded.Schedule
                                DayLightingMode.DAY -> Icons.Rounded.WbSunny
                                DayLightingMode.SUNSET -> Icons.Rounded.WbTwilight
                                DayLightingMode.EVENING -> Icons.Rounded.NightsStay
                            },
                            contentDescription = "Lighting: ${lightingPref.label}",
                            tint = when (lightingPref) {
                                DayLightingMode.DAY, DayLightingMode.SUNSET -> SunlitGold
                                DayLightingMode.EVENING -> MaterialTheme.colorScheme.secondary
                                DayLightingMode.AUTO -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    FilterChip(
                        selected = seasonPref != SeasonMode.AUTO,
                        onClick = {
                            val next = (settings.seasonMode + 1) % SeasonMode.entries.size
                            vm.updateSettings { it.copy(seasonMode = next) }
                        },
                        label = { Text("${activeSeason.emoji} ${seasonPref.label}") },
                        modifier = Modifier.testTag("island_season_toggle")
                    )
                    FilterChip(
                        selected = weatherPref != WeatherMode.AUTO,
                        onClick = {
                            val next = (settings.weatherMode + 1) % WeatherMode.entries.size
                            vm.updateSettings { it.copy(weatherMode = next) }
                        },
                        label = { Text("${activeWeather.emoji} ${weatherPref.label}") },
                        modifier = Modifier.testTag("island_weather_toggle")
                    )
                    IconButton(
                        onClick = { showPostcardDialog = true },
                        modifier = Modifier.testTag("island_postcard_btn")
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = "Take island postcard photo", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(
                        onClick = { showPhotoAlbum = true },
                        modifier = Modifier.testTag("island_photo_album_btn")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Open island photo album")
                    }
                    val tasksClaimed = islandExtras.claimedTaskIds.size
                    val tasksReady = islandExtras.completedTaskIds.count { it !in islandExtras.claimedTaskIds }
                    FilterChip(
                        selected = tasksReady > 0,
                        onClick = { showDailyTasks = true },
                        label = { Text(if (tasksReady > 0) "Tasks (+$tasksReady)" else "Tasks $tasksClaimed/${DailyTasksCatalog.all.size}") },
                        leadingIcon = { Icon(Icons.Rounded.TaskAlt, null, Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("island_daily_tasks_btn")
                    )
                    FilterChip(
                        selected = false,
                        onClick = { showCookingDialog = true },
                        label = { Text("Cook (${islandExtras.pantry.values.sum()})") },
                        leadingIcon = { Icon(Icons.Rounded.Kitchen, null, Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("cozy_activities_btn")
                    )
                    FilterChip(
                        selected = fishingTile != null,
                        onClick = {
                            val spot = CozyActivitiesEngine.findBestFishingSpot(mapW, mapH, tiles, tileMap)
                            if (spot != null) {
                                fishingTile = spot
                            } else {
                                vm.emitToast("Carve a river, pond, or shoreline to go fishing!")
                            }
                        },
                        label = { Text("Fish") },
                        leadingIcon = { Icon(Icons.Rounded.Phishing, null, Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("island_quick_fish_btn")
                    )
                    FilterChip(
                        selected = false,
                        onClick = { showBulletinBoard = true },
                        label = { Text("Board") },
                        leadingIcon = { Icon(Icons.Rounded.EventNote, null, Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("bulletin_board_btn")
                    )
                    IconButton(
                        onClick = { showMusicVolumeBar = !showMusicVolumeBar },
                        modifier = Modifier.testTag("island_music_volume_btn")
                    ) {
                        Icon(
                            if (settings.musicEnabled && islandExtras.musicVolume > 0.01f) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = "Island music volume",
                            tint = if (settings.musicEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { vm.collectBonusShell() },
                        modifier = Modifier.testTag("island_collect_shell_btn")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Collect shiny shell (+15 Shells)", tint = SunlitGold)
                    }
                    IconButton(onClick = { tileSizeDp = (tileSizeDp + 8f).coerceAtMost(62f) }) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in island")
                    }
                    IconButton(onClick = { tileSizeDp = (tileSizeDp - 8f).coerceAtLeast(16f) }) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out island")
                    }
                    IconButton(
                        onClick = { vm.expandIsland() },
                        modifier = Modifier.testTag("island_expand_btn")
                    ) {
                        Icon(Icons.Rounded.OpenInFull, contentDescription = "Expand island")
                    }
                }
                AnimatedVisibility(visible = showMusicVolumeBar) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = settings.musicEnabled,
                            onClick = { vm.updateSettings { it.copy(musicEnabled = !it.musicEnabled) } },
                            label = { Text(if (settings.musicEnabled) "Music On" else "Muted") },
                            modifier = Modifier.testTag("island_music_mute_chip")
                        )
                        Slider(
                            value = islandExtras.musicVolume,
                            onValueChange = { vm.setMusicVolume(it) },
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f).testTag("island_music_volume_slider")
                        )
                        Text(
                            "${(islandExtras.musicVolume * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        // Floating indicator when tracking a villager
        AnimatedVisibility(visible = followingCharId != null && !isEditingMode) {
            val fName = characters.firstOrNull { it.id == followingCharId }?.name ?: "Villager"
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.GpsFixed, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("Following $fName", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    TextButton(
                        onClick = { vm.followCharacter(null) },
                        modifier = Modifier.testTag("stop_follow_btn")
                    ) {
                        Text("Stop")
                    }
                }
            }
        }

        // Scrollable Interactive Pixel Island Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(IslandPalette.DeepWater)
                .horizontalScroll(hScroll, enabled = toolMode != IslandToolMode.TERRAIN)
                .verticalScroll(vScroll, enabled = toolMode != IslandToolMode.TERRAIN)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            val canvasWidthDp = (mapW * tileSizeDp).dp
            val canvasHeightDp = (mapH * tileSizeDp).dp

            Box(
                modifier = Modifier
                    .size(width = canvasWidthDp, height = canvasHeightDp)
                    .pointerInput(toolMode, selectedTerraformBrush, terraformBrushSize, tilePx, mapW, mapH) {
                        if (toolMode == IslandToolMode.TERRAIN) {
                            var lastPainted = -1 to -1
                            detectDragGestures(
                                onDragStart = { startOffset ->
                                    val tx = floor(startOffset.x / tilePx).toInt().coerceIn(0, mapW - 1)
                                    val ty = floor(startOffset.y / tilePx).toInt().coerceIn(0, mapH - 1)
                                    lastPainted = tx to ty
                                    vm.beginTerraformStroke(selectedTerraformBrush.label.lowercase())
                                    vm.applyTerraformBrush(tx, ty, selectedTerraformBrush, terraformBrushSize, recordUndo = false)
                                },
                                onDragEnd = { vm.endTerraformStroke() },
                                onDragCancel = { vm.endTerraformStroke() },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val tx = floor(change.position.x / tilePx).toInt().coerceIn(0, mapW - 1)
                                    val ty = floor(change.position.y / tilePx).toInt().coerceIn(0, mapH - 1)
                                    if (tx to ty != lastPainted) {
                                        lastPainted = tx to ty
                                        vm.applyTerraformBrush(tx, ty, selectedTerraformBrush, terraformBrushSize, recordUndo = false)
                                    }
                                }
                            )
                        }
                    }
                    .pointerInput(toolMode, selectedTerraformBrush, terraformBrushSize, selectedAssetId, movingObjectId, tilePx, mapW, mapH, objects, characters, charPositions, sleepingMap, outdoorBedIds, petPositions, beachShells, islandExtras.toggledOffLampIds, islandExtras.gardenPlots) {
                        detectTapGestures { offset ->
                            val tx = floor(offset.x / tilePx).toInt().coerceIn(0, mapW - 1)
                            val ty = floor(offset.y / tilePx).toInt().coerceIn(0, mapH - 1)

                            when (toolMode) {
                                IslandToolMode.TERRAIN -> {
                                    vm.applyTerraformBrush(tx, ty, selectedTerraformBrush, terraformBrushSize)
                                }
                                IslandToolMode.GARDEN -> {
                                    val tileType = tileMap[tx to ty]?.tileType?.let { runCatching { TileType.valueOf(it) }.getOrNull() }
                                    if (tileType == TileType.WATER || tileType == TileType.DEEP_WATER) {
                                        vm.emitToast("Tap grass, dirt, or sand to plant a garden plot!")
                                    } else {
                                        gardenTargetTile = tx to ty
                                    }
                                }
                                IslandToolMode.PLACE_ASSET -> {
                                    val asset = assetMap[selectedAssetId]
                                    if (asset != null) {
                                        val tileType = tileMap[tx to ty]?.tileType?.let { runCatching { TileType.valueOf(it) }.getOrNull() }
                                        if (tileType == TileType.DEEP_WATER) {
                                            vm.emitToast("Paint sand or grass first before placing here!")
                                        } else {
                                            vm.placeWorldObject(asset, tx, ty)
                                        }
                                    }
                                }
                                IslandToolMode.MOVE -> {
                                    val currMoveId = movingObjectId
                                    if (currMoveId == null) {
                                        val hit = objects.firstOrNull {
                                            tx in it.tileX until (it.tileX + it.spanX) &&
                                                ty in it.tileY until (it.tileY + it.spanY)
                                        }
                                        if (hit != null) {
                                            movingObjectId = hit.id
                                            vm.emitToast("Selected '${hit.customLabel.ifBlank { hit.name }}'. Tap destination tile!")
                                        } else {
                                            vm.emitToast("Tap any building, plant, pet, or decor to pick up.")
                                        }
                                    } else {
                                        val tileType = tileMap[tx to ty]?.tileType?.let { runCatching { TileType.valueOf(it) }.getOrNull() }
                                        if (tileType == TileType.DEEP_WATER) {
                                            vm.emitToast("Choose a land tile (sand, grass, or path)!")
                                        } else {
                                            vm.moveWorldObject(currMoveId, tx, ty)
                                            movingObjectId = null
                                        }
                                    }
                                }
                                IslandToolMode.ERASE -> {
                                    val hit = objects.firstOrNull {
                                        tx in it.tileX until (it.tileX + it.spanX) &&
                                            ty in it.tileY until (it.tileY + it.spanY)
                                    }
                                    if (hit != null) {
                                        vm.removeWorldObject(hit.id)
                                    }
                                }
                                IslandToolMode.INSPECT -> {
                                    val fx = offset.x / tilePx
                                    val fy = offset.y / tilePx
                                    // 1. Check collectible shiny beach shells on sand
                                    val hitShell = beachShells.firstOrNull { sh ->
                                        kotlin.math.abs(sh.tileX + 0.5f - fx) < 0.85f && kotlin.math.abs(sh.tileY + 0.5f - fy) < 0.85f
                                    }
                                    if (hitShell != null) {
                                        vm.collectBeachShell(hitShell)
                                        return@detectTapGestures
                                    }
                                    // 2. Check visible characters (awake or sleeping in an outdoor bed)
                                    val hitChar = characters.firstOrNull { ch ->
                                        val bedId = sleepingMap[ch.id]
                                        val sleepingIndoors = bedId != null && bedId !in outdoorBedIds
                                        val pos = charPositions[ch.id]
                                        val visitingIndoors = pos?.insideBuildingId != null
                                        if (sleepingIndoors || visitingIndoors) return@firstOrNull false
                                        pos != null && kotlin.math.abs(pos.x + 0.5f - fx) < 0.85f && kotlin.math.abs(pos.y + 0.5f - fy) < 0.9f
                                    }
                                    if (hitChar != null) {
                                        lastSpokenLine = if (hitChar.id in sleepingMap) {
                                            "Zzz... sleeping soundly."
                                        } else {
                                            vm.talkToCharacter(hitChar)
                                        }
                                        inspectedChar = hitChar
                                        return@detectTapGestures
                                    }
                                    // 3. Check outdoor beds (tappable to tuck in or wake up!)
                                    val hitBed = objects.firstOrNull {
                                        !it.isBuilding && isBedItem(it.name, it.assetId) &&
                                            tx in it.tileX until (it.tileX + it.spanX) &&
                                            ty in it.tileY until (it.tileY + it.spanY)
                                    }
                                    if (hitBed != null) {
                                        inspectedBed = hitBed
                                        return@detectTapGestures
                                    }
                                    // 4. Check wandering pets (tappable!)
                                    val hitPet = objects.firstOrNull { obj ->
                                        if (obj.category != AssetCategory.PET.name) return@firstOrNull false
                                        val wp = petPositions[obj.id]
                                        val px = wp?.x ?: obj.tileX.toFloat()
                                        val py = wp?.y ?: obj.tileY.toFloat()
                                        kotlin.math.abs(px + 0.5f - fx) < 0.85f && kotlin.math.abs(py + 0.5f - fy) < 0.85f
                                    }
                                    if (hitPet != null) {
                                        vm.petAnimal(hitPet)
                                        return@detectTapGestures
                                    }
                                    // 5. Check outdoor lamps (toggle ON/OFF!)
                                    val hitLamp = objects.firstOrNull {
                                        !it.isBuilding && isLampItem(it.name, it.assetId) &&
                                            tx in it.tileX until (it.tileX + it.spanX) &&
                                            ty in it.tileY until (it.tileY + it.spanY)
                                    }
                                    if (hitLamp != null) {
                                        vm.toggleLamp(hitLamp.id)
                                        return@detectTapGestures
                                    }
                                    // 6. Check outdoor tables (share cafe meal!)
                                    val hitTable = objects.firstOrNull {
                                        !it.isBuilding && isTableItem(it.name, it.assetId) &&
                                            tx in it.tileX until (it.tileX + it.spanX) &&
                                            ty in it.tileY until (it.tileY + it.spanY)
                                    }
                                    if (hitTable != null) {
                                        vm.shareCafeMeal(hitTable.customLabel.ifBlank { hitTable.name })
                                        return@detectTapGestures
                                    }
                                    // 7. Check buildings
                                    val hitBld = objects.firstOrNull {
                                        it.isBuilding && tx in it.tileX until (it.tileX + it.spanX) && ty in it.tileY until (it.tileY + it.spanY)
                                    }
                                    if (hitBld != null) {
                                        inspectedBuilding = hitBld
                                        return@detectTapGestures
                                    }
                                    // 8. Check garden plots (tap to water or harvest!)
                                    val hitPlot = islandExtras.gardenPlots.firstOrNull { it.tileX == tx && it.tileY == ty }
                                    if (hitPlot != null) {
                                        gardenTargetTile = tx to ty
                                        return@detectTapGestures
                                    }
                                    // 9. Check water tiles (tap to go fishing!)
                                    val tappedType = tileMap[tx to ty]?.tileType
                                    if (tappedType == TileType.WATER.name || tappedType == TileType.DEEP_WATER.name) {
                                        fishingTile = tx to ty
                                        return@detectTapGestures
                                    }
                                    // 10. Friendly fallback hint
                                    vm.emitToast("Tap water to fish, or Build → Garden to plant flowers & crops!")
                                }
                            }
                        }
                    }
            ) {
                // Draw Pixel Terrain + Objects + Characters on single crisp Canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // 1. Terrain tiles
                    for (y in 0 until mapH) {
                        for (x in 0 until mapW) {
                            val type = tileMap[x to y]?.tileType?.let {
                                runCatching { TileType.valueOf(it) }.getOrDefault(TileType.GRASS)
                            } ?: TileType.GRASS
                            val px = x * tilePx
                            val py = y * tilePx
                            val baseColor = IslandAtmosphere.seasonalTileColor(type, (x + y) % 2 == 0, activeSeason)
                            drawRect(baseColor, Offset(px, py), Size(tilePx + 0.6f, tilePx + 0.6f))

                            // Crisp pixel detail overlays
                            when (type) {
                                TileType.WATER -> {
                                    val shift = ((waveTick + x + y) % 4) * (tilePx * 0.1f)
                                    drawRect(
                                        IslandPalette.WaterFoam.copy(alpha = 0.55f),
                                        Offset(px + tilePx * 0.15f + shift * 0.4f, py + tilePx * 0.35f),
                                        Size(tilePx * 0.4f, tilePx * 0.08f)
                                    )
                                }
                                TileType.GRASS -> {
                                    if ((x * 7 + y * 13) % 5 == 0) {
                                        val tuft = IslandAtmosphere.seasonalTuftColor(activeSeason)
                                        drawRect(
                                            tuft.copy(alpha = 0.7f),
                                            Offset(px + tilePx * 0.28f, py + tilePx * 0.55f),
                                            Size(tilePx * 0.1f, tilePx * 0.18f)
                                        )
                                        drawRect(
                                            tuft.copy(alpha = 0.7f),
                                            Offset(px + tilePx * 0.44f, py + tilePx * 0.48f),
                                            Size(tilePx * 0.1f, tilePx * 0.22f)
                                        )
                                    }
                                }
                                TileType.PATH_STONE -> {
                                    drawRect(
                                        IslandPalette.PathStoneDark.copy(alpha = 0.6f),
                                        Offset(px + tilePx * 0.1f, py + tilePx * 0.12f),
                                        Size(tilePx * 0.35f, tilePx * 0.3f)
                                    )
                                    drawRect(
                                        IslandPalette.PathStoneDark.copy(alpha = 0.45f),
                                        Offset(px + tilePx * 0.52f, py + tilePx * 0.52f),
                                        Size(tilePx * 0.36f, tilePx * 0.32f)
                                    )
                                }
                                TileType.PATH_DIRT -> {
                                    drawRect(
                                        IslandPalette.DirtPathDark.copy(alpha = 0.45f),
                                        Offset(px + tilePx * 0.2f, py + tilePx * 0.3f),
                                        Size(tilePx * 0.14f, tilePx * 0.14f)
                                    )
                                }
                                TileType.PLAZA -> {
                                    drawRect(
                                        Color(0xFFCBBFA9),
                                        Offset(px + tilePx * 0.04f, py + tilePx * 0.04f),
                                        Size(tilePx * 0.92f, tilePx * 0.08f)
                                    )
                                    drawRect(
                                        Color(0xFFCBBFA9),
                                        Offset(px + tilePx * 0.04f, py + tilePx * 0.04f),
                                        Size(tilePx * 0.08f, tilePx * 0.92f)
                                    )
                                }
                                else -> {}
                            }

                            val tileKey = "${x}_${y}"
                            val elev = (islandExtras.tileElevations[tileKey] ?: 0).coerceIn(0, 2)
                            if (elev > 0 && type != TileType.WATER && type != TileType.DEEP_WATER) {
                                val southElev = islandExtras.tileElevations["${x}_${y + 1}"] ?: 0
                                if (southElev < elev) {
                                    val faceH = ((elev - southElev) * tilePx * 0.22f).coerceAtLeast(tilePx * 0.18f)
                                    drawRect(
                                        Color(0xFF7A5E42),
                                        Offset(px, py + tilePx - faceH),
                                        Size(tilePx + 0.6f, faceH + 0.6f)
                                    )
                                    drawRect(
                                        Color(0xFF9E7D5A),
                                        Offset(px, py + tilePx - faceH),
                                        Size(tilePx + 0.6f, tilePx * 0.08f)
                                    )
                                }
                                // Soft sunlit elevation wash + crisp upper rim
                                drawRect(
                                    Color(0xFFFFFCE6).copy(alpha = 0.08f * elev),
                                    Offset(px, py),
                                    Size(tilePx + 0.6f, tilePx + 0.6f)
                                )
                                drawRect(
                                    Color.White.copy(alpha = 0.28f),
                                    Offset(px, py),
                                    Size(tilePx, 2f)
                                )
                            }

                            if (tileKey in islandExtras.bridgeTiles) {
                                drawRect(
                                    Color(0xFF6E4928),
                                    Offset(px, py + tilePx * 0.10f),
                                    Size(tilePx + 0.6f, tilePx * 0.80f)
                                )
                                val planks = 4
                                val pw = tilePx / planks
                                for (p in 0 until planks) {
                                    drawRect(
                                        if (p % 2 == 0) Color(0xFFB57F4E) else Color(0xFF9E6B3C),
                                        Offset(px + p * pw + 1f, py + tilePx * 0.18f),
                                        Size(pw - 2f, tilePx * 0.64f)
                                    )
                                }
                            } else if (tileKey in islandExtras.stairTiles) {
                                val steps = 4
                                val sh = tilePx / steps
                                for (s in 0 until steps) {
                                    drawRect(
                                        if (s % 2 == 0) Color(0xFFC99763) else Color(0xFFB68452),
                                        Offset(px + tilePx * 0.12f, py + s * sh),
                                        Size(tilePx * 0.76f, sh)
                                    )
                                    drawRect(
                                        Color(0xFF735032),
                                        Offset(px + tilePx * 0.12f, py + (s + 1) * sh - 2f),
                                        Size(tilePx * 0.76f, 2f)
                                    )
                                }
                            }
                            if (toolMode != IslandToolMode.INSPECT) {
                                drawRect(
                                    color = Color.Black.copy(alpha = 0.14f),
                                    topLeft = Offset(px, py),
                                    size = Size(tilePx, 1f)
                                )
                                drawRect(
                                    color = Color.Black.copy(alpha = 0.14f),
                                    topLeft = Offset(px, py),
                                    size = Size(1f, tilePx)
                                )
                            }
                        }
                    }

                    // 1a. Subtle animated ripple rings on interior river/pond tiles to hint at fishing spots
                    if (!isEditingMode && pondRippleTiles.isNotEmpty()) {
                        pondRippleTiles.forEachIndexed { idx, (rx, ry) ->
                            val cx = (rx + 0.5f) * tilePx
                            val cy = (ry + 0.5f) * tilePx
                            val cycle = if (reducedMotion) 0.45f else ((weatherPhase * 0.45f + idx * 0.37f) % 1f)
                            val rOuter = tilePx * (0.14f + cycle * 0.28f)
                            val alpha = if (reducedMotion) 0.32f else (1f - cycle) * 0.55f
                            drawCircle(
                                color = Color.White.copy(alpha = alpha),
                                radius = rOuter,
                                center = Offset(cx, cy),
                                style = Stroke(width = 1.6f)
                            )
                        }
                    }

                    // 1b. Collectible shiny beach shells on sand tiles
                    beachShells.forEach { shell ->
                        val cx = (shell.tileX + 0.5f) * tilePx
                        val cy = (shell.tileY + 0.55f) * tilePx
                        drawCircle(
                            color = Color(0xFFFFF3E0),
                            radius = tilePx * 0.24f,
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = if (shell.reward >= 10) SunlitGold else Color(0xFFFFB6C1),
                            radius = tilePx * 0.14f,
                            center = Offset(cx, cy - tilePx * 0.04f)
                        )
                        // Soft sparkle dot
                        if (waveTick % 2 == 0 || reducedMotion) {
                            drawCircle(
                                color = Color.White,
                                radius = tilePx * 0.07f,
                                center = Offset(cx + tilePx * 0.18f, cy - tilePx * 0.18f)
                            )
                        }
                    }

                    // 1c. Cozy garden soil patches
                    val nowForPlots = System.currentTimeMillis()
                    islandExtras.gardenPlots.forEach { plot ->
                        val gx = plot.tileX * tilePx
                        val gy = plot.tileY * tilePx
                        val stage = CozyActivitiesEngine.computeCropStage(plot, nowForPlots)
                        drawRoundRect(
                            color = if (plot.watered) Color(0xFF5D4037) else Color(0xFF8D6E63),
                            topLeft = Offset(gx + tilePx * 0.08f, gy + tilePx * 0.14f),
                            size = Size(tilePx * 0.84f, tilePx * 0.72f),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        // Tiny soil furrow stripes
                        drawRect(
                            color = Color(0xFF4E342E).copy(alpha = 0.5f),
                            topLeft = Offset(gx + tilePx * 0.16f, gy + tilePx * 0.34f),
                            size = Size(tilePx * 0.68f, 2f)
                        )
                        drawRect(
                            color = Color(0xFF4E342E).copy(alpha = 0.5f),
                            topLeft = Offset(gx + tilePx * 0.16f, gy + tilePx * 0.58f),
                            size = Size(tilePx * 0.68f, 2f)
                        )
                        // Sprout / bud / ripe indicator dot
                        val sproutColor = when {
                            stage == 2 -> SunlitGold
                            stage == 1 -> Color(0xFF81C784)
                            else -> Color(0xFFA5D6A7)
                        }
                        drawCircle(
                            color = sproutColor,
                            radius = tilePx * (if (stage == 2) 0.2f else if (stage == 1) 0.14f else 0.09f),
                            center = Offset(gx + tilePx * 0.5f, gy + tilePx * 0.45f)
                        )
                    }

                    // 2. Placed objects sorted by bottom edge (painter's order); pets drawn dynamically below
                    sortedStaticObjects.forEach { obj ->
                        val asset = assetMap[obj.assetId] ?: return@forEach
                        val bmp = PixelBitmapUtils.getOrRenderLazyBitmap(
                            cacheKey = "${asset.id}_${asset.updatedAt}",
                            width = asset.width,
                            height = asset.height
                        ) {
                            PixelBitmapUtils.compositeLayers(asset.width, asset.height, asset.layers)
                        }
                        val destX = (obj.tileX * tilePx).roundToInt()
                        val destY = (obj.tileY * tilePx).roundToInt()
                        val destW = (obj.spanX * tilePx).roundToInt()
                        val destH = (obj.spanY * tilePx).roundToInt()
                        drawImage(
                            image = bmp.asImageBitmap(),
                            dstOffset = IntOffset(destX, destY),
                            dstSize = IntSize(destW, destH),
                            filterQuality = FilterQuality.None
                        )
                        if (obj.id == movingObjectId) {
                            drawRect(
                                color = SunlitGold,
                                topLeft = Offset(destX.toFloat(), destY.toFloat()),
                                size = Size(destW.toFloat(), destH.toFloat()),
                                style = Stroke(width = 5f)
                            )
                        }
                    }

                    // 2b. Wandering & napping pets (hidden while editing so the island stays clear)
                    if (!isEditingMode) petObjects.forEach { pet ->
                        val asset = assetMap[pet.assetId] ?: return@forEach
                        val rawBmp = PixelBitmapUtils.getOrRenderLazyBitmap(
                            cacheKey = "${asset.id}_${asset.updatedAt}",
                            width = asset.width,
                            height = asset.height
                        ) {
                            PixelBitmapUtils.compositeLayers(asset.width, asset.height, asset.layers)
                        }
                        val wp = petPositions[pet.id]
                        val px = ((wp?.x ?: pet.tileX.toFloat()) * tilePx).roundToInt()
                        val py = ((wp?.y ?: pet.tileY.toFloat()) * tilePx).roundToInt()
                        val bmp = if (wp?.facingLeft == true && !wp.isNapping) {
                            PixelBitmapUtils.getOrRenderFlippedBitmap("petf_${pet.id}_${asset.updatedAt}", rawBmp)
                        } else rawBmp
                        if (wp?.isNapping == true) {
                            rotate(degrees = -90f, pivot = Offset(px + tilePx * 0.5f, py + tilePx * 0.5f)) {
                                drawImage(
                                    image = bmp.asImageBitmap(),
                                    dstOffset = IntOffset(px + (tilePx * 0.1f).roundToInt(), py + (tilePx * 0.1f).roundToInt()),
                                    dstSize = IntSize((tilePx * 0.8f).roundToInt(), (tilePx * 0.8f).roundToInt()),
                                    filterQuality = FilterQuality.None
                                )
                            }
                        } else {
                            drawOval(
                                color = Color.Black.copy(alpha = 0.18f),
                                topLeft = Offset(px + tilePx * 0.22f, py + tilePx * 0.78f),
                                size = Size(tilePx * 0.56f, tilePx * 0.18f)
                            )
                            drawImage(
                                image = bmp.asImageBitmap(),
                                dstOffset = IntOffset(px, py),
                                dstSize = IntSize(tilePx.roundToInt(), tilePx.roundToInt()),
                                filterQuality = FilterQuality.None
                            )
                        }
                    }

                    // 3. Autonomous characters (hidden completely in editing mode so everything pauses cleanly!)
                    val nowDrawMs = nowForPlots
                    if (!isEditingMode) characters.forEach { ch ->
                        val sleepBedId = sleepingMap[ch.id]
                        val isSleeping = sleepBedId != null
                        val isSleepingIndoors = isSleeping && sleepBedId !in outdoorBedIds
                        val state = charPositions[ch.id]
                        val isInsideBuilding = state?.insideBuildingId != null && (!isSleeping || isSleepingIndoors)
                        if (isSleepingIndoors || isInsideBuilding) return@forEach
                        val outdoorBed = if (isSleeping) objectsById[sleepBedId] else null
                        val px = ((outdoorBed?.tileX?.toFloat() ?: state?.x ?: 7f) * tilePx).roundToInt()
                        val py = ((outdoorBed?.tileY?.toFloat() ?: state?.y ?: 5f) * tilePx).roundToInt()
                        val isTalking = !isSleeping && state != null && !state.bubbleText.isNullOrBlank() && state.bubbleUntilMs > nowDrawMs
                        val isMoving = !isSleeping && state != null && hypot(state.targetX - state.x, state.targetY - state.y) > 0.12f
                        val sleepAnim = if (isSleeping) {
                            animations.firstOrNull { it.category == AnimationCategory.SLEEPING && it.assignedTargetId == ch.id }
                        } else null
                        val chosenAnim = when {
                            isSleeping -> sleepAnim
                            isTalking -> ch.talkAnimId?.let { animMap[it] } ?: ch.idleAnimId?.let { animMap[it] }
                            isMoving -> ch.walkAnimId?.let { animMap[it] } ?: ch.idleAnimId?.let { animMap[it] }
                            else -> ch.idleAnimId?.let { animMap[it] }
                        }
                        val extraOvIds = islandExtras.extraAccessories[ch.id].orEmpty()
                        val extraKey = extraOvIds.joinToString("_")
                        val overlayKey = "${ch.hairAssetId}_${ch.outfitAssetId}_${ch.accessoryAssetId}_$extraKey"

                        fun buildOverlays(): List<Triple<Int, Int, IntArray>> = (listOfNotNull(
                            ch.hairAssetId?.let { assetMap[it] },
                            ch.outfitAssetId?.let { assetMap[it] },
                            ch.accessoryAssetId?.let { assetMap[it] }
                        ) + extraOvIds.mapNotNull { assetMap[it] })
                            .map { ov -> Triple(ov.width, ov.height, PixelBitmapUtils.compositeLayers(ov.width, ov.height, ov.layers)) }

                        val rawBmp = if (chosenAnim != null && chosenAnim.frames.isNotEmpty()) {
                            val idx = if (reducedMotion) 0 else (waveTick % chosenAnim.frames.size)
                            val frame = chosenAnim.frames[idx]
                            val key = "isl_${ch.id}_${chosenAnim.id}_${chosenAnim.updatedAt}_${idx}_$overlayKey"
                            PixelBitmapUtils.getOrRenderLazyBitmap(key, chosenAnim.width, chosenAnim.height) {
                                val overlays = buildOverlays()
                                if (overlays.isEmpty()) frame.pixels
                                else PixelBitmapUtils.compositeOverlays(chosenAnim.width, chosenAnim.height, frame.pixels, overlays)
                            }
                        } else {
                            assetMap[ch.spriteAssetId]?.let { base ->
                                val key = "isl_${ch.id}_${base.id}_${base.updatedAt}_$overlayKey"
                                PixelBitmapUtils.getOrRenderLazyBitmap(key, base.width, base.height) {
                                    val basePx = PixelBitmapUtils.compositeLayers(base.width, base.height, base.layers)
                                    val overlays = buildOverlays()
                                    if (overlays.isEmpty()) basePx
                                    else PixelBitmapUtils.compositeOverlays(base.width, base.height, basePx, overlays)
                                }
                            }
                        }

                        if (rawBmp != null) {
                            if (isSleeping && sleepAnim == null) {
                                // Tucked horizontally on the outdoor bed with a soft pastel blanket
                                val pivotX = px + tilePx * 0.5f
                                val pivotY = py + tilePx * 0.42f
                                rotate(degrees = -90f, pivot = Offset(pivotX, pivotY)) {
                                    drawImage(
                                        image = rawBmp.asImageBitmap(),
                                        dstOffset = IntOffset(
                                            (px + tilePx * 0.14f).roundToInt(),
                                            (py + tilePx * 0.04f).roundToInt()
                                        ),
                                        dstSize = IntSize((tilePx * 0.72f).roundToInt(), (tilePx * 0.76f).roundToInt()),
                                        filterQuality = FilterQuality.None
                                    )
                                }
                                drawRoundRect(
                                    color = Color(0xFFD9C8FF).copy(alpha = 0.88f),
                                    topLeft = Offset(px + tilePx * 0.12f, py + tilePx * 0.46f),
                                    size = Size(tilePx * 0.76f, tilePx * 0.34f),
                                    cornerRadius = CornerRadius(4f, 4f)
                                )
                            } else {
                                val flipLeft = !isSleeping && state?.facingLeft == true
                                val bmp = if (flipLeft) {
                                    val fKey = "islf_${ch.id}_${chosenAnim?.id ?: ch.spriteAssetId}_${waveTick % 4}_$overlayKey"
                                    PixelBitmapUtils.getOrRenderFlippedBitmap(fKey, rawBmp)
                                } else rawBmp
                                // Soft ground shadow
                                if (!isSleeping) {
                                    drawOval(
                                        color = Color.Black.copy(alpha = 0.22f),
                                        topLeft = Offset(px + tilePx * 0.18f, py + tilePx * 0.82f),
                                        size = Size(tilePx * 0.64f, tilePx * 0.2f)
                                    )
                                }
                                drawImage(
                                    image = bmp.asImageBitmap(),
                                    dstOffset = IntOffset(px, py - (tilePx * 0.12f).roundToInt()),
                                    dstSize = IntSize(tilePx.roundToInt(), (tilePx * 1.08f).roundToInt()),
                                    filterQuality = FilterQuality.None
                                )
                            }
                        }
                    }

                    // 4. Day / Sunset / Evening lighting atmosphere (respects high contrast!)
                    if (!highContrast && activeLightingPhase != DayLightingMode.DAY) {
                        val tintColor = when (activeLightingPhase) {
                            DayLightingMode.SUNSET -> Color(0xFFFF8F5C).copy(alpha = 0.22f)
                            DayLightingMode.EVENING -> Color(0xFF1A2548).copy(alpha = 0.40f)
                            else -> Color.Transparent
                        }
                        drawRect(color = tintColor, topLeft = Offset.Zero, size = size)

                        // Warm halos around lamps (when toggled ON) and cozy cottages
                        val glowAlpha = if (activeLightingPhase == DayLightingMode.EVENING) 0.42f else 0.24f
                        objects.forEach { obj ->
                            val isLamp = isLampItem(obj.name, obj.assetId)
                            val lampIsOn = isLamp && obj.id !in islandExtras.toggledOffLampIds
                            if (lampIsOn || obj.isBuilding) {
                                val cx = (obj.tileX + obj.spanX / 2f) * tilePx
                                val cy = (obj.tileY + obj.spanY / 2f) * tilePx
                                val radius = tilePx * (if (isLamp) 2.2f else 2.5f)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0xFFFFDC73).copy(alpha = glowAlpha), Color.Transparent),
                                        center = Offset(cx, cy),
                                        radius = radius
                                    ),
                                    radius = radius,
                                    center = Offset(cx, cy)
                                )
                            }
                        }
                    }

                    // 5. Weather particles (paused/hidden while editing for a crisp sculpting view)
                    if (!isEditingMode) with(IslandAtmosphere) {
                        drawWeatherParticles(
                            weather = activeWeather,
                            season = activeSeason,
                            phase = if (reducedMotion) 0.25f else weatherPhase,
                            highContrast = highContrast
                        )
                    }
                }

                // Floating pet heart & nap bubbles (hidden in editing mode)
                val nowMs = System.currentTimeMillis()
                if (!isEditingMode) objects.filter { it.category == AssetCategory.PET.name }.forEach { pet ->
                    val wp = petPositions[pet.id]
                    val isPetted = (petBubbles[pet.id] ?: 0L) > nowMs
                    val isNapping = wp?.isNapping == true
                    if (!isPetted && !isNapping) return@forEach
                    val px = ((wp?.x ?: pet.tileX.toFloat()) * tileSizeDp).dp
                    val py = (((wp?.y ?: pet.tileY.toFloat()) * tileSizeDp) - 20f).coerceAtLeast(0f).dp
                    Surface(
                        modifier = Modifier.padding(start = px, top = py),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isPetted) MaterialTheme.colorScheme.errorContainer else Color(0xFF1F2B4D).copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, if (isPetted) MaterialTheme.colorScheme.error else Color(0xFFFFE082)),
                        shadowElevation = 3.dp
                    ) {
                        Text(
                            text = if (isPetted) "♥" else "Zzz",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPetted) MaterialTheme.colorScheme.onErrorContainer else Color(0xFFFFE082),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }

                // Cozy badges on buildings where residents are sleeping or islanders are visiting inside (hidden while editing)
                if (!isEditingMode) objects.filter { it.isBuilding }.forEach { bld ->
                    val sleepersInside = characters.count { ch ->
                        val bedId = sleepingMap[ch.id]
                        ch.homeBuildingId == bld.id && bedId != null && bedId !in outdoorBedIds
                    }
                    val awakeInside = characters.count { ch ->
                        ch.id !in sleepingMap && charPositions[ch.id]?.insideBuildingId == bld.id
                    }
                    if (sleepersInside > 0 || awakeInside > 0) {
                        val bx = ((bld.tileX + bld.spanX - 0.55f) * tileSizeDp).coerceAtLeast(0f).dp
                        val by = ((bld.tileY * tileSizeDp) - 10f).coerceAtLeast(0f).dp
                        Row(
                            modifier = Modifier.padding(start = bx, top = by),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (sleepersInside > 0) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF1F2B4D).copy(alpha = 0.92f),
                                    border = BorderStroke(1.dp, Color(0xFFFFE082)),
                                    shadowElevation = 3.dp
                                ) {
                                    Text(
                                        text = "💤 $sleepersInside",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = Color(0xFFFFE082),
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            if (awakeInside > 0) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                    shadowElevation = 3.dp
                                ) {
                                    Text(
                                        text = "🏠 $awakeInside",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Floating character name tags & speech bubbles (hidden while editing)
                if (!isEditingMode) characters.forEach { ch ->
                    val sleepBedId = sleepingMap[ch.id]
                    val isSleeping = sleepBedId != null
                    if (isSleeping && sleepBedId !in outdoorBedIds) return@forEach
                    val state = charPositions[ch.id] ?: return@forEach
                    if (!isSleeping && state.insideBuildingId != null) return@forEach
                    val outdoorBed = if (isSleeping) objects.firstOrNull { it.id == sleepBedId } else null
                    val dispX = outdoorBed?.tileX?.toFloat() ?: state.x
                    val dispY = outdoorBed?.tileY?.toFloat() ?: state.y
                    val bx = (dispX * tileSizeDp).dp
                    val by = (dispY * tileSizeDp - 18f).coerceAtLeast(0f).dp
                    val tagTop = (dispY * tileSizeDp + tileSizeDp * 0.94f).dp
                    Surface(
                        modifier = Modifier.padding(start = (bx - 4.dp).coerceAtLeast(0.dp), top = tagTop),
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                    ) {
                        Text(
                            text = if (isSleeping) "${ch.name} 💤" else ch.name,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    val bubbleStr = if (isSleeping) "Zzz..." else state.bubbleText
                    if (!bubbleStr.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.padding(start = bx, top = (by - 18.dp).coerceAtLeast(0.dp)),
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSleeping) Color(0xFF1F2B4D).copy(alpha = 0.92f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.5.dp, if (isSleeping) Color(0xFFFFE082) else MaterialTheme.colorScheme.outline),
                            shadowElevation = 3.dp
                        ) {
                            Text(
                                text = bubbleStr,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSleeping) Color(0xFFFFE082) else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Bottom Build Mode Palette Dock
        AnimatedVisibility(visible = toolMode != IslandToolMode.INSPECT) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.testTag("editing_paused_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Pause, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onTertiaryContainer)
                                Text(
                                    "Paused • No NPCs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { vm.undoTerraform() },
                                enabled = canUndoTerraform,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.testTag("terraform_undo_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo terraform", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(2.dp))
                                Text(if (undoTerraformCount > 0) "Undo ($undoTerraformCount)" else "Undo", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { vm.redoTerraform() },
                                enabled = canRedoTerraform,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.testTag("terraform_redo_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo terraform", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(2.dp))
                                Text(if (redoTerraformCount > 0) "Redo ($redoTerraformCount)" else "Redo", maxLines = 1)
                            }
                            IconButton(
                                onClick = { movingObjectId = null; toolMode = IslandToolMode.INSPECT },
                                modifier = Modifier.testTag("exit_editing_btn")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Exit editing mode and resume island")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = toolMode == IslandToolMode.PLACE_ASSET,
                            onClick = { movingObjectId = null; toolMode = IslandToolMode.PLACE_ASSET },
                            label = { Text("Assets") },
                            leadingIcon = { Icon(Icons.Rounded.AddCircle, null, Modifier.size(16.dp)) }
                        )
                        FilterChip(
                            selected = toolMode == IslandToolMode.MOVE,
                            onClick = { movingObjectId = null; toolMode = IslandToolMode.MOVE },
                            label = { Text("Move") },
                            leadingIcon = { Icon(Icons.Rounded.OpenWith, null, Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("island_build_move")
                        )
                        FilterChip(
                            selected = toolMode == IslandToolMode.TERRAIN,
                            onClick = { movingObjectId = null; toolMode = IslandToolMode.TERRAIN },
                            label = { Text("Land") },
                            leadingIcon = { Icon(Icons.Rounded.Layers, null, Modifier.size(16.dp)) }
                        )
                        FilterChip(
                            selected = toolMode == IslandToolMode.GARDEN,
                            onClick = { movingObjectId = null; toolMode = IslandToolMode.GARDEN },
                            label = { Text("Garden") },
                            leadingIcon = { Icon(Icons.Rounded.LocalFlorist, null, Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("island_build_garden")
                        )
                        FilterChip(
                            selected = false,
                            onClick = { showIslandSlots = true },
                            label = { Text("Slots") },
                            leadingIcon = { Icon(Icons.Rounded.Bookmark, null, Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("island_slots_btn")
                        )
                        FilterChip(
                            selected = toolMode == IslandToolMode.ERASE,
                            onClick = { movingObjectId = null; toolMode = IslandToolMode.ERASE },
                            label = { Text("Remove") },
                            leadingIcon = { Icon(Icons.Rounded.Delete, null, Modifier.size(16.dp)) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Size:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        listOf(
                            IslandSizePreset.TINY,
                            IslandSizePreset.MEDIUM,
                            IslandSizePreset.LARGE,
                            IslandSizePreset.COZY,
                            IslandSizePreset.HUGE
                        ).forEach { sizePreset ->
                            val isCurrent = mapW == sizePreset.width && mapH == sizePreset.height
                            FilterChip(
                                selected = isCurrent,
                                onClick = { if (!isCurrent) pendingSizePreset = sizePreset },
                                label = { Text("${sizePreset.emoji} ${sizePreset.label} ${sizePreset.sizeLabel}") },
                                modifier = Modifier.testTag("island_size_preset_${sizePreset.name}")
                            )
                        }
                    }

                    when (toolMode) {
                        IslandToolMode.TERRAIN -> {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(TerraformBrush.entries, key = { "tf_${it.name}" }) { brush ->
                                    val selected = selectedTerraformBrush == brush
                                    Surface(
                                        onClick = { selectedTerraformBrush = brush },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(
                                            if (selected) 2.dp else 1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier.testTag("terraform_brush_type_${brush.name}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            val swatchType = brush.tileType
                                            if (swatchType != null) {
                                                Box(
                                                    Modifier
                                                        .size(16.dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(
                                                            when (swatchType) {
                                                                TileType.DEEP_WATER -> IslandPalette.DeepWater
                                                                TileType.WATER -> IslandPalette.ShallowWater
                                                                TileType.SAND -> IslandPalette.Sand
                                                                TileType.GRASS -> IslandPalette.Grass
                                                                TileType.PATH_STONE -> IslandPalette.PathStone
                                                                TileType.PATH_DIRT -> IslandPalette.DirtPath
                                                                TileType.PLAZA -> IslandPalette.PlazaTile
                                                            }
                                                        )
                                                        .border(1.dp, Color.Black.copy(alpha = 0.3f), RoundedCornerShape(3.dp))
                                                )
                                            } else {
                                                Text(brush.emoji, fontSize = 14.sp)
                                            }
                                            Text(brush.label, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Brush:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                listOf(1, 2, 3).forEach { sz ->
                                    FilterChip(
                                        selected = terraformBrushSize == sz,
                                        onClick = { terraformBrushSize = sz },
                                        label = { Text("${sz}×${sz}") },
                                        modifier = Modifier.testTag("terraform_brush_size_$sz")
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text("Shapes:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                IslandShapePreset.entries.forEach { preset ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { pendingShapePreset = preset },
                                        label = { Text("${preset.emoji} ${preset.label}") },
                                        modifier = Modifier.testTag("shape_preset_${preset.name}")
                                    )
                                }
                            }
                        }
                        IslandToolMode.PLACE_ASSET -> {
                            val placeCategories = remember {
                                listOf(
                                    AssetCategory.BUILDING,
                                    AssetCategory.FURNITURE,
                                    AssetCategory.DECORATION,
                                    AssetCategory.PLANT,
                                    AssetCategory.PET,
                                    AssetCategory.VEHICLE,
                                    AssetCategory.ENVIRONMENT
                                )
                            }
                            val placeCounts = remember(placeableAssets) {
                                placeableAssets.groupingBy { it.category }.eachCount()
                            }
                            val filteredPlaceables = remember(placeableAssets, selectedPlaceCategory) {
                                if (selectedPlaceCategory == null) placeableAssets
                                else placeableAssets.filter { it.category == selectedPlaceCategory }
                            }
                            val activeAsset = remember(placeableAssets, selectedAssetId) {
                                placeableAssets.firstOrNull { it.id == selectedAssetId }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AssetCategoryDropdown(
                                    selectedCategory = selectedPlaceCategory,
                                    categories = placeCategories,
                                    counts = placeCounts,
                                    onSelect = { selectedPlaceCategory = it },
                                    prefix = "Category:",
                                    buttonTestTag = "island_place_category_dropdown",
                                    modifier = Modifier.weight(1f)
                                )
                                if (activeAsset != null) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            PixelSpriteImage(activeAsset, activeAsset.name, Modifier.size(24.dp))
                                            Text(
                                                activeAsset.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(end = 12.dp)) {
                                items(filteredPlaceables, key = { it.id }) { asset ->
                                    AssetThumbnailTile(
                                        asset = asset,
                                        selected = selectedAssetId == asset.id,
                                        onClick = { selectedAssetId = asset.id },
                                        thumbnailSizeDp = 34,
                                        widthDp = 74,
                                        modifier = Modifier.testTag("island_place_asset_${asset.id}")
                                    )
                                }
                            }
                        }
                        IslandToolMode.MOVE -> {
                            val selectedObj = objects.firstOrNull { it.id == movingObjectId }
                            Text(
                                if (selectedObj == null) "Tap any building, plant, pet, or decor to pick up and move it."
                                else "Moving '${selectedObj.customLabel.ifBlank { selectedObj.name }}' — tap any land tile to drop it (residents stay!).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IslandToolMode.GARDEN -> {
                            Text(
                                "Tap any grass, sand, or dirt tile to plant flowers, berries, or veggies! Water plots to grow 2× faster.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IslandToolMode.ERASE -> {
                            Text(
                                "Tap any placed tree, decoration, pet, or building on the island to remove it.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IslandToolMode.INSPECT -> {}
                    }
                }
            }
        }
    }

    // Character Quick-Inspect Sheet
    inspectedChar?.let { ch ->
        ModalBottomSheet(
            onDismissRequest = { inspectedChar = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            val trait = runCatching { PersonalityTrait.valueOf(ch.personality) }.getOrDefault(PersonalityTrait.COZY)
            val homeName = objects.firstOrNull { it.id == ch.homeBuildingId }?.customLabel ?: "Island Wanderer"
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        LayeredCharacterSprite(
                            baseSprite = assetMap[ch.spriteAssetId],
                            hairOverlay = ch.hairAssetId?.let { assetMap[it] },
                            outfitOverlay = ch.outfitAssetId?.let { assetMap[it] },
                            accessoryOverlay = ch.accessoryAssetId?.let { assetMap[it] },
                            extraOverlays = islandExtras.extraAccessories[ch.id].orEmpty().mapNotNull { assetMap[it] },
                            contentDescription = "${ch.name} avatar",
                            modifier = Modifier
                                .size(68.dp)
                                .padding(4.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ch.name, style = MaterialTheme.typography.headlineSmall)
                        val jobEnum = VillagerJob.fromName(islandExtras.villagerJobs[ch.id])
                        Text(
                            "${ch.pronouns} • ${trait.emoji} ${trait.label}" + if (jobEnum != VillagerJob.NONE) " • ${jobEnum.emoji} ${jobEnum.label}" else "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Home: $homeName",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (!lastSpokenLine.isNullOrBlank()) {
                    CozyCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                        Text(
                            "“$lastSpokenLine”",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                MeterBar("Cozy Mood", ch.mood, MaterialTheme.colorScheme.primary, Modifier.fillMaxWidth())
                Text("Hobbies: ${ch.hobbies.ifBlank { "Relaxing" }}", style = MaterialTheme.typography.bodyMedium)
                Text("Likes: ${ch.likes.ifBlank { "Warm breezes" }}", style = MaterialTheme.typography.bodyMedium)
                val arguingRel = relationships.firstOrNull {
                    it.isArguing && (it.charAId == ch.id || it.charBId == ch.id)
                }
                val otherForArgue = arguingRel?.let { rel ->
                    val otherId = if (rel.charAId == ch.id) rel.charBId else rel.charAId
                    characters.firstOrNull { it.id == otherId }
                }
                val hangoutPartner = characters.firstOrNull { it.id != ch.id }

                if (LifeSimulationEngine.isBirthdayToday(ch)) {
                    CozyCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                        Text(
                            "🎂 Happy Birthday, ${ch.name}! Give them a gift or chat to celebrate.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
                if (otherForArgue != null) {
                    Button(
                        onClick = {
                            vm.triggerManualSocialAction("reconcile", ch, otherForArgue)
                            lastSpokenLine = "Thanks for helping us talk it out with ${otherForArgue.name}!"
                        },
                        modifier = Modifier.fillMaxWidth().testTag("char_sheet_settle_argument")
                    ) {
                        Icon(Icons.Rounded.Handshake, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Help settle argument with ${otherForArgue.name}")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { lastSpokenLine = vm.talkToCharacter(ch) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ChatBubble, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Chat")
                    }
                    OutlinedButton(
                        onClick = { showGiftPicker = !showGiftPicker },
                        modifier = Modifier.weight(1f).testTag("char_sheet_gift_btn")
                    ) {
                        Icon(Icons.Rounded.CardGiftcard, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Gift")
                    }
                    val isFollowing = followingCharId == ch.id
                    OutlinedButton(
                        onClick = {
                            vm.followCharacter(if (isFollowing) null else ch.id)
                            inspectedChar = null
                        },
                        modifier = Modifier.testTag("char_sheet_follow_btn")
                    ) {
                        Icon(Icons.Rounded.GpsFixed, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isFollowing) "Stop" else "Follow")
                    }
                }
                AnimatedVisibility(visible = showGiftPicker) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CozyGift.entries) { gift ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    vm.giveGiftToCharacter(ch, gift)
                                    val (reaction, _, _) = LifeSimulationEngine.evaluateGiftReaction(ch, gift)
                                    lastSpokenLine = reaction
                                    showGiftPicker = false
                                },
                                label = { Text("${gift.emoji} ${gift.label}") }
                            )
                        }
                    }
                }
                val isCharSleeping = ch.id in sleepingMap
                if (isCharSleeping) {
                    CozyCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                        Text(
                            "💤 ${ch.name} is sleeping peacefully right now.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (isCharSleeping) {
                                vm.wakeCharacter(ch.id)
                                lastSpokenLine = "Good morning! Feel so rested!"
                            } else {
                                vm.tuckInCharacter(ch.id)
                                lastSpokenLine = "Zzz... sweet dreams!"
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("char_sheet_sleep_toggle_btn")
                    ) {
                        Icon(
                            if (isCharSleeping) Icons.Rounded.WbSunny else Icons.Rounded.Bedtime,
                            null,
                            Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (isCharSleeping) "Wake Up" else "Tuck In", maxLines = 1)
                    }
                    if (hangoutPartner != null) {
                        OutlinedButton(
                            onClick = {
                                vm.inviteHangout(ch, hangoutPartner)
                                lastSpokenLine = "Going to hang out with ${hangoutPartner.name}!"
                            },
                            modifier = Modifier.weight(1f).testTag("char_sheet_hangout_btn")
                        ) {
                            Icon(Icons.Rounded.People, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Hangout", maxLines = 1)
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                inspectedChar = null
                                onJumpToCharacters()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Bonds", maxLines = 1)
                        }
                    }
                }
                if (hangoutPartner != null) {
                    OutlinedButton(
                        onClick = {
                            inspectedChar = null
                            onJumpToCharacters()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("View Bonds & Profile")
                    }
                }
            }
        }
    }

    // Island Photo Postcard Dialog
    if (showPostcardDialog) {
        val postcardBmp = remember(
            settings.islandName,
            postcardCaption,
            activeSeason,
            activeWeather,
            activeLightingPhase,
            mapW,
            mapH,
            objects.size,
            characters.size,
            islandExtras.tileElevations,
            islandExtras.bridgeTiles,
            islandExtras.stairTiles
        ) {
            PostcardRenderer.renderPostcard(
                islandName = settings.islandName,
                caption = postcardCaption,
                season = activeSeason,
                weather = activeWeather,
                lighting = activeLightingPhase,
                mapW = mapW,
                mapH = mapH,
                tiles = tiles,
                objects = objects,
                characters = characters,
                charPositions = charPositions,
                assetMap = assetMap,
                tileElevations = islandExtras.tileElevations,
                bridgeTiles = islandExtras.bridgeTiles,
                stairTiles = islandExtras.stairTiles
            )
        }
        AlertDialog(
            onDismissRequest = { showPostcardDialog = false },
            title = { Text("Island Postcard") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Image(
                            bitmap = postcardBmp.asImageBitmap(),
                            contentDescription = "Preview of island postcard",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = postcardCaption,
                        onValueChange = { postcardCaption = it },
                        label = { Text("Optional caption") },
                        placeholder = { Text("Greetings from ${activeSeason.label}!") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val bytes = PostcardRenderer.bitmapToPngBytes(postcardBmp)
                    postcardBytes = bytes
                    val ok = ShareUtils.shareBytes(
                        context = context,
                        fileName = "pixel_island_postcard.png",
                        mimeType = "image/png",
                        bytes = bytes,
                        title = "Share Island Postcard"
                    )
                    if (!ok) vm.emitToast("Could not open share sheet.")
                }) {
                    Icon(Icons.Rounded.Share, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            val bytes = PostcardRenderer.bitmapToPngBytes(postcardBmp)
                            postcardBytes = bytes
                            vm.savePostcardToAlbum(
                                caption = postcardCaption,
                                season = activeSeason.label,
                                weather = activeWeather.label,
                                lighting = activeLightingPhase.label,
                                pngBytes = bytes
                            )
                        },
                        modifier = Modifier.testTag("postcard_save_album_btn")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Album")
                    }
                    TextButton(onClick = {
                        postcardBytes = PostcardRenderer.bitmapToPngBytes(postcardBmp)
                        savePostcardLauncher.launch("pixel_island_postcard.png")
                    }) {
                        Icon(Icons.Rounded.FileDownload, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export")
                    }
                    TextButton(onClick = { showPostcardDialog = false }) { Text("Close") }
                }
            }
        )
    }

    // Cozy Daily Mini-Tasks Bottom Sheet
    if (showDailyTasks) {
        ModalBottomSheet(
            onDismissRequest = { showDailyTasks = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Cozy Daily Mini-Tasks", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Gentle optional activities that reset every morning. Zero pressure!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DailyTasksCatalog.all.forEach { task ->
                    val done = task.id in islandExtras.completedTaskIds
                    val claimed = task.id in islandExtras.claimedTaskIds
                    CozyCard(
                        containerColor = if (claimed) MaterialTheme.colorScheme.surfaceVariant
                        else if (done) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(task.emoji, style = MaterialTheme.typography.titleLarge)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    when {
                                        claimed -> "Claimed today"
                                        done -> "Completed — tap to claim shells!"
                                        else -> "Optional daily reward"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            when {
                                claimed -> Icon(Icons.Rounded.CheckCircle, "Claimed", tint = MaterialTheme.colorScheme.primary)
                                done -> Button(
                                    onClick = { vm.claimDailyTask(task.id) },
                                    modifier = Modifier.testTag("claim_task_${task.id}")
                                ) {
                                    Text("+${task.rewardShells}")
                                }
                                else -> Text(
                                    "+${task.rewardShells} 🐚",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // In-App Postcard Photo Album Dialog
    if (showPhotoAlbum) {
        AlertDialog(
            onDismissRequest = { showPhotoAlbum = false },
            title = { Text("Island Photo Album (${islandExtras.postcards.size})") },
            text = {
                if (islandExtras.postcards.isEmpty()) {
                    Text(
                        "No saved postcards yet! Tap the camera button on the island and choose Album to keep your favorite moments.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        islandExtras.postcards.forEach { card ->
                            val file = IslandExtrasStore.postcardFile(context.filesDir, card.fileName)
                            val bmp = remember(card.id, card.fileName) {
                                PixelBitmapUtils.decodeFileSafely(file, maxDim = 960)
                            }
                            CozyCard {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = card.caption,
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(Modifier.height(6.dp))
                                }
                                Text(card.caption, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${card.season} • ${card.weather} • ${card.lighting}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = {
                                        if (file != null && file.isFile) {
                                            val bytes = runCatching {
                                                file.inputStream().use {
                                                    SecurityGuards.readBytesWithLimit(it, SecurityGuards.MAX_IMAGE_IMPORT_BYTES)
                                                }
                                            }.getOrNull()
                                            if (bytes != null) {
                                                ShareUtils.shareBytes(
                                                    context = context,
                                                    fileName = card.fileName,
                                                    mimeType = "image/png",
                                                    bytes = bytes,
                                                    title = "Share Island Postcard"
                                                )
                                            } else {
                                                vm.emitToast("Could not share postcard image.")
                                            }
                                        }
                                    }) { Text("Share") }
                                    TextButton(onClick = { vm.deletePostcard(card.id) }) { Text("Delete") }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPhotoAlbum = false }) { Text("Close") }
            }
        )
    }

    // Island Shape Preset Confirmation Dialog
    val shapePreset = pendingShapePreset
    if (shapePreset != null) {
        AlertDialog(
            onDismissRequest = { pendingShapePreset = null },
            title = { Text("Sculpt ${shapePreset.emoji} ${shapePreset.label}?") },
            text = {
                Text(
                    "${shapePreset.subtitle}. Existing buildings, decor, and villagers will automatically shift onto dry land—nothing is deleted!",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.applyIslandShapePreset(shapePreset)
                        pendingShapePreset = null
                    },
                    modifier = Modifier.testTag("confirm_shape_preset_btn")
                ) { Text("Sculpt Island") }
            },
            dismissButton = {
                TextButton(onClick = { pendingShapePreset = null }) { Text("Cancel") }
            }
        )
    }

    // Island Size Preset Confirmation Dialog
    val sizePreset = pendingSizePreset
    if (sizePreset != null) {
        val isShrinking = (sizePreset.width * sizePreset.height) < (mapW * mapH)
        AlertDialog(
            onDismissRequest = { pendingSizePreset = null },
            title = { Text("Switch to ${sizePreset.emoji} ${sizePreset.label} (${sizePreset.sizeLabel})?") },
            text = {
                Text(
                    if (isShrinking) {
                        "${sizePreset.subtitle}. Your current terrain will be centered and any buildings, decor, or villagers near the edges will shift safely onto dry land."
                    } else {
                        "${sizePreset.subtitle}. Your current island, cliffs, bridges, buildings, and villagers will stay centered with fresh meadow and shoreline around the edges!"
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.resizeIsland(sizePreset)
                        pendingSizePreset = null
                    },
                    modifier = Modifier.testTag("confirm_island_size_btn")
                ) { Text("Resize Island") }
            },
            dismissButton = {
                TextButton(onClick = { pendingSizePreset = null }) { Text("Cancel") }
            }
        )
    }

    // Building Quick-Inspect Sheet (with Rename & Move Building preserving residents/interior!)
    inspectedBuilding?.let { bld ->
        val residents = characters.filter { it.homeBuildingId == bld.id }
        var renameText by remember(bld.id) { mutableStateOf(bld.customLabel.ifBlank { bld.name }) }
        ModalBottomSheet(
            onDismissRequest = { inspectedBuilding = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PixelSpriteImage(assetMap[bld.assetId], bld.customLabel, Modifier.size(56.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(bld.customLabel.ifBlank { bld.name }, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            if (residents.isEmpty()) "No residents assigned yet"
                            else "Residents: ${residents.joinToString { it.name }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        label = { Text("Building Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            vm.renameWorldObject(bld.id, renameText)
                            inspectedBuilding = bld.copy(customLabel = renameText.trim(), name = renameText.trim())
                        },
                        enabled = renameText.isNotBlank() && renameText.trim() != bld.customLabel
                    ) {
                        Icon(Icons.Rounded.Edit, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val id = bld.id
                            inspectedBuilding = null
                            onEnterHouse(id)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Home, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Interior")
                    }
                    OutlinedButton(
                        onClick = {
                            movingObjectId = bld.id
                            toolMode = IslandToolMode.MOVE
                            inspectedBuilding = null
                            vm.emitToast("Tap any land tile to move '${bld.customLabel.ifBlank { bld.name }}'!")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.OpenWith, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Move")
                    }
                }
                val isCafe = listOf("cafe", "bakery", "tea", "diner").any {
                    bld.name.contains(it, ignoreCase = true) ||
                        bld.customLabel.contains(it, ignoreCase = true) ||
                        bld.assetId.contains(it, ignoreCase = true)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            vm.inviteGroupHangout(bld)
                            inspectedBuilding = null
                        },
                        modifier = Modifier.weight(1f).testTag("building_group_hangout_btn")
                    ) {
                        Icon(Icons.Rounded.Groups, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Hangout")
                    }
                    if (isCafe) {
                        Button(
                            onClick = {
                                vm.shareCafeMeal(bld.customLabel.ifBlank { bld.name })
                                inspectedBuilding = null
                            },
                            modifier = Modifier.weight(1f).testTag("building_cafe_meal_btn")
                        ) {
                            Icon(Icons.Rounded.LocalCafe, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Cafe Meal")
                        }
                    }
                }
            }
        }
    }

    // Outdoor Bed Quick-Action Sheet
    inspectedBed?.let { bed ->
        val bedOccupant = characters.firstOrNull { sleepingMap[it.id] == bed.id }
        val awakeIslanders = characters.filter { it.id !in sleepingMap }
        ModalBottomSheet(
            onDismissRequest = { inspectedBed = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PixelSpriteImage(assetMap[bed.assetId], bed.name, Modifier.size(48.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(bed.customLabel.ifBlank { bed.name }, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            if (bedOccupant != null) "${bedOccupant.name} is resting under the sky."
                            else "Choose an islander to tuck in for a cozy rest.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (bedOccupant != null) {
                    Button(
                        onClick = {
                            vm.wakeCharacter(bedOccupant.id)
                            inspectedBed = null
                        },
                        modifier = Modifier.fillMaxWidth().testTag("outdoor_bed_wake_btn")
                    ) {
                        Icon(Icons.Rounded.WbSunny, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Wake ${bedOccupant.name}")
                    }
                } else if (awakeIslanders.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(awakeIslanders, key = { "out_tuck_${it.id}" }) { ch ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    vm.tuckInCharacter(ch.id, bed.id, bed.customLabel.ifBlank { bed.name })
                                    inspectedBed = null
                                },
                                label = { Text("Tuck in ${ch.name}") },
                                leadingIcon = { Icon(Icons.Rounded.Bedtime, null, Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("outdoor_bed_tuck_${ch.id}")
                            )
                        }
                    }
                } else {
                    Text(
                        "Everyone is already sleeping peacefully!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    // Fishing Mini-Game Dialog
    fishingTile?.let { (fx, fy) ->
        val isOcean = remember(fx, fy, mapW, mapH, tileMap) {
            CozyActivitiesEngine.isOceanTile(fx, fy, mapW, mapH, tileMap)
        }
        FishingMiniGameDialog(
            isOcean = isOcean,
            lightingPhase = activeLightingPhase,
            bestSizes = islandExtras.fishBestSizes,
            onCastSfx = { vm.sound.playSplash() },
            onBiteSfx = { vm.sound.playBiteAlert() },
            onCatch = { isPerfect ->
                vm.catchFishAt(
                    fx,
                    fy,
                    isPerfect = isPerfect,
                    isEvening = activeLightingPhase == DayLightingMode.EVENING
                )
            },
            onDismiss = { fishingTile = null }
        )
    }

    // Garden Plot Planting / Watering / Harvesting Dialog
    gardenTargetTile?.let { (gx, gy) ->
        val existingPlot = islandExtras.gardenPlots.firstOrNull { it.tileX == gx && it.tileY == gy }
        GardenPlotDialog(
            tileX = gx,
            tileY = gy,
            existingPlot = existingPlot,
            onPlant = { crop -> vm.plantCrop(gx, gy, crop) },
            onWater = { id -> vm.waterGardenPlot(id) },
            onHarvest = { id -> vm.harvestGardenPlot(id) },
            onRemove = { id -> vm.removeGardenPlot(id) },
            onDismiss = { gardenTargetTile = null }
        )
    }

    // Cozy Kitchen, Recipes & Pantry Dialog
    if (showCookingDialog) {
        CookingCraftingDialog(
            pantry = islandExtras.pantry,
            characters = characters,
            onCraft = { recipe -> vm.craftCozyRecipe(recipe) },
            onGiftToCharacter = { charId, itemKey -> vm.giftPantryItemToCharacter(charId, itemKey) },
            onDismiss = { showCookingDialog = false }
        )
    }

    // Island Bulletin Board (Birthdays & Seasonal Events)
    if (showBulletinBoard) {
        BulletinBoardDialog(
            characters = characters,
            birthdays = islandExtras.villagerBirthdays,
            seasonLabel = activeSeason.label,
            weatherLabel = activeWeather.label,
            onDismiss = { showBulletinBoard = false }
        )
    }

    // Saved Island Slots Switcher
    if (showIslandSlots) {
        IslandSlotsDialog(
            activeSlotIndex = islandExtras.activeSlotIndex,
            summaries = islandExtras.islandSlotsMeta,
            currentWidth = mapW,
            currentHeight = mapH,
            onSaveSlot = { idx, name -> vm.saveIslandToSlot(idx, name) },
            onLoadSlot = { idx -> vm.loadIslandFromSlot(idx) },
            onRenameSlot = { idx, name -> vm.renameIslandSlot(idx, name) },
            onDismiss = { showIslandSlots = false }
        )
    }
}
