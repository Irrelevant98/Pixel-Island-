package com.example.simulation

import com.example.data.model.MatchDifficulty
import com.example.data.model.PixelMatchChallenge
import com.example.data.model.PixelMatchScore
import com.example.graphics.PixelBitmapUtils
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Pure-Kotlin difficulty classifier, forgiving evaluation scorer, color quantizer,
 * and curated built-in pixel-art reference catalog for the Pixel Matching mini-game.
 */
object PixelMatchEngine {

    /**
     * Classifies challenge difficulty from canvas size, distinct color count,
     * and visual complexity (neighbor edge transitions among opaque pixels).
     */
    fun classifyDifficulty(width: Int, height: Int, pixels: IntArray): MatchDifficulty {
        val total = max(1, width * height)
        val colors = HashSet<Int>()
        var opaqueCount = 0
        var edgeTransitions = 0

        for (y in 0 until height) {
            for (x in 0 until width) {
                val c = pixels.getOrElse(y * width + x) { 0 }
                val a = (c ushr 24) and 0xFF
                if (a > 16) {
                    opaqueCount++
                    colors.add(c and 0x00FFFFFF)
                }
                if (x + 1 < width) {
                    val right = pixels.getOrElse(y * width + x + 1) { 0 }
                    if (isMeaningfulDiff(c, right)) edgeTransitions++
                }
                if (y + 1 < height) {
                    val down = pixels.getOrElse((y + 1) * width + x) { 0 }
                    if (isMeaningfulDiff(c, down)) edgeTransitions++
                }
            }
        }

        val colorCount = colors.size
        val complexityRatio = edgeTransitions.toFloat() / max(1, total * 2).toFloat()
        val dimScore = when {
            max(width, height) <= 8 -> 0.5f
            max(width, height) <= 12 -> 1.8f
            max(width, height) <= 16 -> 3.0f
            else -> 5.0f
        }
        val colorScore = when {
            colorCount <= 4 -> 0.5f
            colorCount <= 7 -> 1.6f
            colorCount <= 11 -> 2.8f
            else -> 4.0f
        }
        val edgeScore = (complexityRatio * 6f).coerceIn(0f, 3.0f)
        val totalScore = dimScore + colorScore + edgeScore

        return when {
            totalScore < 3.4f -> MatchDifficulty.BEGINNER
            totalScore < 5.8f -> MatchDifficulty.INTERMEDIATE
            totalScore < 8.4f -> MatchDifficulty.ADVANCED
            else -> MatchDifficulty.EXPERT
        }
    }

    private fun isMeaningfulDiff(c1: Int, c2: Int): Boolean {
        val a1 = (c1 ushr 24) and 0xFF
        val a2 = (c2 ushr 24) and 0xFF
        if ((a1 > 16) != (a2 > 16)) return true
        if (a1 <= 16 && a2 <= 16) return false
        return normalizedColorDist(c1, c2) > 0.14f
    }

    /** Normalized perceptual RGB distance in [0, 1]. */
    fun normalizedColorDist(c1: Int, c2: Int): Float {
        val r1 = (c1 ushr 16) and 0xFF
        val g1 = (c1 ushr 8) and 0xFF
        val b1 = c1 and 0xFF
        val r2 = (c2 ushr 16) and 0xFF
        val g2 = (c2 ushr 8) and 0xFF
        val b2 = c2 and 0xFF
        val dr = r1 - r2
        val dg = g1 - g2
        val db = b1 - b2
        // Gentle luminance-weighted RGB distance
        val weighted = 0.299f * dr * dr + 0.587f * dg * dg + 0.114f * db * db
        return (sqrt(weighted.toDouble()) / 255.0).toFloat().coerceIn(0f, 1f)
    }

    /**
     * Forgiving evaluation scoring:
     * - Allows 1-pixel spatial shifts when measuring color similarity & silhouette.
     * - Never punishes artistic color variations or extra decorative pixels harshly.
     * - Evaluates regional detail rhythm on a coarse 4x4 grid.
     */
    fun evaluateCreation(
        reference: IntArray,
        player: IntArray,
        width: Int,
        height: Int
    ): PixelMatchScore {
        val total = max(1, width * height)
        var refOpaque = 0
        var playerOpaque = 0

        for (i in 0 until min(total, reference.size)) {
            if (((reference[i] ushr 24) and 0xFF) > 16) refOpaque++
        }
        for (i in 0 until min(total, player.size)) {
            if (((player[i] ushr 24) and 0xFF) > 16) playerOpaque++
        }

        if (refOpaque == 0) {
            return PixelMatchScore(100, 100, 100, 100, 100, 3, "Lovely Canvas!", "A fresh open canvas — create whatever inspires you.")
        }
        if (playerOpaque == 0) {
            return PixelMatchScore(
                colorSimilarity = 0,
                shapeSilhouette = 0,
                detailPlacement = 0,
                completion = 0,
                overall = 0,
                stars = 1,
                feedbackTitle = "Blank Canvas Ready",
                feedbackMessage = "Tap any pixel to get started — no rush and no timer!"
            )
        }

        // 1. Completion & Color Similarity (with 1-pixel neighborhood forgiveness)
        var completionHits = 0f
        var colorSimSum = 0f
        var silhouetteMatches = 0f
        var silhouetteUnion = 0f

        for (y in 0 until height) {
            for (x in 0 until width) {
                val idx = y * width + x
                val rCol = reference.getOrElse(idx) { 0 }
                val pCol = player.getOrElse(idx) { 0 }
                val rOn = ((rCol ushr 24) and 0xFF) > 16
                val pOn = ((pCol ushr 24) and 0xFF) > 16

                if (rOn) {
                    val exactPlayerColor = if (pOn) pCol else null
                    val nearInfo = bestNearbyColorMatch(player, width, height, x, y, rCol, radius = 1)
                    if (exactPlayerColor != null) {
                        completionHits += 1f
                        val directDist = normalizedColorDist(rCol, exactPlayerColor)
                        val forgivingDist = min(directDist, nearInfo.bestDist + 0.06f)
                        // Generous curve: within ~18% RGB difference still scores 90%+
                        val sim = (1f - (forgivingDist * 1.15f)).coerceIn(0f, 1f)
                        val boosted = if (sim >= 0.72f) 0.80f + (sim - 0.72f) * (0.20f / 0.28f) else sim
                        colorSimSum += boosted
                    } else if (nearInfo.foundOpaque) {
                        completionHits += 0.78f
                        val sim = (1f - (nearInfo.bestDist * 1.25f)).coerceIn(0f, 1f) * 0.88f
                        colorSimSum += sim
                    }
                }

                // Soft Silhouette IoU with 1-pixel neighbor tolerance
                val nearR = hasOpaqueNearby(reference, width, height, x, y, radius = 1)
                val nearP = hasOpaqueNearby(player, width, height, x, y, radius = 1)
                when {
                    rOn && pOn -> {
                        silhouetteMatches += 1f
                        silhouetteUnion += 1f
                    }
                    rOn && nearP -> {
                        silhouetteMatches += 0.75f
                        silhouetteUnion += 1f
                    }
                    pOn && nearR -> {
                        // Gentle tolerance for slightly thicker outlines or extra cozy touches
                        silhouetteMatches += 0.72f
                        silhouetteUnion += 1f
                    }
                    rOn -> silhouetteUnion += 1f
                    pOn -> silhouetteUnion += 0.55f // do not harshly penalize creative extras
                }
            }
        }

        val completion = ((completionHits / refOpaque.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
        val colorSimilarity = ((colorSimSum / refOpaque.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
        val shapeSilhouette = if (silhouetteUnion > 0f) {
            ((silhouetteMatches / silhouetteUnion) * 100f).roundToInt().coerceIn(0, 100)
        } else 0

        // 2. Detail Placement via 4x4 regional density & dominant-hue similarity
        val gridCols = min(4, width)
        val gridRows = min(4, height)
        var detailSum = 0f
        var activeRegions = 0
        for (gy in 0 until gridRows) {
            for (gx in 0 until gridCols) {
                val x0 = gx * width / gridCols
                val x1 = max(x0 + 1, (gx + 1) * width / gridCols)
                val y0 = gy * height / gridRows
                val y1 = max(y0 + 1, (gy + 1) * height / gridRows)
                val rStats = regionStats(reference, width, x0, y0, x1, y1)
                val pStats = regionStats(player, width, x0, y0, x1, y1)
                if (rStats.opaqueFraction > 0.01f || pStats.opaqueFraction > 0.01f) {
                    activeRegions++
                    val densityMatch = 1f - abs(rStats.opaqueFraction - pStats.opaqueFraction).coerceIn(0f, 1f)
                    val toneMatch = if (rStats.count > 0 && pStats.count > 0) {
                        1f - normalizedColorDist(rStats.avgColor, pStats.avgColor)
                    } else if (rStats.count == 0 && pStats.count == 0) 1f else 0.25f
                    detailSum += (densityMatch * 0.55f + toneMatch * 0.45f)
                }
            }
        }
        val detailPlacement = if (activeRegions > 0) {
            ((detailSum / activeRegions.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
        } else completion

        val overall = (
            colorSimilarity * 0.30f +
                shapeSilhouette * 0.28f +
                detailPlacement * 0.22f +
                completion * 0.20f
            ).roundToInt().coerceIn(0, 100)

        val stars = when {
            overall >= 82 -> 3
            overall >= 58 -> 2
            else -> 1
        }
        val (title, msg) = when {
            overall >= 92 -> "Pixel Masterpiece!" to "Stunning colors and craftsmanship — every detail shines."
            overall >= 82 -> "Wonderful Match!" to "Your cozy rendition captures the heart of the reference."
            overall >= 68 -> "Lovely Artistic Touch!" to "Great silhouette and palette harmony with personal flair."
            overall >= 50 -> "Charming Creation!" to "The main shape reads nicely — try refining a few highlights if you like."
            else -> "Cozy First Sketch!" to "Take your time adding shapes and colors — there's no wrong way to draw."
        }

        return PixelMatchScore(
            colorSimilarity = colorSimilarity,
            shapeSilhouette = shapeSilhouette,
            detailPlacement = detailPlacement,
            completion = completion,
            overall = overall,
            stars = stars,
            feedbackTitle = title,
            feedbackMessage = msg
        )
    }

    private data class NearColorInfo(val foundOpaque: Boolean, val bestDist: Float)
    private data class RegionStats(val count: Int, val opaqueFraction: Float, val avgColor: Int)

    private fun hasOpaqueNearby(pixels: IntArray, w: Int, h: Int, cx: Int, cy: Int, radius: Int): Boolean {
        for (dy in -radius..radius) {
            val y = cy + dy
            if (y !in 0 until h) continue
            for (dx in -radius..radius) {
                val x = cx + dx
                if (x !in 0 until w) continue
                val c = pixels.getOrElse(y * w + x) { 0 }
                if (((c ushr 24) and 0xFF) > 16) return true
            }
        }
        return false
    }

    private fun bestNearbyColorMatch(
        pixels: IntArray,
        w: Int,
        h: Int,
        cx: Int,
        cy: Int,
        target: Int,
        radius: Int
    ): NearColorInfo {
        var found = false
        var best = 1f
        for (dy in -radius..radius) {
            val y = cy + dy
            if (y !in 0 until h) continue
            for (dx in -radius..radius) {
                val x = cx + dx
                if (x !in 0 until w) continue
                val c = pixels.getOrElse(y * w + x) { 0 }
                if (((c ushr 24) and 0xFF) > 16) {
                    found = true
                    val d = normalizedColorDist(target, c)
                    if (d < best) best = d
                }
            }
        }
        return NearColorInfo(found, best)
    }

    private fun regionStats(pixels: IntArray, w: Int, x0: Int, y0: Int, x1: Int, y1: Int): RegionStats {
        var area = 0
        var count = 0
        var sr = 0L
        var sg = 0L
        var sb = 0L
        for (y in y0 until y1) {
            for (x in x0 until x1) {
                area++
                val c = pixels.getOrElse(y * w + x) { 0 }
                if (((c ushr 24) and 0xFF) > 16) {
                    count++
                    sr += (c ushr 16) and 0xFF
                    sg += (c ushr 8) and 0xFF
                    sb += c and 0xFF
                }
            }
        }
        val avg = if (count > 0) {
            (0xFF shl 24) or
                (((sr / count).toInt() and 0xFF) shl 16) or
                (((sg / count).toInt() and 0xFF) shl 8) or
                ((sb / count).toInt() and 0xFF)
        } else 0
        return RegionStats(count, if (area > 0) count.toFloat() / area.toFloat() else 0f, avg)
    }

    /**
     * Quantizes an ARGB pixel grid down to at most [maxColors] using deterministic
     * median-cut palette reduction. Pure JVM compatible for unit testing.
     */
    fun quantizeColors(pixels: IntArray, maxColors: Int): Pair<IntArray, List<Int>> {
        val targetK = maxColors.coerceIn(2, 16)
        val opaqueIndices = mutableListOf<Int>()
        for (i in pixels.indices) {
            if (((pixels[i] ushr 24) and 0xFF) > 24) opaqueIndices.add(i)
        }
        if (opaqueIndices.isEmpty()) {
            return IntArray(pixels.size) to listOf(0xFF2B2118.toInt())
        }

        // Start with all opaque colors in one bucket and repeatedly split the widest RGB channel
        val buckets = mutableListOf(opaqueIndices.map { pixels[it] }.toMutableList())
        while (buckets.size < targetK) {
            var splitIdx = -1
            var maxRange = -1
            var splitChannel = 0
            for (bi in buckets.indices) {
                val b = buckets[bi]
                if (b.size <= 1) continue
                val rMin = b.minOf { (it ushr 16) and 0xFF }
                val rMax = b.maxOf { (it ushr 16) and 0xFF }
                val gMin = b.minOf { (it ushr 8) and 0xFF }
                val gMax = b.maxOf { (it ushr 8) and 0xFF }
                val bMin = b.minOf { it and 0xFF }
                val bMax = b.maxOf { it and 0xFF }
                val rr = rMax - rMin
                val gr = gMax - gMin
                val br = bMax - bMin
                val widest = max(rr, max(gr, br))
                if (widest > maxRange && widest > 0) {
                    maxRange = widest
                    splitIdx = bi
                    splitChannel = when (widest) {
                        rr -> 0
                        gr -> 1
                        else -> 2
                    }
                }
            }
            if (splitIdx < 0) break
            val target = buckets.removeAt(splitIdx)
            target.sortBy { c ->
                when (splitChannel) {
                    0 -> (c ushr 16) and 0xFF
                    1 -> (c ushr 8) and 0xFF
                    else -> c and 0xFF
                }
            }
            val mid = target.size / 2
            buckets.add(target.subList(0, mid).toMutableList())
            buckets.add(target.subList(mid, target.size).toMutableList())
        }

        val palette = buckets.map { b ->
            var sr = 0L; var sg = 0L; var sb = 0L
            for (c in b) {
                sr += (c ushr 16) and 0xFF
                sg += (c ushr 8) and 0xFF
                sb += c and 0xFF
            }
            val n = max(1, b.size)
            (0xFF shl 24) or
                (((sr / n).toInt() and 0xFF) shl 16) or
                (((sg / n).toInt() and 0xFF) shl 8) or
                ((sb / n).toInt() and 0xFF)
        }.distinct()

        val out = IntArray(pixels.size)
        for (i in pixels.indices) {
            val c = pixels[i]
            if (((c ushr 24) and 0xFF) <= 24) {
                out[i] = 0
            } else {
                var bestColor = palette.first()
                var bestDist = Float.MAX_VALUE
                for (p in palette) {
                    val d = normalizedColorDist(c, p)
                    if (d < bestDist) {
                        bestDist = d
                        bestColor = p
                    }
                }
                out[i] = bestColor
            }
        }
        return out to palette
    }

    /** Extracts sorted distinct opaque ARGB colors from a pixel array. */
    fun extractPalette(pixels: IntArray, limit: Int = 16): List<Int> {
        val counts = LinkedHashMap<Int, Int>()
        for (c in pixels) {
            if (((c ushr 24) and 0xFF) > 16) {
                val opaque = (0xFF shl 24) or (c and 0x00FFFFFF)
                counts[opaque] = (counts[opaque] ?: 0) + 1
            }
        }
        return counts.entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { it.key }
            .ifEmpty { listOf(0xFF2B2118.toInt()) }
    }

    private fun parseAscii(rows: List<String>, legend: Map<Char, Int>): IntArray {
        val h = rows.size
        val w = rows.firstOrNull()?.length ?: 1
        val out = IntArray(w * h)
        for (y in 0 until h) {
            val row = rows[y]
            for (x in 0 until min(w, row.length)) {
                out[y * w + x] = legend[row[x]] ?: 0
            }
        }
        return out
    }

    private fun makeBuiltIn(
        id: String,
        name: String,
        folder: String,
        width: Int,
        height: Int,
        pixels: IntArray,
        forcedDifficulty: MatchDifficulty? = null
    ): PixelMatchChallenge {
        val pal = extractPalette(pixels, 16)
        val diff = forcedDifficulty ?: classifyDifficulty(width, height, pixels)
        return PixelMatchChallenge(
            id = id,
            name = name,
            folder = folder,
            width = width,
            height = height,
            difficulty = diff.name,
            encodedPixels = PixelBitmapUtils.encodePixels(pixels),
            paletteArgb = pal,
            isBuiltIn = true
        )
    }

    /** Curated offline starter challenges spanning 8x8, 12x12, 16x16, and 32x32 across all difficulties. */
    val builtInChallenges: List<PixelMatchChallenge> by lazy {
        val heart8 = parseAscii(
            listOf(
                ".RR..RR.",
                "RPPPRRPR",
                "RPPPRRRR",
                "RRRRRRRR",
                ".RRRRRR.",
                "..RRRR..",
                "...RR...",
                "........"
            ),
            mapOf('R' to 0xFFD94F5C.toInt(), 'P' to 0xFFFF9EB0.toInt())
        )
        val sprout8 = parseAscii(
            listOf(
                "..GG.GG.",
                ".GLLGGL.",
                "..GGGGG.",
                "...GG...",
                "...ST...",
                "..TTTT..",
                "..TTTT..",
                "...TT..."
            ),
            mapOf(
                'G' to 0xFF4F924D.toInt(),
                'L' to 0xFF91D97B.toInt(),
                'S' to 0xFF6B8E23.toInt(),
                'T' to 0xFFB86B43.toInt()
            )
        )
        val mushroom8 = parseAscii(
            listOf(
                "..RRRR..",
                ".RWRRWR.",
                "RRRRWRRR",
                "RWRRRRRR",
                "..CCCC..",
                "..CEEC..",
                "..CCCC..",
                "........"
            ),
            mapOf(
                'R' to 0xFFC94A3F.toInt(),
                'W' to 0xFFFFF8EE.toInt(),
                'C' to 0xFFF2DFC4.toInt(),
                'E' to 0xFF5A4232.toInt()
            )
        )
        val shell12 = parseAscii(
            listOf(
                "....BBBB....",
                "..BBPPPBBB..",
                ".BPPWWWPPPB.",
                ".BPWPPPWPBB.",
                "BPPWPWPWPPPB",
                "BPPWPPPWPPPB",
                ".BPWPWWPWBB.",
                ".BBPWWWWPBB.",
                "..BPPPPPBB..",
                "...BBBBBB...",
                "....WWWW....",
                "............"
            ),
            mapOf(
                'B' to 0xFF945D58.toInt(),
                'P' to 0xFFF2A6A6.toInt(),
                'W' to 0xFFFFF0E5.toInt()
            )
        )
        val cupcake12 = parseAscii(
            listOf(
                ".....RR.....",
                "....RPP.....",
                "...WWWWW....",
                "..WWCWWCW...",
                ".WWWWCWWWW..",
                ".PPWWWWWWPP.",
                "DDDDDDDDDDDD",
                ".DTTDTTDTTD.",
                ".DTTDTTDTTD.",
                "..DTTDDTTD..",
                "..DDDDDDDD..",
                "............"
            ),
            mapOf(
                'R' to 0xFFD93F51.toInt(),
                'P' to 0xFFFFB4C6.toInt(),
                'W' to 0xFFFFF6EB.toInt(),
                'C' to 0xFF56C1D4.toInt(),
                'D' to 0xFF8C5A3C.toInt(),
                'T' to 0xFFD69F6E.toInt()
            )
        )
        val boat12 = parseAscii(
            listOf(
                "......R.....",
                ".....RRR....",
                ".....RW.....",
                "....WWW.....",
                "...WWWW.....",
                "..WWWWW.....",
                ".....B......",
                ".TTTTTTTTTT.",
                "..TDDDDDDT..",
                "~SS~SSSS~SS~",
                "SSSSSSSSSSSS",
                "DDDDDDDDDDDD"
            ),
            mapOf(
                'R' to 0xFFD95A47.toInt(),
                'W' to 0xFFFFFAF0.toInt(),
                'B' to 0xFF6E4730.toInt(),
                'T' to 0xFFC58A56.toInt(),
                'D' to 0xFF317A8C.toInt(),
                'S' to 0xFF56B1BE.toInt(),
                '~' to 0xFFD8F6FA.toInt()
            )
        )
        val lantern16 = parseAscii(
            listOf(
                "......OOOO......",
                ".....OYYYYO.....",
                "....OOOOOOOO....",
                ".....O....O.....",
                "...OOOOOOOOOO...",
                "..OYYYYWWYYYYO..",
                "..OYWWLLLLWWYO..",
                "..OYWLLLLLLWYO..",
                "..OYWLLWWLLWYO..",
                "..OYWLLLLLLWYO..",
                "..OYWWLLLLWWYO..",
                "..OYYYYWWYYYYO..",
                "...OOOOOOOOOO...",
                "....OOYYYYOO....",
                ".....OOOOOO.....",
                "................"
            ),
            mapOf(
                'O' to 0xFF3A3532.toInt(),
                'Y' to 0xFFE8B04B.toInt(),
                'L' to 0xFFFFF3B0.toInt(),
                'W' to 0xFFFFFFFF.toInt()
            )
        )
        val cottage16 = parseAscii(
            listOf(
                ".......RR.......",
                "......RRRR......",
                ".....RTTTTT.....",
                "....RRTTTRRR....",
                "...RRTTTTTRRR...",
                "..RRTTTTTTTRRR..",
                ".RRRRRRRRRRRRRR.",
                "..WWWWWWWWWWWW..",
                "..WBBWYYYYWBBW..",
                "..WBBWYYYYWBBW..",
                "..WWWWDDDDWWWW..",
                "..WWWWDDDDWWWW..",
                "..GWWWDDDDWWWG..",
                ".GGGGGDDDDGGGGG.",
                ".GGFGGPPPPGGFGG.",
                "................"
            ),
            mapOf(
                'R' to 0xFFA84238.toInt(),
                'T' to 0xFFD46A52.toInt(),
                'W' to 0xFFF7ECE0.toInt(),
                'B' to 0xFF6BC6D6.toInt(),
                'Y' to 0xFFF4D06F.toInt(),
                'D' to 0xFF8B5A3C.toInt(),
                'G' to 0xFF5FA35A.toInt(),
                'F' to 0xFFF28CA2.toInt(),
                'P' to 0xFFD4C9B8.toInt()
            )
        )
        val koi16 = parseAscii(
            listOf(
                "SSSSSSSSSSSSSSSS",
                "SS~SSSSSSSSS~SSS",
                "SSSSSSOOOOSSSSSS",
                "SSSSOOWWWOOSSSSS",
                "SSSOOWWWWWOOSSSS",
                "SSOWWWOOOWWOOSSS",
                "SSOWWWOOOOWWWOS.",
                "SSOOWWWWWWWWOOSS",
                "SSSOOWWWOOOSSSSS",
                "SSSSOOWWOOOOSSSS",
                "SSSSSOOWWOO~SSSS",
                "SS~SSSOOWWOSSSSS",
                "SSSSSSOWWWOOSSSS",
                "SSSSSSOOOOOSSSSS",
                "SSSSSSSSSSSSSSSS",
                "DDDDDDDDDDDDDDDD"
            ).map { it.replace('.', 'S') },
            mapOf(
                'S' to 0xFF4CA8B8.toInt(),
                'D' to 0xFF2D7688.toInt(),
                '~' to 0xFFCDEEF2.toInt(),
                'O' to 0xFFE86F3A.toInt(),
                'W' to 0xFFFFF8EE.toInt()
            )
        )

        // Procedural 32x32 Expert scenes (clean, detailed, iconic pixel art!)
        val sunset32 = buildSunsetIsland32()
        val botanical32 = buildBotanicalVase32()

        listOf(
            makeBuiltIn("pm_bi_heart", "Cozy Heart", "Favorites", 8, 8, heart8, MatchDifficulty.BEGINNER),
            makeBuiltIn("pm_bi_sprout", "Tiny Sprout", "Nature", 8, 8, sprout8, MatchDifficulty.BEGINNER),
            makeBuiltIn("pm_bi_mushroom", "Forest Toadstool", "Nature", 8, 8, mushroom8, MatchDifficulty.BEGINNER),
            makeBuiltIn("pm_bi_shell", "Beach Shell", "Favorites", 12, 12, shell12, MatchDifficulty.INTERMEDIATE),
            makeBuiltIn("pm_bi_cupcake", "Berry Cupcake", "Favorites", 12, 12, cupcake12, MatchDifficulty.INTERMEDIATE),
            makeBuiltIn("pm_bi_boat", "Paper Sailboat", "Nature", 12, 12, boat12, MatchDifficulty.INTERMEDIATE),
            makeBuiltIn("pm_bi_lantern", "Garden Lantern", "Favorites", 16, 16, lantern16, MatchDifficulty.ADVANCED),
            makeBuiltIn("pm_bi_cottage", "Tea Cottage", "Favorites", 16, 16, cottage16, MatchDifficulty.ADVANCED),
            makeBuiltIn("pm_bi_koi", "Pond Koi", "Nature", 16, 16, koi16, MatchDifficulty.ADVANCED),
            makeBuiltIn("pm_bi_sunset32", "Island Sunset Cove", "Nature", 32, 32, sunset32, MatchDifficulty.EXPERT),
            makeBuiltIn("pm_bi_vase32", "Botanical Vase", "Favorites", 32, 32, botanical32, MatchDifficulty.EXPERT)
        )
    }

    private fun buildSunsetIsland32(): IntArray {
        val w = 32; val h = 32
        val px = IntArray(w * h)
        val skyTop = 0xFF3E4A7A.toInt()
        val skyMid = 0xFF9C546B.toInt()
        val skyLow = 0xFFEB8A5E.toInt()
        val skyGlow = 0xFFF7C97E.toInt()
        val sun = 0xFFFFF3B0.toInt()
        val waterDeep = 0xFF285F75.toInt()
        val waterMid = 0xFF3B8FA0.toInt()
        val shimmer = 0xFFFAD38A.toInt()
        val sand = 0xFFF0D49B.toInt()
        val sandDark = 0xFFD9B273.toInt()
        val grass = 0xFF569E56.toInt()
        val trunk = 0xFF7D4E32.toInt()
        val leafDark = 0xFF2D6A3E.toInt()
        val leafLight = 0xFF77B866.toInt()

        for (y in 0 until h) {
            for (x in 0 until w) {
                val c = when {
                    y < 5 -> skyTop
                    y < 10 -> skyMid
                    y < 14 -> skyLow
                    y < 18 -> skyGlow
                    y < 24 -> waterMid
                    else -> waterDeep
                }
                px[y * w + x] = c
            }
        }
        // Setting sun
        for (y in 8..18) for (x in 11..20) {
            val dx = x - 15.5; val dy = y - 14.5
            if (dx * dx + dy * dy <= 22.0) px[y * w + x] = sun
        }
        // Shimmer on water
        for (y in 18..25) {
            val spread = 3 + (y - 18) / 2
            for (x in (15 - spread)..(16 + spread)) {
                if ((x + y) % 2 == 0 && x in 0 until w) px[y * w + x] = shimmer
            }
        }
        // Tiny sandy island on right
        for (y in 21..28) for (x in 18..31) {
            val dx = (x - 25.0) / 7.5; val dy = (y - 24.5) / 3.8
            if (dx * dx + dy * dy <= 1.0) {
                px[y * w + x] = if (y < 24 && x in 20..29) grass else if (y > 26) sandDark else sand
            }
        }
        // Palm tree silhouette
        for (y in 11..22) {
            val tx = 24 - ((y - 11) / 4)
            px[y * w + tx] = trunk
            if (tx + 1 < w) px[y * w + tx + 1] = trunk
        }
        val fronds = listOf(
            -5 to 0, -4 to -1, -3 to -1, -2 to -1, -1 to 0,
            1 to -1, 2 to -2, 3 to -2, 4 to -1, 5 to 0,
            -4 to 1, -3 to 1, -2 to 0, 2 to 0, 3 to 1, 4 to 2,
            0 to -2, -1 to -2, 1 to -2
        )
        fronds.forEach { (dx, dy) ->
            val fx = 24 + dx; val fy = 11 + dy
            if (fx in 0 until w && fy in 0 until h) {
                px[fy * w + fx] = if (dy < 0) leafLight else leafDark
            }
        }
        return px
    }

    private fun buildBotanicalVase32(): IntArray {
        val w = 32; val h = 32
        val px = IntArray(w * h)
        val bg = 0xFFFFF8EE.toInt()
        val vase = 0xFF3E8492.toInt()
        val vaseDark = 0xFF285F6D.toInt()
        val vaseLight = 0xFF7BC4CF.toInt()
        val stem = 0xFF428451.toInt()
        val leaf = 0xFF69AE65.toInt()
        val rose = 0xFFD95A6B.toInt()
        val petal = 0xFFFFBAC6.toInt()
        val gold = 0xFFE8B04B.toInt()
        val cream = 0xFFF2E2C4.toInt()

        for (i in px.indices) px[i] = bg
        // Soft table strip
        for (y in 27 until h) for (x in 0 until w) px[y * w + x] = cream
        // Stems
        for (y in 8..17) {
            px[y * w + 15] = stem
            px[y * w + 16] = stem
        }
        for (y in 10..17) {
            val lx = 15 - (17 - y) / 2
            val rx = 16 + (17 - y) / 2
            if (lx in 0 until w) px[y * w + lx] = stem
            if (rx in 0 until w) px[y * w + rx] = stem
        }
        // Leaves
        val leafCoords = listOf(11 to 14, 10 to 13, 12 to 15, 20 to 14, 21 to 13, 19 to 15, 13 to 12, 18 to 12)
        leafCoords.forEach { (x, y) ->
            px[y * w + x] = leaf
            px[(y + 1) * w + x] = stem
        }
        // Flowers
        fun drawFlower(cx: Int, cy: Int, outer: Int, center: Int, r: Int) {
            for (y in (cy - r)..(cy + r)) for (x in (cx - r)..(cx + r)) {
                val dx = x - cx; val dy = y - cy
                val d = dx * dx + dy * dy
                if (x in 0 until w && y in 0 until h && d <= r * r) {
                    px[y * w + x] = if (d <= 1) center else outer
                }
            }
        }
        drawFlower(16, 7, rose, gold, 3)
        drawFlower(10, 9, petal, gold, 3)
        drawFlower(22, 9, petal, gold, 3)
        // Vase neck + body
        for (y in 17..28) {
            val halfW = when {
                y < 20 -> 3
                y < 22 -> 4 + (y - 19)
                y < 26 -> 6
                y < 28 -> 5
                else -> 4
            }
            for (x in (16 - halfW)..(15 + halfW)) {
                if (x in 0 until w) {
                    px[y * w + x] = when {
                        x <= 16 - halfW + 1 -> vaseLight
                        x >= 15 + halfW - 1 -> vaseDark
                        y == 17 -> vaseDark
                        else -> vase
                    }
                }
            }
        }
        return px
    }
}
