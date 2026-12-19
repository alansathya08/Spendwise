package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SpendWiseSemanticColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val aiAccent: Color,
    val aiAccentContainer: Color,
    val cardBorder: Color,
    val heroStart: Color,
    val heroEnd: Color
)

private val LightSemanticColors = SpendWiseSemanticColors(
    income = Mint600,
    incomeContainer = Mint100,
    expense = Coral600,
    expenseContainer = Coral100,
    warning = Amber600,
    warningContainer = Amber100,
    aiAccent = IndigoPrimary,
    aiAccentContainer = IndigoSoft,
    cardBorder = LavenderBorder,
    heroStart = IndigoHeroStart,
    heroEnd = IndigoHeroEnd
)

private val DarkSemanticColors = SpendWiseSemanticColors(
    income = Mint400,
    incomeContainer = Mint900,
    expense = Coral400,
    expenseContainer = Coral900,
    warning = Amber400,
    warningContainer = Amber900,
    aiAccent = IndigoLight,
    aiAccentContainer = IndigoSoftDark,
    cardBorder = MidnightBorder,
    heroStart = IndigoHeroMid,
    heroEnd = Color(0xFF1F1766)
)

val LocalSpendWiseColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = IndigoSoft,
    onPrimaryContainer = IndigoHeroEnd,
    secondary = IndigoPrimary,
    onSecondary = Color.White,
    secondaryContainer = IndigoSoft,
    onSecondaryContainer = IndigoHeroEnd,
    tertiary = Mint600,
    onTertiary = Color.White,
    tertiaryContainer = Mint100,
    onTertiaryContainer = Mint900,
    background = LavenderBg,
    onBackground = Ink900,
    surface = Color.White,
    onSurface = Ink900,
    surfaceVariant = LavenderSurfaceVariant,
    onSurfaceVariant = Ink500,
    outline = LavenderBorder,
    outlineVariant = Color(0xFFD9D5F2),
    error = Coral600,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = IndigoLight,
    onPrimary = MidnightBg,
    primaryContainer = IndigoSoftDark,
    onPrimaryContainer = Color(0xFFE4E1FF),
    secondary = IndigoLight,
    onSecondary = MidnightBg,
    secondaryContainer = IndigoSoftDark,
    onSecondaryContainer = Color(0xFFE4E1FF),
    tertiary = Mint400,
    onTertiary = MidnightBg,
    tertiaryContainer = Mint900,
    onTertiaryContainer = Mint100,
    background = MidnightBg,
    onBackground = Color(0xFFF3F2FC),
    surface = MidnightSurface,
    onSurface = Color(0xFFF3F2FC),
    surfaceVariant = MidnightSurfaceVariant,
    onSurfaceVariant = Ink400,
    outline = MidnightBorder,
    outlineVariant = Color(0xFF3A3666),
    error = Coral400,
    onError = MidnightBg
)

val SpendWiseShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun SpendWiseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalSpendWiseColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SpendWiseTypography,
            shapes = SpendWiseShapes,
            content = content
        )
    }
}
