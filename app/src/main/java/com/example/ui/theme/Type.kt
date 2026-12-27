package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val PixelDisplayFont = FontFamily(
    Font(R.font.silkscreen, FontWeight.Normal)
)

val CozyBodyFont = FontFamily(
    Font(R.font.nunito, FontWeight.Normal)
)

fun buildPixelIslandTypography(textScale: Float = 1.0f): Typography {
    fun s(size: Float) = (size * textScale).sp
    return Typography(
        displayLarge = TextStyle(
            fontFamily = PixelDisplayFont,
            fontWeight = FontWeight.Normal,
            fontSize = s(32f),
            lineHeight = s(40f),
            letterSpacing = 0.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = PixelDisplayFont,
            fontWeight = FontWeight.Normal,
            fontSize = s(22f),
            lineHeight = s(28f),
            letterSpacing = 0.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = PixelDisplayFont,
            fontWeight = FontWeight.Normal,
            fontSize = s(18f),
            lineHeight = s(24f),
            letterSpacing = 0.sp
        ),
        titleLarge = TextStyle(
            fontFamily = PixelDisplayFont,
            fontWeight = FontWeight.Normal,
            fontSize = s(16f),
            lineHeight = s(22f),
            letterSpacing = 0.25.sp
        ),
        titleMedium = TextStyle(
            fontFamily = CozyBodyFont,
            fontWeight = FontWeight.Bold,
            fontSize = s(16f),
            lineHeight = s(22f),
            letterSpacing = 0.1.sp
        ),
        titleSmall = TextStyle(
            fontFamily = CozyBodyFont,
            fontWeight = FontWeight.Bold,
            fontSize = s(14f),
            lineHeight = s(20f),
            letterSpacing = 0.1.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = CozyBodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = s(15f),
            lineHeight = s(22f),
            letterSpacing = 0.15.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = CozyBodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = s(14f),
            lineHeight = s(20f),
            letterSpacing = 0.15.sp
        ),
        bodySmall = TextStyle(
            fontFamily = CozyBodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = s(12f),
            lineHeight = s(17f),
            letterSpacing = 0.2.sp
        ),
        labelLarge = TextStyle(
            fontFamily = PixelDisplayFont,
            fontWeight = FontWeight.Normal,
            fontSize = s(12f),
            lineHeight = s(16f),
            letterSpacing = 0.2.sp
        ),
        labelMedium = TextStyle(
            fontFamily = CozyBodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(12f),
            lineHeight = s(16f),
            letterSpacing = 0.25.sp
        ),
        labelSmall = TextStyle(
            fontFamily = CozyBodyFont,
            fontWeight = FontWeight.Medium,
            fontSize = s(11f),
            lineHeight = s(14f),
            letterSpacing = 0.25.sp
        )
    )
}
