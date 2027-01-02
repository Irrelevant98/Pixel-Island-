package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ChipLibraryState
import com.example.audio.ChipSfxSlot
import com.example.audio.ChipTrack
import com.example.audio.ChipTrackStore
import com.example.audio.PixelSoundEngine
import com.example.data.local.CharacterEntity
import com.example.data.local.CustomSelfCareActivityEntity
import com.example.data.local.GameSettingsEntity
import com.example.data.local.HouseInteriorItemEntity
import com.example.data.local.IslandExtrasState
import com.example.data.local.IslandExtrasStore
import com.example.data.local.IslandTileEntity
import com.example.data.local.LifeEventEntity
import com.example.data.local.PaletteColorEntity
import com.example.data.local.PixelIslandDatabase
import com.example.data.local.PlacedObjectEntity
import com.example.data.local.RelationshipEntity
import com.example.data.local.SelfCareCategoryConfigEntity
import com.example.data.local.SelfCareLogEntity
import com.example.data.model.AnimationCategory
import com.example.data.model.AnimationFrame
import com.example.data.model.AnimationProject
import com.example.data.model.AssetCategory
import com.example.data.model.BeachShell
import com.example.data.model.BuildingFloor
import com.example.data.model.BuildingFloorsState
import com.example.data.model.CozyGift
import com.example.data.model.DailyTasksCatalog
import com.example.data.model.DayLightingMode
import com.example.data.model.FloorConfig
import com.example.data.model.FloorPlanBrush
import com.example.data.model.FloorPlanPreset
import com.example.data.model.GameMode
import com.example.data.model.IslandCharacterState
import com.example.data.model.IslandShapePreset
import com.example.data.model.IslandSizePreset
import com.example.data.model.PetWanderState
import com.example.data.model.PixelAsset
import com.example.data.model.PixelLayer
import com.example.data.model.RelationshipStatus
import com.example.data.model.SavedPostcard
import com.example.data.model.SelfCareCategoryId
import com.example.data.model.ShopItem
import com.example.data.model.TerraformBrush
import com.example.data.model.TileType
import com.example.data.model.isBedItem
import com.example.data.local.IslandSlotSnapshot
import com.example.data.local.IslandSlotStore
import com.example.data.model.CozyRecipe
import com.example.data.model.CropType
import com.example.data.model.FishCatchResult
import com.example.data.model.FishSpecies
import com.example.data.model.GardenPlot
import com.example.data.model.PantryLabels
import com.example.data.local.PixelMatchStore
import com.example.data.model.MatchDifficulty
import com.example.data.model.PixelMatchChallenge
import com.example.data.model.PixelMatchCollectionState
import com.example.data.model.PixelMatchReward
import com.example.data.model.PixelMatchRewardCatalog
import com.example.data.model.PixelMatchScore
import com.example.data.model.VillagerJob
import com.example.data.model.WallPoster
import com.example.data.repository.PixelIslandRepository
import com.example.data.seed.StarterAssets
import com.example.graphics.PixelBitmapUtils
import com.example.simulation.CozyActivitiesEngine
import com.example.simulation.LifeSimulationEngine
import com.example.simulation.PixelMatchEngine
import com.example.simulation.TerraformEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

class PixelIslandViewModel(application: Application) : AndroidViewModel(application) {

    private val db = PixelIslandDatabase.getInstance(application)
    val repo = PixelIslandRepository(db)
    val sound = PixelSoundEngine(viewModelScope)

    val settings: StateFlow<GameSettingsEntity> = repo.settings.stateIn(
        viewModelScope, SharingStarted.Eagerly, GameSettingsEntity()
    )
    val assets: StateFlow<List<PixelAsset>> = repo.assets.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val animations: StateFlow<List<AnimationProject>> = repo.animations.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val characters: StateFlow<List<CharacterEntity>> = repo.characters.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val relationships: StateFlow<List<RelationshipEntity>> = repo.relationships.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val lifeEvents: StateFlow<List<LifeEventEntity>> = repo.lifeEvents.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val tiles: StateFlow<List<IslandTileEntity>> = repo.tiles.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val placedObjects: StateFlow<List<PlacedObjectEntity>> = repo.placedObjects.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val interiors: StateFlow<List<HouseInteriorItemEntity>> = repo.interiors.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val selfCareLogs: StateFlow<List<SelfCareLogEntity>> = repo.selfCareLogs.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val selfCareConfigs: StateFlow<List<SelfCareCategoryConfigEntity>> = repo.selfCareConfigs.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val customSelfCareActivities: StateFlow<List<CustomSelfCareActivityEntity>> = repo.customSelfCareActivities.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val unlockedItems: StateFlow<Set<String>> = repo.unlockedItems.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptySet()
    )
    val palette: StateFlow<List<PaletteColorEntity>> = repo.palette.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _charPositions = MutableStateFlow<Map<String, IslandCharacterState>>(emptyMap())
    val charPositions: StateFlow<Map<String, IslandCharacterState>> = _charPositions.asStateFlow()

    private val _petBubbles = MutableStateFlow<Map<String, Long>>(emptyMap())
    val petBubbles: StateFlow<Map<String, Long>> = _petBubbles.asStateFlow()

    private val _sleepingMap = MutableStateFlow<Map<String, String>>(emptyMap())
    val sleepingMap: StateFlow<Map<String, String>> = _sleepingMap.asStateFlow()

    private val autoSleptIds = mutableSetOf<String>()
    private val manuallyWokenThisNight = mutableSetOf<String>()
    private var wasNightMode: Boolean? = null

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage = _toastMessage.asSharedFlow()

    // Track current editor focus when jumping between tabs
    private val _activePixelAssetId = MutableStateFlow<String?>(null)
    val activePixelAssetId: StateFlow<String?> = _activePixelAssetId.asStateFlow()

    private val _activeAnimationId = MutableStateFlow<String?>(null)
    val activeAnimationId: StateFlow<String?> = _activeAnimationId.asStateFlow()

    private val _activeHouseId = MutableStateFlow<String?>(null)
    val activeHouseId: StateFlow<String?> = _activeHouseId.asStateFlow()

    private val _chipLibrary = MutableStateFlow(ChipLibraryState())
    val chipLibrary: StateFlow<ChipLibraryState> = _chipLibrary.asStateFlow()

    private val _islandExtras = MutableStateFlow(IslandExtrasState())
    val islandExtras: StateFlow<IslandExtrasState> = _islandExtras.asStateFlow()

    private val _pixelMatchState = MutableStateFlow(PixelMatchCollectionState())
    val pixelMatchState: StateFlow<PixelMatchCollectionState> = _pixelMatchState.asStateFlow()

    private val _petPositions = MutableStateFlow<Map<String, PetWanderState>>(emptyMap())
    val petPositions: StateFlow<Map<String, PetWanderState>> = _petPositions.asStateFlow()

    private val _beachShells = MutableStateFlow<List<BeachShell>>(emptyList())
    val beachShells: StateFlow<List<BeachShell>> = _beachShells.asStateFlow()

    private val _isIndoorMusicContext = MutableStateFlow(false)

    private val _isIslandEditing = MutableStateFlow(false)
    val isIslandEditing: StateFlow<Boolean> = _isIslandEditing.asStateFlow()

    data class TerraformSnapshot(
        val tiles: List<IslandTileEntity>,
        val objects: List<PlacedObjectEntity>,
        val tileElevations: Map<String, Int>,
        val bridgeTiles: Set<String>,
        val stairTiles: Set<String>,
        val width: Int,
        val height: Int,
        val description: String
    )

    private val terraformUndoStack = ArrayDeque<TerraformSnapshot>()
    private val terraformRedoStack = ArrayDeque<TerraformSnapshot>()
    private var activeStrokeCaptured = false
    private val _canUndoTerraform = MutableStateFlow(false)
    val canUndoTerraform: StateFlow<Boolean> = _canUndoTerraform.asStateFlow()

    private val _undoTerraformCount = MutableStateFlow(0)
    val undoTerraformCount: StateFlow<Int> = _undoTerraformCount.asStateFlow()

    private val _canRedoTerraform = MutableStateFlow(false)
    val canRedoTerraform: StateFlow<Boolean> = _canRedoTerraform.asStateFlow()

    private val _redoTerraformCount = MutableStateFlow(0)
    val redoTerraformCount: StateFlow<Int> = _redoTerraformCount.asStateFlow()

    private val _followingCharacterId = MutableStateFlow<String?>(null)
    val followingCharacterId: StateFlow<String?> = _followingCharacterId.asStateFlow()

    fun followCharacter(characterId: String?) {
        _followingCharacterId.value = characterId
        if (characterId != null) {
            val name = characters.value.firstOrNull { it.id == characterId }?.name ?: "villager"
            sound.playPop()
            emitToast("Following $name! Drag the map anytime to stop.")
        }
    }

    fun setIslandEditingMode(editing: Boolean) {
        _isIslandEditing.value = editing
        if (editing) _followingCharacterId.value = null
    }

    private fun captureCurrentTerraformSnapshot(description: String): TerraformSnapshot? {
        val currentTiles = tiles.value
        if (currentTiles.isEmpty()) return null
        val s = settings.value
        val ext = _islandExtras.value
        return TerraformSnapshot(
            tiles = currentTiles.toList(),
            objects = placedObjects.value.toList(),
            tileElevations = ext.tileElevations.toMap(),
            bridgeTiles = ext.bridgeTiles.toSet(),
            stairTiles = ext.stairTiles.toSet(),
            width = s.islandWidth,
            height = s.islandHeight,
            description = description
        )
    }

    private fun syncTerraformStackCounts() {
        _canUndoTerraform.value = terraformUndoStack.isNotEmpty()
        _undoTerraformCount.value = terraformUndoStack.size
        _canRedoTerraform.value = terraformRedoStack.isNotEmpty()
        _redoTerraformCount.value = terraformRedoStack.size
    }

    private fun pushTerraformSnapshot(description: String, clearRedo: Boolean = true) {
        val snap = captureCurrentTerraformSnapshot(description) ?: return
        if (terraformUndoStack.size >= 25) {
            terraformUndoStack.removeFirst()
        }
        terraformUndoStack.addLast(snap)
        if (clearRedo) terraformRedoStack.clear()
        syncTerraformStackCounts()
    }

    fun beginTerraformStroke(description: String) {
        activeStrokeCaptured = false
        val snap = captureCurrentTerraformSnapshot(description) ?: return
        if (terraformUndoStack.size >= 25) terraformUndoStack.removeFirst()
        terraformUndoStack.addLast(snap)
        terraformRedoStack.clear()
        activeStrokeCaptured = true
        syncTerraformStackCounts()
    }

    fun endTerraformStroke() {
        activeStrokeCaptured = false
    }

    private fun clampEntitiesToBounds(width: Int, height: Int) {
        val maxX = (width - 2).coerceAtLeast(1).toFloat()
        val maxY = (height - 2).coerceAtLeast(1).toFloat()
        _charPositions.value = _charPositions.value.mapValues { (_, st) ->
            st.copy(
                x = st.x.coerceIn(1f, maxX),
                y = st.y.coerceIn(1f, maxY),
                targetX = st.targetX.coerceIn(1f, maxX),
                targetY = st.targetY.coerceIn(1f, maxY),
                pathWaypoints = emptyList()
            )
        }
        _petPositions.value = _petPositions.value.mapValues { (_, pt) ->
            pt.copy(
                x = pt.x.coerceIn(1f, maxX),
                y = pt.y.coerceIn(1f, maxY),
                targetX = pt.targetX.coerceIn(1f, maxX),
                targetY = pt.targetY.coerceIn(1f, maxY)
            )
        }
    }

    private fun applyTerraformSnapshot(snap: TerraformSnapshot) {
        val ext = _islandExtras.value
        persistIslandExtras(
            ext.copy(
                tileElevations = snap.tileElevations,
                bridgeTiles = snap.bridgeTiles,
                stairTiles = snap.stairTiles
            )
        )
        clampEntitiesToBounds(snap.width, snap.height)
        viewModelScope.launch {
            repo.replaceAllTiles(snap.tiles)
            if (snap.objects.isNotEmpty()) {
                repo.upsertObjects(snap.objects)
            }
            val s = settings.value
            if (s.islandWidth != snap.width || s.islandHeight != snap.height) {
                repo.updateSettings { it.copy(islandWidth = snap.width, islandHeight = snap.height) }
            }
            sound.playPop()
        }
    }

    fun undoTerraform() {
        val snap = terraformUndoStack.removeLastOrNull() ?: return
        captureCurrentTerraformSnapshot(snap.description)?.let { current ->
            if (terraformRedoStack.size >= 25) terraformRedoStack.removeFirst()
            terraformRedoStack.addLast(current)
        }
        syncTerraformStackCounts()
        applyTerraformSnapshot(snap)
        emitToast("Undid ${snap.description}!")
    }

    fun redoTerraform() {
        val snap = terraformRedoStack.removeLastOrNull() ?: return
        captureCurrentTerraformSnapshot(snap.description)?.let { current ->
            if (terraformUndoStack.size >= 25) terraformUndoStack.removeFirst()
            terraformUndoStack.addLast(current)
        }
        syncTerraformStackCounts()
        applyTerraformSnapshot(snap)
        emitToast("Redid ${snap.description}!")
    }

    init {
        viewModelScope.launch {
            val loadedChips = ChipTrackStore.load(application.filesDir)
            _chipLibrary.value = loadedChips
            sound.applyAssignments(loadedChips)
            val loadedExtras = IslandExtrasStore.load(application.filesDir)
            val summaries = IslandSlotStore.listSummaries(application.filesDir)
            _islandExtras.value = loadedExtras.copy(islandSlotsMeta = summaries)
            _pixelMatchState.value = PixelMatchStore.load(application.filesDir)
            sound.musicVolume = loadedExtras.musicVolume
            repo.ensureSeeded()
            _isReady.value = true
        }
        viewModelScope.launch {
            settings.collect { s ->
                sound.sfxEnabled = s.soundEffectsEnabled
                if (sound.musicEnabled != s.musicEnabled) {
                    sound.musicEnabled = s.musicEnabled
                }
            }
        }
        startSimulationLoop()
    }

    private fun persistIslandExtras(updated: IslandExtrasState) {
        val normalized = updated.normalizedForToday()
        _islandExtras.value = normalized
        viewModelScope.launch {
            IslandExtrasStore.save(getApplication<Application>().filesDir, normalized)
        }
    }

    fun setIndoorMusicContext(indoor: Boolean) {
        _isIndoorMusicContext.value = indoor
        sound.setMusicContext(isNightTime(), indoor)
    }

    fun setMusicVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        sound.musicVolume = clamped
        persistIslandExtras(_islandExtras.value.copy(musicVolume = clamped))
    }

    fun isNightTime(s: GameSettingsEntity = settings.value): Boolean {
        return when (DayLightingMode.entries.firstOrNull { it.id == s.lightingMode } ?: DayLightingMode.AUTO) {
            DayLightingMode.EVENING -> true
            DayLightingMode.DAY, DayLightingMode.SUNSET -> false
            DayLightingMode.AUTO -> {
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                hour >= 20 || hour < 6
            }
        }
    }

    private fun pickBedForCharacter(
        ch: CharacterEntity,
        takenBedIds: Set<String>,
        allInteriors: List<HouseInteriorItemEntity>,
        allObjects: List<PlacedObjectEntity>
    ): String {
        val homeId = ch.homeBuildingId
        if (homeId != null) {
            val homeBeds = allInteriors.filter {
                (it.buildingId == homeId || it.buildingId.startsWith("${homeId}::")) && isBedItem(it.name, it.assetId)
            }
            val freeHomeBed = homeBeds.firstOrNull { it.id !in takenBedIds } ?: homeBeds.firstOrNull()
            return freeHomeBed?.id ?: "HOME"
        }
        val outdoorBeds = allObjects.filter { !it.isBuilding && isBedItem(it.name, it.assetId) }
        val freeOutdoor = outdoorBeds.firstOrNull { it.id !in takenBedIds }
        return freeOutdoor?.id ?: "HOME"
    }

    fun tuckInCharacter(characterId: String, bedId: String? = null, bedLabel: String? = null) {
        val ch = characters.value.firstOrNull { it.id == characterId } ?: return
        val currentMap = _sleepingMap.value.toMutableMap()
        val chosenBed = bedId ?: pickBedForCharacter(ch, currentMap.values.toSet(), interiors.value, placedObjects.value)
        currentMap[characterId] = chosenBed
        _sleepingMap.value = currentMap
        manuallyWokenThisNight.remove(characterId)
        if (isNightTime()) autoSleptIds.add(characterId) else autoSleptIds.remove(characterId)

        val now = System.currentTimeMillis()
        val outdoorBed = placedObjects.value.firstOrNull { it.id == chosenBed && !it.isBuilding }
        val sleepInsideId = if (outdoorBed == null) {
            interiors.value.firstOrNull { it.id == chosenBed }?.buildingId?.substringBefore("::") ?: ch.homeBuildingId
        } else null
        _charPositions.value = _charPositions.value.toMutableMap().apply {
            val prev = get(characterId)
            val x = outdoorBed?.tileX?.toFloat() ?: prev?.x ?: 7f
            val y = outdoorBed?.tileY?.toFloat() ?: prev?.y ?: 5f
            put(
                characterId,
                IslandCharacterState(
                    characterId = characterId,
                    x = x,
                    y = y,
                    targetX = x,
                    targetY = y,
                    facingLeft = false,
                    activity = "Sleeping soundly",
                    bubbleText = "Zzz...",
                    bubbleIcon = "sleep",
                    bubbleUntilMs = now + 4500L,
                    animPhase = prev?.animPhase ?: 0,
                    isSleeping = true,
                    sleepingBedId = chosenBed,
                    insideBuildingId = sleepInsideId,
                    insideUntilMs = 0L,
                    pendingEnterBuildingId = null,
                    pathWaypoints = emptyList()
                )
            )
        }
        sound.playPop()
        markDailyTaskComplete("cozy_rest")
        val spotMsg = bedLabel?.takeIf { it.isNotBlank() }?.let { " into $it" } ?: " for a cozy rest"
        emitToast("Tucked ${ch.name}$spotMsg. Sweet dreams!")
    }

    fun wakeCharacter(characterId: String, restedBonus: Boolean = true) {
        val ch = characters.value.firstOrNull { it.id == characterId } ?: return
        if (characterId !in _sleepingMap.value) return
        _sleepingMap.value = _sleepingMap.value - characterId
        autoSleptIds.remove(characterId)
        if (isNightTime()) manuallyWokenThisNight.add(characterId)

        val now = System.currentTimeMillis()
        val greeting = if (isNightTime()) "Oh, need a midnight chat?" else "Feel so rested!"
        val buildings = placedObjects.value.filter { it.isBuilding }
        val blocked = LifeSimulationEngine.blockedBuildingTiles(buildings)
        val walkable = tiles.value.filter {
            val t = runCatching { TileType.valueOf(it.tileType) }.getOrDefault(TileType.WATER)
            t.walkable && it.x in 1 until (settings.value.islandWidth - 1) && it.y in 1 until (settings.value.islandHeight - 1)
        }
        _charPositions.value = _charPositions.value.toMutableMap().apply {
            get(characterId)?.let { prev ->
                val door = prev.insideBuildingId?.let { id -> buildings.firstOrNull { it.id == id } }
                    ?.let { LifeSimulationEngine.buildingDoorTile(it, walkable, blocked) }
                put(
                    characterId,
                    prev.copy(
                        x = door?.x?.toFloat() ?: prev.x,
                        y = door?.y?.toFloat() ?: prev.y,
                        targetX = door?.x?.toFloat() ?: prev.x,
                        targetY = door?.y?.toFloat() ?: prev.y,
                        isSleeping = false,
                        sleepingBedId = null,
                        insideBuildingId = null,
                        insideUntilMs = 0L,
                        pendingEnterBuildingId = null,
                        pathWaypoints = emptyList(),
                        activity = if (restedBonus) "Well rested!" else "Awake",
                        bubbleText = greeting,
                        bubbleIcon = "star",
                        bubbleUntilMs = now + 4000L
                    )
                )
            }
        }
        if (restedBonus) {
            viewModelScope.launch {
                repo.saveCharacter(ch.copy(mood = (ch.mood + 6).coerceIn(10, 100)))
            }
        }
        sound.playPop()
        emitToast("Good morning, ${ch.name}!${if (restedBonus) " (+6 mood)" else ""}")
    }

    private fun startSimulationLoop() {
        viewModelScope.launch {
            var tickCount = 0
            var lastShellSpawnMs = 0L
            while (isActive) {
                val s = settings.value
                val delayMs = if (s.reducedMotion) 1200L else 420L
                delay(delayMs)
                if (!_isReady.value) continue
                if (_isIslandEditing.value) continue
                val chars = characters.value
                val worldTiles = tiles.value
                if (chars.isEmpty() || worldTiles.isEmpty()) continue

                val isEveningNow = isNightTime(s)
                val allObjects = placedObjects.value
                val allInteriors = interiors.value
                val outdoorBeds = allObjects.filter { !it.isBuilding && isBedItem(it.name, it.assetId) }

                // Automatic nighttime tuck-in and gentle morning wake-up
                val prevNight = wasNightMode
                if (isEveningNow && prevNight != true) {
                    manuallyWokenThisNight.clear()
                    val nextSleep = _sleepingMap.value.toMutableMap()
                    val taken = nextSleep.values.toMutableSet()
                    chars.forEach { ch ->
                        if (ch.id !in nextSleep) {
                            val bedId = pickBedForCharacter(ch, taken, allInteriors, allObjects)
                            nextSleep[ch.id] = bedId
                            taken.add(bedId)
                            autoSleptIds.add(ch.id)
                        }
                    }
                    _sleepingMap.value = nextSleep
                    wasNightMode = true
                } else if (!isEveningNow && prevNight == true) {
                    val waking = autoSleptIds.toList()
                    if (waking.isNotEmpty()) {
                        val nextSleep = _sleepingMap.value.toMutableMap()
                        waking.forEach { id -> nextSleep.remove(id) }
                        _sleepingMap.value = nextSleep
                        waking.forEach { id ->
                            chars.firstOrNull { it.id == id }?.let { ch ->
                                repo.saveCharacter(ch.copy(mood = (ch.mood + 4).coerceIn(10, 100)))
                            }
                        }
                        autoSleptIds.clear()
                        emitToast("A new day begins — islanders woke up refreshed!")
                    }
                    manuallyWokenThisNight.clear()
                    wasNightMode = false
                } else if (prevNight == null) {
                    wasNightMode = isEveningNow
                }

                // Prune sleep entries for deleted characters
                val validIds = chars.map { it.id }.toSet()
                if (_sleepingMap.value.keys.any { it !in validIds }) {
                    _sleepingMap.value = _sleepingMap.value.filterKeys { it in validIds }
                }

                if (!s.simulationRunning) continue

                sound.setMusicContext(isEveningNow, _isIndoorMusicContext.value)

                val buildings = allObjects.filter { it.isBuilding }
                val extrasNow = _islandExtras.value
                val nextPositions = LifeSimulationEngine.stepCharacters(
                    current = _charPositions.value,
                    characters = chars,
                    tiles = worldTiles,
                    width = s.islandWidth,
                    height = s.islandHeight,
                    speed = if (s.reducedMotion) 1 else s.simulationSpeed,
                    buildings = buildings,
                    isEvening = isEveningNow,
                    sleepingMap = _sleepingMap.value,
                    outdoorBeds = outdoorBeds,
                    bridgeTiles = extrasNow.bridgeTiles,
                    stairTiles = extrasNow.stairTiles,
                    tileElevations = extrasNow.tileElevations
                )
                _charPositions.value = nextPositions

                // Gently step wandering pets (follow villagers or nap on/near beds at night)
                val petObjects = allObjects.filter { it.category == AssetCategory.PET.name }
                if (petObjects.isNotEmpty() || _petPositions.value.isNotEmpty()) {
                    _petPositions.value = LifeSimulationEngine.stepPets(
                        current = _petPositions.value,
                        pets = petObjects,
                        characters = chars,
                        charPositions = nextPositions,
                        tiles = worldTiles,
                        buildings = buildings,
                        outdoorBeds = outdoorBeds,
                        width = s.islandWidth,
                        height = s.islandHeight,
                        isEvening = isEveningNow,
                        bridgeTiles = extrasNow.bridgeTiles
                    )
                }

                // Spawn collectible shiny beach shells gently: at most 1 new shell every 3 minutes (up to 3 total)
                val nowShellMs = System.currentTimeMillis()
                if (nowShellMs - lastShellSpawnMs >= 180_000L) {
                    val spawned = LifeSimulationEngine.spawnBeachShells(
                        existing = _beachShells.value,
                        tiles = worldTiles,
                        objects = allObjects,
                        maxCount = 3,
                        maxNewPerSpawn = 1
                    )
                    if (spawned != _beachShells.value) _beachShells.value = spawned
                    lastShellSpawnMs = nowShellMs
                }
                tickCount++

                // Every ~28 ticks, run an autonomous social interaction if two awake outdoor islanders are close
                val awakeChars = chars.filter { ch ->
                    ch.id !in _sleepingMap.value && nextPositions[ch.id]?.insideBuildingId == null
                }
                // Every ~18 ticks, gently nudge a villager with a job toward their work spot & show a cozy bubble
                if (tickCount % 18 == 0 && awakeChars.isNotEmpty()) {
                    val workers = awakeChars.filter { ch ->
                        val j = _islandExtras.value.villagerJobs[ch.id]
                        j != null && j != VillagerJob.NONE.name
                    }
                    workers.randomOrNull()?.let { worker ->
                        val job = VillagerJob.fromName(_islandExtras.value.villagerJobs[worker.id])
                        val spot = CozyActivitiesEngine.suggestJobSpot(
                            job = job,
                            objects = allObjects,
                            tiles = worldTiles,
                            gardenPlots = _islandExtras.value.gardenPlots
                        )
                        val cur = _charPositions.value[worker.id]
                        if (cur != null && job != VillagerJob.NONE) {
                            val now = System.currentTimeMillis()
                            _charPositions.value = _charPositions.value + (worker.id to cur.copy(
                                targetX = spot?.x?.toFloat() ?: cur.targetX,
                                targetY = spot?.y?.toFloat() ?: cur.targetY,
                                activity = job.label,
                                bubbleText = job.bubbleText,
                                bubbleIcon = "star",
                                bubbleUntilMs = now + 4200L
                            ))
                        }
                    }
                }
                if (tickCount % 28 == 0 && awakeChars.size >= 2) {
                    val pairs = mutableListOf<Pair<CharacterEntity, CharacterEntity>>()
                    for (i in awakeChars.indices) {
                        for (j in i + 1 until awakeChars.size) {
                            val pa = nextPositions[awakeChars[i].id]
                            val pb = nextPositions[awakeChars[j].id]
                            if (pa != null && pb != null && LifeSimulationEngine.areNear(pa, pb)) {
                                pairs.add(awakeChars[i] to awakeChars[j])
                            }
                        }
                    }
                    val chosen = pairs.randomOrNull() ?: (awakeChars.shuffled().take(2).let { it[0] to it[1] })
                    runAutonomousSocialEvent(chosen.first, chosen.second)
                }
            }
        }
    }

    private suspend fun runAutonomousSocialEvent(a: CharacterEntity, b: CharacterEntity) {
        val relId = LifeSimulationEngine.relationshipId(a.id, b.id)
        val existing = relationships.value.firstOrNull { it.id == relId }
        val result = LifeSimulationEngine.triggerAutonomousInteraction(a, b, existing)
        repo.upsertRelationship(result.updatedRelationship)
        val cat = when (result.iconType) {
            "heart" -> "ROMANCE"
            "argument" -> "ARGUMENT"
            "baby" -> "FAMILY"
            "star" -> "MILESTONE"
            else -> "SOCIAL"
        }
        repo.logLifeEvent(result.summary, result.iconType, listOf(a.id, b.id), cat)
        repo.saveCharacter(a.copy(mood = (a.mood + result.moodDeltaA).coerceIn(10, 100)))
        repo.saveCharacter(b.copy(mood = (b.mood + result.moodDeltaB).coerceIn(10, 100)))
        showBubbles(a.id, result.bubbleA, result.iconType, b.id, result.bubbleB)
    }

    private fun showBubbles(idA: String, textA: String, icon: String, idB: String? = null, textB: String? = null) {
        val until = System.currentTimeMillis() + 5500L
        _charPositions.value = _charPositions.value.toMutableMap().apply {
            get(idA)?.let { put(idA, it.copy(bubbleText = textA, bubbleIcon = icon, bubbleUntilMs = until)) }
            if (idB != null && textB != null) {
                get(idB)?.let { put(idB, it.copy(bubbleText = textB, bubbleIcon = icon, bubbleUntilMs = until)) }
            }
        }
    }

    fun emitToast(msg: String) {
        _toastMessage.tryEmit(msg)
    }

    fun openPixelAsset(id: String?) { _activePixelAssetId.value = id }
    fun openAnimation(id: String?) { _activeAnimationId.value = id }
    fun openHouse(id: String?) { _activeHouseId.value = id }

    // --- World actions ---
    fun paintTile(x: Int, y: Int, type: TileType) {
        viewModelScope.launch {
            repo.setTile(x, y, type)
            sound.playPlace()
        }
    }

    fun placeWorldObject(asset: PixelAsset, tileX: Int, tileY: Int, label: String = "") {
        if (!com.example.data.model.canPlaceEaselOnIsland(asset.id)) {
            sound.playSoftError()
            emitToast("The Pixel Easel belongs inside your Art Studio!")
            return
        }
        viewModelScope.launch {
            val isBuilding = asset.category == AssetCategory.BUILDING
            val span = if (isBuilding) 2 else 1
            repo.placeObject(
                PlacedObjectEntity(
                    id = "obj_${UUID.randomUUID().toString().take(8)}",
                    assetId = asset.id,
                    name = label.ifBlank { asset.name },
                    category = asset.category.name,
                    tileX = tileX,
                    tileY = tileY,
                    spanX = span,
                    spanY = span,
                    isBuilding = isBuilding,
                    customLabel = label.ifBlank { asset.name }
                )
            )
            sound.playPlace()
            emitToast("Placed ${asset.name} on the island!")
        }
    }

    fun removeWorldObject(id: String) {
        viewModelScope.launch {
            val floorKeys = BuildingFloor.entries.filter { it != BuildingFloor.MAIN_1F }.map { it.storageKey(id) }
            val floorItemIds = interiors.value
                .filter { it.buildingId == id || it.buildingId in floorKeys }
                .map { it.id }
                .toSet()
            _sleepingMap.value = _sleepingMap.value.filterValues { it != id && it !in floorItemIds }
            _petPositions.value = _petPositions.value - id
            val extras = _islandExtras.value
            if (id in extras.toggledOffLampIds || id in extras.expandedRoomBuildingIds || id in extras.buildingFloors) {
                persistIslandExtras(
                    extras.copy(
                        toggledOffLampIds = extras.toggledOffLampIds - id,
                        expandedRoomBuildingIds = extras.expandedRoomBuildingIds - id,
                        buildingFloors = extras.buildingFloors - id
                    )
                )
            }
            _charPositions.value = _charPositions.value.mapValues { (_, st) ->
                if (st.insideBuildingId == id || st.pendingEnterBuildingId == id) {
                    st.copy(
                        insideBuildingId = if (st.insideBuildingId == id) null else st.insideBuildingId,
                        insideUntilMs = if (st.insideBuildingId == id) 0L else st.insideUntilMs,
                        pendingEnterBuildingId = if (st.pendingEnterBuildingId == id) null else st.pendingEnterBuildingId,
                        pathWaypoints = if (st.pendingEnterBuildingId == id) emptyList() else st.pathWaypoints
                    )
                } else st
            }
            floorKeys.forEach { repo.deleteInteriorsForFloorKey(it) }
            repo.removeObject(id)
            sound.playPop()
            emitToast("Removed object.")
        }
    }

    fun renameWorldObject(id: String, newLabel: String) {
        viewModelScope.launch {
            repo.renameObject(id, newLabel)
            sound.playPop()
            emitToast("Renamed to ${newLabel.trim()}!")
        }
    }

    fun moveWorldObject(id: String, newX: Int, newY: Int) {
        viewModelScope.launch {
            repo.moveObject(id, newX, newY)
            sound.playPlace()
            emitToast("Moved smoothly — residents and decor kept!")
        }
    }

    fun petAnimal(obj: PlacedObjectEntity) {
        viewModelScope.launch {
            val until = System.currentTimeMillis() + 3600L
            _petBubbles.value = _petBubbles.value + (obj.id to until)
            sound.playHeart()
            // Gentle mood lift for islanders
            val chars = characters.value
            if (chars.isNotEmpty()) {
                val nearest = chars.minByOrNull { ch ->
                    val p = _charPositions.value[ch.id]
                    if (p != null) kotlin.math.hypot((p.x - obj.tileX).toDouble(), (p.y - obj.tileY).toDouble()) else 99.0
                }
                if (nearest != null) {
                    repo.saveCharacter(nearest.copy(mood = (nearest.mood + 4).coerceIn(10, 100)))
                }
            }
            emitToast("${obj.customLabel.ifBlank { obj.name }} loved the pets! ♥")
        }
    }

    fun placeInteriorFurniture(buildingId: String, asset: PixelAsset, roomX: Int, roomY: Int) {
        if (com.example.data.model.isEaselItem(asset.id)) {
            val baseId = com.example.data.model.baseBuildingIdFromStorageKey(buildingId)
            val targetBuilding = placedObjects.value.firstOrNull { it.id == baseId }
            val isSandbox = settings.value.gameMode == GameMode.SANDBOX.name
            val isEaselUnlocked = com.example.data.model.PIXEL_EASEL_SHOP_ID in unlockedItems.value
            if (!com.example.data.model.canPlaceEaselInBuilding(targetBuilding?.assetId, isEaselUnlocked, isSandbox)) {
                sound.playSoftError()
                emitToast(
                    if (!isSandbox && !isEaselUnlocked) "Buy the Pixel Easel in the Shop or Art Studio first!"
                    else "The Pixel Easel can only be placed inside your Art Studio!"
                )
                return
            }
        }
        viewModelScope.launch {
            repo.placeInteriorItem(
                HouseInteriorItemEntity(
                    id = "int_${UUID.randomUUID().toString().take(8)}",
                    buildingId = buildingId,
                    assetId = asset.id,
                    name = asset.name,
                    roomX = roomX,
                    roomY = roomY
                )
            )
            sound.playPlace()
        }
    }

    fun moveInteriorFurniture(id: String, roomX: Int, roomY: Int) {
        viewModelScope.launch {
            repo.moveInteriorItem(id, roomX, roomY)
            sound.playPlace()
            emitToast("Moved furniture!")
        }
    }

    fun removeInteriorFurniture(id: String) {
        viewModelScope.launch {
            _sleepingMap.value = _sleepingMap.value.filterValues { it != id }
            repo.removeInteriorItem(id)
            sound.playPop()
        }
    }

    fun updateRoomStyle(
        buildingId: String,
        wallHex: String? = null,
        floorHex: String? = null,
        wallAssetId: String? = null,
        floorAssetId: String? = null,
        clearWallAsset: Boolean = false,
        clearFloorAsset: Boolean = false
    ) {
        viewModelScope.launch {
            repo.updateRoomStyle(buildingId, wallHex, floorHex, wallAssetId, floorAssetId, clearWallAsset, clearFloorAsset)
            sound.playPop()
            emitToast("Updated room style!")
        }
    }

    fun moveCharacterToHouse(characterId: String, buildingId: String?) {
        viewModelScope.launch {
            val ch = characters.value.firstOrNull { it.id == characterId } ?: return@launch
            repo.saveCharacter(ch.copy(homeBuildingId = buildingId))
            sound.playPop()
            val houseName = placedObjects.value.firstOrNull { it.id == buildingId }?.customLabel ?: "a cozy spot"
            repo.logLifeEvent("${ch.name} moved into $houseName!", "home", listOf(ch.id))
            emitToast("${ch.name} moved into $houseName!")
        }
    }

    fun expandIsland() {
        viewModelScope.launch {
            val s = settings.value
            val cost = 100
            if (s.islandWidth >= 36 && s.islandHeight >= 26) {
                emitToast("Island is already at maximum size (36×26)!")
                return@launch
            }
            if (s.gameMode != GameMode.SANDBOX.name && s.shells < cost) {
                sound.playSoftError()
                emitToast("Need $cost Shells to expand (or switch to Sandbox Mode!).")
                return@launch
            }
            val newW = (s.islandWidth + 4).coerceAtMost(36)
            val newH = (s.islandHeight + 3).coerceAtMost(26)
            val offsetX = (newW - s.islandWidth) / 2
            val offsetY = (newH - s.islandHeight) / 2
            if (s.gameMode != GameMode.SANDBOX.name) {
                repo.addShells(-cost)
            }
            repo.expandIsland()
            // Keep cliff elevations, wooden bridges, and stair ramps aligned with the expanded map
            val ext = _islandExtras.value
            fun shiftKey(k: String): String? {
                val parts = k.split("_")
                if (parts.size != 2) return null
                val nx = (parts[0].toIntOrNull() ?: return null) + offsetX
                val ny = (parts[1].toIntOrNull() ?: return null) + offsetY
                return if (nx in 0 until newW && ny in 0 until newH) "${nx}_${ny}" else null
            }
            persistIslandExtras(
                ext.copy(
                    tileElevations = ext.tileElevations.mapNotNull { (k, v) -> shiftKey(k)?.let { it to v } }.toMap(),
                    bridgeTiles = ext.bridgeTiles.mapNotNull { shiftKey(it) }.toSet(),
                    stairTiles = ext.stairTiles.mapNotNull { shiftKey(it) }.toSet()
                )
            )
            _beachShells.value = _beachShells.value.mapNotNull { sh ->
                val nx = sh.tileX + offsetX
                val ny = sh.tileY + offsetY
                if (nx in 1 until (newW - 1) && ny in 1 until (newH - 1)) sh.copy(tileX = nx, tileY = ny) else null
            }
            _charPositions.value = _charPositions.value.mapValues { (_, st) ->
                st.copy(
                    x = (st.x + offsetX).coerceIn(1f, (newW - 2).toFloat()),
                    y = (st.y + offsetY).coerceIn(1f, (newH - 2).toFloat()),
                    targetX = (st.targetX + offsetX).coerceIn(1f, (newW - 2).toFloat()),
                    targetY = (st.targetY + offsetY).coerceIn(1f, (newH - 2).toFloat()),
                    pathWaypoints = emptyList()
                )
            }
            sound.playCoin()
            emitToast("Island expanded to ${newW}×${newH}! Enjoy the new space.")
        }
    }

    fun resizeIsland(preset: IslandSizePreset) {
        val s = settings.value
        if (s.islandWidth == preset.width && s.islandHeight == preset.height) {
            emitToast("Already using ${preset.label} (${preset.sizeLabel})!")
            return
        }
        pushTerraformSnapshot("resize to ${preset.label}")
        val ext = _islandExtras.value
        val result = TerraformEngine.resizeIsland(
            oldWidth = s.islandWidth,
            oldHeight = s.islandHeight,
            newWidth = preset.width,
            newHeight = preset.height,
            currentTiles = tiles.value,
            currentObjects = placedObjects.value,
            currentElevations = ext.tileElevations,
            currentBridges = ext.bridgeTiles,
            currentStairs = ext.stairTiles
        )
        persistIslandExtras(
            ext.copy(
                tileElevations = result.tileElevations,
                bridgeTiles = result.bridgeTiles,
                stairTiles = result.stairTiles
            )
        )
        _beachShells.value = _beachShells.value.mapNotNull { sh ->
            val nx = sh.tileX + result.offsetX
            val ny = sh.tileY + result.offsetY
            if (nx in 1 until (preset.width - 1) && ny in 1 until (preset.height - 1)) {
                sh.copy(tileX = nx, tileY = ny)
            } else null
        }
        _charPositions.value = _charPositions.value.mapValues { (_, st) ->
            st.copy(
                x = (st.x + result.offsetX).coerceIn(1f, (preset.width - 2).toFloat()),
                y = (st.y + result.offsetY).coerceIn(1f, (preset.height - 2).toFloat()),
                targetX = (st.targetX + result.offsetX).coerceIn(1f, (preset.width - 2).toFloat()),
                targetY = (st.targetY + result.offsetY).coerceIn(1f, (preset.height - 2).toFloat()),
                pathWaypoints = emptyList()
            )
        }
        _petPositions.value = _petPositions.value.mapValues { (_, pt) ->
            pt.copy(
                x = (pt.x + result.offsetX).coerceIn(1f, (preset.width - 2).toFloat()),
                y = (pt.y + result.offsetY).coerceIn(1f, (preset.height - 2).toFloat()),
                targetX = (pt.targetX + result.offsetX).coerceIn(1f, (preset.width - 2).toFloat()),
                targetY = (pt.targetY + result.offsetY).coerceIn(1f, (preset.height - 2).toFloat())
            )
        }
        viewModelScope.launch {
            repo.resizeIslandTo(
                newWidth = preset.width,
                newHeight = preset.height,
                newTiles = result.tiles,
                relocatedObjects = result.objects,
                label = preset.label
            )
            sound.playCoin()
            emitToast("Resized to ${preset.label} (${preset.sizeLabel})! Buildings & villagers kept safe.")
        }
    }

    // --- Island Terraforming ---
    fun applyTerraformBrush(x: Int, y: Int, brush: TerraformBrush, brushSize: Int, recordUndo: Boolean = true) {
        val s = settings.value
        val ext = _islandExtras.value
        val result = TerraformEngine.applyBrush(
            cx = x,
            cy = y,
            brush = brush,
            brushSize = brushSize,
            currentTiles = tiles.value,
            currentElevations = ext.tileElevations,
            currentBridges = ext.bridgeTiles,
            currentStairs = ext.stairTiles,
            width = s.islandWidth,
            height = s.islandHeight
        )
        if (result.updatedTiles.isEmpty() &&
            result.tileElevations == ext.tileElevations &&
            result.bridgeTiles == ext.bridgeTiles &&
            result.stairTiles == ext.stairTiles
        ) {
            return
        }
        if (recordUndo && !activeStrokeCaptured) {
            pushTerraformSnapshot(brush.label.lowercase())
        }
        persistIslandExtras(
            ext.copy(
                tileElevations = result.tileElevations,
                bridgeTiles = result.bridgeTiles,
                stairTiles = result.stairTiles
            )
        )
        viewModelScope.launch {
            if (result.updatedTiles.isNotEmpty()) {
                repo.upsertTiles(result.updatedTiles)
            }
            sound.playPlace()
        }
    }

    fun applyIslandShapePreset(preset: IslandShapePreset) {
        val s = settings.value
        pushTerraformSnapshot("${preset.label} shape")
        val generated = TerraformEngine.generateShapePreset(preset, s.islandWidth, s.islandHeight)
        val relocated = TerraformEngine.relocateObjectsSafely(
            objects = placedObjects.value,
            tiles = generated.tiles,
            width = s.islandWidth,
            height = s.islandHeight
        )
        val ext = _islandExtras.value
        persistIslandExtras(
            ext.copy(
                tileElevations = generated.tileElevations,
                bridgeTiles = generated.bridgeTiles,
                stairTiles = generated.stairTiles
            )
        )
        viewModelScope.launch {
            repo.replaceAllTiles(generated.tiles)
            repo.upsertObjects(relocated)
            repo.logLifeEvent(
                "Terraformed the island into a ${preset.label} shape! ${preset.emoji}",
                "star",
                emptyList(),
                "MILESTONE"
            )
            sound.playCoin()
            emitToast("Sculpted into ${preset.label}! Buildings & villagers shifted safely.")
        }
    }

    // --- Multi-Level Building Floors & Custom Floor Plans ---
    private fun updateBuildingFloors(
        buildingId: String,
        transform: (BuildingFloorsState) -> BuildingFloorsState
    ) {
        val ext = _islandExtras.value
        val current = ext.buildingFloors[buildingId] ?: BuildingFloorsState(
            enabledFloors = listOf(BuildingFloor.MAIN_1F.name),
            configs = mapOf(
                BuildingFloor.MAIN_1F.name to FloorConfig(
                    isExpanded = buildingId in ext.expandedRoomBuildingIds
                )
            )
        )
        val updated = transform(current)
        val mainExpanded = updated.configFor(BuildingFloor.MAIN_1F).isExpanded
        val nextExpandedSet = if (mainExpanded) ext.expandedRoomBuildingIds + buildingId else ext.expandedRoomBuildingIds - buildingId
        persistIslandExtras(
            ext.copy(
                expandedRoomBuildingIds = nextExpandedSet,
                buildingFloors = ext.buildingFloors + (buildingId to updated)
            )
        )
    }

    fun addBuildingFloor(buildingId: String, floor: BuildingFloor) {
        updateBuildingFloors(buildingId) { state ->
            val set = state.enabledFloors.toMutableSet()
            set.add(BuildingFloor.MAIN_1F.name)
            set.add(floor.name)
            state.copy(enabledFloors = BuildingFloor.entries.filter { it.name in set }.map { it.name })
        }
        sound.playCoin()
        emitToast("Added ${floor.displayLabel}!")
    }

    fun removeBuildingFloor(buildingId: String, floor: BuildingFloor) {
        if (floor == BuildingFloor.MAIN_1F) return
        val key = floor.storageKey(buildingId)
        val itemIds = interiors.value.filter { it.buildingId == key }.map { it.id }.toSet()
        if (itemIds.isNotEmpty()) {
            _sleepingMap.value = _sleepingMap.value.filterValues { it !in itemIds }
        }
        updateBuildingFloors(buildingId) { state ->
            val nextEnabled = state.enabledFloors.filterNot { it == floor.name }
            state.copy(
                enabledFloors = if (BuildingFloor.MAIN_1F.name in nextEnabled) nextEnabled else listOf(BuildingFloor.MAIN_1F.name) + nextEnabled,
                configs = state.configs - floor.name
            )
        }
        viewModelScope.launch {
            repo.deleteInteriorsForFloorKey(key)
        }
        sound.playPop()
        emitToast("Removed ${floor.displayLabel}.")
    }

    fun toggleFloorExpand(buildingId: String, floor: BuildingFloor) {
        var nowExpanded = false
        updateBuildingFloors(buildingId) { state ->
            val cfg = state.configFor(floor)
            nowExpanded = !cfg.isExpanded
            state.copy(configs = state.configs + (floor.name to cfg.copy(isExpanded = nowExpanded)))
        }
        sound.playPop()
        emitToast(if (nowExpanded) "${floor.displayLabel} expanded to 10×7!" else "${floor.displayLabel} set to cozy 8×6.")
    }

    fun updateFloorStyle(
        buildingId: String,
        floor: BuildingFloor,
        wallHex: String? = null,
        floorHex: String? = null,
        wallAssetId: String? = null,
        floorAssetId: String? = null,
        clearWallAsset: Boolean = false,
        clearFloorAsset: Boolean = false
    ) {
        if (floor == BuildingFloor.MAIN_1F) {
            updateRoomStyle(buildingId, wallHex, floorHex, wallAssetId, floorAssetId, clearWallAsset, clearFloorAsset)
        }
        updateBuildingFloors(buildingId) { state ->
            val cfg = state.configFor(floor)
            state.copy(
                configs = state.configs + (
                    floor.name to cfg.copy(
                        wallHex = wallHex ?: cfg.wallHex,
                        floorHex = floorHex ?: cfg.floorHex,
                        wallAssetId = if (clearWallAsset) null else (wallAssetId ?: cfg.wallAssetId),
                        floorAssetId = if (clearFloorAsset) null else (floorAssetId ?: cfg.floorAssetId)
                    )
                )
            )
        }
        if (floor != BuildingFloor.MAIN_1F) {
            sound.playPop()
            emitToast("Updated ${floor.displayLabel} style!")
        }
    }

    fun setFloorPlanCell(
        buildingId: String,
        floor: BuildingFloor,
        x: Int,
        y: Int,
        brush: FloorPlanBrush,
        cols: Int,
        rows: Int
    ) {
        // Always keep the main doorway cell open so residents can step in and out
        if (x == cols / 2 && y == rows - 1 && brush != FloorPlanBrush.OPEN) {
            emitToast("Keep the doorway spot open!")
            return
        }
        val key = "${x}_${y}"
        updateBuildingFloors(buildingId) { state ->
            val cfg = state.configFor(floor)
            val nextCutouts = cfg.cutoutCells.toMutableSet()
            val nextWalls = cfg.wallCells.toMutableSet()
            when (brush) {
                FloorPlanBrush.OPEN -> {
                    nextCutouts.remove(key)
                    nextWalls.remove(key)
                }
                FloorPlanBrush.CUTOUT -> {
                    nextWalls.remove(key)
                    nextCutouts.add(key)
                }
                FloorPlanBrush.WALL -> {
                    nextCutouts.remove(key)
                    nextWalls.add(key)
                }
            }
            state.copy(
                configs = state.configs + (floor.name to cfg.copy(cutoutCells = nextCutouts, wallCells = nextWalls))
            )
        }
        sound.playPlace()
    }

    fun applyFloorPlanPreset(buildingId: String, floor: BuildingFloor, preset: FloorPlanPreset, cols: Int, rows: Int) {
        val (cutouts, walls) = preset.buildMask(cols, rows)
        updateBuildingFloors(buildingId) { state ->
            val cfg = state.configFor(floor)
            state.copy(
                configs = state.configs + (floor.name to cfg.copy(cutoutCells = cutouts, wallCells = walls))
            )
        }
        sound.playPop()
        emitToast("Applied ${preset.label} floor plan to ${floor.displayLabel}!")
    }

    private fun incrementPantry(key: String, amount: Int = 1, base: IslandExtrasState = _islandExtras.value) {
        val nextPantry = base.pantry.toMutableMap()
        nextPantry[key] = (nextPantry[key] ?: 0) + amount
        persistIslandExtras(base.copy(pantry = nextPantry))
    }

    fun collectBonusShell() {
        incrementPantry("shell")
        viewModelScope.launch {
            repo.addShells(15)
            sound.playCoin()
            markDailyTaskComplete("collect_shell")
            emitToast("Found 15 shiny beach shells! (+15 & +1 crafting shell)")
        }
    }

    fun collectBeachShell(shell: BeachShell) {
        if (_beachShells.value.none { it.id == shell.id }) return
        _beachShells.value = _beachShells.value.filterNot { it.id == shell.id }
        incrementPantry("shell")
        viewModelScope.launch {
            repo.addShells(shell.reward)
            sound.playCoin()
            markDailyTaskComplete("collect_shell")
            emitToast("Picked up a shiny beach shell! (+${shell.reward} Shells)")
        }
    }

    fun toggleLamp(lampId: String) {
        val extras = _islandExtras.value
        val turningOff = lampId !in extras.toggledOffLampIds
        val next = if (turningOff) extras.toggledOffLampIds + lampId else extras.toggledOffLampIds - lampId
        persistIslandExtras(extras.copy(toggledOffLampIds = next))
        sound.playPop()
        emitToast(if (turningOff) "Lamp switched OFF." else "Lamp switched ON! Warm glow restored.")
    }

    fun toggleExpandRoom(buildingId: String) {
        val extras = _islandExtras.value
        val expanding = buildingId !in extras.expandedRoomBuildingIds
        val next = if (expanding) extras.expandedRoomBuildingIds + buildingId else extras.expandedRoomBuildingIds - buildingId
        persistIslandExtras(extras.copy(expandedRoomBuildingIds = next))
        sound.playPop()
        emitToast(if (expanding) "Room expanded to 10×7!" else "Room set to cozy 8×6.")
    }

    fun markDailyTaskComplete(taskId: String) {
        val cur = _islandExtras.value.normalizedForToday()
        if (taskId in cur.completedTaskIds || taskId in cur.claimedTaskIds) return
        persistIslandExtras(cur.copy(completedTaskIds = cur.completedTaskIds + taskId))
    }

    fun claimDailyTask(taskId: String) {
        val cur = _islandExtras.value.normalizedForToday()
        if (taskId !in cur.completedTaskIds || taskId in cur.claimedTaskIds) return
        val task = DailyTasksCatalog.all.firstOrNull { it.id == taskId } ?: return
        persistIslandExtras(cur.copy(claimedTaskIds = cur.claimedTaskIds + taskId))
        viewModelScope.launch {
            repo.addShells(task.rewardShells)
            sound.playCoin()
            emitToast("Daily task reward! +${task.rewardShells} Shells")
        }
    }

    fun shareCafeMeal(spotLabel: String) {
        val awake = characters.value.filter { it.id !in _sleepingMap.value }
        if (awake.isEmpty()) {
            emitToast("Everyone is asleep right now!")
            return
        }
        val diners = awake.shuffled().take(3)
        val mealEmoji = listOf("☕", "🧁", "🥐", "🍓", "🍵").random()
        val now = System.currentTimeMillis()
        _charPositions.value = _charPositions.value.toMutableMap().apply {
            diners.forEach { ch ->
                get(ch.id)?.let { prev ->
                    put(ch.id, prev.copy(bubbleText = "Yum! $mealEmoji", bubbleIcon = "food", bubbleUntilMs = now + 4500L))
                }
            }
        }
        viewModelScope.launch {
            diners.forEach { ch ->
                repo.saveCharacter(ch.copy(mood = (ch.mood + 6).coerceIn(10, 100)))
            }
            repo.logLifeEvent("${diners.joinToString { it.name }} enjoyed a cozy snack at $spotLabel $mealEmoji", "food", diners.map { it.id }, "SOCIAL")
        }
        markDailyTaskComplete("cozy_rest")
        sound.playHeart()
        emitToast("Shared a cozy meal at $spotLabel! (+6 mood)")
    }

    fun inviteGroupHangout(building: PlacedObjectEntity) {
        val awake = characters.value.filter { it.id !in _sleepingMap.value }
        if (awake.isEmpty()) {
            emitToast("Everyone is sleeping right now!")
            return
        }
        val guests = awake.shuffled().take(minOf(3, awake.size))
        val label = building.customLabel.ifBlank { building.name }
        val now = System.currentTimeMillis()
        _charPositions.value = _charPositions.value.toMutableMap().apply {
            guests.forEach { ch ->
                val prev = get(ch.id) ?: IslandCharacterState(characterId = ch.id, x = building.tileX.toFloat(), y = building.tileY.toFloat(), targetX = building.tileX.toFloat(), targetY = building.tileY.toFloat())
                put(
                    ch.id,
                    prev.copy(
                        insideBuildingId = building.id,
                        insideUntilMs = now + 26_000L,
                        pendingEnterBuildingId = null,
                        pathWaypoints = emptyList(),
                        activity = "Hanging out at $label",
                        bubbleText = "Party!",
                        bubbleIcon = "music",
                        bubbleUntilMs = now + 4000L
                    )
                )
            }
        }
        viewModelScope.launch {
            guests.forEach { ch ->
                repo.saveCharacter(ch.copy(mood = (ch.mood + 8).coerceIn(10, 100)))
            }
            if (guests.size >= 2) {
                for (i in guests.indices) {
                    for (j in i + 1 until guests.size) {
                        val a = guests[i]
                        val b = guests[j]
                        val relId = LifeSimulationEngine.relationshipId(a.id, b.id)
                        val existing = relationships.value.firstOrNull { it.id == relId }
                        val res = LifeSimulationEngine.applyManualAction("chat", a, b, existing)
                        repo.upsertRelationship(res.updatedRelationship.copy(friendship = (res.updatedRelationship.friendship + 5).coerceIn(0, 100)))
                    }
                }
            }
            repo.logLifeEvent("Group hangout at $label with ${guests.joinToString { it.name }}!", "music", guests.map { it.id }, "SOCIAL")
        }
        markDailyTaskComplete("chat_or_gift")
        sound.playCoin()
        emitToast("${guests.size} friends gathered inside $label!")
    }

    fun savePostcardToAlbum(caption: String, season: String, weather: String, lighting: String, pngBytes: ByteArray) {
        if (pngBytes.isEmpty() || pngBytes.size.toLong() > com.example.security.SecurityGuards.MAX_IMAGE_IMPORT_BYTES) {
            sound.playSoftError()
            emitToast("Could not save postcard image (invalid or too large).")
            return
        }
        val id = "pc_${UUID.randomUUID().toString().take(8)}"
        val fileName = "$id.png"
        val dir = getApplication<Application>().filesDir
        viewModelScope.launch {
            val saved = IslandExtrasStore.savePostcardPng(dir, fileName, pngBytes)
            if (saved) {
                val card = SavedPostcard(
                    id = id,
                    fileName = fileName,
                    caption = com.example.security.SecurityGuards.clampText(caption, 120)
                        .ifBlank { "Sunny day on Pixel Island" },
                    season = season,
                    weather = weather,
                    lighting = lighting,
                    createdAt = System.currentTimeMillis()
                )
                val extras = _islandExtras.value
                persistIslandExtras(extras.copy(postcards = listOf(card) + extras.postcards))
                sound.playCoin()
                emitToast("Saved postcard to your in-app Photo Album!")
            } else {
                sound.playSoftError()
                emitToast("Could not save postcard image.")
            }
        }
    }

    fun deletePostcard(id: String) {
        val extras = _islandExtras.value
        val target = extras.postcards.firstOrNull { it.id == id } ?: return
        IslandExtrasStore.deletePostcardPng(getApplication<Application>().filesDir, target.fileName)
        persistIslandExtras(extras.copy(postcards = extras.postcards.filterNot { it.id == id }))
        sound.playPop()
        emitToast("Removed postcard from album.")
    }

    fun isAnniversaryToday(relId: String): Boolean {
        val saved = _islandExtras.value.anniversaries[relId] ?: return false
        val cal = Calendar.getInstance()
        val today = "${cal.get(Calendar.MONTH) + 1}-${cal.get(Calendar.DAY_OF_MONTH)}"
        return saved == today
    }

    fun talkToCharacter(character: CharacterEntity): String {
        val marriedAnnivToday = relationships.value.any {
            it.status == RelationshipStatus.MARRIED.name &&
                (it.charAId == character.id || it.charBId == character.id) &&
                isAnniversaryToday(it.id)
        }
        val line = when {
            LifeSimulationEngine.isBirthdayToday(character) ->
                "It's my birthday today! So happy to spend it on the island! 🎂"
            marriedAnnivToday ->
                "Happy anniversary! Feeling so lucky to share a cozy home today! 💖"
            else ->
                LifeSimulationEngine.pickDialogueLine(character, isEvening = isNightTime())
        }
        showBubbles(character.id, line, if (LifeSimulationEngine.isBirthdayToday(character) || marriedAnnivToday) "star" else "chat")
        markDailyTaskComplete("chat_or_gift")
        sound.playPop()
        return line
    }

    fun giveGiftToCharacter(character: CharacterEntity, gift: CozyGift) {
        viewModelScope.launch {
            val (reaction, moodDelta, _) = LifeSimulationEngine.evaluateGiftReaction(character, gift)
            repo.saveCharacter(character.copy(mood = (character.mood + moodDelta).coerceIn(10, 100)))
            repo.logLifeEvent(
                "You gifted ${gift.emoji} ${gift.label} to ${character.name}!",
                "gift",
                listOf(character.id),
                "GIFT"
            )
            showBubbles(character.id, reaction, "heart")
            markDailyTaskComplete("chat_or_gift")
            sound.playHeart()
            emitToast("${character.name}: $reaction")
        }
    }

    fun inviteHangout(charA: CharacterEntity, charB: CharacterEntity) {
        viewModelScope.launch {
            val activities = listOf(
                "cozy tea picnic",
                "shell-hunting walk",
                "sunset stargazing",
                "doodle & chat jam",
                "breezy plaza hangout"
            )
            val activity = activities.random()
            val relId = LifeSimulationEngine.relationshipId(charA.id, charB.id)
            val existing = relationships.value.firstOrNull { it.id == relId }
            val result = LifeSimulationEngine.applyManualAction("chat", charA, charB, existing)
            val boosted = result.updatedRelationship.copy(
                friendship = (result.updatedRelationship.friendship + 6).coerceIn(0, 100),
                isArguing = false,
                lastEvent = "${charA.name} & ${charB.name} enjoyed a $activity!"
            )
            repo.upsertRelationship(boosted)
            repo.logLifeEvent(boosted.lastEvent, "music", listOf(charA.id, charB.id), "SOCIAL")
            repo.saveCharacter(charA.copy(mood = (charA.mood + 10).coerceIn(10, 100)))
            repo.saveCharacter(charB.copy(mood = (charB.mood + 10).coerceIn(10, 100)))
            showBubbles(charA.id, "That $activity was great!", "music", charB.id, "Let's do it again!")
            sound.playCoin()
            emitToast("${charA.name} & ${charB.name} had a $activity!")
        }
    }

    // --- Pixel Art & Animation Studio actions ---
    fun savePixelAsset(asset: PixelAsset, rewardHobby: Boolean = false) {
        viewModelScope.launch {
            repo.saveAsset(asset)
            sound.playPlace()
            markDailyTaskComplete("create_studio")
            if (rewardHobby && settings.value.gameMode != GameMode.SANDBOX.name) {
                repo.logSelfCare(SelfCareCategoryId.ISLAND_HOBBY.name, "Created/saved pixel art: ${asset.name}", 10)
                emitToast("Saved ${asset.name}! (+10 hobby shells)")
            } else {
                emitToast("Saved ${asset.name} locally!")
            }
        }
    }

    fun deletePixelAsset(id: String) {
        viewModelScope.launch {
            repo.deleteAsset(id)
            emitToast("Deleted project.")
        }
    }

    fun duplicatePixelAsset(asset: PixelAsset) {
        viewModelScope.launch {
            val copy = asset.copy(
                id = "asset_${UUID.randomUUID().toString().take(8)}",
                name = "${asset.name} Copy",
                isStarter = false,
                layers = asset.layers.map { it.copy(pixels = it.pixels.copyOf()) },
                updatedAt = System.currentTimeMillis()
            )
            repo.saveAsset(copy)
            sound.playPop()
            emitToast("Duplicated '${asset.name}'!")
        }
    }

    fun createBlankPixelAsset(name: String, category: AssetCategory, width: Int, height: Int): PixelAsset {
        val w = width.coerceIn(8, 64)
        val h = height.coerceIn(8, 64)
        val asset = PixelAsset(
            id = "asset_${UUID.randomUUID().toString().take(8)}",
            name = name.ifBlank { "Untitled ${w}x${h}" },
            category = category,
            width = w,
            height = h,
            layers = listOf(PixelLayer("layer_${UUID.randomUUID().toString().take(6)}", "Layer 1", true, IntArray(w * h))),
            isStarter = false
        )
        viewModelScope.launch {
            repo.saveAsset(asset)
            _activePixelAssetId.value = asset.id
        }
        return asset
    }

    fun saveAnimationProject(project: AnimationProject) {
        viewModelScope.launch {
            repo.saveAnimation(project)
            if (!project.assignedTargetId.isNullOrBlank()) {
                val targetChar = characters.value.firstOrNull { it.id == project.assignedTargetId }
                if (targetChar != null) {
                    val updated = when (project.category) {
                        AnimationCategory.WALKING -> targetChar.copy(walkAnimId = project.id)
                        AnimationCategory.TALKING -> targetChar.copy(talkAnimId = project.id)
                        AnimationCategory.SLEEPING -> targetChar
                        else -> targetChar.copy(idleAnimId = project.id)
                    }
                    if (updated != targetChar) repo.saveCharacter(updated)
                }
            }
            sound.playPlace()
            markDailyTaskComplete("create_studio")
            emitToast("Saved animation '${project.name}'!")
        }
    }

    fun deleteAnimationProject(id: String) {
        viewModelScope.launch {
            repo.deleteAnimation(id)
            emitToast("Deleted animation.")
        }
    }

    fun duplicateAnimationProject(project: AnimationProject) {
        viewModelScope.launch {
            val copy = project.copy(
                id = "anim_${UUID.randomUUID().toString().take(8)}",
                name = "${project.name} Copy",
                frames = project.frames.map { it.copy(id = "f_${UUID.randomUUID().toString().take(6)}", pixels = it.pixels.copyOf()) },
                updatedAt = System.currentTimeMillis()
            )
            repo.saveAnimation(copy)
            sound.playPop()
            emitToast("Duplicated '${project.name}'!")
        }
    }

    fun createAnimationFromAsset(name: String, category: AnimationCategory, sourceAsset: PixelAsset?): AnimationProject {
        val w = sourceAsset?.width ?: 16
        val h = sourceAsset?.height ?: 16
        val basePixels = if (sourceAsset != null) {
            PixelBitmapUtils.compositeLayers(w, h, sourceAsset.layers)
        } else IntArray(w * h)
        val anim = AnimationProject(
            id = "anim_${UUID.randomUUID().toString().take(8)}",
            name = name.ifBlank { "New Animation" },
            category = category,
            width = w,
            height = h,
            looping = true,
            frames = listOf(AnimationFrame("f_${UUID.randomUUID().toString().take(6)}", 240, basePixels))
        )
        viewModelScope.launch {
            repo.saveAnimation(anim)
            _activeAnimationId.value = anim.id
        }
        return anim
    }

    // --- Palette actions ---
    fun addPaletteColor(argb: Int, paletteName: String = "Cozy") {
        viewModelScope.launch { repo.addPaletteColor(argb, paletteName) }
    }

    fun createNamedPalette(name: String, initialColors: List<Int>) {
        viewModelScope.launch {
            val clean = name.trim()
            if (clean.isBlank()) return@launch
            repo.addNamedPalette(clean, initialColors)
            sound.playPop()
            emitToast("Created palette '$clean'!")
        }
    }

    fun deletePaletteColor(id: String) {
        viewModelScope.launch { repo.deletePaletteColor(id) }
    }

    fun deletePaletteByName(name: String) {
        viewModelScope.launch {
            repo.deletePaletteByName(name)
            emitToast("Deleted palette '$name'.")
        }
    }

    // --- Characters & Relationships ---
    fun saveCharacter(character: CharacterEntity) {
        viewModelScope.launch {
            repo.saveCharacter(character)
            sound.playPlace()
            emitToast("Saved ${character.name}!")
        }
    }

    fun deleteCharacter(id: String) {
        viewModelScope.launch {
            repo.deleteCharacter(id)
            _charPositions.value = _charPositions.value - id
            emitToast("Character removed.")
        }
    }

    fun triggerManualSocialAction(action: String, charA: CharacterEntity, charB: CharacterEntity) {
        viewModelScope.launch {
            val relId = LifeSimulationEngine.relationshipId(charA.id, charB.id)
            val existing = relationships.value.firstOrNull { it.id == relId }
            val result = LifeSimulationEngine.applyManualAction(action, charA, charB, existing)
            val cat = when (action) {
                "gift" -> "GIFT"
                "date", "marry" -> "ROMANCE"
                "reconcile" -> "ARGUMENT"
                else -> "SOCIAL"
            }
            repo.upsertRelationship(result.updatedRelationship)
            repo.logLifeEvent(result.summary, result.iconType, listOf(charA.id, charB.id), cat)
            if (action == "marry") {
                val sharedHomeId = charA.homeBuildingId
                    ?: charB.homeBuildingId
                    ?: placedObjects.value.firstOrNull { it.isBuilding }?.id
                repo.saveCharacter(charA.copy(mood = (charA.mood + result.moodDeltaA).coerceIn(10, 100), homeBuildingId = sharedHomeId))
                repo.saveCharacter(charB.copy(mood = (charB.mood + result.moodDeltaB).coerceIn(10, 100), homeBuildingId = sharedHomeId))
                val cal = Calendar.getInstance()
                val md = "${cal.get(Calendar.MONTH) + 1}-${cal.get(Calendar.DAY_OF_MONTH)}"
                val extras = _islandExtras.value
                persistIslandExtras(extras.copy(anniversaries = extras.anniversaries + (relId to md)))
                if (sharedHomeId != null) {
                    val homeName = placedObjects.value.firstOrNull { it.id == sharedHomeId }?.customLabel ?: "their cozy home"
                    repo.logLifeEvent("${charA.name} & ${charB.name} moved in together at $homeName!", "home", listOf(charA.id, charB.id), "FAMILY")
                }
            } else {
                repo.saveCharacter(charA.copy(mood = (charA.mood + result.moodDeltaA).coerceIn(10, 100)))
                repo.saveCharacter(charB.copy(mood = (charB.mood + result.moodDeltaB).coerceIn(10, 100)))
            }
            showBubbles(charA.id, result.bubbleA, result.iconType, charB.id, result.bubbleB)
            if (result.iconType == "heart") sound.playHeart() else sound.playCoin()
            emitToast(result.summary)
        }
    }

    fun triggerRandomIslandEvent() {
        val chars = characters.value
        if (chars.size < 2) {
            emitToast("Add at least 2 islanders for social events!")
            return
        }
        val pair = chars.shuffled().take(2)
        viewModelScope.launch {
            runAutonomousSocialEvent(pair[0], pair[1])
            sound.playHeart()
            emitToast("A cozy social event happened on the island!")
        }
    }

    fun welcomeChildForCouple(parentA: CharacterEntity, parentB: CharacterEntity, childName: String) {
        viewModelScope.launch {
            val childId = "char_${UUID.randomUUID().toString().take(8)}"
            val spriteId = if (System.currentTimeMillis() % 2 == 0L) parentA.spriteAssetId else parentB.spriteAssetId
            val portraitId = if (System.currentTimeMillis() % 2 == 0L) parentA.portraitAssetId else parentB.portraitAssetId
            val child = CharacterEntity(
                id = childId,
                name = childName.ifBlank { "Little Sprout" },
                pronouns = "they/them",
                personality = listOf("PLAYFUL", "CURIOUS", "SUNNY", "GENTLE").random(),
                personalityDescription = "Growing up with ${parentA.name} and ${parentB.name} on the island!",
                hobbies = "Exploring, drawing, chasing clouds",
                likes = "Shells, bedtime stories, fruit",
                dislikes = "Rainy shoes",
                dialogueStyle = "Cheerful",
                customLines = "Look at this cool leaf I found!",
                spriteAssetId = spriteId,
                portraitAssetId = portraitId,
                homeBuildingId = parentA.homeBuildingId ?: parentB.homeBuildingId,
                isChild = true,
                parentIdsCsv = "${parentA.id},${parentB.id}",
                mood = 96
            )
            repo.saveCharacter(child)
            // Mark family relationships
            listOf(parentA, parentB).forEach { p ->
                val relId = LifeSimulationEngine.relationshipId(p.id, child.id)
                repo.upsertRelationship(
                    RelationshipEntity(
                        id = relId,
                        charAId = minOf(p.id, child.id),
                        charBId = maxOf(p.id, child.id),
                        friendship = 85,
                        romance = 0,
                        status = RelationshipStatus.FAMILY.name,
                        lastEvent = "Welcomed ${child.name} to the family!"
                    )
                )
            }
            repo.logLifeEvent("${parentA.name} & ${parentB.name} welcomed ${child.name} into their family! 🌱", "baby", listOf(parentA.id, parentB.id, child.id))
            sound.playHeart()
            emitToast("Welcome to the island, ${child.name}!")
        }
    }

    // --- Self-Care & Shop ---
    fun logSelfCareActivity(cat: SelfCareCategoryId, note: String) {
        viewModelScope.launch {
            repo.logSelfCare(cat.name, note.ifBlank { "Logged ${cat.label.lowercase()}" }, cat.baseReward)
            sound.playCoin()
            emitToast("Gentle win! +${cat.baseReward} Shells 🐚")
        }
    }

    fun deleteSelfCareLog(id: String) {
        viewModelScope.launch { repo.deleteSelfCareLog(id) }
    }

    fun toggleSelfCareCategory(categoryId: SelfCareCategoryId, enabled: Boolean) {
        viewModelScope.launch {
            repo.setSelfCareCategoryEnabled(categoryId.name, enabled)
        }
    }

    fun addCustomSelfCareActivity(label: String, prompt: String, shellReward: Int) {
        val clean = label.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            val entity = CustomSelfCareActivityEntity(
                id = "csc_${UUID.randomUUID().toString().take(8)}",
                label = clean,
                gentlePrompt = prompt.trim().ifBlank { "A gentle personal care moment" },
                rewardShells = shellReward.coerceIn(5, 100),
                enabled = true
            )
            repo.saveCustomSelfCareActivity(entity)
            sound.playPop()
            emitToast("Added '$clean' (+${entity.rewardShells} Shells)!")
        }
    }

    fun toggleCustomSelfCareActivity(id: String, enabled: Boolean) {
        viewModelScope.launch {
            repo.setCustomSelfCareEnabled(id, enabled)
        }
    }

    fun deleteCustomSelfCareActivity(id: String) {
        viewModelScope.launch {
            repo.deleteCustomSelfCareActivity(id)
            emitToast("Removed custom activity.")
        }
    }

    fun logCustomSelfCareActivity(item: CustomSelfCareActivityEntity, note: String = "") {
        viewModelScope.launch {
            val reward = item.rewardShells.coerceIn(5, 100)
            repo.logSelfCare("CUSTOM:${item.label}", note.ifBlank { item.label }, reward)
            sound.playCoin()
            emitToast("Gentle win! +$reward Shells")
        }
    }

    fun buyShopItem(item: ShopItem) {
        if (item.id == com.example.data.model.PIXEL_EASEL_SHOP_ID) {
            val isSandbox = settings.value.gameMode == GameMode.SANDBOX.name
            val isStudioUnlocked = com.example.data.model.ART_STUDIO_SHOP_ID in unlockedItems.value
            if (!com.example.data.model.canPurchaseEasel(isStudioUnlocked, isSandbox)) {
                sound.playSoftError()
                emitToast("Buy and place the Art Studio building (120 Shells) first!")
                return
            }
        }
        viewModelScope.launch {
            val ok = repo.unlockShopItem(item.id, item.price)
            if (ok) {
                sound.playCoin()
                emitToast("Unlocked ${item.name}!")
            } else {
                sound.playSoftError()
                emitToast("Need ${item.price} Shells — log any activity, collect a shell, or switch to Sandbox!")
            }
        }
    }

    // --- Settings & Mode ---
    fun setGameMode(mode: GameMode) {
        viewModelScope.launch {
            repo.updateSettings { it.copy(gameMode = mode.name) }
            sound.playPop()
            emitToast("Switched to ${mode.label} Mode (all progress kept!)")
        }
    }

    fun updateSettings(transform: (GameSettingsEntity) -> GameSettingsEntity) {
        viewModelScope.launch { repo.updateSettings(transform) }
    }

    // --- Backup / Import / Export ---
    suspend fun buildFullBackupJson(): String = repo.exportFullBackupJson(
        chipLibraryJson = ChipTrackStore.exportJson(_chipLibrary.value),
        islandExtrasJson = _islandExtras.value.toJsonString()
    )

    fun restoreFullBackup(json: String) {
        viewModelScope.launch {
            when (val result = repo.restoreFullBackup(json)) {
                is com.example.data.repository.BackupRestoreResult.Failure -> {
                    sound.playSoftError()
                    emitToast(result.reason)
                }
                is com.example.data.repository.BackupRestoreResult.Success -> {
                    val (chipJson, extrasJson) = result.chipLibraryJson to result.islandExtrasJson
                    if (chipJson.isNotBlank()) {
                        ChipTrackStore.importJson(chipJson)?.let { lib ->
                            persistChipLibrary(lib)
                        }
                    }
                    if (extrasJson.isNotBlank()) {
                        IslandExtrasStore.fromJson(extrasJson)?.let { ext ->
                            sound.musicVolume = ext.musicVolume
                            persistIslandExtras(ext)
                        }
                    }
                    sound.playCoin()
                    emitToast("Island backup (and 8-bit songs!) restored successfully!")
                }
            }
        }
    }

    suspend fun exportCharacterJson(character: CharacterEntity): String = repo.exportCharacterJson(character)

    fun importCharacterJson(json: String) {
        viewModelScope.launch {
            val ch = repo.importCharacterJson(json)
            if (ch != null) {
                sound.playCoin()
                emitToast("Imported ${ch.name} to your island!")
            } else {
                sound.playSoftError()
                emitToast("Could not read character file.")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        sound.release()
    }

    // --- 8-Bit Custom Music & SFX Maker ---
    private fun persistChipLibrary(updated: ChipLibraryState) {
        _chipLibrary.value = updated
        sound.applyAssignments(updated)
        viewModelScope.launch {
            ChipTrackStore.save(getApplication<Application>().filesDir, updated)
        }
    }

    fun saveChipTrack(track: ChipTrack) {
        val current = _chipLibrary.value
        val toSave = if (track.isPreset) {
            track.copy(
                id = "chip_${UUID.randomUUID().toString().take(8)}",
                name = if (track.name.endsWith("Mix")) track.name else "${track.name} Mix",
                isPreset = false,
                updatedAt = System.currentTimeMillis()
            )
        } else {
            track.copy(updatedAt = System.currentTimeMillis())
        }
        val list = current.tracks.toMutableList()
        val idx = list.indexOfFirst { it.id == toSave.id }
        if (idx >= 0) list[idx] = toSave else list.add(toSave)
        persistChipLibrary(current.copy(tracks = list))
        markDailyTaskComplete("create_studio")
        sound.playPlace()
        emitToast("Saved 8-bit track '${toSave.name}'!")
    }

    fun duplicateChipTrack(track: ChipTrack) {
        val current = _chipLibrary.value
        val copy = track.copy(
            id = "chip_${UUID.randomUUID().toString().take(8)}",
            name = "${track.name} Copy",
            isPreset = false,
            updatedAt = System.currentTimeMillis()
        )
        persistChipLibrary(current.copy(tracks = current.tracks + copy))
        sound.playPop()
        emitToast("Duplicated '${track.name}'!")
    }

    fun deleteChipTrack(trackId: String) {
        val current = _chipLibrary.value
        val target = current.tracks.firstOrNull { it.id == trackId } ?: return
        if (target.isPreset) return
        val newList = current.tracks.filterNot { it.id == trackId }
        val newAssign = current.assignments.filterValues { it != trackId }
        persistChipLibrary(ChipLibraryState(newList, newAssign))
        emitToast("Deleted '${target.name}'.")
    }

    fun assignChipTrackToSlot(slot: ChipSfxSlot, trackId: String?) {
        val current = _chipLibrary.value
        val nextAssign = current.assignments.toMutableMap()
        if (trackId == null) {
            nextAssign.remove(slot)
        } else {
            nextAssign[slot] = trackId
        }
        persistChipLibrary(current.copy(assignments = nextAssign))
        if (trackId != null) {
            val name = current.tracks.firstOrNull { it.id == trackId }?.name ?: "track"
            emitToast("Set '$name' as ${slot.label}!")
        } else {
            emitToast("Reset ${slot.label} to default.")
        }
    }

    // --- Cozy Activities: Fishing, Gardening, Cooking/Crafting, Jobs, Birthdays, Posters, Layered Accessories, Slots ---
    fun catchFishAt(tileX: Int, tileY: Int, isPerfect: Boolean = false, isEvening: Boolean = false): FishCatchResult {
        val s = settings.value
        val tileMap = tiles.value.associateBy { it.x to it.y }
        val isOcean = CozyActivitiesEngine.isOceanTile(tileX, tileY, s.islandWidth, s.islandHeight, tileMap)
        val caught = CozyActivitiesEngine.pickFish(isOceanEdge = isOcean, isEvening = isEvening)
        val sizeCm = CozyActivitiesEngine.computeFishLengthCm(caught, isPerfect)
        val bonusShells = if (isPerfect) 5 else 0
        val totalShells = caught.shellValue + bonusShells

        val ext = _islandExtras.value
        val prevBest = ext.fishBestSizes[caught.id]
        val isNewRecord = prevBest == null || sizeCm > prevBest
        val nextBest = if (isNewRecord) ext.fishBestSizes + (caught.id to sizeCm) else ext.fishBestSizes
        val nextPantry = ext.pantry.toMutableMap().apply {
            this[caught.pantryKey] = (this[caught.pantryKey] ?: 0) + 1
        }
        persistIslandExtras(ext.copy(pantry = nextPantry, fishBestSizes = nextBest))

        viewModelScope.launch {
            repo.addShells(totalShells)
            if (isPerfect) sound.playHeart() else sound.playCoin()
            val recText = if (isNewRecord) " New record!" else ""
            emitToast("Caught ${caught.emoji} ${caught.label} ($sizeCm cm)! +$totalShells Shells.$recText")
        }
        return FishCatchResult(
            species = caught,
            sizeCm = sizeCm,
            isNewRecord = isNewRecord,
            isPerfect = isPerfect,
            bonusShells = bonusShells,
            totalShells = totalShells
        )
    }

    fun plantCrop(tileX: Int, tileY: Int, cropType: CropType) {
        val ext = _islandExtras.value
        if (ext.gardenPlots.any { it.tileX == tileX && it.tileY == tileY }) return
        val plot = GardenPlot(
            id = "plot_${tileX}_${tileY}_${UUID.randomUUID().toString().take(4)}",
            tileX = tileX,
            tileY = tileY,
            cropTypeName = cropType.name,
            plantedAtMs = System.currentTimeMillis(),
            watered = false
        )
        persistIslandExtras(ext.copy(gardenPlots = ext.gardenPlots + plot))
        sound.playPlace()
        emitToast("Planted ${cropType.ripeEmoji} ${cropType.label}! Water to grow 2× faster.")
    }

    fun waterGardenPlot(plotId: String) {
        val ext = _islandExtras.value
        val next = ext.gardenPlots.map { if (it.id == plotId) it.copy(watered = true) else it }
        persistIslandExtras(ext.copy(gardenPlots = next))
        sound.playPop()
        emitToast("Watered plot! It'll grow twice as fast 💧")
    }

    fun harvestGardenPlot(plotId: String) {
        val ext = _islandExtras.value
        val plot = ext.gardenPlots.firstOrNull { it.id == plotId } ?: return
        val crop = plot.cropType
        val nextPantry = ext.pantry.toMutableMap()
        nextPantry[crop.pantryKey] = (nextPantry[crop.pantryKey] ?: 0) + 1
        persistIslandExtras(
            ext.copy(
                gardenPlots = ext.gardenPlots.filterNot { it.id == plotId },
                pantry = nextPantry
            )
        )
        viewModelScope.launch {
            repo.addShells(crop.sellValue)
            sound.playCoin()
            emitToast("Harvested ${crop.ripeEmoji} ${crop.label}! (+${crop.sellValue} Shells)")
        }
    }

    fun removeGardenPlot(plotId: String) {
        val ext = _islandExtras.value
        persistIslandExtras(ext.copy(gardenPlots = ext.gardenPlots.filterNot { it.id == plotId }))
        sound.playPop()
        emitToast("Cleared garden plot.")
    }

    fun craftCozyRecipe(recipe: CozyRecipe) {
        val ext = _islandExtras.value
        val nextPantry = CozyActivitiesEngine.craftRecipe(recipe, ext.pantry)
        if (nextPantry == null) {
            sound.playSoftError()
            emitToast("Need more ingredients for ${recipe.label}!")
            return
        }
        persistIslandExtras(ext.copy(pantry = nextPantry))
        viewModelScope.launch {
            repo.addShells(recipe.shellReward)
            sound.playCoin()
            markDailyTaskComplete("cozy_rest")
            emitToast("Crafted ${recipe.emoji} ${recipe.label}! (+${recipe.shellReward} Shells)")
        }
    }

    fun giftPantryItemToCharacter(characterId: String, itemKey: String) {
        val ch = characters.value.firstOrNull { it.id == characterId } ?: return
        val ext = _islandExtras.value
        val count = ext.pantry[itemKey] ?: 0
        if (count <= 0) return
        val nextPantry = ext.pantry.toMutableMap()
        if (count <= 1) nextPantry.remove(itemKey) else nextPantry[itemKey] = count - 1
        persistIslandExtras(ext.copy(pantry = nextPantry))
        val recipe = CozyRecipe.entries.firstOrNull { it.outputKey == itemKey }
        val moodBoost = recipe?.moodBoost ?: 10
        val label = PantryLabels.labelFor(itemKey)
        val emoji = PantryLabels.emojiFor(itemKey)
        val now = System.currentTimeMillis()
        _charPositions.value = _charPositions.value[ch.id]?.let { cur ->
            _charPositions.value + (ch.id to cur.copy(
                bubbleText = "Thank you for the $label! $emoji",
                bubbleIcon = "heart",
                bubbleUntilMs = now + 4500L
            ))
        } ?: _charPositions.value
        viewModelScope.launch {
            repo.saveCharacter(ch.copy(mood = (ch.mood + moodBoost).coerceIn(10, 100)))
            repo.logLifeEvent("Shared $emoji $label with ${ch.name}!", "heart", listOf(ch.id), "SOCIAL")
            markDailyTaskComplete("chat_or_gift")
            sound.playHeart()
            emitToast("${ch.name} loved the $emoji $label! (+$moodBoost mood)")
        }
    }

    fun setVillagerJob(characterId: String, job: VillagerJob) {
        val ext = _islandExtras.value
        val nextJobs = ext.villagerJobs.toMutableMap()
        if (job == VillagerJob.NONE) nextJobs.remove(characterId) else nextJobs[characterId] = job.name
        persistIslandExtras(ext.copy(villagerJobs = nextJobs))
        val name = characters.value.firstOrNull { it.id == characterId }?.name ?: "Villager"
        sound.playPop()
        emitToast(if (job == VillagerJob.NONE) "$name is now free-roaming." else "$name is now the island's ${job.emoji} ${job.label}!")
    }

    fun setVillagerBirthday(characterId: String, month: Int, day: Int) {
        val ext = _islandExtras.value
        val next = ext.villagerBirthdays.toMutableMap()
        next[characterId] = "${month.coerceIn(1, 12)}-${day.coerceIn(1, 28)}"
        persistIslandExtras(ext.copy(villagerBirthdays = next))
        val name = characters.value.firstOrNull { it.id == characterId }?.name ?: "Villager"
        sound.playPop()
        emitToast("Set $name's birthday to ${CozyActivitiesEngine.formatMonthDay(month, day)} 🎂")
    }

    fun toggleLayeredAccessory(characterId: String, assetId: String) {
        val ext = _islandExtras.value
        val current = ext.extraAccessories[characterId]?.toMutableList() ?: mutableListOf()
        val added = if (assetId in current) {
            current.remove(assetId)
            false
        } else {
            if (current.size >= 4) current.removeAt(0)
            current.add(assetId)
            true
        }
        val nextMap = ext.extraAccessories.toMutableMap()
        if (current.isEmpty()) nextMap.remove(characterId) else nextMap[characterId] = current
        persistIslandExtras(ext.copy(extraAccessories = nextMap))
        sound.playPop()
        emitToast(if (added) "Layered accessory added!" else "Layered accessory removed.")
    }

    fun hangPostcardPoster(buildingId: String, floor: BuildingFloor, postcardId: String, slotIndex: Int) {
        val ext = _islandExtras.value
        val key = floor.storageKey(buildingId)
        val clampedSlot = slotIndex.coerceIn(0, 2)
        val filtered = ext.wallPosters.filterNot { it.floorStorageKey == key && it.slotIndex == clampedSlot }
        val poster = WallPoster(
            id = "poster_${UUID.randomUUID().toString().take(8)}",
            floorStorageKey = key,
            postcardId = postcardId,
            slotIndex = clampedSlot
        )
        persistIslandExtras(ext.copy(wallPosters = filtered + poster))
        sound.playPlace()
        emitToast("Hung postcard frame on wall slot ${clampedSlot + 1}!")
    }

    fun removeWallPoster(posterId: String) {
        val ext = _islandExtras.value
        persistIslandExtras(ext.copy(wallPosters = ext.wallPosters.filterNot { it.id == posterId }))
        sound.playPop()
        emitToast("Removed wall poster.")
    }

    fun saveIslandToSlot(slotIndex: Int, customName: String = "") {
        val idx = slotIndex.coerceIn(1, 3)
        val s = settings.value
        val ext = _islandExtras.value
        val existingName = ext.islandSlotsMeta.firstOrNull { it.slotIndex == idx }?.name
        val slotName = customName.trim().ifBlank { existingName ?: "Island Slot $idx" }
        val snap = IslandSlotSnapshot(
            slotIndex = idx,
            name = slotName,
            width = s.islandWidth,
            height = s.islandHeight,
            tiles = tiles.value.toList(),
            objects = placedObjects.value.toList(),
            tileElevations = ext.tileElevations,
            bridgeTiles = ext.bridgeTiles,
            stairTiles = ext.stairTiles,
            gardenPlots = ext.gardenPlots
        )
        val ok = IslandSlotStore.saveSlot(getApplication<Application>().filesDir, snap)
        if (ok) {
            val summaries = IslandSlotStore.listSummaries(getApplication<Application>().filesDir)
            persistIslandExtras(ext.copy(activeSlotIndex = idx, islandSlotsMeta = summaries))
            sound.playCoin()
            emitToast("Saved '$slotName' to Slot $idx!")
        } else {
            sound.playSoftError()
            emitToast("Could not save island slot.")
        }
    }

    fun loadIslandFromSlot(slotIndex: Int) {
        val idx = slotIndex.coerceIn(1, 3)
        val snap = IslandSlotStore.loadSlot(getApplication<Application>().filesDir, idx)
        if (snap == null || !snap.isValid()) {
            emitToast("Slot $idx is empty or invalid — save your island there first!")
            return
        }
        viewModelScope.launch {
            pushTerraformSnapshot("switch to ${snap.name}")
            val applied = repo.applyIslandSlotSnapshot(
                tiles = snap.tiles,
                objects = snap.objects,
                width = snap.width,
                height = snap.height
            )
            if (!applied) {
                sound.playSoftError()
                emitToast("Could not load slot $idx. Your current island is unchanged.")
                return@launch
            }
            val ext = _islandExtras.value
            val summaries = IslandSlotStore.listSummaries(getApplication<Application>().filesDir)
            persistIslandExtras(
                ext.copy(
                    tileElevations = snap.tileElevations,
                    bridgeTiles = snap.bridgeTiles,
                    stairTiles = snap.stairTiles,
                    gardenPlots = snap.gardenPlots,
                    activeSlotIndex = idx,
                    islandSlotsMeta = summaries
                )
            )
            clampEntitiesToBounds(snap.width, snap.height)
            sound.playCoin()
            emitToast("Loaded '${snap.name}' (${snap.width}×${snap.height})!")
        }
    }

    fun renameIslandSlot(slotIndex: Int, newName: String) {
        val updated = IslandSlotStore.renameSlot(getApplication<Application>().filesDir, slotIndex, newName)
        if (updated != null) {
            val summaries = IslandSlotStore.listSummaries(getApplication<Application>().filesDir)
            persistIslandExtras(_islandExtras.value.copy(islandSlotsMeta = summaries))
            sound.playPop()
            emitToast("Renamed slot to '${updated.name}'.")
        }
    }

    fun getUnlockedShopItems(): List<ShopItem> = StarterAssets.starterShopItems

    // --- Pixel Matching Mini-Game & Free Draw Studio ---
    private fun persistPixelMatchState(updated: PixelMatchCollectionState) {
        _pixelMatchState.value = updated
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            PixelMatchStore.save(getApplication<Application>().filesDir, updated)
        }
    }

    fun getPixelMatchOriginalFile(fileName: String?): java.io.File? =
        PixelMatchStore.originalImageFile(getApplication<Application>().filesDir, fileName)

    fun saveCustomPixelMatchChallenge(
        name: String,
        folder: String,
        width: Int,
        height: Int,
        pixels: IntArray,
        paletteArgb: List<Int>,
        originalPngBytes: ByteArray? = null
    ): PixelMatchChallenge {
        val id = "pm_cust_${UUID.randomUUID().toString().take(8)}"
        val safeW = width.coerceIn(8, 32)
        val safeH = height.coerceIn(8, 32)
        var origFileName: String? = null
        if (originalPngBytes != null && originalPngBytes.isNotEmpty()) {
            val candidate = "orig_${id}.png"
            if (PixelMatchStore.saveOriginalImage(getApplication<Application>().filesDir, candidate, originalPngBytes)) {
                origFileName = candidate
            }
        }
        val cleanName = com.example.security.SecurityGuards.clampText(name, 60)
            .ifBlank { "Custom ${safeW}×${safeH}" }
        val cleanFolder = com.example.security.SecurityGuards.clampText(folder, 32)
            .ifBlank { "Favorites" }
        val diff = PixelMatchEngine.classifyDifficulty(safeW, safeH, pixels)
        val challenge = PixelMatchChallenge(
            id = id,
            name = cleanName,
            folder = cleanFolder,
            width = safeW,
            height = safeH,
            difficulty = diff.name,
            encodedPixels = PixelBitmapUtils.encodePixels(pixels),
            paletteArgb = paletteArgb.ifEmpty { PixelMatchEngine.extractPalette(pixels, 16) },
            isBuiltIn = false,
            hasOriginalImage = origFileName != null,
            originalFileName = origFileName,
            createdAt = System.currentTimeMillis()
        )
        val cur = _pixelMatchState.value
        val nextFolders = if (cleanFolder in cur.folders) cur.folders else (cur.folders + cleanFolder).take(24)
        persistPixelMatchState(
            cur.copy(
                customChallenges = listOf(challenge) + cur.customChallenges,
                folders = nextFolders
            )
        )
        sound.playPlace()
        emitToast("Saved '$cleanName' to My Collection!")
        return challenge
    }

    fun renamePixelMatchChallenge(challengeId: String, newName: String) {
        val clean = com.example.security.SecurityGuards.clampText(newName, 60).ifBlank { return }
        val cur = _pixelMatchState.value
        val next = cur.customChallenges.map { if (it.id == challengeId) it.copy(name = clean) else it }
        persistPixelMatchState(cur.copy(customChallenges = next))
        sound.playPop()
        emitToast("Renamed to '$clean'.")
    }

    fun movePixelMatchChallengeToFolder(challengeId: String, folder: String) {
        val cleanFolder = com.example.security.SecurityGuards.clampText(folder, 32).ifBlank { "Favorites" }
        val cur = _pixelMatchState.value
        val nextList = cur.customChallenges.map { if (it.id == challengeId) it.copy(folder = cleanFolder) else it }
        val nextFolders = if (cleanFolder in cur.folders) cur.folders else (cur.folders + cleanFolder).take(24)
        persistPixelMatchState(cur.copy(customChallenges = nextList, folders = nextFolders))
        sound.playPop()
        emitToast("Moved to '$cleanFolder'.")
    }

    fun addPixelMatchFolder(folderName: String) {
        val clean = com.example.security.SecurityGuards.clampText(folderName, 32).ifBlank { return }
        val cur = _pixelMatchState.value
        if (clean in cur.folders) return
        persistPixelMatchState(cur.copy(folders = (cur.folders + clean).take(24)))
        sound.playPop()
        emitToast("Added folder '$clean'!")
    }

    fun deletePixelMatchChallenge(challengeId: String) {
        val cur = _pixelMatchState.value
        val target = cur.customChallenges.firstOrNull { it.id == challengeId } ?: return
        if (target.hasOriginalImage && target.originalFileName != null) {
            PixelMatchStore.deleteOriginalImage(getApplication<Application>().filesDir, target.originalFileName)
        }
        persistPixelMatchState(
            cur.copy(
                customChallenges = cur.customChallenges.filterNot { it.id == challengeId },
                bestScoresByChallengeId = cur.bestScoresByChallengeId - challengeId,
                bestStarsByChallengeId = cur.bestStarsByChallengeId - challengeId,
                playCountsByChallengeId = cur.playCountsByChallengeId - challengeId
            )
        )
        sound.playPop()
        emitToast("Deleted '${target.name}'.")
    }

    /**
     * Records a completed challenge run, awards Shells using Pixel Island's existing
     * currency, and automatically unlocks newly earned inventory items, palettes,
     * and collectibles without introducing any separate currency system.
     */
    fun recordPixelMatchResult(
        challenge: PixelMatchChallenge,
        score: PixelMatchScore
    ): Pair<Int, List<PixelMatchReward>> {
        val cur = _pixelMatchState.value
        val prevBest = cur.bestScoresByChallengeId[challenge.id] ?: 0
        val prevStars = cur.bestStarsByChallengeId[challenge.id] ?: 0
        val isFirstCompletion = prevBest < 50 && score.overall >= 50
        val isNewBest = score.overall > prevBest

        val nextScores = cur.bestScoresByChallengeId.toMutableMap().apply {
            this[challenge.id] = maxOf(prevBest, score.overall)
        }
        val nextStars = cur.bestStarsByChallengeId.toMutableMap().apply {
            this[challenge.id] = maxOf(prevStars, score.stars)
        }
        val nextPlays = cur.playCountsByChallengeId.toMutableMap().apply {
            this[challenge.id] = (this[challenge.id] ?: 0) + 1
        }

        val completedCount = nextScores.values.count { it >= 50 }
        val completedDiffs = mutableSetOf<MatchDifficulty>()
        val allKnown = PixelMatchEngine.builtInChallenges + cur.customChallenges
        nextScores.forEach { (id, sc) ->
            if (sc >= 50) {
                allKnown.firstOrNull { it.id == id }?.let { completedDiffs.add(it.difficultyEnum()) }
            }
        }
        if (score.overall >= 50) completedDiffs.add(challenge.difficultyEnum())

        val newlyUnlocked = PixelMatchRewardCatalog.all.filter { reward ->
            reward.id !in cur.claimedRewardIds &&
                completedCount >= reward.requiredCompleted &&
                (reward.requiredDifficulty == null || completedDiffs.any { it.sortOrder >= reward.requiredDifficulty.sortOrder })
        }

        val shellEarned = when {
            isFirstCompletion -> challenge.difficultyEnum().shellBonus
            isNewBest && score.overall >= 50 -> 10
            score.overall >= 35 -> 5
            else -> 0
        } + newlyUnlocked.sumOf { it.shellReward }

        val nextClaimed = cur.claimedRewardIds + newlyUnlocked.map { it.id }
        val nextCollectibles = cur.unlockedCollectibles + newlyUnlocked.mapNotNull { it.collectibleBadge }
        val updatedCustom = cur.customChallenges.map { c ->
            if (c.id == challenge.id) {
                c.copy(
                    bestScore = maxOf(c.bestScore, score.overall),
                    bestStars = maxOf(c.bestStars, score.stars),
                    playsCount = c.playsCount + 1
                )
            } else c
        }

        persistPixelMatchState(
            cur.copy(
                customChallenges = updatedCustom,
                bestScoresByChallengeId = nextScores,
                bestStarsByChallengeId = nextStars,
                playCountsByChallengeId = nextPlays,
                claimedRewardIds = nextClaimed,
                unlockedCollectibles = nextCollectibles
            )
        )

        viewModelScope.launch {
            if (shellEarned > 0) repo.addShells(shellEarned)
            for (reward in newlyUnlocked) {
                reward.shopItemId?.let { repo.unlockShopItem(it, cost = 0) }
                if (!reward.paletteName.isNullOrBlank() && reward.paletteColors.isNotEmpty()) {
                    repo.addNamedPalette(reward.paletteName, reward.paletteColors)
                }
            }
            if (score.overall >= 50) markDailyTaskComplete("create_studio")
            if (newlyUnlocked.isNotEmpty()) {
                sound.playHeart()
                emitToast("Unlocked ${newlyUnlocked.joinToString { it.title }}! +$shellEarned Shells")
            } else if (shellEarned > 0) {
                sound.playCoin()
                emitToast("Great art! +$shellEarned Shells")
            } else {
                sound.playPop()
            }
        }
        return shellEarned to newlyUnlocked
    }

    fun saveFreeDrawToStudio(
        name: String,
        category: AssetCategory,
        width: Int,
        height: Int,
        pixels: IntArray
    ) {
        val safeW = width.coerceIn(8, 64)
        val safeH = height.coerceIn(8, 64)
        val cleanName = com.example.security.SecurityGuards.clampText(name, 60)
            .ifBlank { "Pixel Art ${safeW}×${safeH}" }
        val asset = PixelAsset(
            id = "asset_pm_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            category = category,
            width = safeW,
            height = safeH,
            layers = listOf(PixelLayer("l1", "Layer 1", true, pixels.copyOf())),
            isStarter = false,
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repo.saveAsset(asset)
            markDailyTaskComplete("create_studio")
            sound.playPlace()
            emitToast("Saved '$cleanName' to Studio Art library!")
        }
    }
}
