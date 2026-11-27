package com.example.ui.theme

import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.BackgroundPreset
import com.example.data.model.UiStyle
import java.io.File

private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)

data class PresetPalette(
    val base: Color,
    val orb1: Color,
    val orb2: Color,
    val orb3: Color
)

fun presetPaletteFor(preset: BackgroundPreset, isDark: Boolean, isGlass: Boolean, fallbackBg: Color): PresetPalette {
    val boost = if (isGlass) 1f else 0.45f
    return when (preset) {
        BackgroundPreset.AURORA -> if (isDark) {
            PresetPalette(
                base = Color(0xFF070B14),
                orb1 = Color(0xFF3157D5).copy(alpha = 0.34f * boost),
                orb2 = Color(0xFF0FA39C).copy(alpha = 0.26f * boost),
                orb3 = Color(0xFF7C4DFF).copy(alpha = 0.22f * boost)
            )
        } else {
            PresetPalette(
                base = Color(0xFFEEF3FF),
                orb1 = Color(0xFF5B82FF).copy(alpha = 0.28f * boost),
                orb2 = Color(0xFF28BFB6).copy(alpha = 0.24f * boost),
                orb3 = Color(0xFFA78BFA).copy(alpha = 0.20f * boost)
            )
        }
        BackgroundPreset.SUNSET -> if (isDark) {
            PresetPalette(
                base = Color(0xFF120B12),
                orb1 = Color(0xFFD97736).copy(alpha = 0.32f * boost),
                orb2 = Color(0xFFBE3455).copy(alpha = 0.26f * boost),
                orb3 = Color(0xFF6D3BA8).copy(alpha = 0.22f * boost)
            )
        } else {
            PresetPalette(
                base = Color(0xFFFFF4EE),
                orb1 = Color(0xFFFF9A62).copy(alpha = 0.30f * boost),
                orb2 = Color(0xFFF472B6).copy(alpha = 0.22f * boost),
                orb3 = Color(0xFFFBBF24).copy(alpha = 0.20f * boost)
            )
        }
        BackgroundPreset.FOREST -> if (isDark) {
            PresetPalette(
                base = Color(0xFF06110E),
                orb1 = Color(0xFF0F8A6C).copy(alpha = 0.34f * boost),
                orb2 = Color(0xFF2B6CB0).copy(alpha = 0.24f * boost),
                orb3 = Color(0xFF4ADE80).copy(alpha = 0.16f * boost)
            )
        } else {
            PresetPalette(
                base = Color(0xFFECF9F4),
                orb1 = Color(0xFF34D399).copy(alpha = 0.28f * boost),
                orb2 = Color(0xFF38BDF8).copy(alpha = 0.22f * boost),
                orb3 = Color(0xFF6EE7B7).copy(alpha = 0.24f * boost)
            )
        }
        BackgroundPreset.MIDNIGHT -> if (isDark) {
            PresetPalette(
                base = Color(0xFF04060D),
                orb1 = Color(0xFF1E3A8A).copy(alpha = 0.38f * boost),
                orb2 = Color(0xFF4338CA).copy(alpha = 0.28f * boost),
                orb3 = Color(0xFF0F766E).copy(alpha = 0.20f * boost)
            )
        } else {
            PresetPalette(
                base = Color(0xFFE9EEF8),
                orb1 = Color(0xFF64748B).copy(alpha = 0.24f * boost),
                orb2 = Color(0xFF4F46E5).copy(alpha = 0.20f * boost),
                orb3 = Color(0xFF3B82F6).copy(alpha = 0.18f * boost)
            )
        }
        BackgroundPreset.MINIMAL, BackgroundPreset.CUSTOM_PHOTO -> PresetPalette(
            base = fallbackBg,
            orb1 = Color.Transparent,
            orb2 = Color.Transparent,
            orb3 = Color.Transparent
        )
    }
}

@Composable
fun CampusBackgroundCanvas(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val visual = LocalCampusVisualConfig.current
    val isGlass = visual.uiStyle == UiStyle.GLASS
    val baseBg = MaterialTheme.colorScheme.background
    val intensity = visual.effectiveGlassIntensity

    val customBitmap = remember(visual.backgroundPreset, visual.customBackgroundPath) {
        if (visual.backgroundPreset == BackgroundPreset.CUSTOM_PHOTO && !visual.customBackgroundPath.isNullOrBlank()) {
            val file = File(visual.customBackgroundPath)
            if (file.exists()) {
                runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
            } else {
                null
            }
        } else {
            null
        }
    }

    val palette = remember(visual.backgroundPreset, visual.isDark, isGlass, baseBg) {
        presetPaletteFor(
            preset = visual.backgroundPreset,
            isDark = visual.isDark,
            isGlass = isGlass,
            fallbackBg = baseBg
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.base)
    ) {
        if (customBitmap != null) {
            val photoBlur = if (isGlass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.blur(lerp(4f, 16f, intensity).dp)
            } else {
                Modifier
            }
            Image(
                bitmap = customBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(photoBlur)
            )
            // Readability veil ensures crisp foreground text contrast across light & dark modes
            val scrimColor = if (visual.isDark) {
                Color(0xFF060912).copy(alpha = (0.28f + visual.customBackgroundDim * 0.65f).coerceIn(0.2f, 0.85f))
            } else {
                Color(0xFFF6F8FC).copy(alpha = (0.18f + visual.customBackgroundDim * 0.65f).coerceIn(0.15f, 0.80f))
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrimColor)
            )
        } else if (visual.backgroundPreset != BackgroundPreset.MINIMAL) {
            val backdropBlurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val blurDp = if (isGlass) lerp(14f, 28f, intensity) else 16f
                Modifier.blur(blurDp.dp)
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(backdropBlurMod)
                    .drawBehind {
                        val w = size.width
                        val h = size.height
                        if (palette.orb1 != Color.Transparent) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(palette.orb1, Color.Transparent),
                                    center = Offset(w * 0.16f, h * 0.13f),
                                    radius = w * 0.82f
                                ),
                                radius = w * 0.82f,
                                center = Offset(w * 0.16f, h * 0.13f)
                            )
                        }
                        if (palette.orb2 != Color.Transparent) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(palette.orb2, Color.Transparent),
                                    center = Offset(w * 0.86f, h * 0.36f),
                                    radius = w * 0.72f
                                ),
                                radius = w * 0.72f,
                                center = Offset(w * 0.86f, h * 0.36f)
                            )
                        }
                        if (palette.orb3 != Color.Transparent) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(palette.orb3, Color.Transparent),
                                    center = Offset(w * 0.28f, h * 0.80f),
                                    radius = w * 0.76f
                                ),
                                radius = w * 0.76f,
                                center = Offset(w * 0.28f, h * 0.80f)
                            )
                        }
                    }
            )
        }

        content()
    }
}

@Composable
fun AdaptiveSurfaceCard(
    modifier: Modifier = Modifier,
    shape: Shape = LocalCampusVisualConfig.current.cornerShape,
    onClick: (() -> Unit)? = null,
    highlightAccent: Color? = null,
    tonalElevation: Dp = 2.dp,
    content: @Composable () -> Unit
) {
    val visual = LocalCampusVisualConfig.current
    val isGlass = visual.uiStyle == UiStyle.GLASS
    val isDark = visual.isDark
    val intensity = visual.effectiveGlassIntensity

    // Balanced middle-ground glass opacity (0.0=more solid/subtle, 1.0=more translucent/frosted)
    val glassAlpha = if (isDark) lerp(0.70f, 0.38f, intensity) else lerp(0.78f, 0.46f, intensity)

    val containerColor = when {
        isGlass && isDark -> Color(0xFF121A2C).copy(alpha = glassAlpha)
        isGlass && !isDark -> Color.White.copy(alpha = glassAlpha)
        else -> MaterialTheme.colorScheme.surface
    }

    val borderStroke = when {
        highlightAccent != null && isGlass -> BorderStroke(
            width = 1.25.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    highlightAccent.copy(alpha = lerp(0.45f, 0.75f, intensity)),
                    if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.78f),
                    highlightAccent.copy(alpha = 0.30f)
                )
            )
        )
        highlightAccent != null -> BorderStroke(
            width = 1.2.dp,
            color = highlightAccent.copy(alpha = 0.40f)
        )
        isGlass && isDark -> BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = lerp(0.14f, 0.32f, intensity)),
                    Color(0xFF93B4FF).copy(alpha = lerp(0.06f, 0.14f, intensity)),
                    Color.White.copy(alpha = 0.04f)
                )
            )
        )
        isGlass && !isDark -> BorderStroke(
            width = 1.1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = lerp(0.72f, 0.94f, intensity)),
                    Color.White.copy(alpha = lerp(0.36f, 0.56f, intensity)),
                    Color(0xFF9BB4E6).copy(alpha = lerp(0.22f, 0.40f, intensity))
                )
            )
        )
        else -> BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        )
    }

    val glassLayerModifier = if (isGlass) {
        Modifier.drawWithCache {
            val topHighlight = if (isDark) {
                Color.White.copy(alpha = lerp(0.05f, 0.14f, intensity))
            } else {
                Color.White.copy(alpha = lerp(0.20f, 0.48f, intensity))
            }
            val midSheen = if (isDark) {
                Color.White.copy(alpha = 0.02f)
            } else {
                Color.White.copy(alpha = lerp(0.04f, 0.12f, intensity))
            }
            val bottomFrost = if (isDark) {
                Color(0xFF6B8FFF).copy(alpha = lerp(0.02f, 0.07f, intensity))
            } else {
                Color(0xFFD6E4FF).copy(alpha = lerp(0.06f, 0.20f, intensity))
            }
            val sheenBrush = Brush.verticalGradient(
                colors = listOf(topHighlight, midSheen, bottomFrost)
            )
            val accentWash = highlightAccent?.copy(alpha = if (isDark) 0.07f else 0.05f)
            val hairlineAlpha = if (isDark) lerp(0.08f, 0.20f, intensity) else lerp(0.35f, 0.78f, intensity)

            val hairlineInset = visual.cornerRadiusDp.coerceAtLeast(4f).dp
            onDrawBehind {
                drawRect(brush = sheenBrush)
                if (accentWash != null) {
                    drawRect(color = accentWash)
                }
                val startX = hairlineInset.toPx()
                val endX = (size.width - startX).coerceAtLeast(startX)
                drawLine(
                    color = Color.White.copy(alpha = hairlineAlpha),
                    start = Offset(startX, 1.dp.toPx()),
                    end = Offset(endX, 1.dp.toPx()),
                    strokeWidth = 0.9.dp.toPx()
                )
            }
        }
    } else {
        Modifier
    }

    val elevation = if (isGlass) 0.dp else tonalElevation
    val shadowElev = if (isGlass) 0.dp else 1.dp

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            tonalElevation = elevation,
            shadowElevation = shadowElev,
            border = borderStroke
        ) {
            Box(modifier = glassLayerModifier) {
                content()
            }
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            tonalElevation = elevation,
            shadowElevation = shadowElev,
            border = borderStroke
        ) {
            Box(modifier = glassLayerModifier) {
                content()
            }
        }
    }
}

@Composable
fun GlassChromeDockSurface(
    modifier: Modifier = Modifier,
    shape: Shape = LocalCampusVisualConfig.current.cornerShape,
    content: @Composable () -> Unit
) {
    val visual = LocalCampusVisualConfig.current
    val isDark = visual.isDark
    val intensity = visual.effectiveGlassIntensity
    val dockAlpha = if (isDark) lerp(0.82f, 0.56f, intensity) else lerp(0.84f, 0.60f, intensity)
    val container = if (isDark) Color(0xFF0E1629).copy(alpha = dockAlpha) else Color.White.copy(alpha = dockAlpha)
    val border = if (isDark) {
        BorderStroke(
            1.1.dp,
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = lerp(0.16f, 0.34f, intensity)),
                    Color(0xFF8AA4FF).copy(alpha = 0.14f),
                    Color.White.copy(alpha = 0.06f)
                )
            )
        )
    } else {
        BorderStroke(
            1.15.dp,
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = lerp(0.75f, 0.96f, intensity)),
                    Color.White.copy(alpha = 0.55f),
                    Color(0xFF9BB4E6).copy(alpha = 0.36f)
                )
            )
        )
    }

    Surface(
        modifier = modifier,
        shape = shape,
        color = container,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = border
    ) {
        Box(
            modifier = Modifier.drawWithCache {
                val sheen = Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(Color.White.copy(alpha = lerp(0.04f, 0.12f, intensity)), Color.Transparent)
                    } else {
                        listOf(Color.White.copy(alpha = lerp(0.25f, 0.52f, intensity)), Color(0xFFDCE8FF).copy(alpha = 0.12f))
                    }
                )
                onDrawBehind {
                    drawRect(brush = sheen)
                }
            }
        ) {
            content()
        }
    }
}

@Composable
fun adaptiveChromeBarColor(): Color {
    val visual = LocalCampusVisualConfig.current
    val intensity = visual.effectiveGlassIntensity
    return when {
        visual.uiStyle == UiStyle.GLASS && visual.isDark ->
            Color(0xFF0E1629).copy(alpha = lerp(0.84f, 0.58f, intensity))
        visual.uiStyle == UiStyle.GLASS && !visual.isDark ->
            Color.White.copy(alpha = lerp(0.86f, 0.62f, intensity))
        else -> MaterialTheme.colorScheme.surface
    }
}

@Composable
fun adaptiveFilterChipColors(): SelectableChipColors {
    val visual = LocalCampusVisualConfig.current
    if (visual.uiStyle != UiStyle.GLASS) {
        return FilterChipDefaults.filterChipColors()
    }
    val intensity = visual.effectiveGlassIntensity
    val unselectedBg = if (visual.isDark) {
        Color(0xFF141E36).copy(alpha = lerp(0.68f, 0.42f, intensity))
    } else {
        Color.White.copy(alpha = lerp(0.76f, 0.50f, intensity))
    }
    val selectedBg = if (visual.isDark) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.26f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
    }
    return FilterChipDefaults.filterChipColors(
        containerColor = unselectedBg,
        selectedContainerColor = selectedBg,
        labelColor = MaterialTheme.colorScheme.onSurface,
        selectedLabelColor = MaterialTheme.colorScheme.primary
    )
}

@Composable
fun adaptiveFilterChipBorder(selected: Boolean): BorderStroke? {
    val visual = LocalCampusVisualConfig.current
    if (visual.uiStyle != UiStyle.GLASS) {
        return FilterChipDefaults.filterChipBorder(enabled = true, selected = selected)
    }
    val borderColor = when {
        selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        visual.isDark -> Color.White.copy(alpha = 0.18f)
        else -> Color.White.copy(alpha = 0.82f)
    }
    return FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = selected,
        borderColor = borderColor,
        selectedBorderColor = borderColor,
        borderWidth = 1.dp,
        selectedBorderWidth = 1.2.dp
    )
}

@Composable
fun adaptiveDialogContainerColor(): Color {
    val visual = LocalCampusVisualConfig.current
    return when {
        visual.uiStyle == UiStyle.GLASS && visual.isDark -> Color(0xFF10192D).copy(alpha = 0.92f)
        visual.uiStyle == UiStyle.GLASS && !visual.isDark -> Color(0xFFF6F9FF).copy(alpha = 0.94f)
        else -> MaterialTheme.colorScheme.surface
    }
}

@Composable
fun ObserveLazyListScrollCollapse(
    listState: LazyListState,
    enabled: Boolean,
    onCollapseChange: (Boolean) -> Unit
) {
    LaunchedEffect(listState, enabled) {
        if (!enabled) {
            onCollapseChange(false)
            return@LaunchedEffect
        }
        var prevIndex = listState.firstVisibleItemIndex
        var prevOffset = listState.firstVisibleItemScrollOffset
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                when {
                    index == 0 && offset <= 24 -> onCollapseChange(false)
                    index > prevIndex || (index == prevIndex && offset - prevOffset > 14) -> {
                        onCollapseChange(true)
                    }
                    index < prevIndex || (index == prevIndex && prevOffset - offset > 14) -> {
                        onCollapseChange(false)
                    }
                }
                prevIndex = index
                prevOffset = offset
            }
    }
}

