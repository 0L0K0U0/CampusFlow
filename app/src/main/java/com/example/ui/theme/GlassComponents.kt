package com.example.ui.theme

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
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
import kotlinx.coroutines.flow.distinctUntilChanged
import java.io.File

private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)

data class PresetPalette(
    val base: Color,
    val orb1: Color,
    val orb2: Color,
    val orb3: Color
)

fun presetPaletteFor(preset: BackgroundPreset, isDark: Boolean, isGlass: Boolean, fallbackBg: Color): PresetPalette {
    val boost = if (isGlass) 1f else 0.48f
    return when (preset) {
        BackgroundPreset.AURORA -> if (isDark) {
            PresetPalette(
                base = Color(0xFF070B17),
                orb1 = Color(0xFF3E68F6).copy(alpha = 0.36f * boost),
                orb2 = Color(0xFF14B8AE).copy(alpha = 0.28f * boost),
                orb3 = Color(0xFF8B5CF6).copy(alpha = 0.24f * boost)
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
                base = Color(0xFF130A17),
                orb1 = Color(0xFFE67E3E).copy(alpha = 0.34f * boost),
                orb2 = Color(0xFFD93F6D).copy(alpha = 0.28f * boost),
                orb3 = Color(0xFF8046BF).copy(alpha = 0.24f * boost)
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
                base = Color(0xFF061210),
                orb1 = Color(0xFF10A37F).copy(alpha = 0.36f * boost),
                orb2 = Color(0xFF2E78CC).copy(alpha = 0.26f * boost),
                orb3 = Color(0xFF52E58E).copy(alpha = 0.18f * boost)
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
                base = Color(0xFF050814),
                orb1 = Color(0xFF254EDB).copy(alpha = 0.38f * boost),
                orb2 = Color(0xFF574AE8).copy(alpha = 0.30f * boost),
                orb3 = Color(0xFF149188).copy(alpha = 0.22f * boost)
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
            Image(
                bitmap = customBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            val scrimColor = if (visual.isDark) {
                Color(0xFF060912).copy(alpha = (0.30f + visual.customBackgroundDim * 0.62f).coerceIn(0.22f, 0.85f))
            } else {
                Color(0xFFF6F8FC).copy(alpha = (0.20f + visual.customBackgroundDim * 0.62f).coerceIn(0.16f, 0.80f))
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrimColor)
            )
        } else if (visual.backgroundPreset != BackgroundPreset.MINIMAL) {
            // Pure cached radial gradients without expensive full-screen RenderEffect blur for 60/120fps scrolling
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val c1 = Offset(w * 0.16f, h * 0.14f)
                        val r1 = w * 0.88f
                        val b1 = if (palette.orb1 != Color.Transparent) {
                            Brush.radialGradient(
                                colors = listOf(palette.orb1, palette.orb1.copy(alpha = palette.orb1.alpha * 0.35f), Color.Transparent),
                                center = c1,
                                radius = r1
                            )
                        } else null

                        val c2 = Offset(w * 0.86f, h * 0.36f)
                        val r2 = w * 0.78f
                        val b2 = if (palette.orb2 != Color.Transparent) {
                            Brush.radialGradient(
                                colors = listOf(palette.orb2, palette.orb2.copy(alpha = palette.orb2.alpha * 0.35f), Color.Transparent),
                                center = c2,
                                radius = r2
                            )
                        } else null

                        val c3 = Offset(w * 0.28f, h * 0.82f)
                        val r3 = w * 0.84f
                        val b3 = if (palette.orb3 != Color.Transparent) {
                            Brush.radialGradient(
                                colors = listOf(palette.orb3, palette.orb3.copy(alpha = palette.orb3.alpha * 0.35f), Color.Transparent),
                                center = c3,
                                radius = r3
                            )
                        } else null

                        onDrawBehind {
                            if (b1 != null) drawCircle(brush = b1, radius = r1, center = c1)
                            if (b2 != null) drawCircle(brush = b2, radius = r2, center = c2)
                            if (b3 != null) drawCircle(brush = b3, radius = r3, center = c3)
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
    val surfaceToken = MaterialTheme.colorScheme.surface
    val primaryToken = MaterialTheme.colorScheme.primary
    val outlineToken = MaterialTheme.colorScheme.outline

    val glassAlpha = if (isDark) lerp(0.76f, 0.44f, intensity) else lerp(0.80f, 0.48f, intensity)

    val containerColor = remember(isGlass, isDark, glassAlpha, surfaceToken) {
        when {
            isGlass && isDark -> surfaceToken.copy(alpha = glassAlpha)
            isGlass && !isDark -> Color.White.copy(alpha = glassAlpha)
            else -> surfaceToken
        }
    }

    val borderStroke = remember(isGlass, isDark, intensity, highlightAccent, primaryToken, outlineToken) {
        when {
            highlightAccent != null && isGlass -> BorderStroke(
                width = 1.25.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        highlightAccent.copy(alpha = lerp(0.48f, 0.82f, intensity)),
                        if (isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.80f),
                        highlightAccent.copy(alpha = 0.34f)
                    )
                )
            )
            highlightAccent != null -> BorderStroke(
                width = 1.2.dp,
                color = highlightAccent.copy(alpha = 0.48f)
            )
            isGlass && isDark -> BorderStroke(
                width = 1.1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = lerp(0.22f, 0.40f, intensity)),
                        primaryToken.copy(alpha = lerp(0.14f, 0.26f, intensity)),
                        Color.White.copy(alpha = 0.06f)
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
                color = outlineToken.copy(alpha = if (isDark) 0.72f else 0.55f)
            )
        }
    }

    val glassLayerModifier = if (isGlass) {
        Modifier.drawWithCache {
            val topHighlight = if (isDark) {
                Color.White.copy(alpha = lerp(0.08f, 0.18f, intensity))
            } else {
                Color.White.copy(alpha = lerp(0.20f, 0.48f, intensity))
            }
            val midSheen = if (isDark) {
                primaryToken.copy(alpha = 0.03f)
            } else {
                Color.White.copy(alpha = lerp(0.04f, 0.12f, intensity))
            }
            val bottomFrost = if (isDark) {
                primaryToken.copy(alpha = lerp(0.04f, 0.11f, intensity))
            } else {
                Color(0xFFD6E4FF).copy(alpha = lerp(0.06f, 0.20f, intensity))
            }
            val sheenBrush = Brush.verticalGradient(
                colors = listOf(topHighlight, midSheen, bottomFrost)
            )
            val accentWash = highlightAccent?.copy(alpha = if (isDark) 0.09f else 0.05f)
            val hairlineAlpha = if (isDark) lerp(0.18f, 0.34f, intensity) else lerp(0.35f, 0.78f, intensity)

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
    val surfaceToken = MaterialTheme.colorScheme.surface
    val primaryToken = MaterialTheme.colorScheme.primary
    val dockAlpha = if (isDark) lerp(0.86f, 0.62f, intensity) else lerp(0.86f, 0.62f, intensity)
    val container = remember(isDark, dockAlpha, surfaceToken) {
        if (isDark) surfaceToken.copy(alpha = dockAlpha) else Color.White.copy(alpha = dockAlpha)
    }
    val border = remember(isDark, intensity, primaryToken) {
        if (isDark) {
            BorderStroke(
                1.15.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = lerp(0.24f, 0.42f, intensity)),
                        primaryToken.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.08f)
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
                        listOf(
                            Color.White.copy(alpha = lerp(0.08f, 0.16f, intensity)),
                            primaryToken.copy(alpha = 0.04f)
                        )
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
            MaterialTheme.colorScheme.surface.copy(alpha = lerp(0.86f, 0.62f, intensity))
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
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = lerp(0.76f, 0.48f, intensity))
    } else {
        Color.White.copy(alpha = lerp(0.76f, 0.50f, intensity))
    }
    val selectedBg = if (visual.isDark) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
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
        selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        visual.isDark -> Color.White.copy(alpha = 0.24f)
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
        visual.uiStyle == UiStyle.GLASS && visual.isDark -> MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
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
        var anchorIndex = listState.firstVisibleItemIndex
        var anchorOffset = listState.firstVisibleItemScrollOffset
        var lastEmitted: Boolean? = null
        fun emitIfChanged(next: Boolean) {
            if (lastEmitted != next) {
                lastEmitted = next
                onCollapseChange(next)
            }
        }
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (index, offset) ->
                if (index == 0 && offset <= 24) {
                    emitIfChanged(false)
                    anchorIndex = index
                    anchorOffset = offset
                } else {
                    val scrolledDown = index > anchorIndex || (index == anchorIndex && offset - anchorOffset > 20)
                    val scrolledUp = index < anchorIndex || (index == anchorIndex && anchorOffset - offset > 20)
                    when {
                        scrolledDown -> {
                            emitIfChanged(true)
                            anchorIndex = index
                            anchorOffset = offset
                        }
                        scrolledUp -> {
                            emitIfChanged(false)
                            anchorIndex = index
                            anchorOffset = offset
                        }
                    }
                }
            }
    }
}

