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
val TkBlack = Color(0xFF000000)
val TkWhite = Color(0xFFFFFFFF)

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
        // Liquid Glass — frosted layered glass, neon lime glow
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

        // Rainbow Prism — dark base with vivid multi-hue accents
        ThemePreset.RAINBOW_PRISM -> darkColorScheme(
            primary = Color(0xFFFF3D71),
            onPrimary = Color(0xFF1E0010),
            primaryContainer = Color(0xFF3C1030),
            onPrimaryContainer = Color(0xFFFFC4DC),
            secondary = TkNeonCyan,
            onSecondary = Color(0xFF001B22),
            tertiary = Color(0xFFFFD740),
            onTertiary = Color(0xFF241A00),
            background = Color(0xFF0A0A12),
            onBackground = TkSoftWhite,
            surface = Color(0xFF161622),
            onSurface = TkSoftWhite,
            surfaceVariant = Color(0xFF212136),
            onSurfaceVariant = Color(0xFFC0BBD6),
            outline = Color(0x44FFFFFF),
            error = TkError,
            onError = TkSoftWhite
        ) to TechKadakExtras(CardStyle.GLASS, config.cornerRadiusDp.dp, Color(0xFFFF3D71), Color(0x55FF3D71), true)

        // Pastel Dream — soft pastel light
        ThemePreset.PASTEL_DREAM -> lightColorScheme(
            primary = Color(0xFF7E57C2),
            onPrimary = TkWhite,
            primaryContainer = Color(0xFFE9DDFF),
            onPrimaryContainer = Color(0xFF2D174F),
            secondary = Color(0xFF4DB6AC),
            onSecondary = TkWhite,
            background = Color(0xFFFBF7FF),
            onBackground = Color(0xFF2A2433),
            surface = TkWhite,
            onSurface = Color(0xFF2A2433),
            surfaceVariant = Color(0xFFF1E9FA),
            onSurfaceVariant = Color(0xFF6B6076),
            outline = Color(0x2E7E57C2),
            error = Color(0xFFE57373),
            onError = TkWhite
        ) to TechKadakExtras(CardStyle.ELEVATED, (config.cornerRadiusDp + 4).coerceAtMost(28).dp, Color(0xFF7E57C2), Color(0x2E7E57C2), false)

        // Pastel Night — dark with pastel accents
        ThemePreset.PASTEL_NIGHT -> darkColorScheme(
            primary = Color(0xFFB0A8FF),
            onPrimary = Color(0xFF191430),
            primaryContainer = Color(0xFF2E264E),
            onPrimaryContainer = Color(0xFFDCD6FF),
            secondary = Color(0xFF93D8C9),
            onSecondary = Color(0xFF0B211C),
            background = Color(0xFF0D0F1A),
            onBackground = Color(0xFFF2F0FA),
            surface = Color(0xFF181A2A),
            onSurface = Color(0xFFF2F0FA),
            surfaceVariant = Color(0xFF232540),
            onSurfaceVariant = Color(0xFFB8B3CF),
            outline = Color(0x40B0A8FF),
            error = Color(0xFFE28A9E),
            onError = TkSoftWhite
        ) to TechKadakExtras(CardStyle.ELEVATED, config.cornerRadiusDp.dp, Color(0xFFB0A8FF), Color(0x40B0A8FF), true)

        // Sakura Blossom — cherry blossom pastel
        ThemePreset.SAKURA_BLOSSOM -> lightColorScheme(
            primary = Color(0xFFE0709D),
            onPrimary = TkWhite,
            primaryContainer = Color(0xFFFFD9E8),
            onPrimaryContainer = Color(0xFF4A1430),
            secondary = Color(0xFF9A6B8A),
            onSecondary = TkWhite,
            background = Color(0xFFFFF7FA),
            onBackground = Color(0xFF33202A),
            surface = TkWhite,
            onSurface = Color(0xFF33202A),
            surfaceVariant = Color(0xFFF9E7F0),
            onSurfaceVariant = Color(0xFF77606C),
            outline = Color(0x2EE0709D),
            error = Color(0xFFD0707F),
            onError = TkWhite
        ) to TechKadakExtras(CardStyle.ELEVATED, (config.cornerRadiusDp + 4).coerceAtMost(28).dp, Color(0xFFE0709D), Color(0x2EE0709D), false)

        // Mint Fresh — soft mint pastel
        ThemePreset.MINT_FRESH -> lightColorScheme(
            primary = Color(0xFF2E9E7B),
            onPrimary = TkWhite,
            primaryContainer = Color(0xFFC9F2E1),
            onPrimaryContainer = Color(0xFF0B2A1E),
            secondary = Color(0xFF77A98F),
            onSecondary = TkWhite,
            background = Color(0xFFF2FAF6),
            onBackground = Color(0xFF17261F),
            surface = TkWhite,
            onSurface = Color(0xFF17261F),
            surfaceVariant = Color(0xFFE1F0E9),
            onSurfaceVariant = Color(0xFF53675E),
            outline = Color(0x2E2E9E7B),
            error = Color(0xFFC96A5F),
            onError = TkWhite
        ) to TechKadakExtras(CardStyle.ELEVATED, config.cornerRadiusDp.dp, Color(0xFF2E9E7B), Color(0x2E2E9E7B), false)

        // Lavender Cloud — purple-lilac pastel
        ThemePreset.LAVENDER_CLOUD -> darkColorScheme(
            primary = Color(0xFFCDB6FF),
            onPrimary = Color(0xFF211436),
            primaryContainer = Color(0xFF3A2A56),
            onPrimaryContainer = Color(0xFFE9DFFF),
            secondary = Color(0xFFD3C4E8),
            onSecondary = Color(0xFF2A2036),
            background = Color(0xFF141019),
            onBackground = Color(0xFFF3EDF8),
            surface = Color(0xFF201B2A),
            onSurface = Color(0xFFF3EDF8),
            surfaceVariant = Color(0xFF2F2840),
            onSurfaceVariant = Color(0xFFC5B8D2),
            outline = Color(0x40CDB6FF),
            error = Color(0xFFE28A9E),
            onError = TkSoftWhite
        ) to TechKadakExtras(CardStyle.OUTLINED, config.cornerRadiusDp.dp, Color(0xFFCDB6FF), Color(0x40CDB6FF), true)

        // Frost Ice — icy blue frosted glass
        ThemePreset.FROST_ICE -> darkColorScheme(
            primary = Color(0xFF7FD8FF),
            onPrimary = Color(0xFF00202E),
            primaryContainer = Color(0xFF0F3A4C),
            onPrimaryContainer = Color(0xFFC3ECFF),
            secondary = Color(0xFFA9E8EA),
            onSecondary = Color(0xFF0A2627),
            background = Color(0xFF07131A),
            onBackground = Color(0xFFEAF7FC),
            surface = Color(0xFF10242F),
            onSurface = Color(0xFFEAF7FC),
            surfaceVariant = Color(0xFF17384A),
            onSurfaceVariant = Color(0xFFA9C3D0),
            outline = Color(0x3D7FD8FF),
            error = Color(0xFFE28A9E),
            onError = TkSoftWhite
        ) to TechKadakExtras(CardStyle.GLASS, config.cornerRadiusDp.dp, Color(0xFF7FD8FF), Color(0x457FD8FF), true)

        // Golden Solar — warm amber/gold premium
        ThemePreset.GOLDEN_SOLAR -> darkColorScheme(
            primary = Color(0xFFFFC24D),
            onPrimary = Color(0xFF2B1D00),
            primaryContainer = Color(0xFF4A3410),
            onPrimaryContainer = Color(0xFFFFE2AE),
            secondary = Color(0xFFE8A860),
            onSecondary = Color(0xFF2E1D08),
            background = Color(0xFF14100A),
            onBackground = Color(0xFFF9F2E6),
            surface = Color(0xFF201A12),
            onSurface = Color(0xFFF9F2E6),
            surfaceVariant = Color(0xFF30281C),
            onSurfaceVariant = Color(0xFFD8C7AC),
            outline = Color(0x40FFC24D),
            error = Color(0xFFE28A6E),
            onError = TkSoftWhite
        ) to TechKadakExtras(CardStyle.ELEVATED, config.cornerRadiusDp.dp, Color(0xFFFFC24D), Color(0x40FFC24D), true)

        // Sunset Glow — warm orange-pink light
        ThemePreset.SUNSET_GLOW -> lightColorScheme(
            primary = Color(0xFFE8603C),
            onPrimary = TkWhite,
            primaryContainer = Color(0xFFFFDBCF),
            onPrimaryContainer = Color(0xFF4E1506),
            secondary = Color(0xFFC84A70),
            onSecondary = TkWhite,
            background = Color(0xFFFFF8F5),
            onBackground = Color(0xFF2B1A15),
            surface = TkWhite,
            onSurface = Color(0xFF2B1A15),
            surfaceVariant = Color(0xFFF8E7E0),
            onSurfaceVariant = Color(0xFF6E5A52),
            outline = Color(0x2EE8603C),
            error = Color(0xFFC94A4A),
            onError = TkWhite
        ) to TechKadakExtras(CardStyle.ELEVATED, config.cornerRadiusDp.dp, Color(0xFFE8603C), Color(0x2EE8603C), false)

        // Matrix Green — terminal green on black
        ThemePreset.MATRIX_GREEN -> darkColorScheme(
            primary = Color(0xFF00FF66),
            onPrimary = Color(0xFF002B11),
            primaryContainer = Color(0xFF004A20),
            onPrimaryContainer = Color(0xFF8CFFB8),
            secondary = Color(0xFFA8FFC9),
            onSecondary = Color(0xFF002B13),
            background = Color(0xFF000A05),
            onBackground = Color(0xFFD8FFE6),
            surface = Color(0xFF04170B),
            onSurface = Color(0xFFD8FFE6),
            surfaceVariant = Color(0xFF0A2B15),
            onSurfaceVariant = Color(0xFF8FBC9E),
            outline = Color(0x4400FF66),
            error = Color(0xFFFF6B6B),
            onError = TkBlack
        ) to TechKadakExtras(CardStyle.FLAT, 12.dp, Color(0xFF00FF66), Color(0x4400FF66), true)

        // Bubblegum — bright pink/cyan fun
        ThemePreset.BUBBLEGUM -> darkColorScheme(
            primary = Color(0xFFFF4FA0),
            onPrimary = Color(0xFF2A0120),
            primaryContainer = Color(0xFF4E1238),
            onPrimaryContainer = Color(0xFFFFBBDD),
            secondary = Color(0xFF35DDF2),
            onSecondary = Color(0xFF001B22),
            background = Color(0xFF160A14),
            onBackground = Color(0xFFFCEBF5),
            surface = Color(0xFF241321),
            onSurface = Color(0xFFFCEBF5),
            surfaceVariant = Color(0xFF382034),
            onSurfaceVariant = Color(0xFFDDB2CA),
            outline = Color(0x44FF4FA0),
            error = Color(0xFFE28A9E),
            onError = TkSoftWhite
        ) to TechKadakExtras(CardStyle.GLASS, config.cornerRadiusDp.dp, Color(0xFFFF4FA0), Color(0x50FF4FA0), true)

        // Mono Ink — pure black/white minimal
        ThemePreset.MONO_INK -> darkColorScheme(
            primary = Color(0xFFF2F2F2),
            onPrimary = Color(0xFF0A0A0A),
            primaryContainer = Color(0xFF2A2A2A),
            onPrimaryContainer = Color(0xFFF5F5F5),
            secondary = Color(0xFF9E9E9E),
            onSecondary = Color(0xFF0A0A0A),
            background = Color(0xFF050505),
            onBackground = Color(0xFFF2F2F2),
            surface = Color(0xFF101010),
            onSurface = Color(0xFFF2F2F2),
            surfaceVariant = Color(0xFF1A1A1A),
            onSurfaceVariant = Color(0xFFA3A3A3),
            outline = Color(0x30FFFFFF),
            error = Color(0xFFFF6B6B),
            onError = TkBlack
        ) to TechKadakExtras(CardStyle.FLAT, 14.dp, Color(0xFFF2F2F2), Color(0x28FFFFFF), true)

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
