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

// ── TECH KADAK Premium Dark Teal Palette ────────────────────────────────
val TkBg = Color(0xFF191B25)          // Main Background
val TkBgDeep = Color(0xFF141620)      // Deeper background
val TkSurface = Color(0xFF20232E)     // Secondary Background
val TkCard = Color(0xFF252935)        // Card Background
val TkCardElevated = Color(0xFF2B303D) // Elevated Card
val TkPrimary = Color(0xFF00CBA5)     // Primary Teal
val TkPrimaryDark = Color(0xFF00A98B) // Secondary Teal
val TkAccentGreen = Color(0xFF28D7B0) // Accent Green
val TkTextPrimary = Color(0xFFF5F6FA) // Primary Text
val TkTextSecondary = Color(0xFFA4AAB8) // Secondary Text
val TkTextMuted = Color(0xFF707888)   // Muted Text
val TkBorder = Color(0xFF343B49)      // Border
val TkDivider = Color(0xFF303644)     // Divider
val TkError = Color(0xFFFF5B65)
val TkWarning = Color(0xFFFFBE55)
val TkSuccess = Color(0xFF35D6A0)
val TkGradientStart = Color(0xFF00D2AD)
val TkGradientEnd = Color(0xFF00A88C)
val TkHighlightDark = Color(0xFF1A655E)
val TkHighlightDeeper = Color(0xFF193E45)

data class TechKadakExtras(
    val cardStyle: CardStyle = CardStyle.OUTLINED,
    val cornerRadius: Dp = 14.dp,
    val accentGlow: Color = TkPrimary,
    val cardBorderColor: Color = TkBorder,
    val isDark: Boolean = true
)

val LocalTechKadakExtras = staticCompositionLocalOf { TechKadakExtras() }

private val TkTypography = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp, letterSpacing = (-0.4).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 10.sp)
)

@Composable
fun TechKadakAppRadarTheme(
    config: ThemeConfig,
    content: @Composable () -> Unit
) {
    val (scheme, extras) = when (config.preset) {
        ThemePreset.LIQUID_GLASS -> darkColorScheme(
            primary = TkPrimary,
            onPrimary = Color(0xFF001B14),
            primaryContainer = TkHighlightDark,
            onPrimaryContainer = TkAccentGreen,
            secondary = TkAccentGreen,
            onSecondary = Color(0xFF001B14),
            background = TkBg,
            onBackground = TkTextPrimary,
            surface = TkCard,
            onSurface = TkTextPrimary,
            surfaceVariant = TkSurface,
            onSurfaceVariant = TkTextSecondary,
            outline = TkBorder,
            error = TkError,
            onError = TkTextPrimary
        ) to TechKadakExtras(CardStyle.OUTLINED, config.cornerRadiusDp.dp, TkPrimary, TkBorder, true)

        ThemePreset.RAINBOW_PRISM -> darkColorScheme(
            primary = TkPrimary,
            onPrimary = Color(0xFF001B14),
            primaryContainer = TkHighlightDark,
            onPrimaryContainer = TkAccentGreen,
            secondary = Color(0xFFB19CFF),
            onSecondary = Color(0xFF1B1430),
            background = TkBg,
            onBackground = TkTextPrimary,
            surface = TkCard,
            onSurface = TkTextPrimary,
            surfaceVariant = TkSurface,
            onSurfaceVariant = TkTextSecondary,
            outline = TkBorder,
            error = TkError,
            onError = TkTextPrimary
        ) to TechKadakExtras(CardStyle.OUTLINED, config.cornerRadiusDp.dp, TkPrimary, TkBorder, true)

        ThemePreset.PASTEL_DREAM -> lightColorScheme(
            primary = Color(0xFF008F77),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFC7F2E8),
            onPrimaryContainer = Color(0xFF00241C),
            secondary = Color(0xFF6E8C84),
            onSecondary = Color.White,
            background = Color(0xFFF4F7F7),
            onBackground = Color(0xFF18201E),
            surface = Color.White,
            onSurface = Color(0xFF18201E),
            surfaceVariant = Color(0xFFE4EBE9),
            onSurfaceVariant = Color(0xFF566461),
            outline = Color(0xFFC3D0CC),
            error = Color(0xFFB3261E),
            onError = Color.White
        ) to TechKadakExtras(CardStyle.ELEVATED, config.cornerRadiusDp.dp, Color(0xFF008F77), Color(0xFFC3D0CC), false)

        ThemePreset.PASTEL_NIGHT -> darkColorScheme(
            primary = TkPrimary,
            onPrimary = Color(0xFF001B14),
            primaryContainer = TkHighlightDark,
            onPrimaryContainer = TkAccentGreen,
            secondary = Color(0xFFAEC6FF),
            onSecondary = Color(0xFF101A2E),
            background = TkBg,
            onBackground = TkTextPrimary,
            surface = TkCard,
            onSurface = TkTextPrimary,
            surfaceVariant = TkSurface,
            onSurfaceVariant = TkTextSecondary,
            outline = TkBorder,
            error = TkError,
            onError = TkTextPrimary
        ) to TechKadakExtras(CardStyle.OUTLINED, config.cornerRadiusDp.dp, TkPrimary, TkBorder, true)

        ThemePreset.SAKURA_BLOSSOM -> darkColorScheme(
            primary = TkPrimary,
            onPrimary = Color(0xFF001B14),
            primaryContainer = TkHighlightDark,
            onPrimaryContainer = TkAccentGreen,
            secondary = Color(0xFFE79BBF),
            onSecondary = Color(0xFF30101F),
            background = TkBg,
            onBackground = TkTextPrimary,
            surface = TkCard,
            onSurface = TkTextPrimary,
            surfaceVariant = TkSurface,
            onSurfaceVariant = TkTextSecondary,
            outline = TkBorder,
            error = TkError,
            onError = TkTextPrimary
        ) to TechKadakExtras(CardStyle.OUTLINED, config.cornerRadiusDp.dp, TkPrimary, TkBorder, true)

        ThemePreset.MINT_FRESH -> lightColorScheme(
            primary = Color(0xFF008F77),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFC7F2E8),
            onPrimaryContainer = Color(0xFF00241C),
            secondary = Color(0xFF7A8C85),
            onSecondary = Color.White,
            background = Color(0xFFF2F8F5),
            onBackground = Color(0xFF17201C),
            surface = Color.White,
            onSurface = Color(0xFF17201C),
            surfaceVariant = Color(0xFFE0EDE7),
            onSurfaceVariant = Color(0xFF55635D),
            outline = Color(0xFFC0D0C8),
            error = Color(0xFFB3261E),
            onError = Color.White
        ) to TechKadakExtras(CardStyle.ELEVATED, config.cornerRadiusDp.dp, Color(0xFF008F77), Color(0xFFC0D0C8), false)

        ThemePreset.LAVENDER_CLOUD -> darkColorScheme(
            primary = TkPrimary,
            onPrimary = Color(0xFF001B14),
            primaryContainer = TkHighlightDark,
            onPrimaryContainer = TkAccentGreen,
            secondary = Color(0xFFC8B8DE),
            onSecondary = Color(0xFF231A30),
            background = TkBg,
            onBackground = TkTextPrimary,
            surface = TkCard,
            onSurface = TkTextPrimary,
            surfaceVariant = TkSurface,
            onSurfaceVariant = TkTextSecondary,
            outline = TkBorder,
            error = TkError,
            onError = TkTextPrimary
        ) to TechKadakExtras(CardStyle.OUTLINED, config.cornerRadiusDp.dp, TkPrimary, TkBorder, true)

        ThemePreset.FROST_ICE -> darkColorScheme(
            primary = Color(0xFF55D6E0),
            onPrimary = Color(0xFF001A1E),
            primaryContainer = Color(0xFF14464C),
            onPrimaryContainer = Color(0xFFADF3F7),
            secondary = Color(0xFF8FC7CD),
            onSecondary = Color(0xFF12252A),
            background = TkBg,
            onBackground = TkTextPrimary,
            surface = TkCard,
            onSurface = TkTextPrimary,
            surfaceVariant = TkSurface,
            onSurfaceVariant = TkTextSecondary,
            outline = TkBorder,
            error = TkError,
            onError = TkTextPrimary
        ) to TechKadakExtras(CardStyle.GLASS, config.cornerRadiusDp.dp, Color(0xFF55D6E0), TkBorder, true)

        ThemePreset.GOLDEN_SOLAR -> darkColorScheme(
            primary = TkPrimary,
            onPrimary = Color(0xFF001B14),
            primaryContainer = TkHighlightDark,
            onPrimaryContainer = TkAccentGreen,
            secondary = Color(0xFFFFBE55),
            onSecondary = Color(0xFF2E2100),
            background = TkBg,
            onBackground = TkTextPrimary,
            surface = TkCard,
            onSurface = TkTextPrimary,
            surfaceVariant = TkSurface,
            onSurfaceVariant = TkTextSecondary,
            outline = TkBorder,
            error = TkError,
            onError = TkTextPrimary
        ) to TechKadakExtras(CardStyle.OUTLINED, config.cornerRadiusDp.dp, TkPrimary, TkBorder, true)

        ThemePreset.SUNSET_GLOW -> lightColorScheme(
            primary = Color(0xFF008F77),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFC7F2E8),
            onPrimaryContainer = Color(0xFF00241C),
            secondary = Color(0xFFB25A70),
            onSecondary = Color.White,
            background = Color(0xFFFAF4F3),
            onBackground = Color(0xFF211D1D),
            surface = Color.White,
            onSurface = Color(0xFF211D1D),
            surfaceVariant = Color(0xFFF0E2E0),
            onSurfaceVariant = Color(0xFF6C5C5B),
            outline = Color(0xFFD3C0BE),
            error = Color(0xFFB3261E),
            onError = Color.White
        ) to TechKadakExtras(CardStyle.ELEVATED, config.cornerRadiusDp.dp, Color(0xFF008F77), Color(0xFFD3C0BE), false)

        ThemePreset.MATRIX_GREEN -> darkColorScheme(
            primary = Color(0xFF00E08A),
            onPrimary = Color(0xFF002716),
            primaryContainer = Color(0xFF00432A),
            onPrimaryContainer = Color(0xFF8CFFC8),
            secondary = Color(0xFF7DEFB2),
            onSecondary = Color(0xFF002716),
            background = Color(0xFF08120D),
            onBackground = Color(0xFFDCF8E9),
            surface = Color(0xFF0F1E16),
            onSurface = Color(0xFFDCF8E9),
            surfaceVariant = Color(0xFF163026),
            onSurfaceVariant = Color(0xFF9DB8AA),
            outline = Color(0xFF2E4A3C),
            error = TkError,
            onError = TkTextPrimary
        ) to TechKadakExtras(CardStyle.FLAT, 12.dp, Color(0xFF00E08A), Color(0xFF2E4A3C), true)

        ThemePreset.BUBBLEGUM -> darkColorScheme(
            primary = TkPrimary,
            onPrimary = Color(0xFF001B14),
            primaryContainer = TkHighlightDark,
            onPrimaryContainer = TkAccentGreen,
            secondary = Color(0xFFE794B8),
            onSecondary = Color(0xFF2E1020),
            background = TkBg,
            onBackground = TkTextPrimary,
            surface = TkCard,
            onSurface = TkTextPrimary,
            surfaceVariant = TkSurface,
            onSurfaceVariant = TkTextSecondary,
            outline = TkBorder,
            error = TkError,
            onError = TkTextPrimary
        ) to TechKadakExtras(CardStyle.OUTLINED, config.cornerRadiusDp.dp, TkPrimary, TkBorder, true)

        ThemePreset.MONO_INK -> darkColorScheme(
            primary = Color(0xFFE6E8EE),
            onPrimary = Color(0xFF101216),
            primaryContainer = Color(0xFF2A2E38),
            onPrimaryContainer = Color(0xFFF2F4FA),
            secondary = Color(0xFF9AA0AE),
            onSecondary = Color(0xFF101216),
            background = Color(0xFF14161C),
            onBackground = Color(0xFFE6E8EE),
            surface = Color(0xFF1D2028),
            onSurface = Color(0xFFE6E8EE),
            surfaceVariant = Color(0xFF272B35),
            onSurfaceVariant = Color(0xFFA4AAB8),
            outline = Color(0xFF343B49),
            error = TkError,
            onError = TkTextPrimary
        ) to TechKadakExtras(CardStyle.FLAT, 14.dp, Color(0xFFE6E8EE), Color(0xFF343B49), true)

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

val TkBlack = Color(0xFF000000)
val TkWhite = Color(0xFFFFFFFF)
