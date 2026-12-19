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
    income = Emerald600,
    incomeContainer = Emerald100,
    expense = Coral600,
    expenseContainer = Coral100,
    warning = Amber600,
    warningContainer = Amber100,
    aiAccent = Indigo600,
    aiAccentContainer = Indigo100,
    cardBorder = Slate200,
    heroStart = Navy900,
    heroEnd = Navy700
)

private val DarkSemanticColors = SpendWiseSemanticColors(
    income = Emerald400,
    incomeContainer = Emerald900,
    expense = Coral400,
    expenseContainer = Coral900,
    warning = Amber400,
    warningContainer = Amber900,
    aiAccent = Indigo400,
    aiAccentContainer = Indigo900,
    cardBorder = DarkOutline,
    heroStart = Navy900,
    heroEnd = Color(0xFF103454)
)

val LocalSpendWiseColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = Navy850,
    onPrimary = Color.White,
    primaryContainer = Slate100,
    onPrimaryContainer = Navy900,
    secondary = Emerald600,
    onSecondary = Color.White,
    secondaryContainer = Emerald100,
    onSecondaryContainer = Emerald900,
    tertiary = Coral600,
    onTertiary = Color.White,
    tertiaryContainer = Coral100,
    onTertiaryContainer = Coral900,
    background = Slate50,
    onBackground = Slate900,
    surface = Color.White,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate600,
    outline = Slate200,
    outlineVariant = Slate300,
    error = Coral600,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = Emerald400,
    onPrimary = Navy950,
    primaryContainer = Navy800,
    onPrimaryContainer = Emerald100,
    secondary = Emerald500,
    onSecondary = Navy950,
    secondaryContainer = Emerald900,
    onSecondaryContainer = Emerald100,
    tertiary = Coral400,
    onTertiary = Navy950,
    tertiaryContainer = Coral900,
    onTertiaryContainer = Coral100,
    background = Navy950,
    onBackground = Color(0xFFF1F5F9),
    surface = DarkSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Slate400,
    outline = DarkOutline,
    outlineVariant = Slate700,
    error = Coral400,
    onError = Navy950
)

val SpendWiseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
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
