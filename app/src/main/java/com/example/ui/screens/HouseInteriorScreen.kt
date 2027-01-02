package com.example.ui.screens

import androidx.activity.compose.BackHandler
import com.example.graphics.PixelBitmapUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.CharacterEntity
import com.example.data.local.IslandExtrasStore
import com.example.data.model.ART_STUDIO_SHOP_ID
import com.example.data.model.AssetCategory
import com.example.data.model.BuildingFloor
import com.example.data.model.BuildingFloorsState
import com.example.data.model.FloorPlanBrush
import com.example.data.model.FloorPlanPreset
import com.example.data.model.GameMode
import com.example.data.model.PIXEL_EASEL_ASSET_ID
import com.example.data.model.PIXEL_EASEL_SHOP_ID
import com.example.data.model.RoomStylePresets
import com.example.data.model.canOpenPixelMatchFromEasel
import com.example.data.model.isArtStudioBuilding
import com.example.data.model.isBedItem
import com.example.data.model.isEaselItem
import com.example.data.model.isSeatItem
import com.example.data.model.isTableItem
import com.example.data.seed.StarterAssets
import com.example.ui.components.AssetCategoryDropdown
import com.example.ui.components.AssetThumbnailTile
import com.example.ui.components.CollapsibleAssetSection
import com.example.ui.components.CozyCard
import com.example.ui.components.LayeredCharacterSprite
import com.example.ui.components.PixelSpriteImage
import com.example.ui.theme.IslandPalette
import com.example.ui.theme.LocalAccessibilityPrefs
import com.example.ui.theme.SunlitGold
import com.example.viewmodel.PixelIslandViewModel
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun HouseInteriorScreen(
    vm: PixelIslandViewModel,
    buildingId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val objects by vm.placedObjects.collectAsStateWithLifecycle()
    val interiors by vm.interiors.collectAsStateWithLifecycle()
    val assets by vm.assets.collectAsStateWithLifecycle()
    val characters by vm.characters.collectAsStateWithLifecycle()
    val charPositions by vm.charPositions.collectAsStateWithLifecycle()
    val sleepingMap by vm.sleepingMap.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val unlockedItems by vm.unlockedItems.collectAsStateWithLifecycle()
    val islandExtras by vm.islandExtras.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var editingPosterSlot by remember { mutableStateOf<Int?>(null) }

    DisposableEffect(buildingId) {
        vm.setIndoorMusicContext(true)
        onDispose { vm.setIndoorMusicContext(false) }
    }

    val building = objects.firstOrNull { it.id == buildingId }
    val isArtStudio = isArtStudioBuilding(building?.assetId.orEmpty())
    val isSandbox = settings.gameMode == GameMode.SANDBOX.name
    val isArtStudioUnlocked = isSandbox || ART_STUDIO_SHOP_ID in unlockedItems
    val isEaselUnlocked = isSandbox || PIXEL_EASEL_SHOP_ID in unlockedItems
    val easelShopItem = remember { StarterAssets.starterShopItems.first { it.id == PIXEL_EASEL_SHOP_ID } }
    val floorsState = islandExtras.buildingFloors[buildingId] ?: BuildingFloorsState()
    val enabledFloors = remember(floorsState) { floorsState.orderedFloors() }
    val missingFloors = remember(enabledFloors) { BuildingFloor.entries.filter { it !in enabledFloors } }

    var activeFloor by remember(buildingId) { mutableStateOf(BuildingFloor.MAIN_1F) }
    LaunchedEffect(enabledFloors) {
        if (activeFloor !in enabledFloors) activeFloor = BuildingFloor.MAIN_1F
    }
    val activeFloorKey = activeFloor.storageKey(buildingId)
    val floorConfig = floorsState.configFor(activeFloor)

    val roomItems = remember(interiors, activeFloorKey) { interiors.filter { it.buildingId == activeFloorKey } }
    val placedEasels = remember(roomItems) { roomItems.filter { isEaselItem(it.assetId) } }
    val assetMap = remember(assets) { assets.associateBy { it.id } }
    val isNight = remember(settings.lightingMode) { vm.isNightTime(settings) }
    val isExpanded = floorConfig.isExpanded ||
        (activeFloor == BuildingFloor.MAIN_1F && buildingId in islandExtras.expandedRoomBuildingIds)

    val furnitureAssets = remember(assets, isArtStudio, isEaselUnlocked) {
        assets.filter { asset ->
            asset.category in listOf(
                AssetCategory.FURNITURE,
                AssetCategory.DECORATION,
                AssetCategory.PLANT,
                AssetCategory.PET
            ) && (
                !isEaselItem(asset.id) || (isArtStudio && isEaselUnlocked)
                )
        }
    }

    var selectedAssetId by remember { mutableStateOf(furnitureAssets.firstOrNull()?.id ?: "asset_furn_bed") }
    LaunchedEffect(furnitureAssets) {
        if (furnitureAssets.none { it.id == selectedAssetId }) {
            selectedAssetId = furnitureAssets.firstOrNull()?.id ?: "asset_furn_bed"
        }
    }
    var selectedFurnitureCat by remember { mutableStateOf<AssetCategory?>(null) }
    var furnitureSectionExpanded by remember { mutableStateOf(true) }
    var styleSectionExpanded by remember { mutableStateOf(false) }
    var showPatternRow by remember { mutableStateOf(false) }
    var eraseMode by remember { mutableStateOf(false) }
    var floorPlanMode by remember { mutableStateOf(false) }
    var selectedPlanBrush by remember { mutableStateOf(FloorPlanBrush.CUTOUT) }
    var showAddFloorDialog by remember { mutableStateOf(false) }
    var pendingRemoveFloor by remember { mutableStateOf<BuildingFloor?>(null) }
    var movingItemId by remember { mutableStateOf<String?>(null) }
    var selectedBedId by remember { mutableStateOf<String?>(null) }
    var selectedFurnitureId by remember { mutableStateOf<String?>(null) }
    var selectedEaselId by remember(activeFloorKey) { mutableStateOf<String?>(null) }
    var showPixelMatch by remember(buildingId) { mutableStateOf(false) }
    var styleTab by remember { mutableIntStateOf(0) } // 0 = Wallpaper, 1 = Floor
    val a11yPrefs = LocalAccessibilityPrefs.current
    val reducedMotion = a11yPrefs.reducedMotion
    val highContrast = a11yPrefs.highContrast

    if (showPixelMatch && isArtStudio && isArtStudioUnlocked && isEaselUnlocked && placedEasels.isNotEmpty()) {
        PixelMatchScreen(
            vm = vm,
            onBack = { showPixelMatch = false },
            modifier = modifier
        )
        return
    }

    val roomCols = if (isExpanded) 10 else 8
    val roomRows = if (isExpanded) 7 else 6
    val cutoutCells = floorConfig.cutoutCells
    val wallCells = floorConfig.wallCells

    // Default cozy palette per level while keeping 1F synced to existing building properties
    val defaultWallHex = when (activeFloor) {
        BuildingFloor.BASEMENT -> "#C9C0B5"
        BuildingFloor.MAIN_1F -> building?.roomWallHex ?: "#F4ECE0"
        BuildingFloor.SECOND_2F -> "#F4ECE0"
        BuildingFloor.LOFT -> "#F7EFE1"
    }
    val defaultFloorHex = when (activeFloor) {
        BuildingFloor.BASEMENT -> "#8A97A6"
        BuildingFloor.MAIN_1F -> building?.roomFloorHex ?: "#C79E73"
        BuildingFloor.SECOND_2F -> "#DFC6A6"
        BuildingFloor.LOFT -> "#C79E73"
    }
    val effectiveWallHex = floorConfig.wallHex ?: defaultWallHex
    val effectiveFloorHex = floorConfig.floorHex ?: defaultFloorHex
    val effectiveWallAssetId = if (activeFloor == BuildingFloor.MAIN_1F) {
        floorConfig.wallAssetId ?: building?.roomWallAssetId
    } else floorConfig.wallAssetId
    val effectiveFloorAssetId = if (activeFloor == BuildingFloor.MAIN_1F) {
        floorConfig.floorAssetId ?: building?.roomFloorAssetId
    } else floorConfig.floorAssetId

    // Parse custom room colors safely
    val wallColor = remember(effectiveWallHex) {
        runCatching { Color(android.graphics.Color.parseColor(effectiveWallHex)) }
            .getOrDefault(IslandPalette.InteriorWall)
    }
    val floorColor = remember(effectiveFloorHex) {
        runCatching { Color(android.graphics.Color.parseColor(effectiveFloorHex)) }
            .getOrDefault(IslandPalette.InteriorFloorWood)
    }
    val floorAltColor = remember(floorColor) {
        Color(
            (floorColor.red * 0.92f).coerceIn(0f, 1f),
            (floorColor.green * 0.92f).coerceIn(0f, 1f),
            (floorColor.blue * 0.92f).coerceIn(0f, 1f),
            1f
        )
    }
    val wallPatternAsset = effectiveWallAssetId?.let { assetMap[it] }
    val floorPatternAsset = effectiveFloorAssetId?.let { assetMap[it] }

    // Residents living inside + any islanders currently visiting inside autonomously!
    val residents = remember(characters, buildingId) { characters.filter { it.homeBuildingId == buildingId } }
    val visitors = remember(characters, charPositions, buildingId, sleepingMap) {
        characters.filter { ch ->
            ch.homeBuildingId != buildingId &&
                charPositions[ch.id]?.insideBuildingId == buildingId &&
                ch.id !in sleepingMap
        }
    }
    val presentChars = remember(residents, visitors, charPositions, buildingId) {
        val stayResidents = residents.filter { ch ->
            val insideOther = charPositions[ch.id]?.insideBuildingId
            insideOther == null || insideOther == buildingId
        }
        (stayResidents + visitors).distinctBy { it.id }
    }
    val roomBeds = remember(roomItems) { roomItems.filter { isBedItem(it.name, it.assetId) } }

    // Map each bed ID inside this room to the character currently tucked into it
    val bedOccupants = remember(roomBeds, characters, residents, sleepingMap) {
        val map = mutableMapOf<String, CharacterEntity>()
        val placedIds = mutableSetOf<String>()
        val roomBedIds = roomBeds.map { it.id }.toSet()

        // 1. Characters explicitly tucked into a bed in this room
        characters.forEach { ch ->
            val targetBed = sleepingMap[ch.id]
            if (targetBed != null && targetBed in roomBedIds && targetBed !in map) {
                map[targetBed] = ch
                placedIds.add(ch.id)
            }
        }
        // 2. Residents of this house sleeping at "HOME" visually occupy free beds here
        residents.forEach { ch ->
            if (ch.id !in placedIds && sleepingMap[ch.id] == "HOME") {
                val freeBed = roomBeds.firstOrNull { it.id !in map }
                if (freeBed != null) {
                    map[freeBed.id] = ch
                    placedIds.add(ch.id)
                }
            }
        }
        map
    }
    val sleepingResidentsCount = remember(residents, bedOccupants, sleepingMap) {
        (residents.filter { it.id in sleepingMap }.map { it.id } + bedOccupants.values.map { it.id }).toSet().size
    }

    var indoorSpots by remember(activeFloorKey) {
        mutableStateOf<Map<String, Pair<Int, Int>>>(emptyMap())
    }
    LaunchedEffect(presentChars, roomItems, roomCols, roomRows, cutoutCells, wallCells) {
        val updated = indoorSpots.toMutableMap()
        var changed = false
        presentChars.forEachIndexed { i, ch ->
            val cur = updated[ch.id]
            val curBlocked = cur == null ||
                "${cur.first}_${cur.second}" in cutoutCells ||
                "${cur.first}_${cur.second}" in wallCells ||
                cur.first !in 0 until roomCols || cur.second !in 0 until roomRows
            if (curBlocked) {
                val freeSpot = (0 until roomRows).flatMap { r ->
                    (0 until roomCols).map { c -> c to r }
                }.firstOrNull { (cx, cy) ->
                    val k = "${cx}_${cy}"
                    k !in cutoutCells && k !in wallCells &&
                        roomItems.none { it.roomX == cx && it.roomY == cy } &&
                        updated.values.none { it == (cx to cy) }
                } ?: Pair(roomCols / 2, roomRows - 1)
                updated[ch.id] = freeSpot
                changed = true
            }
        }
        if (changed) indoorSpots = updated
    }
    LaunchedEffect(presentChars, reducedMotion, sleepingMap, cutoutCells, wallCells, activeFloorKey) {
        val awakePresent = presentChars.filter { it.id !in sleepingMap }
        if (awakePresent.isEmpty() || reducedMotion) return@LaunchedEffect
        while (true) {
            delay(1900L)
            val moving = awakePresent.random()
            val cur = indoorSpots[moving.id] ?: (roomCols / 2 to roomRows - 1)
            val candidates = listOf(
                (cur.first + 1) to cur.second,
                (cur.first - 1) to cur.second,
                cur.first to (cur.second + 1),
                cur.first to (cur.second - 1)
            ).filter { (nx, ny) ->
                val k = "${nx}_${ny}"
                nx in 0 until roomCols && ny in 0 until roomRows &&
                    k !in cutoutCells && k !in wallCells &&
                    roomItems.none { it.roomX == nx && it.roomY == ny }
            }
            if (candidates.isNotEmpty()) {
                val pick = candidates[Random.nextInt(candidates.size)]
                indoorSpots = indoorSpots + (moving.id to pick)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Header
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
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to island")
                }
                Icon(Icons.Rounded.Home, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        building?.customLabel ?: "House Interior",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        when {
                            isArtStudio && placedEasels.isNotEmpty() -> "Tap your Pixel Easel to play Pixel Match • Tap a tile to decorate"
                            isArtStudio && isEaselUnlocked -> "Place your Pixel Easel on a floor tile to unlock Pixel Match"
                            isArtStudio -> "Get the Pixel Easel below to unlock Pixel Match inside"
                            sleepingResidentsCount > 0 -> "$sleepingResidentsCount sleeping peacefully • Tap a bed to tuck in or wake"
                            visitors.isNotEmpty() -> "${visitors.size} visiting inside • Tap to chat or decorate"
                            isNight -> "Nighttime • Tap a bed to tuck someone in"
                            else -> "Tap a tile to decorate, bed to rest, or table for snacks"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                FilterChip(
                    selected = isExpanded,
                    onClick = { vm.toggleFloorExpand(buildingId, activeFloor) },
                    label = { Text(if (isExpanded) "10×7" else "8×6") },
                    leadingIcon = {
                        Icon(
                            if (isExpanded) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                            contentDescription = "Toggle floor size",
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("interior_expand_room_btn")
                )
            }
        }

        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Multi-Level Floor Selector Bar + Floor Plan Toggle
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(enabledFloors, key = { "fl_${it.name}" }) { fl ->
                    val selected = activeFloor == fl
                    FilterChip(
                        selected = selected,
                        onClick = {
                            activeFloor = fl
                            movingItemId = null
                            selectedBedId = null
                            selectedFurnitureId = null
                        },
                        label = { Text(fl.shortLabel) },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Rounded.Layers, null, Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier.testTag("floor_tab_${fl.name}")
                    )
                }
                if (missingFloors.isNotEmpty()) {
                    item(key = "add_floor_btn") {
                        FilterChip(
                            selected = false,
                            onClick = { showAddFloorDialog = true },
                            label = { Text("Add Floor") },
                            leadingIcon = { Icon(Icons.Rounded.Add, null, Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("interior_add_floor_btn")
                        )
                    }
                }
                item(key = "floor_plan_toggle") {
                    FilterChip(
                        selected = floorPlanMode,
                        onClick = {
                            floorPlanMode = !floorPlanMode
                            if (floorPlanMode) {
                                eraseMode = false
                                movingItemId = null
                                selectedBedId = null
                                selectedFurnitureId = null
                            }
                        },
                        label = { Text("Floor Plan") },
                        leadingIcon = { Icon(Icons.Rounded.GridView, null, Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("interior_floor_plan_toggle")
                    )
                }
                if (activeFloor != BuildingFloor.MAIN_1F) {
                    item(key = "remove_floor_btn") {
                        FilterChip(
                            selected = false,
                            onClick = { pendingRemoveFloor = activeFloor },
                            label = { Text("Remove ${activeFloor.shortLabel}") },
                            leadingIcon = { Icon(Icons.Rounded.Delete, null, Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("interior_remove_floor_btn")
                        )
                    }
                }
            }

            // Custom Floor Plan Sculpting Bar (brushes + one-tap room shapes)
            AnimatedVisibility(visible = floorPlanMode) {
                CozyCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Shape ${activeFloor.displayLabel} — tap tiles to carve cutouts or build inner walls",
                            style = MaterialTheme.typography.titleSmall
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(FloorPlanBrush.entries, key = { "fpb_${it.name}" }) { brush ->
                                FilterChip(
                                    selected = selectedPlanBrush == brush,
                                    onClick = { selectedPlanBrush = brush },
                                    label = { Text(brush.label) },
                                    modifier = Modifier.testTag("floor_plan_brush_${brush.name}")
                                )
                            }
                        }
                        Text(
                            "One-tap Floor Plan Presets",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(FloorPlanPreset.entries, key = { "fpp_${it.name}" }) { preset ->
                                FilterChip(
                                    selected = false,
                                    onClick = { vm.applyFloorPlanPreset(buildingId, activeFloor, preset, roomCols, roomRows) },
                                    label = { Text(preset.label) },
                                    modifier = Modifier.testTag("floor_plan_preset_${preset.name}")
                                )
                            }
                        }
                    }
                }
            }
            // Art Studio Easel Progression Guide (Buy Easel -> Place Inside -> Play Pixel Match)
            if (isArtStudio && (!isEaselUnlocked || placedEasels.isEmpty())) {
                CozyCard(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier.testTag("art_studio_easel_guide_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PixelSpriteImage(
                            asset = assetMap[PIXEL_EASEL_ASSET_ID]
                                ?: StarterAssets.starterAssets.firstOrNull { it.id == PIXEL_EASEL_ASSET_ID },
                            contentDescription = "Pixel Easel",
                            showCheckerboard = true,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                if (!isEaselUnlocked) "Add a Pixel Easel" else "Place Your Pixel Easel",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                if (!isEaselUnlocked) {
                                    "Buy the easel (${easelShopItem.price} Shells) and place it inside to play Pixel Match!"
                                } else {
                                    "Select Pixel Easel and tap any empty floor tile to set it up."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        if (!isEaselUnlocked) {
                            Button(
                                onClick = { vm.buyShopItem(easelShopItem) },
                                modifier = Modifier.testTag("art_studio_buy_easel_btn")
                            ) {
                                Text("${easelShopItem.price} 🐚")
                            }
                        } else {
                            Button(
                                onClick = {
                                    eraseMode = false
                                    floorPlanMode = false
                                    selectedFurnitureCat = null
                                    furnitureSectionExpanded = true
                                    selectedAssetId = PIXEL_EASEL_ASSET_ID
                                },
                                modifier = Modifier.testTag("art_studio_select_easel_btn")
                            ) {
                                Text("Select")
                            }
                        }
                    }
                }
            }

            // Cozy Interior Room Grid with custom wallpaper, floor pattern & walking residents
            Surface(
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(3.dp, IslandPalette.InteriorWallTrim),
                color = wallColor
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    // Wall strip with optional custom pixel-art wallpaper tiles + cozy windows
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .padding(bottom = 6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(wallColor)
                    ) {
                        if (wallPatternAsset != null) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                repeat(roomCols) {
                                    PixelSpriteImage(
                                        asset = wallPatternAsset,
                                        contentDescription = null,
                                        modifier = Modifier.weight(1f).fillMaxSize()
                                    )
                                }
                            }
                        }
                        val floorPosters = remember(islandExtras.wallPosters, activeFloorKey) {
                            islandExtras.wallPosters.filter { it.floorStorageKey == activeFloorKey }.associateBy { it.slotIndex }
                        }
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(3) { slotIdx ->
                                val poster = floorPosters[slotIdx]
                                val card = poster?.let { p -> islandExtras.postcards.firstOrNull { it.id == p.postcardId } }
                                val posterBmp = remember(card?.id, card?.fileName) {
                                    if (card != null) {
                                        val file = IslandExtrasStore.postcardFile(context.filesDir, card.fileName)
                                        PixelBitmapUtils.decodeFileSafely(file, maxDim = 512)
                                    } else null
                                }
                                Box(
                                    Modifier
                                        .size(width = 48.dp, height = 22.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (posterBmp != null) Color(0xFFFFF8E1) else if (isNight) Color(0xFF283A63) else Color(0xFF9CE0E8))
                                        .border(2.dp, if (posterBmp != null) SunlitGold else IslandPalette.InteriorWallTrim, RoundedCornerShape(3.dp))
                                        .clickable { editingPosterSlot = slotIdx }
                                        .testTag("wall_poster_slot_$slotIdx"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (posterBmp != null) {
                                        Image(
                                            bitmap = posterBmp.asImageBitmap(),
                                            contentDescription = card?.caption ?: "Framed postcard",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().padding(1.dp)
                                        )
                                    } else if (isNight) {
                                        Box(
                                            Modifier
                                                .align(Alignment.CenterEnd)
                                                .padding(end = 6.dp, bottom = 4.dp)
                                                .size(5.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(Color(0xFFFFE082))
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Floor grid
                    Box {
                        Column {
                            for (r in 0 until roomRows) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    for (c in 0 until roomCols) {
                                        val cellKey = "${c}_${r}"
                                        val isCutout = cellKey in cutoutCells
                                        val isWallCell = cellKey in wallCells
                                        val isDoorCell = c == roomCols / 2 && r == roomRows - 1
                                        val itemHere = if (!isCutout && !isWallCell) roomItems.firstOrNull { it.roomX == c && it.roomY == r } else null
                                        val isBedHere = itemHere != null && isBedItem(itemHere.name, itemHere.assetId)
                                        val isEaselHere = isArtStudio && itemHere != null && isEaselItem(itemHere.assetId)
                                        val isInteractiveSeatOrTable = itemHere != null && (isSeatItem(itemHere.name, itemHere.assetId) || isTableItem(itemHere.name, itemHere.assetId))
                                        val bedOccupant = if (itemHere != null && isBedHere) bedOccupants[itemHere.id] else null
                                        val occupiedCharIds = bedOccupants.values.map { it.id }.toSet()
                                        val residentHere = if (!isCutout && !isWallCell) presentChars.firstOrNull {
                                            it.id !in occupiedCharIds && indoorSpots[it.id] == (c to r)
                                        } else null
                                        val isResidentAsleep = residentHere != null && residentHere.id in sleepingMap
                                        val isSelectedForMove = itemHere != null && itemHere.id == movingItemId
                                        val isSelectedBed = itemHere != null && itemHere.id == selectedBedId
                                        val isSelectedFurn = itemHere != null && itemHere.id == selectedFurnitureId
                                        val isSelectedEasel = itemHere != null && itemHere.id == selectedEaselId
                                        val cellBg = when {
                                            isCutout -> if (floorPlanMode) Color.Black.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                            isWallCell -> IslandPalette.InteriorWallTrim.copy(alpha = 0.88f)
                                            (r + c) % 2 == 0 -> floorColor
                                            else -> floorAltColor
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .background(cellBg)
                                                .border(
                                                    width = when {
                                                        isSelectedForMove || isSelectedBed || isSelectedFurn || isSelectedEasel -> 2.5.dp
                                                        isWallCell -> 1.5.dp
                                                        isCutout && floorPlanMode -> 1.dp
                                                        isCutout -> 0.dp
                                                        else -> 0.5.dp
                                                    },
                                                    color = when {
                                                        isSelectedForMove -> SunlitGold
                                                        isSelectedBed || isSelectedFurn || isSelectedEasel -> MaterialTheme.colorScheme.primary
                                                        isWallCell -> Color.Black.copy(alpha = 0.35f)
                                                        isCutout && floorPlanMode -> MaterialTheme.colorScheme.outline
                                                        isCutout -> Color.Transparent
                                                        else -> Color(0xFF8B5A3C).copy(alpha = 0.25f)
                                                    }
                                                )
                                                .clickable {
                                                    when {
                                                        floorPlanMode -> {
                                                            vm.setFloorPlanCell(buildingId, activeFloor, c, r, selectedPlanBrush, roomCols, roomRows)
                                                        }
                                                        isCutout -> {
                                                            vm.emitToast("Open cutout — turn on Floor Plan to reshape!")
                                                        }
                                                        isWallCell -> {
                                                            vm.emitToast("Inner wall — turn on Floor Plan to edit!")
                                                        }
                                                        eraseMode -> {
                                                            if (itemHere != null) {
                                                                if (selectedBedId == itemHere.id) selectedBedId = null
                                                                if (selectedFurnitureId == itemHere.id) selectedFurnitureId = null
                                                                if (selectedEaselId == itemHere.id) selectedEaselId = null
                                                                vm.removeInteriorFurniture(itemHere.id)
                                                            }
                                                        }
                                                        movingItemId != null -> {
                                                            if (itemHere == null) {
                                                                vm.moveInteriorFurniture(movingItemId!!, c, r)
                                                                movingItemId = null
                                                            } else if (itemHere.id == movingItemId) {
                                                                movingItemId = null
                                                            } else {
                                                                movingItemId = itemHere.id
                                                            }
                                                        }
                                                        isEaselHere && itemHere != null -> {
                                                            selectedBedId = null
                                                            selectedFurnitureId = null
                                                            selectedEaselId = if (selectedEaselId == itemHere.id) null else itemHere.id
                                                        }
                                                        isBedHere && itemHere != null -> {
                                                            selectedFurnitureId = null
                                                            selectedEaselId = null
                                                            selectedBedId = if (selectedBedId == itemHere.id) null else itemHere.id
                                                        }
                                                        isInteractiveSeatOrTable && itemHere != null -> {
                                                            selectedBedId = null
                                                            selectedEaselId = null
                                                            selectedFurnitureId = if (selectedFurnitureId == itemHere.id) null else itemHere.id
                                                        }
                                                        residentHere != null -> {
                                                            if (isResidentAsleep) {
                                                                vm.wakeCharacter(residentHere.id)
                                                            } else {
                                                                val line = vm.talkToCharacter(residentHere)
                                                                vm.emitToast("${residentHere.name}: “$line”")
                                                            }
                                                        }
                                                        itemHere != null -> {
                                                            selectedBedId = null
                                                            selectedFurnitureId = null
                                                            selectedEaselId = null
                                                            movingItemId = itemHere.id
                                                            vm.emitToast("Tap an empty floor tile to move '${itemHere.name}'!")
                                                        }
                                                        else -> {
                                                            selectedBedId = null
                                                            selectedFurnitureId = null
                                                            selectedEaselId = null
                                                            assetMap[selectedAssetId]?.let {
                                                                vm.placeInteriorFurniture(activeFloorKey, it, c, r)
                                                            }
                                                        }
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isWallCell) {
                                                // Top bevel cap so interior walls read cleanly like cozy room dividers
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(3.dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(wallColor)
                                                        .border(1.dp, IslandPalette.InteriorWallTrim, RoundedCornerShape(3.dp))
                                                )
                                            } else if (!isCutout && floorPatternAsset != null) {
                                                PixelSpriteImage(
                                                    asset = floorPatternAsset,
                                                    contentDescription = null,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            if (isDoorCell && !isCutout && !isWallCell && itemHere == null && residentHere == null) {
                                                // Subtle welcome mat marker at the room doorway
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomCenter)
                                                        .fillMaxWidth(0.7f)
                                                        .height(6.dp)
                                                        .padding(bottom = 2.dp)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(IslandPalette.InteriorWallTrim.copy(alpha = 0.55f))
                                                )
                                            }
                                            if (itemHere != null) {
                                                PixelSpriteImage(
                                                    asset = assetMap[itemHere.assetId],
                                                    contentDescription = itemHere.name,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(2.dp)
                                                )
                                            }
                                            if (bedOccupant != null) {
                                                // Tucked in sleeper + cozy blanket strip + Zzz badge
                                                Box(
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    LayeredCharacterSprite(
                                                        baseSprite = assetMap[bedOccupant.spriteAssetId],
                                                        hairOverlay = bedOccupant.hairAssetId?.let { assetMap[it] },
                                                        outfitOverlay = bedOccupant.outfitAssetId?.let { assetMap[it] },
                                                        accessoryOverlay = bedOccupant.accessoryAssetId?.let { assetMap[it] },
                                                        contentDescription = "${bedOccupant.name} sleeping in bed",
                                                        modifier = Modifier
                                                            .size(26.dp)
                                                            .graphicsLayer { rotationZ = -90f; translationY = -4f }
                                                    )
                                                    // Cozy blanket tucked across the bed
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.BottomCenter)
                                                            .fillMaxWidth(0.76f)
                                                            .height(14.dp)
                                                            .padding(bottom = 3.dp)
                                                            .clip(RoundedCornerShape(3.dp))
                                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f))
                                                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                                                    )
                                                    Surface(
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(1.dp),
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = Color(0xFF1F2B4D).copy(alpha = 0.9f)
                                                    ) {
                                                        Text(
                                                            "Zzz",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                                                            color = Color(0xFFFFE082),
                                                            modifier = Modifier.padding(horizontal = 2.dp)
                                                        )
                                                    }
                                                }
                                            } else if (residentHere != null) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    if (isResidentAsleep) {
                                                        Surface(
                                                            shape = RoundedCornerShape(4.dp),
                                                            color = Color(0xFF1F2B4D).copy(alpha = 0.9f)
                                                        ) {
                                                            Text(
                                                                "Zzz",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                                                                color = Color(0xFFFFE082),
                                                                modifier = Modifier.padding(horizontal = 3.dp)
                                                            )
                                                        }
                                                    }
                                                    LayeredCharacterSprite(
                                                        baseSprite = assetMap[residentHere.spriteAssetId],
                                                        hairOverlay = residentHere.hairAssetId?.let { assetMap[it] },
                                                        outfitOverlay = residentHere.outfitAssetId?.let { assetMap[it] },
                                                        accessoryOverlay = residentHere.accessoryAssetId?.let { assetMap[it] },
                                                        contentDescription = "${residentHere.name} inside home",
                                                        modifier = Modifier
                                                            .size(30.dp)
                                                            .graphicsLayer {
                                                                if (isResidentAsleep) rotationZ = -90f
                                                            }
                                                    )
                                                    val isVisitor = residentHere.homeBuildingId != buildingId
                                                    Text(
                                                        text = if (isVisitor) "${residentHere.name} (Visit)" else residentHere.name,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                                        maxLines = 1,
                                                        color = if (isVisitor) MaterialTheme.colorScheme.primary else Color.Black
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (isNight && !highContrast) {
                            Box(
                                Modifier
                                    .matchParentSize()
                                    .background(Color(0xFF182447).copy(alpha = 0.24f))
                            )
                        }
                    }
                }
            }

            // Functional Pixel Easel Action Card (Art Studio only)
            val selectedEasel = if (isArtStudio) {
                placedEasels.firstOrNull { it.id == selectedEaselId }
            } else null
            if (selectedEasel != null && movingItemId == null) {
                CozyCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PixelSpriteImage(
                                asset = assetMap[selectedEasel.assetId],
                                contentDescription = selectedEasel.name,
                                showCheckerboard = true,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(selectedEasel.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Pixel Match challenges, photo uploads, folders & Free Draw.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Button(
                            onClick = {
                                if (canOpenPixelMatchFromEasel(
                                        buildingAssetId = building?.assetId,
                                        itemAssetId = selectedEasel.assetId,
                                        isArtStudioUnlocked = isArtStudioUnlocked,
                                        isEaselUnlocked = isEaselUnlocked,
                                        isSandbox = isSandbox
                                    )
                                ) {
                                    showPixelMatch = true
                                } else {
                                    vm.emitToast("Unlock the Art Studio and Pixel Easel first!")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("interior_easel_play_btn")
                        ) {
                            Icon(Icons.Rounded.Palette, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Play Pixel Match")
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = {
                                movingItemId = selectedEasel.id
                                selectedEaselId = null
                                vm.emitToast("Tap an empty floor tile to move '${selectedEasel.name}'!")
                            }) { Text("Move") }
                            TextButton(onClick = {
                                vm.removeInteriorFurniture(selectedEasel.id)
                                selectedEaselId = null
                            }) { Text("Remove") }
                            TextButton(onClick = { selectedEaselId = null }) { Text("Close") }
                        }
                    }
                }
            }

            // Functional Bed Action Card
            val selectedBed = roomItems.firstOrNull { it.id == selectedBedId && isBedItem(it.name, it.assetId) }
            if (selectedBed != null && movingItemId == null) {
                val occupant = bedOccupants[selectedBed.id]
                val awakeCandidates = remember(residents, characters, sleepingMap) {
                    val awakeRes = residents.filter { it.id !in sleepingMap }
                    if (awakeRes.isNotEmpty()) awakeRes else characters.filter { it.id !in sleepingMap }
                }
                CozyCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Bedtime, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(selectedBed.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (occupant != null) "${occupant.name} is sleeping peacefully."
                                    else if (awakeCandidates.isNotEmpty()) "Tap someone to tuck them into bed."
                                    else "Everyone is already asleep!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        if (occupant != null) {
                            Button(
                                onClick = { vm.wakeCharacter(occupant.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("interior_bed_wake_btn")
                            ) {
                                Icon(Icons.Rounded.WbSunny, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Wake ${occupant.name}")
                            }
                        } else if (awakeCandidates.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(awakeCandidates, key = { "tuck_${it.id}" }) { ch ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { vm.tuckInCharacter(ch.id, selectedBed.id, selectedBed.name) },
                                        label = { Text("Tuck in ${ch.name}") },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Bedtime, null, Modifier.size(16.dp))
                                        },
                                        modifier = Modifier.testTag("interior_bed_tuck_${ch.id}")
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = {
                                movingItemId = selectedBed.id
                                selectedBedId = null
                                vm.emitToast("Tap an empty floor tile to move '${selectedBed.name}'!")
                            }) { Text("Move") }
                            TextButton(onClick = {
                                vm.removeInteriorFurniture(selectedBed.id)
                                selectedBedId = null
                            }) { Text("Remove") }
                            TextButton(onClick = { selectedBedId = null }) { Text("Close") }
                        }
                    }
                }
            }

            // Interactive Chair / Table Action Card
            val selectedFurn = roomItems.firstOrNull {
                it.id == selectedFurnitureId && (isSeatItem(it.name, it.assetId) || isTableItem(it.name, it.assetId))
            }
            if (selectedFurn != null && movingItemId == null) {
                val isTable = isTableItem(selectedFurn.name, selectedFurn.assetId)
                CozyCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.LocalCafe, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(selectedFurn.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (isTable) "Share a cozy meal or tea here to cheer up villagers."
                                    else "Invite villagers to sit and relax for a moment.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                        Button(
                            onClick = {
                                vm.shareCafeMeal(selectedFurn.name)
                                selectedFurnitureId = null
                            },
                            modifier = Modifier.fillMaxWidth().testTag("interior_furn_interact_btn")
                        ) {
                            Icon(Icons.Rounded.LocalCafe, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isTable) "Share Cafe Meal" else "Sit & Relax")
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = {
                                movingItemId = selectedFurn.id
                                selectedFurnitureId = null
                                vm.emitToast("Tap an empty floor tile to move '${selectedFurn.name}'!")
                            }) { Text("Move") }
                            TextButton(onClick = {
                                vm.removeInteriorFurniture(selectedFurn.id)
                                selectedFurnitureId = null
                            }) { Text("Remove") }
                            TextButton(onClick = { selectedFurnitureId = null }) { Text("Close") }
                        }
                    }
                }
            }

            // Selected item action bar (Move or Remove without accidental delete)
            val movingItem = roomItems.firstOrNull { it.id == movingItemId }
            if (movingItem != null) {
                CozyCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.OpenWith, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text(
                            "Moving ${movingItem.name} — tap an empty tile",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            vm.removeInteriorFurniture(movingItem.id)
                            movingItemId = null
                        }) { Text("Remove") }
                        TextButton(onClick = { movingItemId = null }) { Text("Done") }
                    }
                }
            }

            // Furniture & Decor Picker (collapsible + grouped category dropdown)
            val interiorCategories = remember {
                listOf(
                    AssetCategory.FURNITURE,
                    AssetCategory.DECORATION,
                    AssetCategory.PLANT,
                    AssetCategory.PET
                )
            }
            val furnitureCounts = remember(furnitureAssets) {
                furnitureAssets.groupingBy { it.category }.eachCount()
            }
            val filteredFurniture = remember(furnitureAssets, selectedFurnitureCat) {
                if (selectedFurnitureCat == null) furnitureAssets
                else furnitureAssets.filter { it.category == selectedFurnitureCat }
            }
            val activeFurnitureName = remember(furnitureAssets, selectedAssetId, eraseMode) {
                if (eraseMode) "Remove mode active"
                else furnitureAssets.firstOrNull { it.id == selectedAssetId }?.let { "Selected: ${it.name}" } ?: "Tap to choose an item"
            }

            CollapsibleAssetSection(
                title = "Furniture & Decor",
                subtitle = activeFurnitureName,
                count = filteredFurniture.size,
                expanded = furnitureSectionExpanded,
                onToggle = { furnitureSectionExpanded = !furnitureSectionExpanded },
                headerTestTag = "interior_furniture_section_header",
                trailingAction = {
                    FilterChip(
                        selected = eraseMode,
                        onClick = { eraseMode = !eraseMode },
                        label = { Text(if (eraseMode) "Removing" else "Remove") },
                        leadingIcon = { Icon(Icons.Rounded.Delete, null, Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("interior_remove_toggle_btn")
                    )
                }
            ) {
                AssetCategoryDropdown(
                    selectedCategory = selectedFurnitureCat,
                    categories = interiorCategories,
                    counts = furnitureCounts,
                    onSelect = { selectedFurnitureCat = it },
                    prefix = "Category:",
                    buttonTestTag = "interior_furniture_category_dropdown",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    items(filteredFurniture, key = { it.id }) { asset ->
                        AssetThumbnailTile(
                            asset = asset,
                            selected = !eraseMode && selectedAssetId == asset.id,
                            onClick = {
                                eraseMode = false
                                selectedAssetId = asset.id
                            },
                            thumbnailSizeDp = 36,
                            widthDp = 74,
                            modifier = Modifier.testTag("interior_furn_asset_${asset.id}")
                        )
                    }
                }
            }

            // Wallpaper & Floor Customizer (collapsible section with presets + custom Pixel Art patterns)
            val patternCandidates = remember(assets) {
                assets.filter { it.category in listOf(AssetCategory.ENVIRONMENT, AssetCategory.DECORATION) || !it.isStarter }
            }
            CollapsibleAssetSection(
                title = "Wall & Floor Style",
                subtitle = "Colors, textures & custom pixel patterns",
                expanded = styleSectionExpanded,
                onToggle = { styleSectionExpanded = !styleSectionExpanded },
                headerTestTag = "interior_style_section_header",
                trailingAction = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(16.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(runCatching { Color(android.graphics.Color.parseColor(effectiveWallHex)) }.getOrDefault(Color.Gray))
                                .border(1.dp, Color.Black.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                        )
                        Box(
                            Modifier
                                .size(16.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(runCatching { Color(android.graphics.Color.parseColor(effectiveFloorHex)) }.getOrDefault(Color.Gray))
                                .border(1.dp, Color.Black.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                        )
                    }
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(selected = styleTab == 0, onClick = { styleTab = 0 }, label = { Text("Wall") })
                    FilterChip(selected = styleTab == 1, onClick = { styleTab = 1 }, label = { Text("Floor") })
                    Spacer(Modifier.weight(1f))
                    if (patternCandidates.isNotEmpty()) {
                        TextButton(
                            onClick = { showPatternRow = !showPatternRow },
                            modifier = Modifier.testTag("interior_toggle_patterns_btn")
                        ) {
                            Text(if (showPatternRow) "Hide Patterns" else "Patterns (${patternCandidates.size})")
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                val presets = if (styleTab == 0) RoomStylePresets.walls else RoomStylePresets.floors
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presets, key = { "${styleTab}_${it.id}" }) { preset ->
                        val activeHex = if (styleTab == 0) effectiveWallHex else effectiveFloorHex
                        val activeAsset = if (styleTab == 0) effectiveWallAssetId else effectiveFloorAssetId
                        val isSelected = activeAsset == null && activeHex.equals(preset.hex, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (styleTab == 0) {
                                    vm.updateFloorStyle(buildingId, activeFloor, wallHex = preset.hex, clearWallAsset = true)
                                } else {
                                    vm.updateFloorStyle(buildingId, activeFloor, floorHex = preset.hex, clearFloorAsset = true)
                                }
                            },
                            label = { Text(preset.label) },
                            leadingIcon = {
                                Box(
                                    Modifier
                                        .size(16.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(runCatching { Color(android.graphics.Color.parseColor(preset.hex)) }.getOrDefault(Color.Gray))
                                        .border(1.dp, Color.Black.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                )
                            }
                        )
                    }
                }
                if (patternCandidates.isNotEmpty() && showPatternRow) {
                    Spacer(Modifier.height(8.dp))
                    Text("Or tile a Pixel Art pattern:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(patternCandidates, key = { "pat_${styleTab}_${it.id}" }) { pat ->
                            val isSelected = (if (styleTab == 0) effectiveWallAssetId else effectiveFloorAssetId) == pat.id
                            AssetThumbnailTile(
                                asset = pat,
                                selected = isSelected,
                                onClick = {
                                    if (styleTab == 0) vm.updateFloorStyle(buildingId, activeFloor, wallAssetId = pat.id)
                                    else vm.updateFloorStyle(buildingId, activeFloor, floorAssetId = pat.id)
                                },
                                thumbnailSizeDp = 30,
                                widthDp = 68
                            )
                        }
                    }
                }
            }

            // Household Residents Manager
            CozyCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.PersonAdd, null, tint = MaterialTheme.colorScheme.primary)
                    Text("Household Residents", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Tap any islander to move them into or out of this home.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(characters, key = { it.id }) { ch ->
                        val livesHere = ch.homeBuildingId == buildingId
                        FilterChip(
                            selected = livesHere,
                            onClick = {
                                vm.moveCharacterToHouse(ch.id, if (livesHere) null else buildingId)
                            },
                            label = { Text(ch.name) },
                            leadingIcon = {
                                LayeredCharacterSprite(
                                    baseSprite = assetMap[ch.spriteAssetId],
                                    hairOverlay = ch.hairAssetId?.let { assetMap[it] },
                                    outfitOverlay = ch.outfitAssetId?.let { assetMap[it] },
                                    accessoryOverlay = ch.accessoryAssetId?.let { assetMap[it] },
                                    contentDescription = ch.name,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    // Add Floor Picker Dialog (Free add!)
    if (showAddFloorDialog) {
        AlertDialog(
            onDismissRequest = { showAddFloorDialog = false },
            title = { Text("Add a Building Floor") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Pick a new level to decorate for free—each floor has its own wallpaper, floor pattern, and floor plan!",
                        style = MaterialTheme.typography.bodySmall
                    )
                    missingFloors.forEach { fl ->
                        Button(
                            onClick = {
                                vm.addBuildingFloor(buildingId, fl)
                                activeFloor = fl
                                showAddFloorDialog = false
                            },
                            modifier = Modifier.fillMaxWidth().testTag("add_floor_option_${fl.name}")
                        ) {
                            Icon(Icons.Rounded.Layers, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(fl.displayLabel)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddFloorDialog = false }) { Text("Close") }
            }
        )
    }

    // Confirm Remove Floor Dialog
    val removingFloor = pendingRemoveFloor
    if (removingFloor != null) {
        AlertDialog(
            onDismissRequest = { pendingRemoveFloor = null },
            title = { Text("Remove ${removingFloor.displayLabel}?") },
            text = {
                Text(
                    "Any furniture placed on ${removingFloor.displayLabel} will be cleared. Your 1F main room stays untouched.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.removeBuildingFloor(buildingId, removingFloor)
                        activeFloor = BuildingFloor.MAIN_1F
                        pendingRemoveFloor = null
                    },
                    modifier = Modifier.testTag("confirm_remove_floor_btn")
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoveFloor = null }) { Text("Cancel") }
            }
        )
    }

    // Wall Poster / Framed Postcard Slot Picker
    val pSlot = editingPosterSlot
    if (pSlot != null) {
        val currentPoster = islandExtras.wallPosters.firstOrNull {
            it.floorStorageKey == activeFloorKey && it.slotIndex == pSlot
        }
        AlertDialog(
            onDismissRequest = { editingPosterSlot = null },
            title = { Text("Wall Frame #${pSlot + 1} 🖼️") },
            text = {
                if (islandExtras.postcards.isEmpty()) {
                    Text(
                        "Save a postcard to your Island Photo Album first (camera button on the Island screen), then tap any wall frame to hang it here!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        islandExtras.postcards.forEach { card ->
                            val file = IslandExtrasStore.postcardFile(context.filesDir, card.fileName)
                            val bmp = remember(card.id, card.fileName) {
                                PixelBitmapUtils.decodeFileSafely(file, maxDim = 512)
                            }
                            Surface(
                                onClick = {
                                    vm.hangPostcardPoster(buildingId, activeFloor, card.id, pSlot)
                                    editingPosterSlot = null
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (currentPoster?.postcardId == card.id) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth().testTag("pick_poster_${card.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = card.caption,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(width = 56.dp, height = 38.dp).clip(RoundedCornerShape(6.dp))
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(card.caption, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${card.season} • ${card.lighting}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (currentPoster != null) {
                    TextButton(onClick = {
                        vm.removeWallPoster(currentPoster.id)
                        editingPosterSlot = null
                    }) { Text("Take Down") }
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPosterSlot = null }) { Text("Close") }
            }
        )
    }
}
