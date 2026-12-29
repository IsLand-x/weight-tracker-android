/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.ui.compose.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import org.freeyourgadget.weightrecorder.R

val SmartisanCompactFontFamily: FontFamily = FontFamily(
    Font(R.font.smartisan_compact_light, FontWeight.Light),
    Font(R.font.smartisan_compact_regular, FontWeight.Normal),
    Font(R.font.smartisan_compact_medium, FontWeight.Medium),
    Font(R.font.smartisan_compact_medium, FontWeight.SemiBold),
    Font(R.font.smartisan_compact_bold, FontWeight.Bold),
)

@Immutable
data class SmartisanColors(
    val isDark: Boolean,
    val canvas: Color,
    val card: Color,
    val cardPressed: Color,
    val elevated: Color,
    val barGradientTop: Color,
    val barGradientBottom: Color,
    val barTopHighlight: Color,
    val barDivider: Color,
    val barContactShadow: Color,
    val sheetHeader: Color,
    val recessed: Color,
    val recessedSubtle: Color,
    val hairline: Color,
    val cardBorder: Color,
    val innerHighlight: Color,
    val contactShadow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accentPrimary: Color,
    val accentPrimaryTop: Color,
    val accentPrimaryBottom: Color,
    val accentPrimaryBorder: Color,
    val accentPrimaryContainer: Color,
    val onAccentPrimaryContainer: Color,
    val accentAfternoon: Color,
    val accentAfternoonContainer: Color,
    val onAccentAfternoonContainer: Color,
    val accentHammerRed: Color,
    val accentHammerRedTop: Color,
    val accentHammerRedBottom: Color,
    val accentHammerRedContainer: Color,
    val onAccentHammerRedContainer: Color,
    val accentSuccess: Color,
    val accentSuccessContainer: Color,
    val onAccentSuccessContainer: Color,
    val accentWarning: Color,
    val accentWarningContainer: Color,
    val onAccentWarningContainer: Color,
    val scrim: Color,
    val onAccentSolid: Color = Color(0xFFFFFFFF),
)

private val SmartisanLightColors = SmartisanColors(
    isDark = false,
    canvas = Color(0xFFF4F3F0),
    card = Color(0xFFFFFFFF),
    cardPressed = Color(0xFFF5F4F0),
    elevated = Color(0xFFFAF9F7),
    barGradientTop = Color(0xFFFAF9F7),
    barGradientBottom = Color(0xFFF1EFEA),
    barTopHighlight = Color(0xCCFFFFFF),
    barDivider = Color(0xFFDAD7D0),
    barContactShadow = Color(0x18000000),
    sheetHeader = Color(0xFFFAF9F7),
    recessed = Color(0xFFECEAE4),
    recessedSubtle = Color(0xFFF7F6F2),
    hairline = Color(0xFFE4E2DC),
    cardBorder = Color(0xFFDFDDD6),
    innerHighlight = Color(0x99FFFFFF),
    contactShadow = Color(0x14000000),
    textPrimary = Color(0xFF1F1F1F),
    textSecondary = Color(0xFF6E6D69),
    textTertiary = Color(0xFF9E9C96),
    accentPrimary = Color(0xFF3A6EE8),
    accentPrimaryTop = Color(0xFF4579F0),
    accentPrimaryBottom = Color(0xFF3163DB),
    accentPrimaryBorder = Color(0xFF2754C2),
    accentPrimaryContainer = Color(0xFFEBF1FD),
    onAccentPrimaryContainer = Color(0xFF2553BD),
    accentAfternoon = Color(0xFFC47B3B),
    accentAfternoonContainer = Color(0xFFF6EFE7),
    onAccentAfternoonContainer = Color(0xFF8C5627),
    accentHammerRed = Color(0xFFD43C33),
    accentHammerRedTop = Color(0xFFDE463D),
    accentHammerRedBottom = Color(0xFFC9332A),
    accentHammerRedContainer = Color(0xFFFCECEB),
    onAccentHammerRedContainer = Color(0xFFB22B23),
    accentSuccess = Color(0xFF3DA658),
    accentSuccessContainer = Color(0xFFEAF6ED),
    onAccentSuccessContainer = Color(0xFF267A3C),
    accentWarning = Color(0xFFC88116),
    accentWarningContainer = Color(0xFFFCF4E3),
    onAccentWarningContainer = Color(0xFF8F5907),
    scrim = Color(0x52000000),
)

private val SmartisanDarkColors = SmartisanColors(
    isDark = true,
    canvas = Color(0xFF121213),
    card = Color(0xFF1C1C1E),
    cardPressed = Color(0xFF252529),
    elevated = Color(0xFF1A1A1D),
    barGradientTop = Color(0xFF232327),
    barGradientBottom = Color(0xFF17171A),
    barTopHighlight = Color(0x1FFFFFFF),
    barDivider = Color(0xFF0E0E10),
    barContactShadow = Color(0x4D000000),
    sheetHeader = Color(0xFF242427),
    recessed = Color(0xFF161618),
    recessedSubtle = Color(0xFF222226),
    hairline = Color(0xFF2A2A2E),
    cardBorder = Color(0xFF2E2E32),
    innerHighlight = Color(0x14FFFFFF),
    contactShadow = Color(0x40000000),
    textPrimary = Color(0xFFF2F1EE),
    textSecondary = Color(0xFF9A9994),
    textTertiary = Color(0xFF666561),
    accentPrimary = Color(0xFF5284F5),
    accentPrimaryTop = Color(0xFF5A8CFA),
    accentPrimaryBottom = Color(0xFF4577EB),
    accentPrimaryBorder = Color(0xFF3A68D4),
    accentPrimaryContainer = Color(0xFF1B2A4A),
    onAccentPrimaryContainer = Color(0xFF9BC0FF),
    accentAfternoon = Color(0xFFD1975C),
    accentAfternoonContainer = Color(0xFF2B2219),
    onAccentAfternoonContainer = Color(0xFFE2B888),
    accentHammerRed = Color(0xFFE65249),
    accentHammerRedTop = Color(0xFFEC5B52),
    accentHammerRedBottom = Color(0xFFD9463D),
    accentHammerRedContainer = Color(0xFF381B1A),
    onAccentHammerRedContainer = Color(0xFFFFA8A3),
    accentSuccess = Color(0xFF4CC26B),
    accentSuccessContainer = Color(0xFF162E1D),
    onAccentSuccessContainer = Color(0xFF8CE0A2),
    accentWarning = Color(0xFFE6A93C),
    accentWarningContainer = Color(0xFF332712),
    onAccentWarningContainer = Color(0xFFF8D286),
    scrim = Color(0x73000000),
)

@Immutable
data class SmartisanTypography(
    val topBarTitle: TextStyle = TextStyle(
        fontFamily = SmartisanCompactFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 23.sp,
    ),
    val sheetTitle: TextStyle = TextStyle(
        fontFamily = SmartisanCompactFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    val sectionHeader: TextStyle = TextStyle(
        fontFamily = SmartisanCompactFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
    ),
    val rowTitle: TextStyle = TextStyle(
        fontFamily = SmartisanCompactFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    val rowSubtitle: TextStyle = TextStyle(
        fontFamily = SmartisanCompactFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    val badgeLabel: TextStyle = TextStyle(
        fontFamily = SmartisanCompactFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
    ),
    val caption: TextStyle = TextStyle(
        fontFamily = SmartisanCompactFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum",
    ),
)

val LocalSmartisanColors = staticCompositionLocalOf { SmartisanLightColors }
val LocalSmartisanTypography = staticCompositionLocalOf { SmartisanTypography() }

object SmartisanTheme {
    val colors: SmartisanColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSmartisanColors.current

    val typography: SmartisanTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalSmartisanTypography.current
}

@Composable
fun WeightTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) SmartisanDarkColors else SmartisanLightColors
    val typography = SmartisanTypography()

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(activity.window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalSmartisanColors provides colors,
        LocalSmartisanTypography provides typography,
        content = content,
    )
}
