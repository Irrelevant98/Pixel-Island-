package com.example.data.model

import com.example.graphics.PixelBitmapUtils

/** Difficulty tiers computed from canvas size, palette color count, and visual complexity. */
enum class MatchDifficulty(val label: String, val sortOrder: Int, val shellBonus: Int) {
    BEGINNER("Beginner", 0, 15),
    INTERMEDIATE("Intermediate", 1, 25),
    ADVANCED("Advanced", 2, 40),
    EXPERT("Expert", 3, 60)
}

/** Allowed canvas resolutions for the Pixel Matching mini-game and Free Draw mode. */
enum class MatchCanvasSize(val dim: Int, val label: String) {
    SIZE_8(8, "8×8"),
    SIZE_12(12, "12×12"),
    SIZE_16(16, "16×16"),
    SIZE_32(32, "32×32");

    companion object {
        fun fromDim(dim: Int): MatchCanvasSize =
            entries.minByOrNull { kotlin.math.abs(it.dim - dim) } ?: SIZE_16
    }
}

/** Existing Pixel Island reward types granted by Pixel Matching (no separate currency). */
enum class MatchRewardKind(val label: String) {
    FURNITURE("Furniture"),
    CLOTHING("Clothing & Accessory"),
    DECORATION("Decoration"),
    PALETTE("Color Palette"),
    COLLECTIBLE("Collectible")
}

data class PixelMatchReward(
    val id: String,
    val title: String,
    val description: String,
    val kind: MatchRewardKind,
    val requiredCompleted: Int,
    val requiredDifficulty: MatchDifficulty? = null,
    val shopItemId: String? = null,
    val shellReward: Int = 0,
    val paletteName: String? = null,
    val paletteColors: List<Int> = emptyList(),
    val collectibleBadge: String? = null
)

/** Forgiving multi-dimensional evaluation of a player's pixel creation. */
data class PixelMatchScore(
    val colorSimilarity: Int,   // 0..100
    val shapeSilhouette: Int,   // 0..100
    val detailPlacement: Int,   // 0..100
    val completion: Int,        // 0..100
    val overall: Int,           // 0..100
    val stars: Int,             // 1..3
    val feedbackTitle: String,
    val feedbackMessage: String
)

/** Serializable record stored in PixelMatchStore (both custom uploaded challenges and progress). */
data class PixelMatchChallenge(
    val id: String,
    val name: String,
    val folder: String = "Favorites",
    val width: Int,
    val height: Int,
    val difficulty: String = MatchDifficulty.BEGINNER.name,
    val encodedPixels: String,
    val paletteArgb: List<Int>,
    val isBuiltIn: Boolean = false,
    val hasOriginalImage: Boolean = false,
    val originalFileName: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val bestScore: Int = 0,
    val bestStars: Int = 0,
    val playsCount: Int = 0
) {
    fun difficultyEnum(): MatchDifficulty =
        runCatching { MatchDifficulty.valueOf(difficulty) }.getOrDefault(MatchDifficulty.BEGINNER)

    fun decodedPixels(): IntArray =
        PixelBitmapUtils.decodePixels(encodedPixels, (width * height).coerceIn(1, 1024))
}

data class PixelMatchCollectionState(
    val customChallenges: List<PixelMatchChallenge> = emptyList(),
    val bestScoresByChallengeId: Map<String, Int> = emptyMap(),
    val bestStarsByChallengeId: Map<String, Int> = emptyMap(),
    val playCountsByChallengeId: Map<String, Int> = emptyMap(),
    val claimedRewardIds: Set<String> = emptySet(),
    val unlockedCollectibles: Set<String> = emptySet(),
    val folders: List<String> = listOf("Favorites", "Cozy Photos", "Nature", "Characters")
) {
    fun completedChallengeCount(): Int =
        bestScoresByChallengeId.values.count { it >= 50 }
}

/** Curated rewards tied strictly to existing Pixel Island inventory, palettes, and Shells. */
object PixelMatchRewardCatalog {
    val all: List<PixelMatchReward> = listOf(
        PixelMatchReward(
            id = "pm_rew_palette_pastel",
            title = "Studio Pastel Palette",
            description = "Unlocks 8 soft pastel colors in Pixel Editor.",
            kind = MatchRewardKind.PALETTE,
            requiredCompleted = 1,
            paletteName = "Match Pastel",
            paletteColors = listOf(
                0xFFFFD6E0.toInt(), 0xFFFFE6C7.toInt(), 0xFFFFF5B8.toInt(), 0xFFC7F0D8.toInt(),
                0xFFC2E8F5.toInt(), 0xFFD9C8F7.toInt(), 0xFFF2C6B4.toInt(), 0xFF6B5A49.toInt()
            ),
            shellReward = 15
        ),
        PixelMatchReward(
            id = "pm_rew_fern",
            title = "Potted Fern Decor",
            description = "Adds the Potted Fern to your island inventory.",
            kind = MatchRewardKind.DECORATION,
            requiredCompleted = 2,
            shopItemId = "shop_fern",
            shellReward = 20
        ),
        PixelMatchReward(
            id = "pm_rew_sunhat",
            title = "Straw Sunhat",
            description = "Unlocks the breezy Straw Sunhat accessory.",
            kind = MatchRewardKind.CLOTHING,
            requiredCompleted = 3,
            shopItemId = "shop_sunhat",
            shellReward = 25
        ),
        PixelMatchReward(
            id = "pm_rew_palette_sunset",
            title = "Sunset Clay Palette",
            description = "Warm island sunset tones for your Pixel Studio.",
            kind = MatchRewardKind.PALETTE,
            requiredCompleted = 4,
            requiredDifficulty = MatchDifficulty.INTERMEDIATE,
            paletteName = "Sunset Clay",
            paletteColors = listOf(
                0xFF4A2545.toInt(), 0xFF8C3B4A.toInt(), 0xFFD45D50.toInt(), 0xFFF0935B.toInt(),
                0xFFF7C97E.toInt(), 0xFFFBE7C6.toInt(), 0xFF5D737E.toInt(), 0xFF2B2118.toInt()
            ),
            shellReward = 30
        ),
        PixelMatchReward(
            id = "pm_rew_sofa",
            title = "Plush Sofa",
            description = "Unlocks the cozy Plush Sofa furniture item.",
            kind = MatchRewardKind.FURNITURE,
            requiredCompleted = 5,
            shopItemId = "shop_sofa",
            shellReward = 35
        ),
        PixelMatchReward(
            id = "pm_rew_collectible_brush",
            title = "Golden Brush Pin",
            description = "A sparkling studio collectible for dedicated artists.",
            kind = MatchRewardKind.COLLECTIBLE,
            requiredCompleted = 6,
            requiredDifficulty = MatchDifficulty.ADVANCED,
            collectibleBadge = "🖌️ Golden Brush Pin",
            shellReward = 45
        ),
        PixelMatchReward(
            id = "pm_rew_bookshelf",
            title = "Cozy Bookshelf",
            description = "Unlocks the Bookshelf furniture for house interiors.",
            kind = MatchRewardKind.FURNITURE,
            requiredCompleted = 8,
            shopItemId = "shop_bookshelf",
            shellReward = 50
        ),
        PixelMatchReward(
            id = "pm_rew_palette_botanical",
            title = "Matcha Botanical Palette",
            description = "Relaxing moss, sage, and blossom colors.",
            kind = MatchRewardKind.PALETTE,
            requiredCompleted = 10,
            requiredDifficulty = MatchDifficulty.EXPERT,
            paletteName = "Matcha Studio",
            paletteColors = listOf(
                0xFF263B2B.toInt(), 0xFF3E6644.toInt(), 0xFF6B9E67.toInt(), 0xFFA6CE8E.toInt(),
                0xFFE4F0C8.toInt(), 0xFFD99AA5.toInt(), 0xFF9B7653.toInt(), 0xFFF4EDE0.toInt()
            ),
            shellReward = 65
        )
    )
}
