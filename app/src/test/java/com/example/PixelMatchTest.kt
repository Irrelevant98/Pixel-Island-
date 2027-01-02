package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PixelMatchStore
import com.example.data.model.MatchCanvasSize
import com.example.data.model.MatchDifficulty
import com.example.data.model.PixelMatchChallenge
import com.example.data.model.PixelMatchCollectionState
import com.example.data.model.PixelMatchRewardCatalog
import com.example.data.seed.StarterAssets
import com.example.graphics.PixelBitmapUtils
import com.example.graphics.PixelMatchImageProcessor
import com.example.simulation.PixelMatchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PixelMatchTest {

    @Test
    fun `builtInChallenges cover all canvas sizes and difficulty tiers`() {
        val challenges = PixelMatchEngine.builtInChallenges
        val dims = challenges.map { it.width }.toSet()
        val diffs = challenges.map { it.difficultyEnum() }.toSet()

        assertEquals(MatchCanvasSize.entries.map { it.dim }.toSet(), dims)
        assertEquals(MatchDifficulty.entries.toSet(), diffs)
        challenges.forEach { c ->
            assertEquals(c.width, c.height)
            assertEquals(c.width * c.height, c.decodedPixels().size)
            assertTrue(c.paletteArgb.isNotEmpty())
        }
    }

    @Test
    fun `classifyDifficulty scales from simple 8x8 to detailed 32x32`() {
        val simple8 = IntArray(64) { if (it in 18..45) 0xFFD94F5C.toInt() else 0 }
        assertEquals(MatchDifficulty.BEGINNER, PixelMatchEngine.classifyDifficulty(8, 8, simple8))

        val palette16 = (0 until 14).map { i ->
            (0xFF shl 24) or (((i * 19) and 0xFF) shl 16) or (((i * 47) and 0xFF) shl 8) or ((i * 83) and 0xFF)
        }
        val complex32 = IntArray(32 * 32) { i -> palette16[(i * 3 + i / 32) % palette16.size] }
        assertEquals(MatchDifficulty.EXPERT, PixelMatchEngine.classifyDifficulty(32, 32, complex32))
    }

    @Test
    fun `evaluateCreation is forgiving for offsets, slight color shifts, and extras`() {
        val w = 8
        val h = 8
        val red = 0xFFD94F5C.toInt()
        val warmRed = 0xFFE25D64.toInt()
        val ref = IntArray(w * h)
        for (y in 2..5) for (x in 2..5) ref[y * w + x] = red

        // Exact match -> 100%, 3 stars
        val exact = PixelMatchEngine.evaluateCreation(ref, ref.copyOf(), w, h)
        assertEquals(100, exact.overall)
        assertEquals(3, exact.stars)

        // Blank canvas -> 0% with gentle prompt
        val blank = PixelMatchEngine.evaluateCreation(ref, IntArray(w * h), w, h)
        assertEquals(0, blank.overall)
        assertEquals(1, blank.stars)

        // Shifted right by 1px with slightly different color -> still high forgiving score
        val shifted = IntArray(w * h)
        for (y in 2..5) for (x in 3..6) shifted[y * w + x] = warmRed
        val shiftedScore = PixelMatchEngine.evaluateCreation(ref, shifted, w, h)
        assertTrue("Expected forgiving shifted score >= 70, got ${shiftedScore.overall}", shiftedScore.overall >= 70)
        assertTrue(shiftedScore.colorSimilarity >= 70)
        assertTrue(shiftedScore.shapeSilhouette >= 65)

        // Extra decorative pixels don't ruin an otherwise accurate match
        val withExtras = ref.copyOf()
        withExtras[0] = 0xFFFFD6E0.toInt()
        withExtras[7] = 0xFFFFD6E0.toInt()
        val extraScore = PixelMatchEngine.evaluateCreation(ref, withExtras, w, h)
        assertTrue("Expected generous score with decorative extras >= 88, got ${extraScore.overall}", extraScore.overall >= 88)
        assertEquals(3, extraScore.stars)
    }

    @Test
    fun `quantizeColors reduces palette to limit while keeping transparency`() {
        val pixels = IntArray(100) { i ->
            if (i < 20) 0
            else (0xFF shl 24) or ((i * 2) shl 16) or (((i * 5) and 0xFF) shl 8) or ((i * 9) and 0xFF)
        }
        val (out, palette) = PixelMatchEngine.quantizeColors(pixels, maxColors = 5)
        assertTrue("Expected <= 5 palette colors, got ${palette.size}", palette.size in 1..5)
        for (i in 0 until 20) assertEquals(0, out[i])
        val distinctOpaque = out.filter { ((it ushr 24) and 0xFF) > 0 }.toSet()
        assertTrue(distinctOpaque.size <= 5)
    }

    @Test
    fun `isSupportedUploadFormat accepts PNG JPG WEBP and rejects unsupported formats`() {
        val pngHeader = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D
        )
        val jpgHeader = byteArrayOf(
            0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0, 16, 0x4A, 0x46, 0x49, 0x46, 0, 1
        )
        val webpHeader = "RIFF\u0000\u0000\u0000\u0000WEBP".toByteArray(Charsets.ISO_8859_1)
        val gifHeader = "GIF89a\u0001\u0000\u0001\u0000\u0000\u0000".toByteArray(Charsets.ISO_8859_1)

        assertTrue(PixelMatchImageProcessor.isSupportedUploadFormat(pngHeader))
        assertTrue(PixelMatchImageProcessor.isSupportedUploadFormat(jpgHeader))
        assertTrue(PixelMatchImageProcessor.isSupportedUploadFormat(webpHeader))
        assertFalse(PixelMatchImageProcessor.isSupportedUploadFormat(gifHeader))
        assertFalse(PixelMatchImageProcessor.isSupportedUploadFormat(byteArrayOf()))
        assertFalse(PixelMatchImageProcessor.isSupportedUploadFormat(byteArrayOf(1, 2, 3)))
    }

    @Test
    fun `PixelMatchStore persists custom challenges safely and rejects path traversal`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tempRoot = File(context.cacheDir, "pm_store_test_${System.nanoTime()}").apply { mkdirs() }
        try {
            val validPng = byteArrayOf(
                0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0
            )
            assertFalse(PixelMatchStore.saveOriginalImage(tempRoot, "../escape.png", validPng))
            assertNull(PixelMatchStore.originalImageFile(tempRoot, "../../etc/passwd"))
            assertTrue(PixelMatchStore.saveOriginalImage(tempRoot, "orig_demo1.png", validPng))
            val savedOrig = PixelMatchStore.originalImageFile(tempRoot, "orig_demo1.png")
            assertNotNull(savedOrig)
            assertTrue(savedOrig!!.exists())

            val challenge = PixelMatchChallenge(
                id = "custom_1",
                name = "Test Flower",
                folder = "Garden",
                width = 8,
                height = 8,
                difficulty = MatchDifficulty.BEGINNER.name,
                encodedPixels = PixelBitmapUtils.encodePixels(IntArray(64) { 0xFF66BB6A.toInt() }),
                paletteArgb = listOf(0xFF66BB6A.toInt()),
                hasOriginalImage = true,
                originalFileName = "orig_demo1.png"
            )
            val evilChallenge = challenge.copy(
                id = "custom_evil",
                originalFileName = "../bad.png"
            )
            val state = PixelMatchCollectionState(
                customChallenges = listOf(challenge, evilChallenge),
                folders = listOf("Favorites", "Garden"),
                bestScoresByChallengeId = mapOf("custom_1" to 91),
                bestStarsByChallengeId = mapOf("custom_1" to 3)
            )
            assertTrue(PixelMatchStore.save(tempRoot, state))
            val loaded = PixelMatchStore.load(tempRoot)
            assertEquals(2, loaded.customChallenges.size)
            assertTrue(loaded.customChallenges[0].hasOriginalImage)
            assertEquals("orig_demo1.png", loaded.customChallenges[0].originalFileName)
            assertFalse(loaded.customChallenges[1].hasOriginalImage)
            assertNull(loaded.customChallenges[1].originalFileName)
            assertEquals(91, loaded.bestScoresByChallengeId["custom_1"])
            assertTrue(loaded.folders.contains("Garden"))

            assertTrue(PixelMatchStore.deleteOriginalImage(tempRoot, "orig_demo1.png"))
            assertFalse(savedOrig.exists())
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `reward catalog maps exclusively to valid existing Pixel Island items`() {
        val validShopIds = StarterAssets.starterShopItems.map { it.id }.toSet()
        PixelMatchRewardCatalog.all.forEach { reward ->
            reward.shopItemId?.let { id ->
                assertTrue("Unknown shopItemId in reward catalog: $id", id in validShopIds)
            }
            assertTrue(reward.shellReward >= 0)
        }
        assertTrue(PixelMatchRewardCatalog.all.any { it.paletteName != null && it.paletteColors.isNotEmpty() })
        assertTrue(PixelMatchRewardCatalog.all.any { it.collectibleBadge != null })
    }

    @Test
    fun `art studio and easel progression enforces unlock purchase placement and interaction`() {
        val studioAsset = StarterAssets.starterAssets.firstOrNull { it.id == com.example.data.model.ART_STUDIO_BUILDING_ASSET_ID }
        assertNotNull("Missing asset_bld_studio", studioAsset)
        val studioShop = StarterAssets.starterShopItems.firstOrNull { it.id == com.example.data.model.ART_STUDIO_SHOP_ID }
        assertNotNull("Missing shop_studio", studioShop)
        assertEquals(120, studioShop!!.price)
        assertFalse("Art Studio should start locked", com.example.data.model.ART_STUDIO_SHOP_ID in StarterAssets.starterUnlockedIds)

        val easelAsset = StarterAssets.starterAssets.firstOrNull { it.id == com.example.data.model.PIXEL_EASEL_ASSET_ID }
        assertNotNull("Missing asset_furn_easel", easelAsset)
        val easelShop = StarterAssets.starterShopItems.firstOrNull { it.id == com.example.data.model.PIXEL_EASEL_SHOP_ID }
        assertNotNull("Missing shop_easel", easelShop)
        assertEquals(com.example.data.model.PIXEL_EASEL_ASSET_ID, easelShop!!.assetId)
        assertEquals(45, easelShop.price)
        assertFalse("Easel should start locked and not auto-unlocked with Art Studio", com.example.data.model.PIXEL_EASEL_SHOP_ID in StarterAssets.starterUnlockedIds)

        // Purchase guard: requires Art Studio outside Sandbox
        assertFalse(com.example.data.model.canPurchaseEasel(isArtStudioUnlocked = false, isSandbox = false))
        assertTrue(com.example.data.model.canPurchaseEasel(isArtStudioUnlocked = true, isSandbox = false))
        assertTrue(com.example.data.model.canPurchaseEasel(isArtStudioUnlocked = false, isSandbox = true))

        // Outdoor island placement guard: easel is strictly Art Studio furniture
        assertFalse(com.example.data.model.canPlaceEaselOnIsland(com.example.data.model.PIXEL_EASEL_ASSET_ID))
        assertTrue(com.example.data.model.canPlaceEaselOnIsland("asset_furn_bed"))

        // Interior placement guard: only inside Art Studio when unlocked
        assertFalse(com.example.data.model.canPlaceEaselInBuilding("asset_bld_cottage", isEaselUnlocked = true, isSandbox = false))
        assertFalse(com.example.data.model.canPlaceEaselInBuilding("asset_bld_cafe", isEaselUnlocked = true, isSandbox = true))
        assertFalse(com.example.data.model.canPlaceEaselInBuilding(com.example.data.model.ART_STUDIO_BUILDING_ASSET_ID, isEaselUnlocked = false, isSandbox = false))
        assertTrue(com.example.data.model.canPlaceEaselInBuilding(com.example.data.model.ART_STUDIO_BUILDING_ASSET_ID, isEaselUnlocked = true, isSandbox = false))
        assertTrue(com.example.data.model.canPlaceEaselInBuilding(com.example.data.model.ART_STUDIO_BUILDING_ASSET_ID, isEaselUnlocked = false, isSandbox = true))

        // Multi-floor key resolution
        assertEquals("obj_studio", com.example.data.model.baseBuildingIdFromStorageKey("obj_studio"))
        assertEquals("obj_studio", com.example.data.model.baseBuildingIdFromStorageKey("obj_studio::SECOND_2F"))

        // Interaction guard: requires Art Studio + Easel unlocked + placed easel inside Art Studio
        assertFalse(com.example.data.model.canOpenPixelMatchFromEasel("asset_bld_cottage", com.example.data.model.PIXEL_EASEL_ASSET_ID, true, true, false))
        assertFalse(com.example.data.model.canOpenPixelMatchFromEasel(com.example.data.model.ART_STUDIO_BUILDING_ASSET_ID, "asset_furn_table", true, true, false))
        assertFalse(com.example.data.model.canOpenPixelMatchFromEasel(com.example.data.model.ART_STUDIO_BUILDING_ASSET_ID, com.example.data.model.PIXEL_EASEL_ASSET_ID, false, true, false))
        assertFalse(com.example.data.model.canOpenPixelMatchFromEasel(com.example.data.model.ART_STUDIO_BUILDING_ASSET_ID, com.example.data.model.PIXEL_EASEL_ASSET_ID, true, false, false))
        assertTrue(com.example.data.model.canOpenPixelMatchFromEasel(com.example.data.model.ART_STUDIO_BUILDING_ASSET_ID, com.example.data.model.PIXEL_EASEL_ASSET_ID, true, true, false))
        assertTrue(com.example.data.model.canOpenPixelMatchFromEasel(com.example.data.model.ART_STUDIO_BUILDING_ASSET_ID, com.example.data.model.PIXEL_EASEL_ASSET_ID, false, false, true))
    }

    @Test
    fun `repository keeps easel locked after buying art studio and persists placement inside studio`() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            com.example.data.local.PixelIslandDatabase::class.java
        ).allowMainThreadQueries().build()
        try {
            val repo = com.example.data.repository.PixelIslandRepository(db)
            repo.ensureSeeded()
            repo.addShells(200)

            // 1. Unlock Art Studio (120 Shells) -> easel must remain locked!
            assertTrue(repo.unlockShopItem(com.example.data.model.ART_STUDIO_SHOP_ID, 120))
            val unlockedAfterStudio = db.inventoryDao().getUnlockedOnce().map { it.itemId }.toSet()
            assertTrue(com.example.data.model.ART_STUDIO_SHOP_ID in unlockedAfterStudio)
            assertFalse(com.example.data.model.PIXEL_EASEL_SHOP_ID in unlockedAfterStudio)

            // 2. Place Art Studio on island
            val studioObj = com.example.data.local.PlacedObjectEntity(
                id = "obj_studio_test",
                assetId = com.example.data.model.ART_STUDIO_BUILDING_ASSET_ID,
                name = "Art Studio",
                category = com.example.data.model.AssetCategory.BUILDING.name,
                tileX = 4,
                tileY = 4,
                spanX = 2,
                spanY = 2,
                isBuilding = true,
                customLabel = "Art Studio"
            )
            repo.placeObject(studioObj)

            // 3. Purchase Easel (45 Shells)
            assertTrue(repo.unlockShopItem(com.example.data.model.PIXEL_EASEL_SHOP_ID, 45))
            val unlockedAfterEasel = db.inventoryDao().getUnlockedOnce().map { it.itemId }.toSet()
            assertTrue(com.example.data.model.PIXEL_EASEL_SHOP_ID in unlockedAfterEasel)

            // 4. Place Easel inside Art Studio
            val easelItem = com.example.data.local.HouseInteriorItemEntity(
                id = "int_easel_test",
                buildingId = studioObj.id,
                assetId = com.example.data.model.PIXEL_EASEL_ASSET_ID,
                name = "Pixel Easel",
                roomX = 3,
                roomY = 2
            )
            repo.placeInteriorItem(easelItem)

            val savedItems = db.worldDao().getInteriorsOnce()
            assertEquals(1, savedItems.count { it.buildingId == studioObj.id && it.assetId == com.example.data.model.PIXEL_EASEL_ASSET_ID })
            assertTrue(
                com.example.data.model.canOpenPixelMatchFromEasel(
                    buildingAssetId = studioObj.assetId,
                    itemAssetId = easelItem.assetId,
                    isArtStudioUnlocked = com.example.data.model.ART_STUDIO_SHOP_ID in unlockedAfterEasel,
                    isEaselUnlocked = com.example.data.model.PIXEL_EASEL_SHOP_ID in unlockedAfterEasel,
                    isSandbox = false
                )
            )
        } finally {
            db.close()
        }
    }
}
