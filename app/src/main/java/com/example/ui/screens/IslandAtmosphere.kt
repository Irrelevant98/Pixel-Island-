package com.example.ui.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.data.model.DayLightingMode
import com.example.data.model.SeasonMode
import com.example.data.model.TileType
import com.example.data.model.WeatherMode
import com.example.ui.theme.IslandPalette
import java.util.Calendar
import kotlin.math.sin

object IslandAtmosphere {

    fun resolveSeason(pref: SeasonMode): SeasonMode {
        if (pref != SeasonMode.AUTO) return pref
        val month = Calendar.getInstance().get(Calendar.MONTH) + 1
        return when (month) {
            in 3..5 -> SeasonMode.SPRING
            in 6..8 -> SeasonMode.SUMMER
            in 9..11 -> SeasonMode.AUTUMN
            else -> SeasonMode.WINTER
        }
    }

    fun resolveWeather(pref: WeatherMode, season: SeasonMode, lighting: DayLightingMode): WeatherMode {
        if (pref != WeatherMode.AUTO) return pref
        return when {
            lighting == DayLightingMode.EVENING -> WeatherMode.FIREFLIES
            season == SeasonMode.SPRING -> WeatherMode.PETALS
            season == SeasonMode.AUTUMN -> WeatherMode.PETALS
            season == SeasonMode.WINTER -> WeatherMode.SNOW
            else -> WeatherMode.CLEAR
        }
    }

    fun seasonalTileColor(type: TileType, isAlt: Boolean, season: SeasonMode): Color = when (type) {
        TileType.DEEP_WATER -> when (season) {
            SeasonMode.WINTER -> Color(0xFF28557A)
            SeasonMode.AUTUMN -> Color(0xFF2B6078)
            else -> IslandPalette.DeepWater
        }
        TileType.WATER -> when (season) {
            SeasonMode.WINTER -> Color(0xFF5A98B5)
            SeasonMode.AUTUMN -> Color(0xFF529CA6)
            else -> IslandPalette.ShallowWater
        }
        TileType.SAND -> when (season) {
            SeasonMode.WINTER -> if (isAlt) Color(0xFFE4E6DF) else Color(0xFFD6DBD4)
            SeasonMode.AUTUMN -> if (isAlt) Color(0xFFECD1A4) else Color(0xFFE0C08F)
            else -> if (isAlt) IslandPalette.Sand else IslandPalette.SandShadow.copy(alpha = 0.95f)
        }
        TileType.GRASS -> when (season) {
            SeasonMode.SPRING -> if (isAlt) Color(0xFF83C968) else Color(0xFF72BA5C)
            SeasonMode.AUTUMN -> if (isAlt) Color(0xFFC29E53) else Color(0xFFB18D45)
            SeasonMode.WINTER -> if (isAlt) Color(0xFFCDE0DA) else Color(0xFFBCD2CC)
            else -> if (isAlt) IslandPalette.Grass else IslandPalette.GrassAlt
        }
        TileType.PATH_STONE -> if (season == SeasonMode.WINTER) Color(0xFFBFC8C9) else IslandPalette.PathStone
        TileType.PATH_DIRT -> if (season == SeasonMode.WINTER) Color(0xFFB8ACA0) else IslandPalette.DirtPath
        TileType.PLAZA -> if (season == SeasonMode.WINTER) Color(0xFFE8ECEB) else IslandPalette.PlazaTile
    }

    fun seasonalTuftColor(season: SeasonMode): Color = when (season) {
        SeasonMode.SPRING -> Color(0xFFF6B6C9) // tiny spring blossoms!
        SeasonMode.AUTUMN -> Color(0xFFD66F3A) // fallen amber leaves
        SeasonMode.WINTER -> Color(0xFFFFFFFF) // frost sparkles
        else -> IslandPalette.GrassDark
    }

    fun DrawScope.drawWeatherParticles(
        weather: WeatherMode,
        season: SeasonMode,
        phase: Float,
        highContrast: Boolean
    ) {
        if (highContrast || weather == WeatherMode.CLEAR || weather == WeatherMode.AUTO) return
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return

        when (weather) {
            WeatherMode.RAIN -> {
                drawRect(Color(0xFF2B4166).copy(alpha = 0.14f), Offset.Zero, size)
                val count = 38
                for (i in 0 until count) {
                    val seed = i * 97.3f
                    val x = ((seed * 13f + phase * 180f) % (w + 40f)) - 20f
                    val y = ((seed * 29f + phase * 520f) % (h + 40f)) - 20f
                    drawLine(
                        color = Color(0xFFCDE8FF).copy(alpha = 0.55f),
                        start = Offset(x, y),
                        end = Offset(x - 6f, y + 16f),
                        strokeWidth = 2.2f
                    )
                    if (i % 4 == 0) {
                        val rx = ((seed * 17f) % w)
                        val ry = ((seed * 31f) % h)
                        val rSize = 3f + ((phase * 14f + i) % 9f)
                        drawOval(
                            color = Color.White.copy(alpha = (1f - rSize / 12f).coerceIn(0f, 0.35f)),
                            topLeft = Offset(rx - rSize, ry - rSize * 0.45f),
                            size = Size(rSize * 2f, rSize * 0.9f)
                        )
                    }
                }
            }
            WeatherMode.PETALS -> {
                val colorA = if (season == SeasonMode.AUTUMN) Color(0xFFE07A3F) else Color(0xFFFFB5CA)
                val colorB = if (season == SeasonMode.AUTUMN) Color(0xFFF0B44B) else Color(0xFFFFDCE8)
                val count = 26
                for (i in 0 until count) {
                    val seed = i * 71.1f
                    val drift = sin((phase * 6.283f + i * 0.7f).toDouble()).toFloat() * 18f
                    val x = ((seed * 19f + phase * 110f + drift) % (w + 24f)) - 12f
                    val y = ((seed * 23f + phase * 160f) % (h + 24f)) - 12f
                    drawRect(
                        color = (if (i % 2 == 0) colorA else colorB).copy(alpha = 0.85f),
                        topLeft = Offset(x, y),
                        size = Size(if (i % 3 == 0) 7f else 5f, if (i % 3 == 0) 5f else 4f)
                    )
                }
            }
            WeatherMode.SNOW -> {
                val count = 34
                for (i in 0 until count) {
                    val seed = i * 53.7f
                    val sway = sin((phase * 6.283f + i * 0.9f).toDouble()).toFloat() * 12f
                    val x = ((seed * 17f + sway) % w + w) % w
                    val y = ((seed * 31f + phase * 130f) % (h + 16f)) - 8f
                    val sz = if (i % 4 == 0) 6f else 4f
                    drawRect(
                        color = Color.White.copy(alpha = 0.85f),
                        topLeft = Offset(x, y),
                        size = Size(sz, sz)
                    )
                }
            }
            WeatherMode.FIREFLIES -> {
                val count = 20
                for (i in 0 until count) {
                    val seed = i * 89.2f
                    val pulse = (0.35f + 0.65f * ((sin((phase * 12.56f + i * 1.3f).toDouble()).toFloat() + 1f) / 2f))
                    val fx = ((seed * 21f + sin((phase * 3.14f + i).toDouble()).toFloat() * 24f) % w + w) % w
                    val fy = ((seed * 37f + sin((phase * 2.4f + i * 0.6f).toDouble()).toFloat() * 18f) % h + h) % h
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFF08A).copy(alpha = 0.72f * pulse), Color.Transparent),
                            center = Offset(fx, fy),
                            radius = 16f
                        ),
                        radius = 16f,
                        center = Offset(fx, fy)
                    )
                    drawRect(
                        color = Color(0xFFFFF8B8).copy(alpha = pulse),
                        topLeft = Offset(fx - 2f, fy - 2f),
                        size = Size(4f, 4f)
                    )
                }
            }
            else -> {}
        }
    }
}
