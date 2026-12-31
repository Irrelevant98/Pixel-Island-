package com.example

import com.example.data.local.CharacterEntity
import com.example.data.model.PixelPoint
import com.example.data.model.PixelRect
import com.example.data.model.RelationshipStatus
import com.example.graphics.PixelBitmapUtils
import com.example.simulation.LifeSimulationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PixelIslandCoreTest {

    @Test
    fun floodFillReplacesConnectedRegionOnly() {
        val pixels = intArrayOf(
            1, 1, 2,
            1, 2, 2,
            2, 2, 1
        )
        val out = PixelBitmapUtils.floodFill(pixels, 3, 3, 0, 0, 9)
        assertEquals(9, out[0])
        assertEquals(9, out[1])
        assertEquals(9, out[3])
        assertEquals(2, out[2])
        assertEquals(1, out[8]) // disconnected island stays 1
    }

    @Test
    fun pixelPerfectFilterRemovesLCorner() {
        val stroke = listOf(PixelPoint(0, 0), PixelPoint(1, 0), PixelPoint(1, 1))
        val filtered = PixelBitmapUtils.filterPixelPerfect(stroke)
        assertEquals(listOf(PixelPoint(0, 0), PixelPoint(1, 1)), filtered)
    }

    @Test
    fun moveRectPixelsShiftsSelectionCleanly() {
        val px = intArrayOf(
            5, 0, 0,
            0, 0, 0,
            0, 0, 0
        )
        val moved = PixelBitmapUtils.moveRectPixels(px, 3, 3, PixelRect(0, 0, 0, 0), 1, 1)
        assertEquals(0, moved[0])
        assertEquals(5, moved[4])
    }

    @Test
    fun lifeSimulationMarryAndReconcileWorkDeterministically() {
        val a = CharacterEntity("a", "Maya", "she/her", "COZY", "", "Tea", "Sunflowers", "", "Warm", "", "s1", "p1")
        val b = CharacterEntity("b", "Theo", "he/him", "CURIOUS", "", "Shells", "Tea", "", "Witty", "", "s2", "p2")
        val married = LifeSimulationEngine.applyManualAction("marry", a, b, null)
        assertEquals(RelationshipStatus.MARRIED.name, married.updatedRelationship.status)
        assertEquals(100, married.updatedRelationship.friendship)
        assertTrue(married.updatedRelationship.romance == 100)

        val arguing = married.updatedRelationship.copy(isArguing = true, status = RelationshipStatus.ARGUING.name)
        val fixed = LifeSimulationEngine.applyManualAction("reconcile", a, b, arguing)
        assertEquals(false, fixed.updatedRelationship.isArguing)
    }

    @Test
    fun resizeGridPreservesPixelsFrom16To32() {
        val src = IntArray(16 * 16)
        src[0] = 0xFF112233.toInt()
        src[15 * 16 + 15] = 0xFF445566.toInt()
        val grown = PixelBitmapUtils.resizeGrid(src, 16, 16, 32, 32)
        assertEquals(32 * 32, grown.size)
        assertEquals(0xFF112233.toInt(), grown[0])
        assertEquals(0xFF445566.toInt(), grown[15 * 32 + 15])
        assertEquals(0, grown[31 * 32 + 31])
    }

    @Test
    fun undoRedoStackRevertsReappliesAndClearsRedoBranch() {
        val stack = com.example.graphics.PixelUndoRedoStack<Int>(maxDepth = 3)
        var current = 0

        stack.push(current); current = 1
        stack.push(current); current = 2
        stack.push(current); current = 3
        stack.push(current); current = 4 // drops oldest (0) because maxDepth = 3

        assertEquals(3, stack.undoCount)
        assertEquals(0, stack.redoCount)

        current = stack.undo(current)!!
        assertEquals(3, current)
        assertEquals(2, stack.undoCount)
        assertEquals(1, stack.redoCount)

        current = stack.redo(current)!!
        assertEquals(4, current)
        assertEquals(3, stack.undoCount)
        assertEquals(0, stack.redoCount)

        // Undo twice, then draw new stroke -> redo branch clears
        current = stack.undo(current)!!
        current = stack.undo(current)!!
        assertEquals(2, current)
        assertEquals(2, stack.redoCount)

        stack.push(current); current = 99
        assertEquals(0, stack.redoCount)
        assertEquals(2, stack.undoCount)
    }

    @Test
    fun mirrorPointsExpandsSymmetryCorrectly() {
        val pts = listOf(PixelPoint(1, 2))
        val both = PixelBitmapUtils.mirrorPoints(pts, width = 8, height = 8, mirrorX = true, mirrorY = true)
        assertEquals(4, both.size)
        assertTrue(PixelPoint(1, 2) in both)
        assertTrue(PixelPoint(6, 2) in both)
        assertTrue(PixelPoint(1, 5) in both)
        assertTrue(PixelPoint(6, 5) in both)
    }

    @Test
    fun rectangleAndEllipseRasterizersProduceExpectedBounds() {
        val outline = PixelBitmapUtils.rectanglePoints(1, 1, 3, 3, filled = false)
        assertEquals(8, outline.size)
        assertTrue(PixelPoint(2, 2) !in outline)

        val filled = PixelBitmapUtils.rectanglePoints(1, 1, 3, 3, filled = true)
        assertEquals(9, filled.size)
        assertTrue(PixelPoint(2, 2) in filled)

        val circleOutline = PixelBitmapUtils.ellipsePoints(0, 0, 6, 6, filled = false)
        assertTrue(circleOutline.isNotEmpty())
        assertTrue(PixelPoint(3, 3) !in circleOutline)

        val circleFilled = PixelBitmapUtils.ellipsePoints(0, 0, 6, 6, filled = true)
        assertTrue(PixelPoint(3, 3) in circleFilled)
    }

    @Test
    fun scaleGridNearestAndOverlayCompositingWork() {
        val tiny = intArrayOf(
            0xFFFF0000.toInt(), 0xFF00FF00.toInt(),
            0xFF0000FF.toInt(), 0xFFFFFFFF.toInt()
        )
        val scaled = PixelBitmapUtils.scaleGridNearest(tiny, 2, 2, 4, 4)
        assertEquals(16, scaled.size)
        assertEquals(0xFFFF0000.toInt(), scaled[0])
        assertEquals(0xFFFF0000.toInt(), scaled[1])
        assertEquals(0xFF00FF00.toInt(), scaled[2])
        assertEquals(0xFFFFFFFF.toInt(), scaled[15])

        val base = intArrayOf(0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt())
        val overlay = intArrayOf(0xFFFF0000.toInt(), 0, 0, 0)
        val comp = PixelBitmapUtils.compositeOverlays(2, 2, base, listOf(Triple(2, 2, overlay)))
        assertEquals(0xFFFF0000.toInt(), comp[0])
        assertEquals(0xFF000000.toInt(), comp[1])
    }

    @Test
    fun canvasTransformsFlipRotateAndNudgeCorrectly() {
        val grid = intArrayOf(
            1, 2,
            3, 4
        )
        val fh = PixelBitmapUtils.flipHorizontal(grid, 2, 2)
        assertEquals(listOf(2, 1, 4, 3), fh.toList())

        val fv = PixelBitmapUtils.flipVertical(grid, 2, 2)
        assertEquals(listOf(3, 4, 1, 2), fv.toList())

        val (rw, rh, rot) = PixelBitmapUtils.rotate90Cw(grid, 2, 2)
        assertEquals(2, rw)
        assertEquals(2, rh)
        assertEquals(listOf(3, 1, 4, 2), rot.toList())

        val nudged = PixelBitmapUtils.nudgePixels(grid, 2, 2, 1, 0)
        assertEquals(listOf(2, 1, 4, 3), nudged.toList())
    }

    @Test
    fun gifEncoderProducesValidAnimatedGif89aBytes() {
        val f1 = com.example.data.model.AnimationFrame("f1", 200, intArrayOf(0xFFFF0000.toInt(), 0, 0, 0xFF00FF00.toInt()))
        val f2 = com.example.data.model.AnimationFrame("f2", 200, intArrayOf(0, 0xFF0000FF.toInt(), 0xFFFFFFFF.toInt(), 0))
        val bytes = com.example.graphics.Gif89aEncoder.encode(2, 2, listOf(f1, f2), looping = true, exportScale = 2)
        assertTrue(bytes.size > 800)
        val header = String(bytes.copyOfRange(0, 6), Charsets.US_ASCII)
        assertEquals("GIF89a", header)
        assertEquals(0x3B.toByte(), bytes.last())
    }

    @Test
    fun giftEvaluationRewardsLovedGiftsMoreThanDisliked() {
        val ch = CharacterEntity("c", "Milo", "he/him", "COZY", "", "Tea brewing", "Warm tea", "Loud shells", "Warm", "", "s", "p")
        val (_, lovedMood, _) = LifeSimulationEngine.evaluateGiftReaction(ch, com.example.data.model.CozyGift.WARM_TEA)
        val (_, dislikedMood, _) = LifeSimulationEngine.evaluateGiftReaction(ch, com.example.data.model.CozyGift.SEA_SHELL)
        assertTrue(lovedMood > dislikedMood)
    }

    @Test
    fun bedItemDetectionMatchesBedsAndRejectsNonBeds() {
        assertTrue(com.example.data.model.isBedItem("Cozy Bed", "asset_furn_bed"))
        assertTrue(com.example.data.model.isBedItem("Mossy Futon", "asset_custom_1"))
        assertTrue(com.example.data.model.isBedItem("Oak Hammock", "asset_custom_2"))
        assertTrue(com.example.data.model.isBedItem("Camp Cot", "asset_custom_3"))
        assertEquals(false, com.example.data.model.isBedItem("Wooden Table", "asset_furn_table"))
        assertEquals(false, com.example.data.model.isBedItem("Flower Bed", "asset_plant_flowers"))
        assertEquals(false, com.example.data.model.isBedItem("Bedside Lamp", "asset_decor_lamp"))
    }

    @Test
    fun sleepingCharactersStayStationaryWithSleepBubble() {
        val ch = CharacterEntity("c1", "Maya", "she/her", "COZY", "", "Tea", "Sunflowers", "", "Warm", "", "s1", "p1")
        val tiles = (0 until 10).flatMap { x ->
            (0 until 10).map { y ->
                com.example.data.local.IslandTileEntity("${x}_$y", x, y, com.example.data.model.TileType.GRASS.name)
            }
        }
        val outdoorBed = com.example.data.local.PlacedObjectEntity(
            id = "bed_1",
            assetId = "asset_furn_bed",
            name = "Cozy Bed",
            category = com.example.data.model.AssetCategory.FURNITURE.name,
            tileX = 4,
            tileY = 6
        )
        val stepped = LifeSimulationEngine.stepCharacters(
            current = emptyMap(),
            characters = listOf(ch),
            tiles = tiles,
            width = 10,
            height = 10,
            speed = 2,
            isEvening = true,
            sleepingMap = mapOf("c1" to "bed_1"),
            outdoorBeds = listOf(outdoorBed)
        )
        val state = stepped["c1"]!!
        assertTrue(state.isSleeping)
        assertEquals("bed_1", state.sleepingBedId)
        assertEquals(4f, state.x)
        assertEquals(6f, state.y)
        assertEquals(4f, state.targetX)
        assertEquals(6f, state.targetY)
        assertEquals("sleep", state.bubbleIcon)
        assertEquals("Zzz...", state.bubbleText)

        val woken = LifeSimulationEngine.stepCharacters(
            current = stepped,
            characters = listOf(ch),
            tiles = tiles,
            width = 10,
            height = 10,
            speed = 1,
            isEvening = false,
            sleepingMap = emptyMap(),
            outdoorBeds = listOf(outdoorBed)
        )["c1"]!!
        assertEquals(false, woken.isSleeping)
        assertEquals(null, woken.sleepingBedId)
        assertEquals(null, woken.bubbleText)
    }

    @Test
    fun pathfindingRoutesAroundBuildingWithoutCrossingIt() {
        val tiles = (0 until 10).flatMap { x ->
            (0 until 10).map { y ->
                com.example.data.local.IslandTileEntity("${x}_$y", x, y, com.example.data.model.TileType.GRASS.name)
            }
        }
        val building = com.example.data.local.PlacedObjectEntity(
            id = "bld_1",
            assetId = "asset_bld_cottage",
            name = "Cottage",
            category = com.example.data.model.AssetCategory.BUILDING.name,
            tileX = 4,
            tileY = 4,
            spanX = 2,
            spanY = 2,
            isBuilding = true
        )
        val blocked = LifeSimulationEngine.blockedBuildingTiles(listOf(building))
        val walkableSet = tiles.map { it.x to it.y }.toSet()
        val path = LifeSimulationEngine.findPathAroundBuildings(
            start = PixelPoint(2, 4),
            goal = PixelPoint(7, 4),
            walkableSet = walkableSet,
            blocked = blocked,
            width = 10,
            height = 10
        )
        assertTrue(path.isNotEmpty())
        assertEquals(PixelPoint(7, 4), path.last())
        assertTrue(path.none { (it.x to it.y) in blocked })
        // Every step should be cardinal adjacent
        var prev = PixelPoint(2, 4)
        path.forEach { pt ->
            val manhattan = kotlin.math.abs(pt.x - prev.x) + kotlin.math.abs(pt.y - prev.y)
            assertEquals(1, manhattan)
            prev = pt
        }
    }

    @Test
    fun characterEntersBuildingWhenArrivingAtDoorAndExitsLater() {
        val ch = CharacterEntity("c1", "Maya", "she/her", "COZY", "", "Tea", "Sunflowers", "", "Warm", "", "s1", "p1", homeBuildingId = "bld_1")
        val tiles = (0 until 10).flatMap { x ->
            (0 until 10).map { y ->
                com.example.data.local.IslandTileEntity("${x}_$y", x, y, com.example.data.model.TileType.GRASS.name)
            }
        }
        val building = com.example.data.local.PlacedObjectEntity(
            id = "bld_1",
            assetId = "asset_bld_cottage",
            name = "Cottage",
            category = com.example.data.model.AssetCategory.BUILDING.name,
            tileX = 4,
            tileY = 4,
            spanX = 2,
            spanY = 2,
            isBuilding = true
        )
        val arriving = mapOf(
            "c1" to com.example.data.model.IslandCharacterState(
                characterId = "c1",
                x = 4f,
                y = 6f,
                targetX = 4f,
                targetY = 6f,
                pendingEnterBuildingId = "bld_1"
            )
        )
        val entered = LifeSimulationEngine.stepCharacters(
            current = arriving,
            characters = listOf(ch),
            tiles = tiles,
            width = 10,
            height = 10,
            speed = 1,
            buildings = listOf(building)
        )["c1"]!!
        assertEquals("bld_1", entered.insideBuildingId)
        assertEquals(null, entered.pendingEnterBuildingId)
        assertTrue(entered.insideUntilMs > System.currentTimeMillis())

        // Fast-forward past exit time -> character steps back outside at doorway
        val exiting = LifeSimulationEngine.stepCharacters(
            current = mapOf("c1" to entered.copy(insideUntilMs = System.currentTimeMillis() - 100L)),
            characters = listOf(ch),
            tiles = tiles,
            width = 10,
            height = 10,
            speed = 1,
            buildings = listOf(building)
        )["c1"]!!
        assertEquals(null, exiting.insideBuildingId)
        val blocked = LifeSimulationEngine.blockedBuildingTiles(listOf(building))
        assertTrue((exiting.x.toInt() to exiting.y.toInt()) !in blocked)
    }

    @Test
    fun characterBlockedByNewlyPlacedBuildingRelocatesSafely() {
        val ch = CharacterEntity("c1", "Theo", "he/him", "CURIOUS", "", "Shells", "Tea", "", "Witty", "", "s2", "p2")
        val tiles = (0 until 10).flatMap { x ->
            (0 until 10).map { y ->
                com.example.data.local.IslandTileEntity("${x}_$y", x, y, com.example.data.model.TileType.GRASS.name)
            }
        }
        val building = com.example.data.local.PlacedObjectEntity(
            id = "bld_new",
            assetId = "asset_bld_cafe",
            name = "Cafe",
            category = com.example.data.model.AssetCategory.BUILDING.name,
            tileX = 4,
            tileY = 4,
            spanX = 2,
            spanY = 2,
            isBuilding = true
        )
        val trapped = mapOf(
            "c1" to com.example.data.model.IslandCharacterState(
                characterId = "c1",
                x = 4f,
                y = 4f,
                targetX = 8f,
                targetY = 4f
            )
        )
        val rescued = LifeSimulationEngine.stepCharacters(
            current = trapped,
            characters = listOf(ch),
            tiles = tiles,
            width = 10,
            height = 10,
            speed = 1,
            buildings = listOf(building)
        )["c1"]!!
        val blocked = LifeSimulationEngine.blockedBuildingTiles(listOf(building))
        assertTrue((rescued.x.toInt() to rescued.y.toInt()) !in blocked)
        assertTrue(rescued.pathWaypoints.none { (it.x to it.y) in blocked })
    }

    @Test
    fun chipSynthRendersValidPcmAndWavBytes() {
        val preset = com.example.audio.ChipPresets.shellSparkleSfx
        val pcmFull = com.example.audio.ChipSynth.renderTrackPcm(preset, trimTrailingSilenceForSfx = false)
        val pcmTrimmed = com.example.audio.ChipSynth.renderTrackPcm(preset, trimTrailingSilenceForSfx = true)
        assertTrue(pcmFull.isNotEmpty())
        assertTrue(pcmTrimmed.isNotEmpty())
        assertTrue(pcmTrimmed.size < pcmFull.size)

        val wav = com.example.audio.ChipSynth.encodeWavBytes(pcmTrimmed)
        assertEquals("RIFF", String(wav.copyOfRange(0, 4), Charsets.US_ASCII))
        assertEquals("WAVE", String(wav.copyOfRange(8, 12), Charsets.US_ASCII))
        assertEquals("data", String(wav.copyOfRange(36, 40), Charsets.US_ASCII))
        assertEquals(44 + pcmTrimmed.size * 2, wav.size)
    }

    @Test
    fun chipTrackToggleRandomizeAndJsonRoundTripWork() {
        val blank = com.example.audio.ChipTrack(
            id = "chip_test",
            name = "Test Tune",
            waveform = com.example.audio.ChipWaveform.TRIANGLE,
            bpm = 140,
            octaveShift = -1,
            stepCount = 8,
            isSfx = false
        )
        val toggled = blank.toggleCell(2, 3).toggleCell(2, 8)
        assertEquals(setOf(3, 8), toggled.normalizedSteps()[2])
        val json = toggled.toJsonString()
        val restored = com.example.audio.ChipTrack.fromJsonString(json)!!
        assertEquals(toggled.id, restored.id)
        assertEquals(toggled.name, restored.name)
        assertEquals(toggled.waveform, restored.waveform)
        assertEquals(toggled.bpm, restored.bpm)
        assertEquals(toggled.octaveShift, restored.octaveShift)
        assertEquals(setOf(3, 8), restored.normalizedSteps()[2])

        val randomTune = com.example.audio.ChipSynth.randomizeTrack(blank, seed = 99L)
        assertTrue(randomTune.normalizedSteps().any { it.isNotEmpty() })
        assertTrue(randomTune.normalizedBassSteps().any { it.isNotEmpty() })
    }

    @Test
    fun interactiveFurnitureClassifiersMatchExpectedItems() {
        assertTrue(com.example.data.model.isSeatItem("Cozy Chair", "asset_furn_chair"))
        assertTrue(com.example.data.model.isSeatItem("Garden Bench", "asset_custom_1"))
        assertEquals(false, com.example.data.model.isSeatItem("Oak Table", "asset_furn_table"))

        assertTrue(com.example.data.model.isTableItem("Cafe Table", "asset_furn_table"))
        assertTrue(com.example.data.model.isTableItem("Tea Counter", "asset_custom_2"))
        assertEquals(false, com.example.data.model.isTableItem("Lamp Post", "asset_decor_lamp"))

        assertTrue(com.example.data.model.isLampItem("Warm Lamp", "asset_decor_lamp"))
        assertTrue(com.example.data.model.isLampItem("Paper Lantern", "asset_custom_3"))
        assertEquals(false, com.example.data.model.isLampItem("Cozy Bed", "asset_furn_bed"))
    }

    @Test
    fun pickDialogueLineRespectsTimeAndMoodTags() {
        val ch = CharacterEntity(
            id = "c1", name = "Maya", pronouns = "she/her", personality = "COZY",
            personalityDescription = "", hobbies = "Tea", likes = "Sunflowers", dislikes = "",
            dialogueStyle = "Warm",
            customLines = "[morning] Bright morning tea!\n[night] Starry island night!\n[happy] Feeling wonderful!\n[tired] Need a cozy nap...",
            spriteAssetId = "s1", portraitAssetId = "p1", mood = 85
        )
        repeat(10) {
            val dayLine = LifeSimulationEngine.pickDialogueLine(ch, isEvening = false)
            assertTrue(dayLine == "Bright morning tea!" || dayLine == "Feeling wonderful!")
        }
        val tiredNight = ch.copy(mood = 30)
        repeat(10) {
            val nightLine = LifeSimulationEngine.pickDialogueLine(tiredNight, isEvening = true)
            assertTrue(nightLine == "Starry island night!" || nightLine == "Need a cozy nap...")
        }
    }

    @Test
    fun petsNapAtOutdoorBedDuringEvening() {
        val tiles = (0 until 8).flatMap { x ->
            (0 until 8).map { y ->
                com.example.data.local.IslandTileEntity("${x}_$y", x, y, com.example.data.model.TileType.GRASS.name)
            }
        }
        val pet = com.example.data.local.PlacedObjectEntity(
            id = "pet_1", assetId = "asset_pet_cat", name = "Mochi",
            category = com.example.data.model.AssetCategory.PET.name, tileX = 3, tileY = 3
        )
        val bed = com.example.data.local.PlacedObjectEntity(
            id = "bed_1", assetId = "asset_furn_bed", name = "Cozy Bed",
            category = com.example.data.model.AssetCategory.FURNITURE.name, tileX = 3, tileY = 3
        )
        val out = LifeSimulationEngine.stepPets(
            current = emptyMap(),
            pets = listOf(pet),
            characters = emptyList(),
            charPositions = emptyMap(),
            tiles = tiles,
            buildings = emptyList(),
            outdoorBeds = listOf(bed),
            width = 8,
            height = 8,
            isEvening = true
        )
        assertTrue(out["pet_1"]?.isNapping == true)
    }

    @Test
    fun spawnBeachShellsOnlyUsesOpenSandTiles() {
        val tiles = listOf(
            com.example.data.local.IslandTileEntity("0_0", 0, 0, com.example.data.model.TileType.SAND.name),
            com.example.data.local.IslandTileEntity("1_0", 1, 0, com.example.data.model.TileType.SAND.name),
            com.example.data.local.IslandTileEntity("2_0", 2, 0, com.example.data.model.TileType.GRASS.name)
        )
        val blocker = com.example.data.local.PlacedObjectEntity(
            id = "obj_1", assetId = "asset_plant_tree", name = "Palm",
            category = com.example.data.model.AssetCategory.PLANT.name, tileX = 0, tileY = 0
        )
        val spawned = LifeSimulationEngine.spawnBeachShells(emptyList(), tiles, listOf(blocker), maxCount = 3)
        assertEquals(1, spawned.size)
        assertEquals(1, spawned[0].tileX)
        assertEquals(0, spawned[0].tileY)
    }

    @Test
    fun chipTrack32StepsDualTrackBassAndLibraryBackupRoundTrip() {
        val track = com.example.audio.ChipTrack(
            id = "chip_dual_32",
            name = "Moonlit 32",
            waveform = com.example.audio.ChipWaveform.SQUARE,
            bassWaveform = com.example.audio.ChipWaveform.TRIANGLE,
            bpm = 132,
            octaveShift = 0,
            stepCount = 16,
            isSfx = false
        ).withStepCount(32)
            .toggleCell(0, 3, isBass = false)
            .toggleCell(31, 7, isBass = true)

        assertEquals(32, track.stepCount)
        assertEquals(setOf(7), track.normalizedBassSteps()[31])
        val pcm = com.example.audio.ChipSynth.renderTrackPcm(track)
        assertTrue(pcm.isNotEmpty())
        assertTrue(pcm.any { it.toInt() != 0 })

        val lib = com.example.audio.ChipLibraryState(
            tracks = com.example.audio.ChipPresets.all + track,
            assignments = mapOf(
                com.example.audio.ChipSfxSlot.MUSIC_NIGHT to track.id,
                com.example.audio.ChipSfxSlot.MUSIC_INDOOR to com.example.audio.ChipPresets.starlightLullaby.id
            )
        )
        val json = com.example.audio.ChipTrackStore.exportJson(lib)
        val restored = com.example.audio.ChipTrackStore.importJson(json)!!
        assertEquals(track.id, restored.assignments[com.example.audio.ChipSfxSlot.MUSIC_NIGHT])
        assertEquals(com.example.audio.ChipPresets.starlightLullaby.id, restored.assignments[com.example.audio.ChipSfxSlot.MUSIC_INDOOR])
        val restoredTrack = restored.tracks.first { it.id == track.id }
        assertEquals(32, restoredTrack.stepCount)
        assertEquals(setOf(7), restoredTrack.normalizedBassSteps()[31])
        assertEquals(com.example.audio.ChipWaveform.TRIANGLE, restoredTrack.bassWaveform)
    }

    @Test
    fun buildingFloorStorageKeysKeepMain1FBackwardCompatible() {
        assertEquals("bld_home", com.example.data.model.BuildingFloor.MAIN_1F.storageKey("bld_home"))
        assertEquals("bld_home::BASEMENT", com.example.data.model.BuildingFloor.BASEMENT.storageKey("bld_home"))
        assertEquals("bld_home::SECOND_2F", com.example.data.model.BuildingFloor.SECOND_2F.storageKey("bld_home"))
        assertEquals("bld_home::LOFT", com.example.data.model.BuildingFloor.LOFT.storageKey("bld_home"))
    }

    @Test
    fun floorPlanPresetsLeaveDoorwayOpenAndProduceDistinctShapes() {
        val (lCut, _) = com.example.data.model.FloorPlanPreset.L_SHAPE.buildMask(8, 6)
        assertTrue(lCut.isNotEmpty())
        assertTrue("4_5" !in lCut)

        val (cCut, _) = com.example.data.model.FloorPlanPreset.CROSS_HALL.buildMask(10, 7)
        assertTrue("0_0" in cCut && "9_6" in cCut)
        assertTrue("5_6" !in cCut)

        val (_, divWall) = com.example.data.model.FloorPlanPreset.COURTYARD.buildMask(8, 6)
        assertTrue(divWall.isNotEmpty())
        assertTrue("4_5" !in divWall)
    }

    @Test
    fun terraformBrushSizesGenerateExpectedFootprints() {
        assertEquals(1, com.example.simulation.TerraformEngine.brushCells(5, 5, 1, 12, 10).size)
        assertEquals(4, com.example.simulation.TerraformEngine.brushCells(5, 5, 2, 12, 10).size)
        assertEquals(9, com.example.simulation.TerraformEngine.brushCells(5, 5, 3, 12, 10).size)
        // Corner clamping keeps all coordinates in bounds
        val corner = com.example.simulation.TerraformEngine.brushCells(0, 0, 3, 12, 10)
        assertEquals(4, corner.size)
        assertTrue(corner.all { it.first in 0..1 && it.second in 0..1 })
    }

    @Test
    fun terraformSmoothShorelinesBlendsGrassToSandAndWaterToDeepWater() {
        val tiles = (0 until 7).flatMap { y ->
            (0 until 7).map { x ->
                com.example.data.local.IslandTileEntity(
                    "${x}_${y}", x, y, com.example.data.model.TileType.GRASS.name
                )
            }
        }
        val result = com.example.simulation.TerraformEngine.applyBrush(
            cx = 3, cy = 3,
            brush = com.example.data.model.TerraformBrush.CARVE_RIVER,
            brushSize = 1,
            currentTiles = tiles,
            currentElevations = mapOf("3_3" to 2),
            currentBridges = emptySet(),
            currentStairs = setOf("3_3"),
            width = 7, height = 7
        )
        val updated = result.updatedTiles.associateBy { "${it.x}_${it.y}" }
        assertEquals(com.example.data.model.TileType.WATER.name, updated["3_3"]?.tileType)
        assertEquals(com.example.data.model.TileType.SAND.name, updated["3_2"]?.tileType)
        assertEquals(null, result.tileElevations["3_3"])
        assertTrue("3_3" !in result.stairTiles)
    }

    @Test
    fun allIslandShapePresetsGenerateValidWalkableLandAndTwinBridge() {
        com.example.data.model.IslandShapePreset.entries.forEach { preset ->
            val res = com.example.simulation.TerraformEngine.generateShapePreset(preset, 16, 12)
            assertEquals(16 * 12, res.tiles.size)
            val landCount = res.tiles.count { !com.example.simulation.TerraformEngine.isWater(it.tileType) }
            assertTrue("Expected land tiles for ${preset.name}", landCount >= 20)
            if (preset == com.example.data.model.IslandShapePreset.TWIN_ISLES) {
                assertTrue("Twin Isles should include a starter bridge", res.bridgeTiles.isNotEmpty())
            }
        }
    }

    @Test
    fun pathfindingCrossesBridgeAndRequiresStairsForCliffElevation() {
        // Horizontal line: (0,0) grass elev 0, (1,0) water bridge, (2,0) grass elev 0, (3,0) grass elev 1
        val walkable = setOf(0 to 0, 2 to 0, 3 to 0)
        val bridgePath = LifeSimulationEngine.findPathAroundBuildings(
            start = PixelPoint(0, 0),
            goal = PixelPoint(2, 0),
            walkableSet = walkable,
            blocked = emptySet(),
            width = 4,
            height = 1,
            bridgeTiles = setOf("1_0")
        )
        assertEquals(listOf(PixelPoint(1, 0), PixelPoint(2, 0)), bridgePath)

        // Cliff without stair is blocked
        val blockedCliff = LifeSimulationEngine.findPathAroundBuildings(
            start = PixelPoint(2, 0),
            goal = PixelPoint(3, 0),
            walkableSet = walkable,
            blocked = emptySet(),
            width = 4,
            height = 1,
            tileElevations = mapOf("3_0" to 1)
        )
        assertTrue(blockedCliff.isEmpty())

        // Cliff with stair ramp is reachable
        val stairPath = LifeSimulationEngine.findPathAroundBuildings(
            start = PixelPoint(2, 0),
            goal = PixelPoint(3, 0),
            walkableSet = walkable,
            blocked = emptySet(),
            width = 4,
            height = 1,
            stairTiles = setOf("3_0"),
            tileElevations = mapOf("3_0" to 1)
        )
        assertEquals(listOf(PixelPoint(3, 0)), stairPath)
    }

    @Test
    fun resizeIslandGrowingAndShrinkingPreserveBuildingsAndBounds() {
        val initial = com.example.simulation.TerraformEngine.generateShapePreset(
            com.example.data.model.IslandShapePreset.CRESCENT, 16, 12
        )
        val cottage = com.example.data.local.PlacedObjectEntity(
            id = "bld_cottage",
            assetId = "asset_bld_cottage",
            name = "Cottage",
            category = com.example.data.model.AssetCategory.BUILDING.name,
            tileX = 4,
            tileY = 4,
            spanX = 2,
            spanY = 2,
            isBuilding = true
        )
        val grown = com.example.simulation.TerraformEngine.resizeIsland(
            oldWidth = 16, oldHeight = 12,
            newWidth = 36, newHeight = 26,
            currentTiles = initial.tiles,
            currentObjects = listOf(cottage),
            currentElevations = mapOf("5_5" to 2),
            currentBridges = setOf("1_1"),
            currentStairs = setOf("5_5")
        )
        assertEquals(36 * 26, grown.tiles.size)
        assertEquals(10, grown.offsetX)
        assertEquals(7, grown.offsetY)
        assertEquals(1, grown.objects.size)
        val grownTileMap = grown.tiles.associateBy { "${it.x}_${it.y}" }
        assertEquals(com.example.data.model.TileType.DEEP_WATER.name, grownTileMap["0_0"]?.tileType)
        assertEquals(2, grown.tileElevations["15_12"])
        assertTrue("15_12" in grown.stairTiles)

        val shrunk = com.example.simulation.TerraformEngine.resizeIsland(
            oldWidth = 36, oldHeight = 26,
            newWidth = 12, newHeight = 9,
            currentTiles = grown.tiles,
            currentObjects = grown.objects,
            currentElevations = grown.tileElevations,
            currentBridges = grown.bridgeTiles,
            currentStairs = grown.stairTiles
        )
        assertEquals(12 * 9, shrunk.tiles.size)
        assertEquals(1, shrunk.objects.size)
        val kept = shrunk.objects.first()
        val shrunkTileMap = shrunk.tiles.associateBy { "${it.x}_${it.y}" }
        for (dy in 0 until kept.spanY) {
            for (dx in 0 until kept.spanX) {
                val cell = shrunkTileMap["${kept.tileX + dx}_${kept.tileY + dy}"]
                assertTrue("Object footprint must stay inside map", cell != null)
                assertTrue("Object footprint must stay on dry land", !com.example.simulation.TerraformEngine.isWater(cell!!.tileType))
            }
        }
    }

    @Test
    fun islandSizePresetsExposeSmallMediumAndLarge() {
        assertEquals("Small", com.example.data.model.IslandSizePreset.TINY.label)
        assertEquals("12×9", com.example.data.model.IslandSizePreset.TINY.sizeLabel)
        assertEquals("Medium", com.example.data.model.IslandSizePreset.MEDIUM.label)
        assertEquals("22×16", com.example.data.model.IslandSizePreset.MEDIUM.sizeLabel)
        assertEquals("Large", com.example.data.model.IslandSizePreset.LARGE.label)
        assertEquals("28×21", com.example.data.model.IslandSizePreset.LARGE.sizeLabel)
    }

    @Test
    fun gardenCropGrowsTwiceAsFastWhenWatered() {
        val dry = com.example.data.model.GardenPlot(
            id = "p1", tileX = 4, tileY = 4,
            cropTypeName = com.example.data.model.CropType.WILDFLOWER.name,
            plantedAtMs = 0L, watered = false
        )
        val wet = dry.copy(watered = true)
        val halfTime = com.example.data.model.CropType.WILDFLOWER.growthMs / 2L
        assertEquals(0.5f, com.example.simulation.CozyActivitiesEngine.computeCropProgress(dry, halfTime), 0.01f)
        assertEquals(1.0f, com.example.simulation.CozyActivitiesEngine.computeCropProgress(wet, halfTime), 0.01f)
        assertEquals(2, com.example.simulation.CozyActivitiesEngine.computeCropStage(wet, halfTime))
    }

    @Test
    fun cozyRecipeCraftingConsumesSpecificAndAnyFishIngredients() {
        val startPantry = mapOf("crop_berry" to 1, "crop_wildflower" to 1, "fish_sunfish" to 1)
        assertTrue(com.example.simulation.CozyActivitiesEngine.canCraft(com.example.data.model.CozyRecipe.BERRY_TART, startPantry))
        val afterTart = com.example.simulation.CozyActivitiesEngine.craftRecipe(com.example.data.model.CozyRecipe.BERRY_TART, startPantry)
        assertTrue(afterTart != null)
        assertEquals(1, afterTart!!["dish_berry_tart"])
        assertEquals(null, afterTart["crop_berry"])

        val afterFish = com.example.simulation.CozyActivitiesEngine.craftRecipe(com.example.data.model.CozyRecipe.GRILLED_FISH, afterTart)
        assertTrue(afterFish != null)
        assertEquals(1, afterFish!!["dish_grilled_fish"])
        assertEquals(0, com.example.simulation.CozyActivitiesEngine.totalFishCount(afterFish))
    }

    @Test
    fun bulletinBoardPrioritizesTodayEventsAndFishingDetectsOceanVsPond() {
        val ch = com.example.data.local.CharacterEntity(
            id = "c_today",
            name = "Momo",
            pronouns = "they/them",
            personality = "COZY",
            personalityDescription = "Warm baker",
            hobbies = "Baking",
            likes = "Tea",
            dislikes = "Rain",
            dialogueStyle = "Warm",
            customLines = "",
            spriteAssetId = "s",
            portraitAssetId = "p"
        )
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.MONTH, 5) // June (0-indexed)
            set(java.util.Calendar.DAY_OF_MONTH, 15)
        }
        val items = com.example.simulation.CozyActivitiesEngine.buildBulletinEvents(
            characters = listOf(ch),
            birthdays = mapOf("c_today" to "6-15"),
            calendar = cal
        )
        assertEquals(0, items.first().daysAway)
        assertTrue(items.first().isBirthday)

        val tileMap = mapOf(
            (0 to 5) to com.example.data.local.IslandTileEntity("0_5", 0, 5, com.example.data.model.TileType.WATER.name),
            (5 to 5) to com.example.data.local.IslandTileEntity("5_5", 5, 5, com.example.data.model.TileType.WATER.name)
        )
        assertTrue(com.example.simulation.CozyActivitiesEngine.isOceanTile(0, 5, 12, 10, tileMap))
        assertTrue(!com.example.simulation.CozyActivitiesEngine.isOceanTile(5, 5, 12, 10, tileMap))
    }

    @Test
    fun fishingLengthStaysInBoundsAndPerfectCatchSkewsLarger() {
        val species = com.example.data.model.FishSpecies.LOTUS_CARP
        val minPerfect = species.minCm + 0.55f * (species.maxCm - species.minCm) - 0.1f
        repeat(40) { idx ->
            val rng = kotlin.random.Random(idx + 100)
            val normal = com.example.simulation.CozyActivitiesEngine.computeFishLengthCm(species, isPerfect = false, random = rng)
            assertTrue("Normal catch $normal below min", normal >= species.minCm - 0.05f)
            assertTrue("Normal catch $normal above max", normal <= species.maxCm + 0.05f)

            val perfect = com.example.simulation.CozyActivitiesEngine.computeFishLengthCm(species, isPerfect = true, random = rng)
            assertTrue("Perfect catch $perfect below skew floor $minPerfect", perfect >= minPerfect)
            assertTrue("Perfect catch $perfect above max", perfect <= species.maxCm + 0.05f)
        }
    }

    @Test
    fun findBestFishingSpotPrefersInteriorPondOverOceanEdge() {
        val tiles = listOf(
            com.example.data.local.IslandTileEntity("0_5", 0, 5, com.example.data.model.TileType.WATER.name),
            com.example.data.local.IslandTileEntity("5_5", 5, 5, com.example.data.model.TileType.WATER.name),
            com.example.data.local.IslandTileEntity("4_5", 4, 5, com.example.data.model.TileType.GRASS.name)
        )
        val tileMap = tiles.associateBy { it.x to it.y }
        val spot = com.example.simulation.CozyActivitiesEngine.findBestFishingSpot(12, 10, tiles, tileMap)
        assertEquals(5 to 5, spot)
    }

    @Test
    fun eveningRiverPickAlwaysReturnsRiverPondSpecies() {
        repeat(30) { idx ->
            val caught = com.example.simulation.CozyActivitiesEngine.pickFish(
                isOceanEdge = false,
                isEvening = true,
                random = kotlin.random.Random(idx * 17 + 3)
            )
            assertEquals(com.example.data.model.FishWaterKind.RIVER_POND, caught.waterKind)
        }
    }

    @Test
    fun assetCategoryGroupsCoverAllCategoriesWithoutDuplicates() {
        val grouped = com.example.ui.components.AssetCategoryGroup.entries.flatMap { it.categories }
        assertEquals(com.example.data.model.AssetCategory.entries.size, grouped.size)
        assertEquals(com.example.data.model.AssetCategory.entries.toSet(), grouped.toSet())
        com.example.data.model.AssetCategory.entries.forEach { cat ->
            val owner = com.example.ui.components.AssetCategoryGroup.of(cat)
            assertTrue(cat in owner.categories)
        }
    }
}


