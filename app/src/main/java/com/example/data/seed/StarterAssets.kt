package com.example.data.seed

import com.example.data.local.CharacterEntity
import com.example.data.local.HouseInteriorItemEntity
import com.example.data.local.IslandTileEntity
import com.example.data.local.LifeEventEntity
import com.example.data.local.PaletteColorEntity
import com.example.data.local.PlacedObjectEntity
import com.example.data.local.RelationshipEntity
import com.example.data.local.SelfCareCategoryConfigEntity
import com.example.data.model.AnimationCategory
import com.example.data.model.AnimationFrame
import com.example.data.model.AnimationProject
import com.example.data.model.AssetCategory
import com.example.data.model.PixelAsset
import com.example.data.model.PixelLayer
import com.example.data.model.SelfCareCategoryId
import com.example.data.model.ShopItem
import com.example.data.model.TileType
import com.example.graphics.PixelBitmapUtils

/**
 * Programmatically constructed starter pixel-art assets (100% modular & editable in Pixel Studio).
 * Players can customize, replace, or delete any starter asset at any time.
 */
object StarterAssets {

    // Cozy default palette (24 curated warm pixel-art colors)
    val defaultPalette: List<PaletteColorEntity> = listOf(
        0xFF2B2118.toInt(), // Espresso Ink
        0xFF5A4030.toInt(), // Dark Wood
        0xFF8C5B3E.toInt(), // Cedar Wood
        0xFFBE8A5A.toInt(), // Light Wood
        0xFFF4DFB3.toInt(), // Warm Sand
        0xFFFFF8EE.toInt(), // Cream White
        0xFF3E7043.toInt(), // Deep Pine
        0xFF5BA15A.toInt(), // Meadow Green
        0xFF93D177.toInt(), // Bright Leaf
        0xFF2E6F7E.toInt(), // Deep Teal
        0xFF4FA8B5.toInt(), // Island Teal
        0xFF9CE0E8.toInt(), // Sky Foam
        0xFF4C6FB0.toInt(), // Denim Blue
        0xFF88A9E6.toInt(), // Soft Sky
        0xFF7B5EA7.toInt(), // Lavender Plum
        0xFFC9A6E8.toInt(), // Lilac
        0xFFB03E3E.toInt(), // Berry Red
        0xFFE06C5B.toInt(), // Terracotta Coral
        0xFFF2A490.toInt(), // Soft Peach
        0xFFD98E34.toInt(), // Honey Amber
        0xFFF2CB5B.toInt(), // Sunlit Gold
        0xFFE8BE9E.toInt(), // Skin Light
        0xFFC48C66.toInt(), // Skin Warm
        0xFF7E5238.toInt()  // Skin Deep
    ).mapIndexed { index, argb ->
        PaletteColorEntity(id = "pal_$index", argb = argb, sortOrder = index, paletteName = "Cozy")
    } + listOf(
        0xFF4C3B4D.toInt(), 0xFFFFB7C5.toInt(), 0xFFFFD6E0.toInt(), 0xFFFFE5B4.toInt(),
        0xFFFFF5BA.toInt(), 0xFFC5F2C7.toInt(), 0xFFAEEEEE.toInt(), 0xFFB7D3F2.toInt(),
        0xFFD5C6F5.toInt(), 0xFFF2C6DE.toInt(), 0xFFFF9AA2.toInt(), 0xFFFFDAC1.toInt()
    ).mapIndexed { index, argb ->
        PaletteColorEntity(id = "pal_pastel_$index", argb = argb, sortOrder = index, paletteName = "Pastel")
    } + listOf(
        0xFF1F2B1D.toInt(), 0xFF2D4428.toInt(), 0xFF466B3B.toInt(), 0xFF6A9455.toInt(),
        0xFFA0C478.toInt(), 0xFFD9E6B8.toInt(), 0xFF4A3728.toInt(), 0xFF7D5D3B.toInt(),
        0xFFB58958.toInt(), 0xFF8E9B97.toInt(), 0xFFD06A4C.toInt(), 0xFFEBC35F.toInt()
    ).mapIndexed { index, argb ->
        PaletteColorEntity(id = "pal_forest_$index", argb = argb, sortOrder = index, paletteName = "Forest")
    }

    private fun parseAscii(rows: List<String>, map: Map<Char, Int>): IntArray {
        val h = rows.size
        val w = rows.firstOrNull()?.length ?: 16
        val px = IntArray(w * h)
        for (y in 0 until h) {
            val row = rows[y]
            for (x in 0 until minOf(w, row.length)) {
                px[y * w + x] = map[row[x]] ?: 0
            }
        }
        return px
    }

    private fun singleLayerAsset(
        id: String,
        name: String,
        category: AssetCategory,
        rows: List<String>,
        palette: Map<Char, Int>
    ): PixelAsset {
        val h = rows.size
        val w = rows.first().length
        val pixels = parseAscii(rows, palette)
        return PixelAsset(
            id = id,
            name = name,
            category = category,
            width = w,
            height = h,
            layers = listOf(PixelLayer("base", "Base", true, pixels)),
            isStarter = true
        )
    }

    private fun makeCharacterRows(hair: Char, shirt: Char, pants: Char, skin: Char, accent: Char): List<String> = listOf(
        "................",
        ".....$hair$hair$hair$hair$hair$hair.....",
        "....$hair$hair$hair$hair$hair$hair$hair$hair....",
        "....$hair$hair$skin$skin$skin$skin$hair$hair....",
        "....$hair$skin$skin$skin$skin$skin$skin$hair....",
        "....$skin${'E'}$skin$skin$skin$skin${'E'}$skin....",
        "....$skin${'B'}$skin$skin$skin$skin${'B'}$skin....",
        ".....$skin$skin${'M'}${'M'}$skin$skin.....",
        "......$accent$accent$accent$accent......",
        "....$shirt$shirt$shirt$shirt$shirt$shirt$shirt$shirt....",
        "...$shirt$shirt$shirt$accent$accent$shirt$shirt$shirt$shirt...",
        "...$skin$skin$shirt$shirt$shirt$shirt$shirt$skin$skin...",
        ".....$pants$pants$pants$pants$pants$pants.....",
        ".....$pants$pants..$pants$pants.....",
        ".....${'S'}${'S'}..${'S'}${'S'}.....",
        "................"
    )

    private fun makePortraitRows(hair: Char, shirt: Char, skin: Char, accent: Char, bg: Char): List<String> = listOf(
        "$bg$bg$bg$bg$bg$bg$bg$bg$bg$bg$bg$bg$bg$bg$bg$bg",
        "$bg$bg$bg$bg$hair$hair$hair$hair$hair$hair$hair$hair$bg$bg$bg$bg",
        "$bg$bg$bg$hair$hair$hair$hair$hair$hair$hair$hair$hair$hair$bg$bg$bg",
        "$bg$bg$hair$hair$hair$skin$skin$skin$skin$skin$skin$hair$hair$hair$bg$bg",
        "$bg$bg$hair$hair$skin$skin$skin$skin$skin$skin$skin$skin$hair$hair$bg$bg",
        "$bg$bg$hair$skin$skin$skin$skin$skin$skin$skin$skin$skin$skin$hair$bg$bg",
        "$bg$bg$skin$skin${'E'}${'E'}$skin$skin$skin$skin${'E'}${'E'}$skin$skin$bg$bg",
        "$bg$bg$skin$skin${'E'}${'W'}$skin$skin$skin$skin${'E'}${'W'}$skin$skin$bg$bg",
        "$bg$bg$skin${'B'}$skin$skin$skin$skin$skin$skin$skin$skin${'B'}$skin$bg$bg",
        "$bg$bg$skin$skin$skin$skin${'M'}${'M'}${'M'}${'M'}$skin$skin$skin$skin$bg$bg",
        "$bg$bg$bg$skin$skin$skin$skin$skin$skin$skin$skin$skin$skin$bg$bg$bg",
        "$bg$bg$bg$bg$skin$skin$skin$skin$skin$skin$skin$skin$bg$bg$bg$bg",
        "$bg$bg$bg$shirt$shirt$shirt$accent$accent$accent$accent$shirt$shirt$shirt$bg$bg$bg",
        "$bg$bg$shirt$shirt$shirt$shirt$shirt$accent$accent$shirt$shirt$shirt$shirt$shirt$bg$bg",
        "$bg$shirt$shirt$shirt$shirt$shirt$shirt$shirt$shirt$shirt$shirt$shirt$shirt$shirt$shirt$bg",
        "$bg$shirt$shirt$shirt$shirt$shirt$shirt$shirt$shirt$shirt$shirt$shirt$shirt$shirt$shirt$bg"
    )

    val starterAssets: List<PixelAsset> by lazy {
        val list = mutableListOf<PixelAsset>()

        // Characters & Portraits
        val mayaMap = mapOf(
            'H' to 0xFF6B3E26.toInt(),
            'K' to 0xFFE8BE9E.toInt(),
            'T' to 0xFFE06C5B.toInt(),
            'A' to 0xFFF2CB5B.toInt(),
            'P' to 0xFF4C6FB0.toInt(),
            'E' to 0xFF2B2118.toInt(),
            'B' to 0xFFF2A490.toInt(),
            'M' to 0xFFB04A4A.toInt(),
            'S' to 0xFF5A4030.toInt(),
            'W' to 0xFFFFFFFF.toInt(),
            'G' to 0xFFD5F0D2.toInt()
        )
        list += singleLayerAsset("asset_char_maya", "Maya Sprite", AssetCategory.CHARACTER_SPRITE, makeCharacterRows('H', 'T', 'P', 'K', 'A'), mayaMap)
        list += singleLayerAsset("asset_port_maya", "Maya Portrait", AssetCategory.PORTRAIT, makePortraitRows('H', 'T', 'K', 'A', 'G'), mayaMap)

        val theoMap = mapOf(
            'H' to 0xFF2B2118.toInt(),
            'K' to 0xFFC48C66.toInt(),
            'T' to 0xFF4FA8B5.toInt(),
            'A' to 0xFFFFF8EE.toInt(),
            'P' to 0xFF5A4030.toInt(),
            'E' to 0xFF1F1610.toInt(),
            'B' to 0xFFD98E76.toInt(),
            'M' to 0xFF8C453E.toInt(),
            'S' to 0xFF3E352F.toInt(),
            'W' to 0xFFFFFFFF.toInt(),
            'G' to 0xFFCDEEF2.toInt()
        )
        list += singleLayerAsset("asset_char_theo", "Theo Sprite", AssetCategory.CHARACTER_SPRITE, makeCharacterRows('H', 'T', 'P', 'K', 'A'), theoMap)
        list += singleLayerAsset("asset_port_theo", "Theo Portrait", AssetCategory.PORTRAIT, makePortraitRows('H', 'T', 'K', 'A', 'G'), theoMap)

        val pipMap = mapOf(
            'H' to 0xFFD98E34.toInt(),
            'K' to 0xFF7E5238.toInt(),
            'T' to 0xFF7B5EA7.toInt(),
            'A' to 0xFF93D177.toInt(),
            'P' to 0xFF3E7043.toInt(),
            'E' to 0xFF1E130B.toInt(),
            'B' to 0xFFA66655.toInt(),
            'M' to 0xFFD98E76.toInt(),
            'S' to 0xFF4A3122.toInt(),
            'W' to 0xFFFFFFFF.toInt(),
            'G' to 0xFFF2E7FF.toInt()
        )
        list += singleLayerAsset("asset_char_pip", "Pip Sprite", AssetCategory.CHARACTER_SPRITE, makeCharacterRows('H', 'T', 'P', 'K', 'A'), pipMap)
        list += singleLayerAsset("asset_port_pip", "Pip Portrait", AssetCategory.PORTRAIT, makePortraitRows('H', 'T', 'K', 'A', 'G'), pipMap)

        // Starter blank-ish template character (sunny overalls)
        val sunnyMap = mapOf(
            'H' to 0xFFF2CB5B.toInt(),
            'K' to 0xFFF2C8A5.toInt(),
            'T' to 0xFF5BA15A.toInt(),
            'A' to 0xFFFFF8EE.toInt(),
            'P' to 0xFF4C6FB0.toInt(),
            'E' to 0xFF2B2118.toInt(),
            'B' to 0xFFF2A490.toInt(),
            'M' to 0xFFB04A4A.toInt(),
            'S' to 0xFF8C5B3E.toInt(),
            'W' to 0xFFFFFFFF.toInt(),
            'G' to 0xFFFFF1CE.toInt()
        )
        list += singleLayerAsset("asset_char_custom", "Sunny Explorer", AssetCategory.CHARACTER_SPRITE, makeCharacterRows('H', 'T', 'P', 'K', 'A'), sunnyMap)
        list += singleLayerAsset("asset_port_custom", "Sunny Portrait", AssetCategory.PORTRAIT, makePortraitRows('H', 'T', 'K', 'A', 'G'), sunnyMap)

        // Buildings (16x16 crisp iconic pixel cottages)
        val cottageMap = mapOf(
            'R' to 0xFFC95A47.toInt(),
            'r' to 0xFF9F3E2F.toInt(),
            'W' to 0xFFF4DFB3.toInt(),
            'w' to 0xFFD9BC8A.toInt(),
            'D' to 0xFF6E432A.toInt(),
            'G' to 0xFF8CE0E8.toInt(),
            'g' to 0xFF4FA8B5.toInt(),
            'K' to 0xFF2B2118.toInt(),
            'Y' to 0xFFF2CB5B.toInt(),
            'S' to 0xFF9A9288.toInt()
        )
        list += singleLayerAsset(
            "asset_bld_cottage", "Cozy Cottage", AssetCategory.BUILDING,
            listOf(
                ".......KK.......",
                "......KRRK..SS..",
                ".....KRRRRK.SS..",
                "....KRRRRRRKSS..",
                "...KRRRRRRRRKK..",
                "..KrrRRRRRRrrK..",
                ".KrrrrrrrrrrrrK.",
                "KKWWWWWWWWWWWWKK",
                ".KWGGWYYYYWGGWK.",
                ".KWgGWwDDwWgGWK.",
                ".KWWWWwDDwWWWWK.",
                ".KWWWWwDDwWWWWK.",
                ".KWWWWwDYwWWWWK.",
                ".KWWWWwDDwWWWWK.",
                ".KKKKKKKKKKKKKK.",
                "....SSSSSSSS...."
            ), cottageMap
        )

        val cafeMap = cottageMap + mapOf(
            'R' to 0xFF4FA8B5.toInt(),
            'r' to 0xFF2E6F7E.toInt(),
            'Y' to 0xFFF2CB5B.toInt(),
            'C' to 0xFFFFF8EE.toInt()
        )
        list += singleLayerAsset(
            "asset_bld_cafe", "Island Cafe", AssetCategory.BUILDING,
            listOf(
                "...CCCCCCCCCC...",
                "..KRRRRRRRRRRK..",
                ".KRRCCRRCCRRCCK.",
                ".KrrCCrrCCrrCCK.",
                "KKKKKKKKKKKKKKKK",
                ".KWWWWYYYYWWWWK.",
                ".KWGWWYCCYWGGWK.",
                ".KWgWWYYYYWgGWK.",
                ".KWWWWWWWWWWWWK.",
                ".KWWDDWWWWGGWWK.",
                ".KWWDDWWWWgGWWK.",
                ".KWWDYWWWWWWWWK.",
                ".KWWDDWWWWWWWWK.",
                ".KwwwwwwwwwwwwK.",
                ".KKKKKKKKKKKKKK.",
                "..SS..SSSS..SS.."
            ), cafeMap
        )

        val gardenShedMap = cottageMap + mapOf(
            'R' to 0xFF4B8B59.toInt(),
            'r' to 0xFF33663E.toInt(),
            'W' to 0xFFBE8A5A.toInt(),
            'w' to 0xFF8C5B3E.toInt()
        )
        list += singleLayerAsset(
            "asset_bld_studio", "Art Studio", AssetCategory.BUILDING,
            listOf(
                "......KKKK......",
                "....KKRRRRKK....",
                "...KRRYYYYRRK...",
                "..KRRRRRRRRRRK..",
                ".KrrrrrrrrrrrrK.",
                ".KWWWWWWWWWWWWK.",
                ".KWGWWGYYGWWGWK.",
                ".KWgWWgYYgWWgWK.",
                ".KWWWWWWWWWWWWK.",
                ".KwwwwwDDwwwwwK.",
                ".KwwwwwDDwwwwwK.",
                ".KwwwwwDYwwwwwK.",
                ".KwwwwwDDwwwwwK.",
                ".KwwwwwwwwwwwwK.",
                ".KKKKKKKKKKKKKK.",
                "................"
            ), gardenShedMap
        )

        // Plants & Trees
        val treeMap = mapOf(
            'L' to 0xFF93D177.toInt(),
            'G' to 0xFF5BA15A.toInt(),
            'D' to 0xFF3B6E3E.toInt(),
            'T' to 0xFF8C5B3E.toInt(),
            't' to 0xFF5A4030.toInt(),
            'F' to 0xFFF2CB5B.toInt(),
            'R' to 0xFFE06C5B.toInt()
        )
        list += singleLayerAsset(
            "asset_plant_oak", "Oak Tree", AssetCategory.PLANT,
            listOf(
                ".....GGGGGG.....",
                "...GGLLLLLLGG...",
                "..GLLLLLLLLLLG..",
                "..GLLGLLGGLLGG..",
                ".GGLLGGGGGGLLGG.",
                ".GGGGGGGGGGGGGG.",
                ".DGGGGGGGGGGGGD.",
                "..DDGGGGGGGGDD..",
                "...DDDTTTTDDD...",
                "......tTTt......",
                "......tTTt......",
                "......tTTt......",
                ".....ttTTtt.....",
                "....tttTTttt....",
                "................",
                "................"
            ), treeMap
        )
        list += singleLayerAsset(
            "asset_plant_palm", "Palm Tree", AssetCategory.PLANT,
            listOf(
                "...LLL....LLL...",
                "..LLLLGG..GGLL..",
                ".GLLGGGGGGGGLLG.",
                "...DDDGGGGDDD...",
                "......GGGGGG....",
                ".....tTTt..GG...",
                "......tTTt..G...",
                "......tTTt......",
                ".......tTTt.....",
                ".......tTTt.....",
                "........tTTt....",
                "........tTTt....",
                ".......ttTTtt...",
                "......tttTTttt..",
                "................",
                "................"
            ), treeMap
        )
        list += singleLayerAsset(
            "asset_plant_flowers", "Sunflowers", AssetCategory.PLANT,
            listOf(
                "................",
                "................",
                "...FF......FF...",
                "..FttF....FttF..",
                "...FF..FF..FF...",
                "...G..FttF..G...",
                "...G...FF...G...",
                "..LGL..GG..LGL..",
                "...G..LGL...G...",
                "...G...G....G...",
                "..GGGGGGGGGGGG..",
                "...DDDDDDDDDD...",
                "................",
                "................",
                "................",
                "................"
            ), treeMap
        )
        list += singleLayerAsset(
            "asset_plant_berry", "Berry Bush", AssetCategory.PLANT,
            listOf(
                "................",
                "................",
                "................",
                ".....GGGGGG.....",
                "...GGLLRRLLGG...",
                "..GLLGGLLGGLLG..",
                ".GGRGGGGGGGRGGG.",
                ".GGGGGRGGGGGGGG.",
                ".DGGGGGGGGGGGGD.",
                "..DDGGRGGGGGDD..",
                "...DDDDDDDDDD...",
                "................",
                "................",
                "................",
                "................",
                "................"
            ), treeMap
        )

        // Furniture & Decorations
        val furnMap = mapOf(
            'W' to 0xFFBE8A5A.toInt(),
            'w' to 0xFF8C5B3E.toInt(),
            'd' to 0xFF5A4030.toInt(),
            'B' to 0xFF4FA8B5.toInt(),
            'b' to 0xFF2E6F7E.toInt(),
            'C' to 0xFFFFF8EE.toInt(),
            'R' to 0xFFE06C5B.toInt(),
            'r' to 0xFFB03E3E.toInt(),
            'G' to 0xFF5BA15A.toInt(),
            'L' to 0xFF93D177.toInt(),
            'Y' to 0xFFF2CB5B.toInt(),
            'P' to 0xFF7B5EA7.toInt(),
            'K' to 0xFF2B2118.toInt()
        )
        list += singleLayerAsset(
            "asset_furn_bed", "Cozy Bed", AssetCategory.FURNITURE,
            listOf(
                "................",
                "................",
                "..wwwwwwwwwwww..",
                "..wCCCCBBCCCCw..",
                "..wCCCCBBCCCCw..",
                "..wBBBBBBBBBBw..",
                "..wBBBBbbBBBBw..",
                "..wBBBBBBBBBBw..",
                "..wbbbbbbbbbbw..",
                "..wBBBBBBBBBBw..",
                "..wWWWWWWWWWWw..",
                "..wd........dw..",
                "..wd........dw..",
                "................",
                "................",
                "................"
            ), furnMap
        )
        list += singleLayerAsset(
            "asset_furn_sofa", "Plush Sofa", AssetCategory.FURNITURE,
            listOf(
                "................",
                "................",
                "................",
                "................",
                "..RRRRRRRRRRRR..",
                ".RRrrrrrrrrrrRR.",
                ".RRrrrrrrrrrrRR.",
                ".RRRRRRRRRRRRRR.",
                ".RRYYRRRRRRYYRR.",
                ".RrrrrrrrrrrrrR.",
                ".RrrrrrrrrrrrrR.",
                "..dd........dd..",
                "................",
                "................",
                "................",
                "................"
            ), furnMap
        )
        list += singleLayerAsset(
            "asset_furn_table", "Tea Table", AssetCategory.FURNITURE,
            listOf(
                "................",
                "................",
                "................",
                "......CCC.......",
                "......CYC.......",
                "...WWWWWWWWWW...",
                "..WWWWWWWWWWWW..",
                "..wwwwwwwwwwww..",
                "...ww......ww...",
                "...ww......ww...",
                "...dd......dd...",
                "................",
                "................",
                "................",
                "................",
                "................"
            ), furnMap
        )
        list += singleLayerAsset(
            "asset_furn_bookshelf", "Bookshelf", AssetCategory.FURNITURE,
            listOf(
                "..wwwwwwwwwwww..",
                "..wWWWWWWWWWWw..",
                "..wRBBGPYYBRRw..",
                "..wRBBGPYYBRRw..",
                "..wwwwwwwwwwww..",
                "..wGGYYRBBPGGw..",
                "..wGGYYRBBPGGw..",
                "..wwwwwwwwwwww..",
                "..wPPRGGBBYYPw..",
                "..wPPRGGBBYYPw..",
                "..wwwwwwwwwwww..",
                "..wWWWWWWWWWWw..",
                "..wd........dw..",
                "................",
                "................",
                "................"
            ), furnMap
        )
        list += singleLayerAsset(
            "asset_furn_easel", "Pixel Easel", AssetCategory.FURNITURE,
            listOf(
                ".......ww.......",
                "......wWWw......",
                "...KKKKKKKKKK...",
                "...KCCCCCCCCK...",
                "...KCBBCCLLCK...",
                "...KCBCCRRGCK...",
                "...KCCCCYYCCK...",
                "...KCGGGGGGCK...",
                "...KCCCCCCCCK...",
                "..wwWWWWWWWWww..",
                "...w..wWWw..w...",
                "...w...ww...w...",
                "..w...w..w...w..",
                "..w...w..w...w..",
                "..d...d..d...d..",
                "................"
            ), furnMap
        )
        list += singleLayerAsset(
            "asset_dec_fern", "Potted Fern", AssetCategory.DECORATION,
            listOf(
                "................",
                "................",
                "....L..LL..L....",
                "...LLGLGGLGLL...",
                "....GGGGGGGG....",
                "...LGGGGGGGGL...",
                ".....GGGGGG.....",
                "......GGGG......",
                ".....RRRRRR.....",
                ".....rrrrrr.....",
                "......rrrr......",
                "......rrrr......",
                "......dddd......",
                "................",
                "................",
                "................"
            ), furnMap
        )
        list += singleLayerAsset(
            "asset_dec_lamp", "Garden Lamp", AssetCategory.DECORATION,
            listOf(
                "......KKKK......",
                ".....KYYYYK.....",
                ".....KCCCCK.....",
                ".....KYYYYK.....",
                "......KKKK......",
                ".......KK.......",
                ".......dd.......",
                ".......dd.......",
                ".......dd.......",
                ".......dd.......",
                ".......dd.......",
                "......dddd......",
                ".....dddddd.....",
                "................",
                "................",
                "................"
            ), furnMap
        )

        // Pets
        val petMap = mapOf(
            'O' to 0xFFD98E34.toInt(),
            'C' to 0xFFFFF8EE.toInt(),
            'B' to 0xFF5A4030.toInt(),
            'K' to 0xFF2B2118.toInt(),
            'P' to 0xFFF2A490.toInt()
        )
        list += singleLayerAsset(
            "asset_pet_cat", "Mochi Cat", AssetCategory.PET,
            listOf(
                "................",
                "................",
                "................",
                "................",
                "....O..C..O.....",
                "....OCCCCCO.....",
                "...OCCKCKCCO....",
                "...OCCCPCCCO....",
                "....CCOOCCC..O..",
                "...COOCCCOOO.O..",
                "...CCBBBCCCOOO..",
                "...CCBBBBCCOO...",
                "...CC..CC.......",
                "...BB..BB.......",
                "................",
                "................"
            ), petMap
        )
        list += singleLayerAsset(
            "asset_pet_pup", "Sunny Pup", AssetCategory.PET,
            listOf(
                "................",
                "................",
                "................",
                "................",
                "...BB..CC..BB...",
                "..BBCCCCCCCCBB..",
                "..BBCCKCCKCCBB..",
                "...CCCCKKCCCC...",
                "...CCCCPPCCCC...",
                "....CCCCCCCC..C.",
                "...CCCCOOCCCC.C.",
                "...CCOOOOCCCC...",
                "...CC..CC.......",
                "...BB..BB.......",
                "................",
                "................"
            ), petMap
        )

        // Wardrobe & Accessories
        val hatMap = mapOf('Y' to 0xFFF2CB5B.toInt(), 'D' to 0xFFD98E34.toInt(), 'R' to 0xFFE06C5B.toInt())
        list += singleLayerAsset(
            "asset_acc_sunhat", "Straw Sunhat", AssetCategory.ACCESSORY,
            listOf(
                "................",
                "................",
                "................",
                ".....YYYYYY.....",
                "....YYYYYYYY....",
                "....RRRRRRRR....",
                "..DDDDDDDDDDDD..",
                ".YYYYYYYYYYYYYY.",
                "..DDDDDDDDDDDD..",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................"
            ), hatMap
        )

        // Layered Hairstyles & Clothing overlays aligned to 16x16 character template
        val hairBobMap = mapOf('H' to 0xFFE07A9B.toInt(), 'h' to 0xFFB04A6E.toInt())
        list += singleLayerAsset(
            "asset_hair_bob", "Berry Bob", AssetCategory.HAIRSTYLE,
            listOf(
                ".....HHHHHH.....",
                "....HHHHHHHH....",
                "...HHhhhhhhHH...",
                "...HH......HH...",
                "...hH......Hh...",
                "...hh......hh...",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................"
            ), hairBobMap
        )
        val hairLeafMap = mapOf('H' to 0xFF428451.toInt(), 'h' to 0xFF93D177.toInt())
        list += singleLayerAsset(
            "asset_hair_sprout", "Sprout Tuft", AssetCategory.HAIRSTYLE,
            listOf(
                ".......hH.......",
                "......hHHh......",
                ".......HH.......",
                ".....HHHHHH.....",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................"
            ), hairLeafMap
        )
        val scarfMap = mapOf('R' to 0xFFE06C5B.toInt(), 'Y' to 0xFFF2CB5B.toInt())
        list += singleLayerAsset(
            "asset_cloth_scarf", "Cozy Scarf", AssetCategory.CLOTHING,
            listOf(
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                ".....RRRRRR.....",
                "....RRYRRYRR....",
                "........RR......",
                "........RY......",
                "................",
                "................",
                "................",
                "................"
            ), scarfMap
        )
        val apronMap = mapOf('W' to 0xFFFFF8EE.toInt(), 'B' to 0xFF4FA8B5.toInt())
        list += singleLayerAsset(
            "asset_cloth_apron", "Cafe Apron", AssetCategory.CLOTHING,
            listOf(
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                ".....W....W.....",
                ".....WWWWWW.....",
                ".....WBWBWW.....",
                ".....WWWWWW.....",
                "................",
                "................",
                "................"
            ), apronMap
        )

        list
    }

    val starterShopItems: List<ShopItem> = listOf(
        ShopItem("shop_bed", "asset_furn_bed", "Cozy Bed", AssetCategory.FURNITURE, 0, "Starter comfy quilt bed"),
        ShopItem("shop_table", "asset_furn_table", "Tea Table", AssetCategory.FURNITURE, 0, "Starter tea table"),
        ShopItem("shop_fern", "asset_dec_fern", "Potted Fern", AssetCategory.DECORATION, 25, "Leafy indoor & outdoor friend"),
        ShopItem("shop_sofa", "asset_furn_sofa", "Plush Sofa", AssetCategory.FURNITURE, 50, "Soft berry sofa for visitors"),
        ShopItem("shop_bookshelf", "asset_furn_bookshelf", "Bookshelf", AssetCategory.FURNITURE, 60, "Filled with cozy island reads"),
        ShopItem("shop_lamp", "asset_dec_lamp", "Garden Lamp", AssetCategory.DECORATION, 35, "Warm golden glow on paths"),
        ShopItem("shop_flowers", "asset_plant_flowers", "Sunflowers", AssetCategory.PLANT, 20, "Bright sunny garden patch"),
        ShopItem("shop_berry", "asset_plant_berry", "Berry Bush", AssetCategory.PLANT, 30, "Sweet wild berries"),
        ShopItem("shop_palm", "asset_plant_palm", "Palm Tree", AssetCategory.PLANT, 40, "Tropical breeze shade"),
        ShopItem("shop_cat", "asset_pet_cat", "Mochi Cat", AssetCategory.PET, 80, "A sleepy calico companion"),
        ShopItem("shop_pup", "asset_pet_pup", "Sunny Pup", AssetCategory.PET, 90, "A cheerful golden pup"),
        ShopItem("shop_studio", "asset_bld_studio", "Art Studio", AssetCategory.BUILDING, 120, "A cute shed for creative projects"),
        ShopItem("shop_easel", "asset_furn_easel", "Pixel Easel", AssetCategory.FURNITURE, 45, "Place inside your Art Studio to play Pixel Match"),
        ShopItem("shop_sunhat", "asset_acc_sunhat", "Straw Sunhat", AssetCategory.ACCESSORY, 30, "Breezy island accessory")
    )

    val starterUnlockedIds: List<String> = listOf(
        "shop_bed", "shop_table", "shop_flowers", "asset_bld_cottage", "asset_bld_cafe", "asset_plant_oak"
    )

    fun createStarterAnimations(assets: List<PixelAsset>): List<AnimationProject> {
        val anims = mutableListOf<AnimationProject>()
        val charTargets = listOf(
            Triple("asset_char_maya", "char_maya", "Maya"),
            Triple("asset_char_theo", "char_theo", "Theo"),
            Triple("asset_char_pip", "char_pip", "Pip")
        )
        charTargets.forEach { (assetId, charId, name) ->
            val asset = assets.firstOrNull { it.id == assetId } ?: return@forEach
            val base = PixelBitmapUtils.compositeLayers(asset.width, asset.height, asset.layers)
            val bounceUp = PixelBitmapUtils.resizeGrid(base, asset.width, asset.height, asset.width, asset.height)
            val shifted = IntArray(asset.width * asset.height)
            for (y in 0 until asset.height - 1) {
                for (x in 0 until asset.width) {
                    shifted[y * asset.width + x] = bounceUp[(y + 1) * asset.width + x]
                }
            }
            anims += AnimationProject(
                id = "anim_idle_$charId",
                name = "$name Idle Bounce",
                category = AnimationCategory.IDLE,
                width = asset.width,
                height = asset.height,
                looping = true,
                frames = listOf(
                    AnimationFrame("f1", 340, base),
                    AnimationFrame("f2", 260, shifted)
                ),
                assignedTargetId = charId
            )
        }
        val catAsset = assets.firstOrNull { it.id == "asset_pet_cat" }
        if (catAsset != null) {
            val base = PixelBitmapUtils.compositeLayers(catAsset.width, catAsset.height, catAsset.layers)
            val bob = IntArray(catAsset.width * catAsset.height)
            for (y in 0 until catAsset.height - 1) {
                for (x in 0 until catAsset.width) {
                    bob[y * catAsset.width + x] = base[(y + 1) * catAsset.width + x]
                }
            }
            anims += AnimationProject(
                id = "anim_cat_idle",
                name = "Mochi Cat Purr",
                category = AnimationCategory.SLEEPING,
                width = catAsset.width,
                height = catAsset.height,
                looping = true,
                frames = listOf(
                    AnimationFrame("cf1", 420, base),
                    AnimationFrame("cf2", 380, bob)
                ),
                assignedTargetId = catAsset.id
            )
        }
        return anims
    }

    fun generateIslandTiles(width: Int, height: Int): List<IslandTileEntity> {
        val tiles = mutableListOf<IslandTileEntity>()
        val centerX = width / 2
        val centerY = height / 2
        for (y in 0 until height) {
            for (x in 0 until width) {
                val edgeDist = minOf(x, y, width - 1 - x, height - 1 - y)
                val type = when {
                    edgeDist == 0 -> TileType.DEEP_WATER
                    edgeDist == 1 -> if ((x == 1 && y == 1) || (x == width - 2 && y == 1) || (x == 1 && y == height - 2) || (x == width - 2 && y == height - 2)) TileType.DEEP_WATER else TileType.WATER
                    edgeDist == 2 -> TileType.SAND
                    y == centerY && x in 3..(width - 4) -> TileType.PATH_STONE
                    x == centerX && y in 3..(height - 4) -> TileType.PATH_STONE
                    x in (centerX - 1)..(centerX + 1) && y in (centerY - 1)..(centerY + 1) -> TileType.PLAZA
                    else -> TileType.GRASS
                }
                tiles += IslandTileEntity(key = "${x}_${y}", x = x, y = y, tileType = type.name)
            }
        }
        return tiles
    }

    val starterCharacters: List<CharacterEntity> = listOf(
        CharacterEntity(
            id = "char_maya",
            name = "Maya",
            pronouns = "she/her",
            personality = "COZY",
            personalityDescription = "Loves sketching seashells by the cafe and brewing herbal tea for neighbors.",
            hobbies = "Watercolor, gardening, tea tasting",
            likes = "Sunflowers, rainstorms, warm muffins",
            dislikes = "Loud horns, burnt toast",
            dialogueStyle = "Warm",
            customLines = "Want to share a cup of chamomile?\nThe breeze smells like pine today!",
            spriteAssetId = "asset_char_maya",
            portraitAssetId = "asset_port_maya",
            idleAnimId = "anim_idle_char_maya",
            homeBuildingId = "obj_cottage_1",
            mood = 86
        ),
        CharacterEntity(
            id = "char_theo",
            name = "Theo",
            pronouns = "he/him",
            personality = "CURIOUS",
            personalityDescription = "Maps tide pools and collects neat driftwood to turn into tiny furniture.",
            hobbies = "Woodcraft, stargazing, shell collecting",
            likes = "Tide pools, iced coffee, cozy lamps",
            dislikes = "Wet socks, skipping snacks",
            dialogueStyle = "Witty",
            customLines = "I found a pebble shaped like a frog!\nShould we expand the east path?",
            spriteAssetId = "asset_char_theo",
            portraitAssetId = "asset_port_theo",
            idleAnimId = "anim_idle_char_theo",
            homeBuildingId = "obj_cottage_2",
            mood = 80
        ),
        CharacterEntity(
            id = "char_pip",
            name = "Pip",
            pronouns = "they/them",
            personality = "PLAYFUL",
            personalityDescription = "Throws cozy picnic jams and paints bright pixel murals near the plaza.",
            hobbies = "Pixel art, dancing, ukulele",
            likes = "Berry bushes, bright scarves, Mochi Cat",
            dislikes = "Boring gray walls",
            dialogueStyle = "Cheerful",
            customLines = "Let's paint a sunny flag for the plaza!\nMochi Cat just chased a dandelion!",
            spriteAssetId = "asset_char_pip",
            portraitAssetId = "asset_port_pip",
            idleAnimId = "anim_idle_char_pip",
            homeBuildingId = "obj_cottage_1",
            mood = 90
        )
    )

    val starterRelationships: List<RelationshipEntity> = listOf(
        RelationshipEntity(
            id = "char_maya_char_theo",
            charAId = "char_maya",
            charBId = "char_theo",
            friendship = 48,
            romance = 18,
            status = "FRIEND",
            lastEvent = "Shared warm tea by the stone plaza."
        ),
        RelationshipEntity(
            id = "char_maya_char_pip",
            charAId = "char_maya",
            charBId = "char_pip",
            friendship = 62,
            romance = 0,
            status = "BEST_FRIEND",
            lastEvent = "Painted sunflowers together outside the cottage."
        ),
        RelationshipEntity(
            id = "char_pip_char_theo",
            charAId = "char_pip",
            charBId = "char_theo",
            friendship = 36,
            romance = 8,
            status = "FRIEND",
            lastEvent = "Collected shiny tide-pool shells."
        )
    )

    val starterObjects: List<PlacedObjectEntity> = listOf(
        PlacedObjectEntity("obj_cottage_1", "asset_bld_cottage", "Maya & Pip's Cottage", AssetCategory.BUILDING.name, 4, 3, 2, 2, isBuilding = true, customLabel = "Cedar Cottage"),
        PlacedObjectEntity("obj_cafe_1", "asset_bld_cafe", "Island Cafe", AssetCategory.BUILDING.name, 10, 3, 2, 2, isBuilding = true, customLabel = "Breeze Cafe"),
        PlacedObjectEntity("obj_cottage_2", "asset_bld_cottage", "Theo's Cottage", AssetCategory.BUILDING.name, 10, 7, 2, 2, isBuilding = true, customLabel = "Harbor Home"),
        PlacedObjectEntity("obj_oak_1", "asset_plant_oak", "Oak Tree", AssetCategory.PLANT.name, 3, 7),
        PlacedObjectEntity("obj_oak_2", "asset_plant_oak", "Oak Tree", AssetCategory.PLANT.name, 6, 8),
        PlacedObjectEntity("obj_palm_1", "asset_plant_palm", "Palm Tree", AssetCategory.PLANT.name, 3, 2),
        PlacedObjectEntity("obj_palm_2", "asset_plant_palm", "Palm Tree", AssetCategory.PLANT.name, 12, 2),
        PlacedObjectEntity("obj_flowers_1", "asset_plant_flowers", "Sunflowers", AssetCategory.PLANT.name, 6, 4),
        PlacedObjectEntity("obj_flowers_2", "asset_plant_flowers", "Sunflowers", AssetCategory.PLANT.name, 9, 4),
        PlacedObjectEntity("obj_berry_1", "asset_plant_berry", "Berry Bush", AssetCategory.PLANT.name, 4, 8),
        PlacedObjectEntity("obj_lamp_1", "asset_dec_lamp", "Garden Lamp", AssetCategory.DECORATION.name, 7, 5),
        PlacedObjectEntity("obj_cat_1", "asset_pet_cat", "Mochi Cat", AssetCategory.PET.name, 7, 7)
    )

    val starterInteriors: List<HouseInteriorItemEntity> = listOf(
        HouseInteriorItemEntity("int_1", "obj_cottage_1", "asset_furn_bed", "Cozy Bed", 1, 1),
        HouseInteriorItemEntity("int_2", "obj_cottage_1", "asset_furn_table", "Tea Table", 4, 2),
        HouseInteriorItemEntity("int_3", "obj_cottage_1", "asset_dec_fern", "Potted Fern", 6, 1),
        HouseInteriorItemEntity("int_4", "obj_cafe_1", "asset_furn_table", "Tea Table", 2, 2),
        HouseInteriorItemEntity("int_5", "obj_cafe_1", "asset_furn_table", "Tea Table", 5, 2),
        HouseInteriorItemEntity("int_6", "obj_cafe_1", "asset_furn_sofa", "Plush Sofa", 3, 4),
        HouseInteriorItemEntity("int_7", "obj_cottage_2", "asset_furn_bookshelf", "Bookshelf", 1, 1),
        HouseInteriorItemEntity("int_8", "obj_cottage_2", "asset_furn_bed", "Cozy Bed", 5, 1)
    )

    val starterLifeEvents: List<LifeEventEntity> = listOf(
        LifeEventEntity("ev_init_1", "Welcome to Mossy Breeze Isle! Everything is saved privately on your device.", "star", ""),
        LifeEventEntity("ev_init_2", "Maya & Pip decorated Cedar Cottage with fresh sunflowers.", "home", "char_maya,char_pip"),
        LifeEventEntity("ev_init_3", "Theo brewed a pot of tea at Breeze Cafe for everyone.", "food", "char_theo")
    )

    val starterSelfCareConfigs: List<SelfCareCategoryConfigEntity> =
        SelfCareCategoryId.entries.map { SelfCareCategoryConfigEntity(it.name, enabled = true) }
}
