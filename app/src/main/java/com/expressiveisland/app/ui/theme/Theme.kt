package com.expressiveisland.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.expressiveisland.app.model.AppThemeMode

object IslandTokens {
    val PureBlack = Color(0xFF000000)
    val SoftDarkBackground = Color(0xFF0D0F14)
    val CardDark = Color(0xFF14161B)
    val IconBadgeDark = Color(0xFF1D2939)
    val NavyCardBg = Color(0xFF111C2E)
    val NavyCardBorder = Color(0xFF1D2939)
    val NavyIconBadge = Color(0xFF1B304D)
    val AccentBlue = Color(0xFF64B5F6)
    val AccentBluePrimary = Color(0xFF5CA9FF)
    val AccentBlueDarkText = Color(0xFF051324)
    val StatusGreen = Color(0xFF22C55E)
    val StatusGreenBg = Color(0xFF103220)
    val StatusRed = Color(0xFFEF4444)
    val StatusRedBg = Color(0xFF34161A)
    val StatusAmber = Color(0xFFF59E0B)
    val DividerDark = Color(0xFF1F232B)
    val BorderMuted = Color(0xFF2C313B)
    val TextMutedDark = Color(0xFF9CA3AF)
    val TextSubtleDark = Color(0xFF7D8590)
    val SwitchOffTrack = Color(0xFF22252D)
    val SwitchOffThumb = Color(0xFF8E95A2)
    val SwitchOffBorder = Color(0xFF6B7280)
    val ProGradientStart = Color(0xFF1A438A)
    val ProGradientEnd = Color(0xFF3A1E6D)
    val ProIconStart = Color(0xFF53A0FF)
    val ProIconEnd = Color(0xFF8B5CF6)
}

@Immutable
data class IslandPalette(
    val background: Color,
    val card: Color,
    val cardMuted: Color,
    val iconBadge: Color,
    val iconTint: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val sectionLabel: Color,
    val divider: Color,
    val border: Color,
    val navyCard: Color,
    val navyCardBorder: Color,
    val navyIconBadge: Color,
    val innerWarningBox: Color,
    val statusGreen: Color,
    val statusGreenBg: Color,
    val statusRed: Color,
    val statusRedBg: Color,
    val statusAmber: Color,
    val isDark: Boolean
)

private val PureBlackPalette = IslandPalette(
    background = IslandTokens.PureBlack,
    card = IslandTokens.CardDark,
    cardMuted = Color(0xFF0E1014),
    iconBadge = IslandTokens.IconBadgeDark,
    iconTint = IslandTokens.AccentBluePrimary,
    accent = IslandTokens.AccentBlue,
    accentSoft = IslandTokens.AccentBluePrimary,
    onAccent = IslandTokens.AccentBlueDarkText,
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = IslandTokens.TextMutedDark,
    sectionLabel = IslandTokens.TextMutedDark,
    divider = IslandTokens.DividerDark,
    border = IslandTokens.BorderMuted,
    navyCard = IslandTokens.NavyCardBg,
    navyCardBorder = IslandTokens.NavyCardBorder,
    navyIconBadge = IslandTokens.NavyIconBadge,
    innerWarningBox = IslandTokens.PureBlack,
    statusGreen = IslandTokens.StatusGreen,
    statusGreenBg = IslandTokens.StatusGreenBg,
    statusRed = IslandTokens.StatusRed,
    statusRedBg = IslandTokens.StatusRedBg,
    statusAmber = IslandTokens.StatusAmber,
    isDark = true
)

private val SoftDarkPalette = PureBlackPalette.copy(
    background = IslandTokens.SoftDarkBackground,
    card = Color(0xFF171A21),
    innerWarningBox = Color(0xFF0A0D12)
)

private val LightPalette = IslandPalette(
    background = Color(0xFFF3F5F8),
    card = Color(0xFFFFFFFF),
    cardMuted = Color(0xFFEDF0F5),
    iconBadge = Color(0xFFE5EFFC),
    iconTint = Color(0xFF1E6FCC),
    accent = Color(0xFF1E6FCC),
    accentSoft = Color(0xFF2B7CE9),
    onAccent = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF0E1116),
    textSecondary = Color(0xFF57606A),
    sectionLabel = Color(0xFF57606A),
    divider = Color(0xFFE5E7EB),
    border = Color(0xFFD0D7DE),
    navyCard = Color(0xFFE8F1FC),
    navyCardBorder = Color(0xFFC5DCF7),
    navyIconBadge = Color(0xFFD3E5FA),
    innerWarningBox = Color(0xFFFFFFFF),
    statusGreen = Color(0xFF16A34A),
    statusGreenBg = Color(0xFFDCFCE7),
    statusRed = Color(0xFFDC2626),
    statusRedBg = Color(0xFFFEE2E2),
    statusAmber = Color(0xFFD97706),
    isDark = false
)

val LocalIslandPalette = staticCompositionLocalOf { PureBlackPalette }

private val ExpressiveTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 32.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 25.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontSize = 21.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold
    ),
    titleMedium = TextStyle(
        fontSize = 17.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Bold
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.2.sp
    ),
    labelLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    )
)

@Composable
fun ExpressiveIslandTheme(
    appTheme: AppThemeMode = AppThemeMode.SYSTEM,
    pureBlack: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (appTheme) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
    }

    val palette = when {
        useDark && pureBlack -> PureBlackPalette
        useDark -> SoftDarkPalette
        else -> LightPalette
    }

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.card,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.iconBadge,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.statusRed
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.card,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.iconBadge,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.statusRed
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = palette.background.toArgb()
                window.navigationBarColor = palette.background.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    CompositionLocalProvider(LocalIslandPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ExpressiveTypography,
            content = content
        )
    }
}

object IslandTheme {
    val palette: IslandPalette
        @Composable get() = LocalIslandPalette.current
}
