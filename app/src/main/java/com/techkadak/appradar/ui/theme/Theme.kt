package com.techkadak.appradar.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techkadak.appradar.data.model.CardStyle
import com.techkadak.appradar.data.model.ThemeConfig
import com.techkadak.appradar.data.model.ThemePreset

// ── TechKadak Brand Palette ──────────────────────────────────────────────
val TkBg = Color(0xFF050809)              // AMOLED Black
val TkBgDeep = Color(0xFF0B1215)          // Deep Dark
val TkSurfaceGlass = Color(0xFF101A1D)    // Dark Glass
val TkSurfaceElevated = Color(0xFF162226) // Elevated Surface
val TkNeonLime = Color(0xFFB7FF2A)        // Primary Accent
val TkElectricGreen = Color(0xFF39E600)   // Secondary Accent
val TkElectricPurple = Color(0xFFA66BFF)  // Purple Accent
val TkNeonCyan = Color(0xFF35DDF2)        // Cyan Accent
val TkSoftWhite = Color(0xFFF5F7F5)       // Primary Text
val TkMutedGrey = Color(0xFFA5AFB2)       // Secondary Text
val TkBorderDark = Color(0xFF263337)      // Borders
val TkError = Color(0xFFFF6B6B)

data class TechKadakExtras(
    val cardStyle: CardStyle = CardStyle.OUTLINED,
    val cornerRadius: Dp = 18.dp,
    val accentGlow: Color = TkNeonLime,
    val cardBorderColor: Color = Color(0x55B7FF2A),
    val isDark: Boolean = true
)

val LocalTechKadakExtras = staticCompositionLocalOf { TechKadakExtras() }

private val TkTypography = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.Black, fontSize = 28.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 17.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 13.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 10.sp)
)

@Composable
fun TechKadakAppRadarTheme(
    config: ThemeConfig,
    content: @Composable () -> Unit
) {
    val (scheme, extras) = when (config.preset) {
        // 1 — Liquid Glass: frosted layered glass, neon lime glow
        ThemePreset.LIQUID_GLASS -> darkColorScheme(
            primary = TkNeonLime,
            onPrimary = Color(0xFF0A0F0A),
            primaryContainer = Color(0xFF1E2A12),
            onPrimaryContainer = TkNeonLime,
            secondary = TkNeonCyan,
            onSecondary = Color(0xFF001B22),
            background = TkBg,
            onBackground = TkSoftWhite,
            surface = TkSurfaceGlass,
            onSurface = TkSoftWhite,
            surfaceVariant = Color(0xFF142023),
            onSurfaceVariant = TkMutedGrey,
            outline = Color(0x33FFFFFF),
            error = TkError,
            onError = TkSoftWhite
        ) to TechKadakExtras(CardStyle.GLASS, config.cornerRadiusDp.dp, TkNeonLime, Color(0x55B7FF2A), true)

        // 2 — Material You: dynamic tonal colours, soft rounded shapes
        ThemePreset.MATERIAL_YOU -> darkColorScheme(
            primary = TkElectricGreen,
            onPrimary = Color(0xFF041A00),
            primaryContainer = Color(0xFF123B0B),
            onPrimaryContainer = Color(0xFFB8F5A0),
            secondary = TkNeonCyan,
            onSecondary = Color(0xFF001B22),
            background = TkBgDeep,
            onBackground = TkSoftWhite,
            surface = TkSurfaceElevated,
            onSurface = TkSoftWhite,
            surfaceVariant = Color(0xFF1A2925),
            onSurfaceVariant = TkMutedGrey,
            outline = Color(0x3BFFFFFF),
            error = TkError,
            onError = TkSoftWhite
        ) to TechKadakExtras(CardStyle.ELEVATED, (config.cornerRadiusDp + 4).coerceAtMost(28).dp, TkElectricGreen, Color(0x4D39E600), true)

        // 3 — Samsung One UI: clean, spacious, comfortable
        ThemePreset.SAMSUNG_ONE_UI -> darkColorScheme(
            primary = TkNeonLime,
            onPrimary = Color(0xFF0B100B),
            primaryContainer = Color(0xFF202E14),
            onPrimaryContainer = Color(0xFFD0F99A),
            secondary = TkNeonCyan,
            onSecondary = Color(0xFF001B22),
            background = TkBg,
            onBackground = TkSoftWhite,
            surface = TkSurfaceElevated,
            onSurface = TkSoftWhite,
            surfaceVariant = Color(0xFF162226),
            onSurfaceVariant = TkMutedGrey,
            outline = TkBorderDark,
            error = TkError,
            onError = TkSoftWhite
        ) to TechKadakExtras(CardStyle.ELEVATED, (config.cornerRadiusDp + 4).coerceAtMost(28).dp, TkNeonLime, Color(0x40B7FF2A), true)

        // 4 — ColorOS: vibrant gradients, colourful translucent surfaces
        ThemePreset.COLOROS -> darkColorScheme(
            primary = TkNeonCyan,
            onPrimary = Color(0xFF00131A),
            primaryContainer = Color(0xFF0F3640),
            onPrimaryContainer = Color(0xFFBBEFFF),
            secondary = TkElectricPurple,
            onSecondary = Color(0xFF170A2E),
            background = Color(0xFF080B12),
            onBackground = TkSoftWhite,
            surface = TkSurfaceGlass,
            onSurface = TkSoftWhite,
            surfaceVariant = Color(0xFF1A2530),
            onSurfaceVariant = TkMutedGrey,
            outline = Color(0x44FFFFFF),
            error = TkError,
            onError = TkSoftWhite
        ) to TechKadakExtras(CardStyle.GLASS, config.cornerRadiusDp.dp, TkNeonCyan, Color(0x5535DDF2), true)

        // 5 — Nothing OS: monochrome, dot-matrix minimal
        ThemePreset.NOTHING_OS -> darkColorScheme(
            primary = Color(0xFFE9E9E9),
            onPrimary = Color(0xFF0A0A0A),
            primaryContainer = Color(0xFF2A2A2A),
            onPrimaryContainer = Color(0xFFF2F2F2),
            secondary = Color(0xFF9E9E9E),
            onSecondary = Color(0xFF0A0A0A),
            background = Color(0xFF0A0A0A),
            onBackground = Color(0xFFF2F2F2),
            surface = Color(0xFF131313),
            onSurface = Color(0xFFF2F2F2),
            surfaceVariant = Color(0xFF1D1D1D),
            onSurfaceVariant = Color(0xFFA8A8A8),
            outline = Color(0x33FFFFFF),
            error = Color(0xFFFF6B6B),
            onError = TkSoftWhite
        ) to TechKadakExtras(CardStyle.FLAT, 12.dp, Color(0xFFE9E9E9), Color(0x2EFFFFFF), true)

        // 6 — HyperOS: futuristic layered gradients & dynamic effects
        ThemePreset.HYPEROS -> darkColorScheme(
            primary = TkElectricPurple,
            onPrimary = Color(0xFF150A29),
            primaryContainer = Color(0xFF2B1B4E),
            onPrimaryContainer = Color(0xFFE4D2FF),
            secondary = TkNeonCyan,
            onSecondary = Color(0xFF001B22),
            background = Color(0xFF07090F),
            onBackground = Color(0xFFF3F0FA),
            surface = Color(0xFF12151F),
            onSurface = Color(0xFFF3F0FA),
            surfaceVariant = Color(0xFF1C2030),
            onSurfaceVariant = Color(0xFFB0B4C8),
            outline = Color(0x44A66BFF),
            error = TkError,
            onError = TkSoftWhite
        ) to TechKadakExtras(CardStyle.GLASS, config.cornerRadiusDp.dp, TkElectricPurple, Color(0x55A66BFF), true)

        // 7 — OxygenOS: minimal, refined, balanced contrast
        ThemePreset.OXYGENOS -> darkColorScheme(
            primary = TkElectricGreen,
            onPrimary = Color(0xFF041A00),
            primaryContainer = Color(0xFF123509),
            onPrimaryContainer = Color(0xFFC2F7A8),
            secondary = TkNeonLime,
            onSecondary = Color(0xFF101A0A),
            background = Color(0xFF0A0E0B),
            onBackground = TkSoftWhite,
            surface = Color(0xFF131914),
            onSurface = TkSoftWhite,
            surfaceVariant = Color(0xFF1B241D),
            onSurfaceVariant = TkMutedGrey,
            outline = TkBorderDark,
            error = TkError,
            onError = TkSoftWhite
        ) to TechKadakExtras(CardStyle.ELEVATED, 16.dp, TkElectricGreen, Color(0x4039E600), true)

        ThemePreset.CUSTOM -> {
            val accent = Color(config.customAccentHex)
            val bg = Color(config.customBackgroundHex)
            val isDark = config.customDarkMode
            val customScheme = if (isDark) {
                darkColorScheme(
                    primary = accent,
                    onPrimary = TkBlack,
                    primaryContainer = accent.copy(alpha = 0.2f),
                    onPrimaryContainer = accent,
                    secondary = accent,
                    onSecondary = TkBlack,
                    background = bg,
                    onBackground = TkWhite,
                    surface = Color(
                        red = (bg.red + 0.05f).coerceAtMost(1f),
                        green = (bg.green + 0.05f).coerceAtMost(1f),
                        blue = (bg.blue + 0.05f).coerceAtMost(1f)
                    ),
                    onSurface = TkWhite,
                    surfaceVariant = Color(
                        red = (bg.red + 0.10f).coerceAtMost(1f),
                        green = (bg.green + 0.10f).coerceAtMost(1f),
                        blue = (bg.blue + 0.10f).coerceAtMost(1f)
                    ),
                    onSurfaceVariant = Color(0xFFB5BEB5),
                    outline = accent.copy(alpha = 0.35f)
                )
            } else {
                lightColorScheme(
                    primary = accent,
                    onPrimary = TkWhite,
                    primaryContainer = accent.copy(alpha = 0.16f),
                    onPrimaryContainer = accent,
                    secondary = Color(0xFF111511),
                    onSecondary = TkWhite,
                    background = bg,
                    onBackground = Color(0xFF0C100C),
                    surface = TkWhite,
                    onSurface = Color(0xFF0C100C),
                    surfaceVariant = accent.copy(alpha = 0.08f),
                    onSurfaceVariant = Color(0xFF475447),
                    outline = accent.copy(alpha = 0.3f)
                )
            }
            val cardStyle = when (config.customCardStyle) {
                CardStyle.ELEVATED -> CardStyle.ELEVATED
                CardStyle.FLAT -> CardStyle.FLAT
                CardStyle.GLASS -> CardStyle.GLASS
                else -> CardStyle.OUTLINED
            }
            customScheme to TechKadakExtras(cardStyle, config.cornerRadiusDp.dp, accent, accent.copy(alpha = 0.3f), isDark)
        }
    }

    CompositionLocalProvider(LocalTechKadakExtras provides extras) {
        MaterialTheme(
            colorScheme = scheme,
            typography = TkTypography,
            shapes = MaterialTheme.shapes.copy(
                small = RoundedCornerShape(extras.cornerRadius / 2),
                medium = RoundedCornerShape(extras.cornerRadius),
                large = RoundedCornerShape(extras.cornerRadius * 2)
            ),
            content = content
        )
    }
}

// Legacy aliases kept for any external references
val TkBlack = Color(0xFF000000)
val TkWhite = Color(0xFFFFFFFF)
