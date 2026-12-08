package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SyndicateDarkColorScheme = darkColorScheme(
    primary = AgedBrass,
    onPrimary = ObsidianBase,
    primaryContainer = AgedBrassWash,
    onPrimaryContainer = ParchmentCream,
    secondary = OxbloodCrimson,
    onSecondary = ParchmentCream,
    secondaryContainer = OxbloodWash,
    onSecondaryContainer = ParchmentCream,
    tertiary = AgedBrass,
    onTertiary = ObsidianBase,
    tertiaryContainer = DarkLinen,
    onTertiaryContainer = AgedBrass,
    error = OxbloodCrimson,
    onError = ParchmentCream,
    errorContainer = OxbloodWash,
    onErrorContainer = OxbloodText,
    background = ObsidianBase,
    onBackground = ParchmentCream,
    surface = SootSurface,
    onSurface = ParchmentCream,
    surfaceVariant = DarkLinen,
    onSurfaceVariant = WarmBrassMuted,
    outline = AgedBrass,
    outlineVariant = AgedBrassDeep
)

val SyndicateShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(6.dp),
    extraLarge = RoundedCornerShape(8.dp)
)

@Composable
fun SyndicateTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SyndicateDarkColorScheme,
        typography = SyndicateTypography,
        shapes = SyndicateShapes,
        content = content
    )
}
