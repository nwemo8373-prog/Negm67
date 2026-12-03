package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalNajmStrings
import com.example.i18n.NajmStrings

private val NajmDarkColorScheme = darkColorScheme(
    primary = RoyalPurple,
    onPrimary = PlatinumWhite,
    primaryContainer = RoyalPurpleDeep,
    onPrimaryContainer = RoyalPurpleGlow,
    secondary = NeonCyan,
    onSecondary = ObsidianBlack,
    secondaryContainer = Color(0xFF0A2433),
    onSecondaryContainer = NeonCyan,
    tertiary = PlatinumWhite,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = MetallicSilver,
    surface = ObsidianSurface,
    onSurface = MetallicSilver,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = MetallicMuted,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCardSurface,
    surfaceContainerHigh = ObsidianElevated,
    outline = HairlineBorderBright,
    outlineVariant = HairlineBorder,
    error = CrimsonAlert,
    onError = Color.White
)

val NajmShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun NajmStoreTheme(
    languageCode: String = "ar",
    content: @Composable () -> Unit
) {
    val isArabic = languageCode == "ar"
    val strings = if (isArabic) NajmStrings.Arabic else NajmStrings.English
    val direction = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalLayoutDirection provides direction,
        LocalNajmStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = NajmDarkColorScheme,
            typography = NajmTypography,
            shapes = NajmShapes,
            content = content
        )
    }
}
