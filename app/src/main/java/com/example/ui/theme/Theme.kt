package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.BackgroundPreset
import com.example.data.model.ColorMode
import com.example.data.model.UiStyle
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.resolveEffectiveLanguage
import com.example.ui.i18n.stringsFor

private val CampusLightColorScheme = lightColorScheme(
    primary = IndigoPrimaryLight,
    onPrimary = OnIndigoPrimaryLight,
    primaryContainer = IndigoContainerLight,
    onPrimaryContainer = OnIndigoContainerLight,
    secondary = TealSecondaryLight,
    onSecondary = OnTealSecondaryLight,
    secondaryContainer = TealContainerLight,
    onSecondaryContainer = OnTealContainerLight,
    tertiary = AmberTertiaryLight,
    tertiaryContainer = AmberContainerLight,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = UrgencyOverdueLight
)

private val CampusDarkColorScheme = darkColorScheme(
    primary = IndigoPrimaryDark,
    onPrimary = OnIndigoPrimaryDark,
    primaryContainer = IndigoContainerDark,
    onPrimaryContainer = OnIndigoContainerDark,
    secondary = TealSecondaryDark,
    onSecondary = OnTealSecondaryDark,
    secondaryContainer = TealContainerDark,
    onSecondaryContainer = OnTealContainerDark,
    tertiary = AmberTertiaryDark,
    tertiaryContainer = AmberContainerDark,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = UrgencyOverdueDark
)

private fun uniformShapes(radiusDp: Float): Shapes {
    val shape = RoundedCornerShape(radiusDp.coerceIn(4f, 28f).dp)
    return Shapes(
        extraSmall = shape,
        small = shape,
        medium = shape,
        large = shape,
        extraLarge = shape
    )
}

data class CampusVisualConfig(
    val uiStyle: UiStyle = UiStyle.GLASS,
    val isDark: Boolean = false,
    val glassAutoAdjust: Boolean = true,
    val glassIntensity: Float = 0.50f,
    val cornerRadiusDp: Float = 16f,
    val backgroundPreset: BackgroundPreset = BackgroundPreset.AURORA,
    val customBackgroundPath: String? = null,
    val customBackgroundDim: Float = 0.30f
) {
    val cornerShape: RoundedCornerShape
        get() = RoundedCornerShape(cornerRadiusDp.coerceIn(4f, 28f).dp)

    /**
     * Effective calibrated glass intensity (0f = subtle/opaque, 1f = strongly translucent/frosted).
     * When auto-adjust is on, picks a refined middle balance tailored for color mode and background.
     */
    val effectiveGlassIntensity: Float
        get() = if (glassAutoAdjust) {
            when {
                backgroundPreset == BackgroundPreset.CUSTOM_PHOTO && !customBackgroundPath.isNullOrBlank() -> 0.46f
                isDark -> 0.52f
                else -> 0.48f
            }
        } else {
            glassIntensity.coerceIn(0f, 1f)
        }
}

val LocalCampusVisualConfig = staticCompositionLocalOf { CampusVisualConfig() }

@Composable
fun CampusFlowTheme(
    uiStyle: UiStyle = UiStyle.GLASS,
    colorMode: ColorMode = ColorMode.FOLLOW_SYSTEM,
    appLanguage: AppLanguage = AppLanguage.FOLLOW_SYSTEM,
    glassAutoAdjust: Boolean = true,
    glassIntensity: Float = 0.50f,
    cornerRadiusDp: Float = 16f,
    backgroundPreset: BackgroundPreset = BackgroundPreset.AURORA,
    customBackgroundPath: String? = null,
    customBackgroundDim: Float = 0.30f,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (colorMode) {
        ColorMode.LIGHT -> false
        ColorMode.DARK -> true
        ColorMode.FOLLOW_SYSTEM -> systemDark
    }

    val safeRadius = cornerRadiusDp.coerceIn(4f, 28f)
    val colorScheme = if (useDark) CampusDarkColorScheme else CampusLightColorScheme
    val effectiveLang = resolveEffectiveLanguage(appLanguage)
    val strings = stringsFor(effectiveLang)

    CompositionLocalProvider(
        LocalCampusVisualConfig provides CampusVisualConfig(
            uiStyle = uiStyle,
            isDark = useDark,
            glassAutoAdjust = glassAutoAdjust,
            glassIntensity = glassIntensity,
            cornerRadiusDp = safeRadius,
            backgroundPreset = backgroundPreset,
            customBackgroundPath = customBackgroundPath,
            customBackgroundDim = customBackgroundDim
        ),
        LocalAppStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CampusFlowTypography,
            shapes = uniformShapes(safeRadius),
            content = content
        )
    }
}
