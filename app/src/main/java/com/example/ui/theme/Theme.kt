package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import com.example.data.model.AppLanguage
import com.example.data.model.BackgroundPreset
import com.example.data.model.ColorMode
import com.example.data.model.ColorPalette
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

private val MacaronLightColorScheme = lightColorScheme(
    primary = MacaronPrimaryLight,
    onPrimary = OnMacaronPrimaryLight,
    primaryContainer = MacaronContainerLight,
    onPrimaryContainer = OnMacaronContainerLight,
    secondary = MacaronSecondaryLight,
    onSecondary = OnMacaronSecondaryLight,
    secondaryContainer = MacaronSecondaryContainerLight,
    onSecondaryContainer = OnMacaronSecondaryContainerLight,
    tertiary = MacaronTertiaryLight,
    tertiaryContainer = MacaronTertiaryContainerLight,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = UrgencyOverdueLight
)

private val MacaronDarkColorScheme = darkColorScheme(
    primary = MacaronPrimaryDark,
    onPrimary = OnMacaronPrimaryDark,
    primaryContainer = MacaronContainerDark,
    onPrimaryContainer = OnMacaronContainerDark,
    secondary = MacaronSecondaryDark,
    onSecondary = OnMacaronSecondaryDark,
    secondaryContainer = MacaronSecondaryContainerDark,
    onSecondaryContainer = OnMacaronSecondaryContainerDark,
    tertiary = MacaronTertiaryDark,
    tertiaryContainer = MacaronTertiaryContainerDark,
    background = MacaronDarkBackground,
    onBackground = MacaronDarkOnSurface,
    surface = MacaronDarkSurface,
    onSurface = MacaronDarkOnSurface,
    surfaceVariant = MacaronDarkSurfaceVariant,
    onSurfaceVariant = MacaronDarkOnSurfaceVariant,
    outline = MacaronDarkOutline,
    error = UrgencyOverdueDark
)

fun customPalettePreviewSwatches(seedArgb: Long, isDark: Boolean): List<Color> {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seedArgb.toInt(), hsl)
    val primary = if (isDark) {
        Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], hsl[1], hsl[2].coerceAtLeast(0.64f))))
    } else {
        Color(seedArgb.toInt())
    }
    val secondary = Color(
        ColorUtils.HSLToColor(
            floatArrayOf(
                (hsl[0] + 42f) % 360f,
                hsl[1].coerceIn(0.35f, 0.85f),
                if (isDark) 0.68f else 0.44f
            )
        )
    )
    val tertiary = Color(
        ColorUtils.HSLToColor(
            floatArrayOf(
                (hsl[0] + 315f) % 360f,
                hsl[1].coerceIn(0.35f, 0.85f),
                if (isDark) 0.72f else 0.48f
            )
        )
    )
    return listOf(primary, secondary, tertiary)
}

private fun customButtonColorScheme(seedArgb: Long, isDark: Boolean): ColorScheme {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seedArgb.toInt(), hsl)
    val hue = hsl[0]
    val sat = hsl[1]
    val light = hsl[2]

    val swatches = customPalettePreviewSwatches(seedArgb, isDark)
    val primary = swatches[0]
    val onPrimary = if (primary.luminance() > 0.44f) Color(0xFF10172A) else Color.White

    val secondary = swatches[1]
    val onSecondary = if (secondary.luminance() > 0.44f) Color(0xFF10172A) else Color.White

    val tertiary = swatches[2]

    return if (isDark) {
        val primaryContainer = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (sat * 0.75f).coerceAtLeast(0.25f), 0.25f)))
        val onPrimaryContainer = Color(ColorUtils.HSLToColor(floatArrayOf(hue, sat.coerceAtMost(0.85f), 0.90f)))
        val secondaryContainer = Color(ColorUtils.HSLToColor(floatArrayOf((hue + 42f) % 360f, 0.45f, 0.24f)))
        val onSecondaryContainer = Color(ColorUtils.HSLToColor(floatArrayOf((hue + 42f) % 360f, 0.75f, 0.90f)))
        val tertiaryContainer = Color(ColorUtils.HSLToColor(floatArrayOf((hue + 315f) % 360f, 0.45f, 0.25f)))
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            tertiaryContainer = tertiaryContainer,
            background = DarkBackground,
            onBackground = DarkOnSurface,
            surface = DarkSurface,
            onSurface = DarkOnSurface,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkOnSurfaceVariant,
            outline = DarkOutline,
            error = UrgencyOverdueDark
        )
    } else {
        val safeLightPrimary = Color(ColorUtils.HSLToColor(floatArrayOf(hue, sat, light.coerceIn(0.26f, 0.72f))))
        val safeOnLightPrimary = if (safeLightPrimary.luminance() > 0.44f) Color(0xFF10172A) else Color.White
        val primaryContainer = Color(ColorUtils.HSLToColor(floatArrayOf(hue, (sat * 0.80f).coerceAtMost(0.75f), 0.91f)))
        val onPrimaryContainer = Color(ColorUtils.HSLToColor(floatArrayOf(hue, sat.coerceAtLeast(0.45f), 0.18f)))
        val secondaryContainer = Color(ColorUtils.HSLToColor(floatArrayOf((hue + 42f) % 360f, 0.65f, 0.90f)))
        val onSecondaryContainer = Color(ColorUtils.HSLToColor(floatArrayOf((hue + 42f) % 360f, 0.60f, 0.18f)))
        val tertiaryContainer = Color(ColorUtils.HSLToColor(floatArrayOf((hue + 315f) % 360f, 0.65f, 0.90f)))
        lightColorScheme(
            primary = safeLightPrimary,
            onPrimary = safeOnLightPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            tertiaryContainer = tertiaryContainer,
            background = LightBackground,
            onBackground = LightOnSurface,
            surface = LightSurface,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightOnSurfaceVariant,
            outline = LightOutline,
            error = UrgencyOverdueLight
        )
    }
}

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
    val colorPalette: ColorPalette = ColorPalette.MACARON,
    val customButtonColorArgb: Long = 0xFF6366F1L,
    val glassAutoAdjust: Boolean = true,
    val glassIntensity: Float = 0.50f,
    val cornerRadiusDp: Float = 28f,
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
                isDark -> 0.50f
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
    colorMode: ColorMode = ColorMode.LIGHT,
    colorPalette: ColorPalette = ColorPalette.MACARON,
    customButtonColorArgb: Long = 0xFF6366F1L,
    appLanguage: AppLanguage = AppLanguage.FOLLOW_SYSTEM,
    glassAutoAdjust: Boolean = true,
    glassIntensity: Float = 0.50f,
    cornerRadiusDp: Float = 28f,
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
    val colorScheme = when (colorPalette) {
        ColorPalette.ACADEMIC -> if (useDark) CampusDarkColorScheme else CampusLightColorScheme
        ColorPalette.MACARON -> if (useDark) MacaronDarkColorScheme else MacaronLightColorScheme
        ColorPalette.CUSTOM -> customButtonColorScheme(customButtonColorArgb, useDark)
    }
    val effectiveLang = resolveEffectiveLanguage(appLanguage)
    val strings = stringsFor(effectiveLang)

    CompositionLocalProvider(
        LocalCampusVisualConfig provides CampusVisualConfig(
            uiStyle = uiStyle,
            isDark = useDark,
            colorPalette = colorPalette,
            customButtonColorArgb = customButtonColorArgb,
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
