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

val TkBlack = Color(0xFF000000)
val TkCarbon = Color(0xFF0B0E0B)
val TkSurface = Color(0xFF131813)
val TkSurfaceAlt = Color(0xFF1B231B)
val TkNeonLime = Color(0xFF7CFF00)
val TkDarkGreen = Color(0xFF123000)
val TkWhite = Color(0xFFFFFFFF)
val TkMuted = Color(0xFFA6B2A6)

data class TechKadakExtras(
    val cardStyle: CardStyle = CardStyle.OUTLINED,
    val cornerRadius: Dp = 18.dp,
    val accentGlow: Color = TkNeonLime,
    val cardBorderColor: Color = Color(0x387CFF00),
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
        ThemePreset.TECH_KADAK_NEON -> darkColorScheme(
            primary = TkNeonLime,
            onPrimary = TkBlack,
            primaryContainer = TkDarkGreen,
            onPrimaryContainer = TkNeonLime,
            secondary = Color(0xFFB4FF5C),
            onSecondary = TkBlack,
            background = Color(0xFF050705),
            onBackground = TkWhite,
            surface = TkCarbon,
            onSurface = TkWhite,
            surfaceVariant = TkSurface,
            onSurfaceVariant = TkMuted,
            outline = Color(0x457CFF00),
            error = Color(0xFFFF5252),
            onError = TkWhite
        ) to TechKadakExtras(CardStyle.OUTLINED, config.cornerRadiusDp.dp, TkNeonLime, Color(0x407CFF00), true)

        ThemePreset.PURE_BLACK_AMOLED -> darkColorScheme(
            primary = TkNeonLime,
            onPrimary = TkBlack,
            primaryContainer = Color(0xFF0E1F00),
            onPrimaryContainer = TkNeonLime,
            secondary = TkWhite,
            onSecondary = TkBlack,
            background = TkBlack,
            onBackground = TkWhite,
            surface = Color(0xFF070707),
            onSurface = TkWhite,
            surfaceVariant = Color(0xFF101010),
            onSurfaceVariant = Color(0xFF9EA59E),
            outline = Color(0x33FFFFFF),
            error = Color(0xFFFF5252),
            onError = TkWhite
        ) to TechKadakExtras(CardStyle.FLAT, config.cornerRadiusDp.dp, TkNeonLime, Color(0x28FFFFFF), true)

        ThemePreset.DARK_GLASS -> darkColorScheme(
            primary = Color(0xFF8CFF24),
            onPrimary = TkBlack,
            primaryContainer = Color(0xFF1A2A1A),
            onPrimaryContainer = Color(0xFFB8FF70),
            secondary = Color(0xFF66FFE3),
            onSecondary = TkBlack,
            background = Color(0xFF090D10),
            onBackground = Color(0xFFF3F7F4),
            surface = Color(0xFF121A20),
            onSurface = Color(0xFFF3F7F4),
            surfaceVariant = Color(0xFF1B262E),
            onSurfaceVariant = Color(0xFF9DB2BE),
            outline = Color(0x40FFFFFF),
            error = Color(0xFFFF6B6B),
            onError = TkWhite
        ) to TechKadakExtras(CardStyle.GLASS, config.cornerRadiusDp.dp, Color(0xFF8CFF24), Color(0x38FFFFFF), true)

        ThemePreset.LIGHT_PREMIUM -> lightColorScheme(
            primary = Color(0xFF1C6B00),
            onPrimary = TkWhite,
            primaryContainer = Color(0xFFDCFFB5),
            onPrimaryContainer = Color(0xFF0E3800),
            secondary = Color(0xFF0D140D),
            onSecondary = TkWhite,
            background = Color(0xFFF5F7F4),
            onBackground = Color(0xFF0C100C),
            surface = TkWhite,
            onSurface = Color(0xFF0C100C),
            surfaceVariant = Color(0xFFE9EFE7),
            onSurfaceVariant = Color(0xFF475447),
            outline = Color(0x331C6B00),
            error = Color(0xFFD32F2F),
            onError = TkWhite
        ) to TechKadakExtras(CardStyle.ELEVATED, config.cornerRadiusDp.dp, Color(0xFF1C6B00), Color(0x261C6B00), false)

        ThemePreset.MIDNIGHT_PURPLE -> darkColorScheme(
            primary = Color(0xFFB388FF),
            onPrimary = Color(0xFF140729),
            primaryContainer = Color(0xFF2B1654),
            onPrimaryContainer = Color(0xFFE1CFFF),
            secondary = Color(0xFF7CFF00),
            onSecondary = TkBlack,
            background = Color(0xFF0B0714),
            onBackground = Color(0xFFF4EEFF),
            surface = Color(0xFF140D24),
            onSurface = Color(0xFFF4EEFF),
            surfaceVariant = Color(0xFF201638),
            onSurfaceVariant = Color(0xFFB4A3D4),
            outline = Color(0x44B388FF),
            error = Color(0xFFFF6E7E),
            onError = TkWhite
        ) to TechKadakExtras(CardStyle.OUTLINED, config.cornerRadiusDp.dp, Color(0xFFB388FF), Color(0x40B388FF), true)

        ThemePreset.OCEAN_BLUE -> darkColorScheme(
            primary = Color(0xFF29D9FF),
            onPrimary = Color(0xFF001A22),
            primaryContainer = Color(0xFF083546),
            onPrimaryContainer = Color(0xFFB7F2FF),
            secondary = Color(0xFF7CFF00),
            onSecondary = TkBlack,
            background = Color(0xFF050E16),
            onBackground = Color(0xFFEBF7FF),
            surface = Color(0xFF0B1B29),
            onSurface = Color(0xFFEBF7FF),
            surfaceVariant = Color(0xFF132A3E),
            onSurfaceVariant = Color(0xFF93B8D1),
            outline = Color(0x4429D9FF),
            error = Color(0xFFFF6B6B),
            onError = TkWhite
        ) to TechKadakExtras(CardStyle.OUTLINED, config.cornerRadiusDp.dp, Color(0xFF29D9FF), Color(0x4029D9FF), true)

        ThemePreset.CYBERPUNK_PULSE -> darkColorScheme(
            primary = Color(0xFFFF2EC4),
            onPrimary = Color(0xFF17000F),
            primaryContainer = Color(0xFF3B0A2C),
            onPrimaryContainer = Color(0xFFFFC6EE),
            secondary = Color(0xFF00E5FF),
            onSecondary = Color(0xFF001A22),
            background = Color(0xFF0A050D),
            onBackground = Color(0xFFF9EEFF),
            surface = Color(0xFF170D1D),
            onSurface = Color(0xFFF9EEFF),
            surfaceVariant = Color(0xFF251730),
            onSurfaceVariant = Color(0xFFC3A8D4),
            outline = Color(0x44FF2EC4),
            error = Color(0xFFFF6B6B),
            onError = TkWhite
        ) to TechKadakExtras(CardStyle.GLASS, config.cornerRadiusDp.dp, Color(0xFFFF2EC4), Color(0x44FF2EC4), true)

        ThemePreset.RETRO_SUNSET -> lightColorScheme(
            primary = Color(0xFFE8432E),
            onPrimary = TkWhite,
            primaryContainer = Color(0xFFFFDCCF),
            onPrimaryContainer = Color(0xFF5A1608),
            secondary = Color(0xFFB0661F),
            onSecondary = TkWhite,
            background = Color(0xFFFDF7F2),
            onBackground = Color(0xFF241A14),
            surface = TkWhite,
            onSurface = Color(0xFF241A14),
            surfaceVariant = Color(0xFFF6E8DE),
            onSurfaceVariant = Color(0xFF5F5146),
            outline = Color(0x33E8432E),
            error = Color(0xFFD32F2F),
            onError = TkWhite
        ) to TechKadakExtras(CardStyle.ELEVATED, config.cornerRadiusDp.dp, Color(0xFFE8432E), Color(0x26E8432E), false)

        ThemePreset.FOREST_CALM -> darkColorScheme(
            primary = Color(0xFF7BD88F),
            onPrimary = Color(0xFF03220C),
            primaryContainer = Color(0xFF123B1E),
            onPrimaryContainer = Color(0xFFBDF2C9),
            secondary = Color(0xFFD3C58A),
            onSecondary = Color(0xFF2B2406),
            background = Color(0xFF07110A),
            onBackground = Color(0xFFEEF6EE),
            surface = Color(0xFF0E1D13),
            onSurface = Color(0xFFEEF6EE),
            surfaceVariant = Color(0xFF172B1D),
            onSurfaceVariant = Color(0xFFA3BDA9),
            outline = Color(0x407BD88F),
            error = Color(0xFFFF7A7A),
            onError = TkWhite
        ) to TechKadakExtras(CardStyle.OUTLINED, config.cornerRadiusDp.dp, Color(0xFF7BD88F), Color(0x407BD88F), true)

        ThemePreset.ROSE_QUARTZ -> darkColorScheme(
            primary = Color(0xFFFF9EC4),
            onPrimary = Color(0xFF2D0A1B),
            primaryContainer = Color(0xFF4A1630),
            onPrimaryContainer = Color(0xFFFFD7E7),
            secondary = Color(0xFFCBB2D6),
            onSecondary = Color(0xFF24182C),
            background = Color(0xFF160B12),
            onBackground = Color(0xFFFBF0F6),
            surface = Color(0xFF22131D),
            onSurface = Color(0xFFFBF0F6),
            surfaceVariant = Color(0xFF321E2B),
            onSurfaceVariant = Color(0xFFD5B8C9),
            outline = Color(0x44FF9EC4),
            error = Color(0xFFFF7A7A),
            onError = TkWhite
        ) to TechKadakExtras(CardStyle.FLAT, config.cornerRadiusDp.dp, Color(0xFFFF9EC4), Color(0x40FF9EC4), true)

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
                    background = Color(0xFFF6F7F5),
                    onBackground = Color(0xFF0E120E),
                    surface = TkWhite,
                    onSurface = Color(0xFF0E120E),
                    surfaceVariant = Color(0xFFEAEFEA),
                    onSurfaceVariant = Color(0xFF495549),
                    outline = accent.copy(alpha = 0.3f)
                )
            }
            customScheme to TechKadakExtras(
                cardStyle = config.customCardStyle,
                cornerRadius = config.cornerRadiusDp.dp,
                accentGlow = accent,
                cardBorderColor = accent.copy(alpha = 0.38f),
                isDark = isDark
            )
        }
    }

    val shapes = Shapes(
        small = RoundedCornerShape((config.cornerRadiusDp * 0.6f).coerceAtLeast(6f).dp),
        medium = RoundedCornerShape(config.cornerRadiusDp.dp),
        large = RoundedCornerShape((config.cornerRadiusDp + 4).coerceAtMost(30).dp)
    )

    CompositionLocalProvider(LocalTechKadakExtras provides extras) {
        MaterialTheme(
            colorScheme = scheme,
            typography = TkTypography,
            shapes = shapes,
            content = content
        )
    }
}
