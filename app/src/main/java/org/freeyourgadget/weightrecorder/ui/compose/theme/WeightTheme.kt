/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.ui.compose.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

@Immutable
data class WeightAccentPalette(
    val morning: Color,
    val morningContainer: Color,
    val onMorningContainer: Color,
    val afternoon: Color,
    val afternoonContainer: Color,
    val onAfternoonContainer: Color,
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val subtleSurface: Color,
    val hairlineBorder: Color,
)

private val LightAccents = WeightAccentPalette(
    morning = Color(0xFF2475F5),
    morningContainer = Color(0xFFE9F2FF),
    onMorningContainer = Color(0xFF1557C0),
    afternoon = Color(0xFFE07A00),
    afternoonContainer = Color(0xFFFFF2E2),
    onAfternoonContainer = Color(0xFFAD5B00),
    success = Color(0xFF12A15E),
    successContainer = Color(0xFFE6F7EF),
    onSuccessContainer = Color(0xFF0B7A45),
    warning = Color(0xFFD97706),
    warningContainer = Color(0xFFFEF3C7),
    onWarningContainer = Color(0xFF92400E),
    danger = Color(0xFFDC2626),
    dangerContainer = Color(0xFFFEECEC),
    onDangerContainer = Color(0xFFB91C1C),
    subtleSurface = Color(0xFFF2F4F8),
    hairlineBorder = Color(0xFFE6E9EF),
)

private val DarkAccents = WeightAccentPalette(
    morning = Color(0xFF599CFF),
    morningContainer = Color(0xFF152844),
    onMorningContainer = Color(0xFF9BC3FF),
    afternoon = Color(0xFFFFAA3B),
    afternoonContainer = Color(0xFF36240E),
    onAfternoonContainer = Color(0xFFFFCA80),
    success = Color(0xFF34CE84),
    successContainer = Color(0xFF123023),
    onSuccessContainer = Color(0xFF7BE6B0),
    warning = Color(0xFFFBBF24),
    warningContainer = Color(0xFF36280B),
    onWarningContainer = Color(0xFFFDE68A),
    danger = Color(0xFFFF645F),
    dangerContainer = Color(0xFF3B1818),
    onDangerContainer = Color(0xFFFFA8A4),
    subtleSurface = Color(0xFF1E222A),
    hairlineBorder = Color(0xFF282D37),
)

val LocalWeightAccents = staticCompositionLocalOf { LightAccents }

@Composable
fun WeightTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val baseColors = if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFF4D94FF),
            onPrimary = Color(0xFFFFFFFF),
            primaryVariant = Color(0xFF3882F6),
            surface = Color(0xFF0B0D11),
            background = Color(0xFF0B0D11),
            surfaceContainer = Color(0xFF161920),
            surfaceContainerHigh = Color(0xFF1D212A),
            surfaceContainerHighest = Color(0xFF252A35),
            secondaryContainer = Color(0xFF202530),
            dividerLine = Color(0xFF252A34),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF2475F5),
            onPrimary = Color(0xFFFFFFFF),
            primaryVariant = Color(0xFF1962D8),
            surface = Color(0xFFF5F6F9),
            background = Color(0xFFF5F6F9),
            surfaceContainer = Color(0xFFFFFFFF),
            surfaceContainerHigh = Color(0xFFF0F2F6),
            surfaceContainerHighest = Color(0xFFE8ECF2),
            secondaryContainer = Color(0xFFEEF1F6),
            dividerLine = Color(0xFFEBEEF3),
        )
    }
    val accents = if (darkTheme) DarkAccents else LightAccents

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(activity.window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalWeightAccents provides accents) {
        MiuixTheme(
            colors = baseColors,
            content = content,
        )
    }
}
