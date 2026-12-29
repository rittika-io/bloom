package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.ButtonStylePreset
import com.example.data.CardStylePreset
import com.example.data.DensityPreset
import com.example.data.FontStylePreset
import com.example.data.ThemePreset
import com.example.data.UserProfile

data class BloomStyleConfig(
    val preset: ThemePreset = ThemePreset.VANILLA_CREAM,
    val fontStyle: FontStylePreset = FontStylePreset.EDITORIAL_SERIF,
    val cardStyle: CardStylePreset = CardStylePreset.SOFT_ELEVATED,
    val buttonStyle: ButtonStylePreset = ButtonStylePreset.PILL,
    val density: DensityPreset = DensityPreset.AIRY,
    val reducedMotion: Boolean = false,
    val darkMode: Boolean = false,
    val accentSoft: Color = Color(0xFFF5E6DF),
    val cardCornerRadius: Dp = 24.dp,
    val sectionSpacing: Dp = 18.dp,
    val cardPadding: Dp = 18.dp
)

val LocalBloomStyle = staticCompositionLocalOf { BloomStyleConfig() }

fun profileToStyleConfig(profile: UserProfile?): BloomStyleConfig {
    val preset = ThemePreset.fromRaw(profile?.themePreset)
    val font = FontStylePreset.fromRaw(profile?.fontStyle)
    val card = CardStylePreset.fromRaw(profile?.cardStyle)
    val button = ButtonStylePreset.fromRaw(profile?.buttonStyle)
    val density = DensityPreset.fromRaw(profile?.density)
    val dark = profile?.darkMode ?: false
    val palette = paletteForPreset(preset)
    val cardRadius = when (card) {
        CardStylePreset.SOFT_ELEVATED -> 24.dp
        CardStylePreset.GLASS_OUTLINE -> 20.dp
        CardStylePreset.FLAT_EDITORIAL -> 12.dp
    }
    val (spacing, pad) = when (density) {
        DensityPreset.AIRY -> 20.dp to 18.dp
        DensityPreset.BALANCED -> 14.dp to 15.dp
        DensityPreset.COMPACT -> 10.dp to 12.dp
    }
    return BloomStyleConfig(
        preset = preset,
        fontStyle = font,
        cardStyle = card,
        buttonStyle = button,
        density = density,
        reducedMotion = profile?.reducedMotion ?: false,
        darkMode = dark,
        accentSoft = if (dark) palette.accentSoftDark else palette.accentSoftLight,
        cardCornerRadius = cardRadius,
        sectionSpacing = spacing,
        cardPadding = pad
    )
}

@Composable
fun BloomTheme(
    profile: UserProfile? = null,
    content: @Composable () -> Unit
) {
    val config = profileToStyleConfig(profile)
    val palette = paletteForPreset(config.preset)
    val baseScheme = if (config.darkMode) palette.dark else palette.light

    val primary = parseHexColor(profile?.customPrimaryHex, baseScheme.primary)
    val secondary = parseHexColor(profile?.customSecondaryHex, baseScheme.secondary)
    val tertiary = parseHexColor(profile?.customAccentHex, baseScheme.tertiary)
    val bg = parseHexColor(profile?.customBgHex, baseScheme.background)

    val finalScheme = baseScheme.copy(
        primary = primary,
        secondary = secondary,
        tertiary = tertiary,
        background = bg,
        surface = bg
    )

    val shapes = Shapes(
        small = RoundedCornerShape(if (config.buttonStyle == ButtonStylePreset.SHARP_EDITORIAL) 6.dp else 12.dp),
        medium = RoundedCornerShape(config.cardCornerRadius),
        large = RoundedCornerShape(config.cardCornerRadius + 4.dp)
    )

    CompositionLocalProvider(LocalBloomStyle provides config) {
        MaterialTheme(
            colorScheme = finalScheme,
            typography = bloomTypography(config.fontStyle),
            shapes = shapes,
            content = content
        )
    }
}
