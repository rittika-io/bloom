package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.data.ThemePreset

data class BloomPalette(
    val light: ColorScheme,
    val dark: ColorScheme,
    val swatchColors: List<Color>,
    val accentSoftLight: Color,
    val accentSoftDark: Color
)

fun parseHexColor(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        val cleaned = hex.trim().removePrefix("#")
        val value = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color(0xFF000000L or value)
            8 -> Color(value)
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}

fun Color.toHexString(): String {
    val r = (red * 255).toInt().coerceIn(0, 255)
    val g = (green * 255).toInt().coerceIn(0, 255)
    val b = (blue * 255).toInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X", r, g, b)
}

fun paletteForPreset(preset: ThemePreset): BloomPalette = when (preset) {
    ThemePreset.VANILLA_CREAM -> BloomPalette(
        light = lightColorScheme(
            primary = Color(0xFFB36D61),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFF6DFD9),
            onPrimaryContainer = Color(0xFF472019),
            secondary = Color(0xFF7E8B6E),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFE3EAD9),
            onSecondaryContainer = Color(0xFF28321E),
            tertiary = Color(0xFFC59B6D),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFF6E8D4),
            onTertiaryContainer = Color(0xFF422C13),
            background = Color(0xFFFCF8F2),
            onBackground = Color(0xFF2A2421),
            surface = Color(0xFFFCF8F2),
            onSurface = Color(0xFF2A2421),
            surfaceVariant = Color(0xFFF2EAE0),
            onSurfaceVariant = Color(0xFF665A53),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF9F3EB),
            surfaceContainer = Color(0xFFF3ECE2),
            surfaceContainerHigh = Color(0xFFEDE4D8),
            outline = Color(0xFFD5C8BA),
            outlineVariant = Color(0xFFE8DDD0),
            error = Color(0xFFBA4949),
            onError = Color(0xFFFFFFFF)
        ),
        dark = darkColorScheme(
            primary = Color(0xFFE7A99C),
            onPrimary = Color(0xFF471F17),
            primaryContainer = Color(0xFF6E3B31),
            onPrimaryContainer = Color(0xFFFCE4DF),
            secondary = Color(0xFFB5C4A2),
            onSecondary = Color(0xFF212B16),
            secondaryContainer = Color(0xFF3E4B30),
            onSecondaryContainer = Color(0xFFDDE7CF),
            tertiary = Color(0xFFE2BE92),
            onTertiary = Color(0xFF3F290F),
            background = Color(0xFF1A1614),
            onBackground = Color(0xFFF3EBE4),
            surface = Color(0xFF1A1614),
            onSurface = Color(0xFFF3EBE4),
            surfaceVariant = Color(0xFF2E2724),
            onSurfaceVariant = Color(0xFFCBBDB4),
            surfaceContainerLowest = Color(0xFF14110F),
            surfaceContainerLow = Color(0xFF221D1A),
            surfaceContainer = Color(0xFF2A2421),
            surfaceContainerHigh = Color(0xFF342D29),
            outline = Color(0xFF534740),
            outlineVariant = Color(0xFF3B322D)
        ),
        swatchColors = listOf(Color(0xFFFCF8F2), Color(0xFFB36D61), Color(0xFF7E8B6E), Color(0xFFC59B6D)),
        accentSoftLight = Color(0xFFF5E6DF),
        accentSoftDark = Color(0xFF3A2925)
    )

    ThemePreset.COQUETTE_PINK -> BloomPalette(
        light = lightColorScheme(
            primary = Color(0xFFC96F8A),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFCE0E8),
            onPrimaryContainer = Color(0xFF51182B),
            secondary = Color(0xFF9C7B90),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFF3E4EE),
            onSecondaryContainer = Color(0xFF3C2333),
            tertiary = Color(0xFFD6A2A0),
            onTertiary = Color(0xFFFFFFFF),
            background = Color(0xFFFFF7F9),
            onBackground = Color(0xFF322127),
            surface = Color(0xFFFFF7F9),
            onSurface = Color(0xFF322127),
            surfaceVariant = Color(0xFFF9E9EE),
            onSurfaceVariant = Color(0xFF705660),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFDF0F4),
            surfaceContainer = Color(0xFFF9E7ED),
            surfaceContainerHigh = Color(0xFFF4DCE4),
            outline = Color(0xFFE2C3CE),
            outlineVariant = Color(0xFFF0D9E1)
        ),
        dark = darkColorScheme(
            primary = Color(0xFFF4A8BE),
            onPrimary = Color(0xFF4F182A),
            primaryContainer = Color(0xFF733247),
            onPrimaryContainer = Color(0xFFFFE1EA),
            secondary = Color(0xFFD2B2C6),
            onSecondary = Color(0xFF37202F),
            background = Color(0xFF1C1418),
            onBackground = Color(0xFFF8ECF0),
            surface = Color(0xFF1C1418),
            onSurface = Color(0xFFF8ECF0),
            surfaceVariant = Color(0xFF33242B),
            onSurfaceVariant = Color(0xFFD4BAC3),
            surfaceContainerLow = Color(0xFF261B20),
            surfaceContainer = Color(0xFF2F2127),
            surfaceContainerHigh = Color(0xFF3B2A31),
            outline = Color(0xFF5D434E),
            outlineVariant = Color(0xFF443039)
        ),
        swatchColors = listOf(Color(0xFFFFF7F9), Color(0xFFC96F8A), Color(0xFFFCE0E8), Color(0xFF9C7B90)),
        accentSoftLight = Color(0xFFFBE6EC),
        accentSoftDark = Color(0xFF42222D)
    )

    ThemePreset.LAVENDER_DREAMS -> BloomPalette(
        light = lightColorScheme(
            primary = Color(0xFF7E6BB2),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFEBE4FA),
            onPrimaryContainer = Color(0xFF2C1E59),
            secondary = Color(0xFF9B82AC),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFF1E8F7),
            onSecondaryContainer = Color(0xFF362244),
            tertiary = Color(0xFF7EA1B2),
            onTertiary = Color(0xFFFFFFFF),
            background = Color(0xFFFAF8FE),
            onBackground = Color(0xFF252130),
            surface = Color(0xFFFAF8FE),
            onSurface = Color(0xFF252130),
            surfaceVariant = Color(0xFFEFEBF8),
            onSurfaceVariant = Color(0xFF5E5670),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF5F1FC),
            surfaceContainer = Color(0xFFEEE9F8),
            surfaceContainerHigh = Color(0xFFE7E0F4),
            outline = Color(0xFFCEC5E0),
            outlineVariant = Color(0xFFE1DAEE)
        ),
        dark = darkColorScheme(
            primary = Color(0xFFC9B9F5),
            onPrimary = Color(0xFF30205E),
            primaryContainer = Color(0xFF4C3C80),
            onPrimaryContainer = Color(0xFFEEE8FF),
            secondary = Color(0xFFD5BEE6),
            onSecondary = Color(0xFF362244),
            background = Color(0xFF15131E),
            onBackground = Color(0xFFEEEBF7),
            surface = Color(0xFF15131E),
            onSurface = Color(0xFFEEEBF7),
            surfaceVariant = Color(0xFF282336),
            onSurfaceVariant = Color(0xFFC5BBD6),
            surfaceContainerLow = Color(0xFF1E1A2A),
            surfaceContainer = Color(0xFF252133),
            surfaceContainerHigh = Color(0xFF302A40),
            outline = Color(0xFF4B4362),
            outlineVariant = Color(0xFF352F47)
        ),
        swatchColors = listOf(Color(0xFFFAF8FE), Color(0xFF7E6BB2), Color(0xFFEBE4FA), Color(0xFF7EA1B2)),
        accentSoftLight = Color(0xFFECE6FA),
        accentSoftDark = Color(0xFF2E2744)
    )

    ThemePreset.SAGE_GARDEN -> BloomPalette(
        light = lightColorScheme(
            primary = Color(0xFF5A7B63),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFDCEBE0),
            onPrimaryContainer = Color(0xFF183120),
            secondary = Color(0xFFA07C5D),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFF4E6DA),
            onSecondaryContainer = Color(0xFF3F2611),
            tertiary = Color(0xFF7E9683),
            onTertiary = Color(0xFFFFFFFF),
            background = Color(0xFFF7FAF6),
            onBackground = Color(0xFF1F2721),
            surface = Color(0xFFF7FAF6),
            onSurface = Color(0xFF1F2721),
            surfaceVariant = Color(0xFFE7EFE8),
            onSurfaceVariant = Color(0xFF4F6053),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF0F5F0),
            surfaceContainer = Color(0xFFE8EFE8),
            surfaceContainerHigh = Color(0xFFDEE7DF),
            outline = Color(0xFFBECEC0),
            outlineVariant = Color(0xFFD6E2D7)
        ),
        dark = darkColorScheme(
            primary = Color(0xFFA2C9AB),
            onPrimary = Color(0xFF16301E),
            primaryContainer = Color(0xFF314F3A),
            onPrimaryContainer = Color(0xFFD9ECDE),
            secondary = Color(0xFFDAB99A),
            onSecondary = Color(0xFF39210B),
            background = Color(0xFF111613),
            onBackground = Color(0xFFE7EFE8),
            surface = Color(0xFF111613),
            onSurface = Color(0xFFE7EFE8),
            surfaceVariant = Color(0xFF222B24),
            onSurfaceVariant = Color(0xFFB3C4B6),
            surfaceContainerLow = Color(0xFF18201A),
            surfaceContainer = Color(0xFF1F2921),
            surfaceContainerHigh = Color(0xFF28342B),
            outline = Color(0xFF405044),
            outlineVariant = Color(0xFF2D3930)
        ),
        swatchColors = listOf(Color(0xFFF7FAF6), Color(0xFF5A7B63), Color(0xFFA07C5D), Color(0xFFDCEBE0)),
        accentSoftLight = Color(0xFFE0EDE3),
        accentSoftDark = Color(0xFF243428)
    )

    ThemePreset.MIDNIGHT_ACADEMIA -> BloomPalette(
        light = lightColorScheme(
            primary = Color(0xFF5E4938),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFECE0D3),
            onPrimaryContainer = Color(0xFF2C1D12),
            secondary = Color(0xFF8E7447),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFF2E7D1),
            onSecondaryContainer = Color(0xFF36270B),
            tertiary = Color(0xFF4D606E),
            onTertiary = Color(0xFFFFFFFF),
            background = Color(0xFFF5F1EA),
            onBackground = Color(0xFF231F1B),
            surface = Color(0xFFF5F1EA),
            onSurface = Color(0xFF231F1B),
            surfaceVariant = Color(0xFFEAE3D8),
            onSurfaceVariant = Color(0xFF5E564C),
            surfaceContainerLowest = Color(0xFFFFFDF9),
            surfaceContainerLow = Color(0xFFF0EAE1),
            surfaceContainer = Color(0xFFEAE2D6),
            surfaceContainerHigh = Color(0xFFE2D8CA),
            outline = Color(0xFFC8BCA9),
            outlineVariant = Color(0xFFDFD5C5)
        ),
        dark = darkColorScheme(
            primary = Color(0xFFD7B68A),
            onPrimary = Color(0xFF36230D),
            primaryContainer = Color(0xFF4E3824),
            onPrimaryContainer = Color(0xFFF6E7D1),
            secondary = Color(0xFFA8B7B0),
            onSecondary = Color(0xFF1D2923),
            tertiary = Color(0xFF8EA5B8),
            onTertiary = Color(0xFF142430),
            background = Color(0xFF12100E),
            onBackground = Color(0xFFECE4D8),
            surface = Color(0xFF12100E),
            onSurface = Color(0xFFECE4D8),
            surfaceVariant = Color(0xFF26211C),
            onSurfaceVariant = Color(0xFFC5B9A9),
            surfaceContainerLowest = Color(0xFF0D0B09),
            surfaceContainerLow = Color(0xFF1A1613),
            surfaceContainer = Color(0xFF221D19),
            surfaceContainerHigh = Color(0xFF2C2520),
            outline = Color(0xFF4D4237),
            outlineVariant = Color(0xFF362E26)
        ),
        swatchColors = listOf(Color(0xFF12100E), Color(0xFFD7B68A), Color(0xFF4E3824), Color(0xFFA8B7B0)),
        accentSoftLight = Color(0xFFECE2D4),
        accentSoftDark = Color(0xFF33281D)
    )

    ThemePreset.CHERRY_BLOSSOM -> BloomPalette(
        light = lightColorScheme(
            primary = Color(0xFFBF6474),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFCE4E8),
            onPrimaryContainer = Color(0xFF4A1922),
            secondary = Color(0xFF6B7F6E),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFE2ECE4),
            onSecondaryContainer = Color(0xFF1F2F22),
            tertiary = Color(0xFFD69F7E),
            onTertiary = Color(0xFFFFFFFF),
            background = Color(0xFFFFF8F7),
            onBackground = Color(0xFF2E2221),
            surface = Color(0xFFFFF8F7),
            onSurface = Color(0xFF2E2221),
            surfaceVariant = Color(0xFFF8ECEB),
            onSurfaceVariant = Color(0xFF6B5958),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFDF2F1),
            surfaceContainer = Color(0xFFF8E9E8),
            surfaceContainerHigh = Color(0xFFF2DFDD),
            outline = Color(0xFFDEC5C3),
            outlineVariant = Color(0xFFEEDAD8)
        ),
        dark = darkColorScheme(
            primary = Color(0xFFF3ACB8),
            onPrimary = Color(0xFF4D1B24),
            primaryContainer = Color(0xFF6D333E),
            onPrimaryContainer = Color(0xFFFFE4E9),
            secondary = Color(0xFFAEC3B1),
            onSecondary = Color(0xFF1D2D20),
            background = Color(0xFF1A1414),
            onBackground = Color(0xFFF5ECEB),
            surface = Color(0xFF1A1414),
            onSurface = Color(0xFFF5ECEB),
            surfaceVariant = Color(0xFF2F2424),
            onSurfaceVariant = Color(0xFFD0BABA),
            surfaceContainerLow = Color(0xFF231B1B),
            surfaceContainer = Color(0xFF2B2121),
            surfaceContainerHigh = Color(0xFF362A2A),
            outline = Color(0xFF564242),
            outlineVariant = Color(0xFF3F3030)
        ),
        swatchColors = listOf(Color(0xFFFFF8F7), Color(0xFFBF6474), Color(0xFF6B7F6E), Color(0xFFFCE4E8)),
        accentSoftLight = Color(0xFFFBE7E6),
        accentSoftDark = Color(0xFF3D2427)
    )

    ThemePreset.MINIMALIST_MONOCHROME -> BloomPalette(
        light = lightColorScheme(
            primary = Color(0xFF262626),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFE8E8E8),
            onPrimaryContainer = Color(0xFF141414),
            secondary = Color(0xFF5C5C5C),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFEDEDED),
            onSecondaryContainer = Color(0xFF1F1F1F),
            tertiary = Color(0xFF7D7D7D),
            onTertiary = Color(0xFFFFFFFF),
            background = Color(0xFFFAFAFA),
            onBackground = Color(0xFF161616),
            surface = Color(0xFFFAFAFA),
            onSurface = Color(0xFF161616),
            surfaceVariant = Color(0xFFEEEEEE),
            onSurfaceVariant = Color(0xFF595959),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF4F4F4),
            surfaceContainer = Color(0xFFEDEDED),
            surfaceContainerHigh = Color(0xFFE5E5E5),
            outline = Color(0xFFC7C7C7),
            outlineVariant = Color(0xFFE0E0E0)
        ),
        dark = darkColorScheme(
            primary = Color(0xFFEAEAEA),
            onPrimary = Color(0xFF181818),
            primaryContainer = Color(0xFF3A3A3A),
            onPrimaryContainer = Color(0xFFF2F2F2),
            secondary = Color(0xFFB5B5B5),
            onSecondary = Color(0xFF1F1F1F),
            background = Color(0xFF101010),
            onBackground = Color(0xFFEDEDED),
            surface = Color(0xFF101010),
            onSurface = Color(0xFFEDEDED),
            surfaceVariant = Color(0xFF242424),
            onSurfaceVariant = Color(0xFFB0B0B0),
            surfaceContainerLow = Color(0xFF181818),
            surfaceContainer = Color(0xFF1F1F1F),
            surfaceContainerHigh = Color(0xFF292929),
            outline = Color(0xFF474747),
            outlineVariant = Color(0xFF303030)
        ),
        swatchColors = listOf(Color(0xFFFAFAFA), Color(0xFF262626), Color(0xFF5C5C5C), Color(0xFFE8E8E8)),
        accentSoftLight = Color(0xFFEDEDED),
        accentSoftDark = Color(0xFF2A2A2A)
    )

    ThemePreset.OCEAN_BLUE -> BloomPalette(
        light = lightColorScheme(
            primary = Color(0xFF3E6F8E),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFDCECF5),
            onPrimaryContainer = Color(0xFF0E3044),
            secondary = Color(0xFF5D8A8A),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFDCEEEE),
            onSecondaryContainer = Color(0xFF133333),
            tertiary = Color(0xFF8AA4C0),
            onTertiary = Color(0xFFFFFFFF),
            background = Color(0xFFF5F9FC),
            onBackground = Color(0xFF1B262E),
            surface = Color(0xFFF5F9FC),
            onSurface = Color(0xFF1B262E),
            surfaceVariant = Color(0xFFE5EFF5),
            onSurfaceVariant = Color(0xFF4C606D),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFEDF4F8),
            surfaceContainer = Color(0xFFE4EEF4),
            surfaceContainerHigh = Color(0xFFDAE6EE),
            outline = Color(0xFFBACCD8),
            outlineVariant = Color(0xFFD3E1EA)
        ),
        dark = darkColorScheme(
            primary = Color(0xFF91C5E5),
            onPrimary = Color(0xFF0D2F43),
            primaryContainer = Color(0xFF264D64),
            onPrimaryContainer = Color(0xFFDCEEF8),
            secondary = Color(0xFF96CCCC),
            onSecondary = Color(0xFF0E3232),
            background = Color(0xFF0F151A),
            onBackground = Color(0xFFE4EEF4),
            surface = Color(0xFF0F151A),
            onSurface = Color(0xFFE4EEF4),
            surfaceVariant = Color(0xFF1F2B34),
            onSurfaceVariant = Color(0xFFAEC2CF),
            surfaceContainerLow = Color(0xFF162028),
            surfaceContainer = Color(0xFF1C2730),
            surfaceContainerHigh = Color(0xFF24323D),
            outline = Color(0xFF3A4E5C),
            outlineVariant = Color(0xFF293842)
        ),
        swatchColors = listOf(Color(0xFFF5F9FC), Color(0xFF3E6F8E), Color(0xFF5D8A8A), Color(0xFFDCECF5)),
        accentSoftLight = Color(0xFFDFEBF3),
        accentSoftDark = Color(0xFF1D2F3B)
    )
}
