package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.engine.LegalityStatus
import com.example.model.PokemonType
import com.example.model.SpriteMode
import com.example.ui.theme.*
import com.example.utils.SpriteResolver
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tactile iOS/Uber spring press feedback with optional subtle haptic tick.
 */
fun Modifier.bounceClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    haptic: Boolean = false,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val display = LocalDisplay.current
    val hapticFeedback = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && display.animations) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = 540f
        ),
        label = "bounceClickScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(),
            onClick = {
                if (haptic && display.haptics) {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
        )
}

/**
 * Clean Uber Base canvas — crisp solid background with zero background noise.
 */
@Composable
fun PokeMetaCanvasBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = PokeMetaTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvasBg),
        content = content
    )
}

/**
 * Signature Uber Eats 8.dp full-bleed section divider bar.
 */
@Composable
fun UberSectionDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .background(PokeMetaTheme.colors.canvasBgSecondary)
    )
}

/**
 * Authentic Uber Base Primary Button: solid Pitch Black (#000000 light / #FFFFFF dark),
 * 50.dp height, 10.dp crisp corners, zero elevation.
 */
@Composable
fun UberPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    height: Dp = 50.dp
) {
    val colors = PokeMetaTheme.colors
    androidx.compose.material3.Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = height),
        shape = UberButtonShape,
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = colors.buttonPrimaryBg,
            contentColor = colors.buttonPrimaryFg,
            disabledContainerColor = colors.surfaceMuted,
            disabledContentColor = colors.textMuted
        ),
        elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(0.dp, 0.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Authentic Uber Base Secondary Button: solid #EEEEEE (#262626 dark), crisp black/white text, zero border.
 */
@Composable
fun UberSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    height: Dp = 46.dp
) {
    val colors = PokeMetaTheme.colors
    androidx.compose.material3.Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = height),
        shape = UberButtonShape,
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = colors.surfaceMuted,
            contentColor = colors.textPrimary,
            disabledContainerColor = colors.surfaceSubtle,
            disabledContentColor = colors.textMuted
        ),
        elevation = androidx.compose.material3.ButtonDefaults.buttonElevation(0.dp, 0.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Bold Uber section title row with optional right action label or badge.
 */
@Composable
fun UberSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = PokeMetaTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                letterSpacing = (-0.4).sp
            ),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/**
 * Clean PokéMeta emblem — crisp Emerald top arc + Violet bottom arc + solid center dot.
 */
@Composable
fun PokeMetaLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    val colors = PokeMetaTheme.colors
    Canvas(modifier = modifier.size(size)) {
        val d = this.size.minDimension
        val center = Offset(d / 2f, d / 2f)
        val stroke = d * 0.145f
        val pad = stroke / 2f + d * 0.04f
        val arcSize = Size(d - pad * 2f, d - pad * 2f)
        drawArc(
            color = colors.electricGreen,
            startAngle = 190f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawArc(
            color = colors.mauve,
            startAngle = 10f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawCircle(
            color = colors.textPrimary,
            radius = d * 0.14f,
            center = center
        )
    }
}

/**
 * Uber Base flat container card: crisp surface, clean 1.dp hairline border, zero fuzzy glow shadows.
 */
@Composable
fun PokeMetaBentoCard(
    modifier: Modifier = Modifier,
    containerColor: Color = PokeMetaTheme.colors.surfaceCard,
    shape: Shape = BentoCardShape,
    borderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = PokeMetaTheme.colors
    val resolvedBorder = borderColor ?: colors.hairline
    Surface(
        modifier = modifier,
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, resolvedBorder),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Sleek Uber-style dark promo/AI card (obsidian charcoal with subtle violet edge).
 */
@Composable
fun PokeMetaAiSurfaceCard(
    modifier: Modifier = Modifier,
    shape: Shape = BentoCardShape,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = PokeMetaTheme.colors
    Surface(
        modifier = modifier,
        shape = shape,
        color = colors.aiSurfaceStart,
        border = BorderStroke(1.dp, colors.aiBorder),
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            colors.aiSurfaceStart,
                            colors.aiSurfaceMid,
                            colors.aiSurfaceEnd
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

/**
 * Clean studio-grade Pokémon sprite renderer with cascading fallback URLs,
 * subtle ground shadow, optional shiny badge, and crisp held-item emblem.
 */
@Composable
fun PokemonSprite(
    pokemonId: Int,
    contentDescription: String,
    primaryType: PokemonType,
    spriteMode: SpriteMode,
    shiny: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    heldItem: String? = null,
    showWatermark: Boolean = false,
    onVibrantBackground: Boolean = false,
    clean: Boolean = false
) {
    val colors = PokeMetaTheme.colors
    val urls = remember(pokemonId, spriteMode, shiny) {
        SpriteResolver.resolvePokemonUrls(pokemonId, spriteMode, shiny)
    }
    var urlIndex by remember(pokemonId, spriteMode, shiny) { mutableIntStateOf(0) }
    val currentUrl = urls.getOrNull(urlIndex)
    val context = LocalContext.current

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Subtle contact shadow only — clean studio product photography look
        if (!clean) Canvas(modifier = Modifier.fillMaxSize()) {
            drawOval(
                color = Color.Black.copy(alpha = if (colors.isDark) 0.36f else 0.08f),
                topLeft = Offset(this.size.width * 0.22f, this.size.height * 0.86f),
                size = Size(this.size.width * 0.56f, this.size.height * 0.09f)
            )
        }

        if (currentUrl != null) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(currentUrl)
                    .crossfade(if (LocalDisplay.current.animations) 180 else 0)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                filterQuality = if (spriteMode == SpriteMode.HD_2D) FilterQuality.None else FilterQuality.High,
                modifier = Modifier
                    .fillMaxSize(0.94f)
                    .padding(bottom = 2.dp),
                onError = {
                    if (urlIndex < urls.lastIndex) {
                        urlIndex++
                    }
                },
                loading = {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CatchingPokemon,
                            contentDescription = null,
                            tint = colors.textMuted.copy(alpha = 0.28f),
                            modifier = Modifier.size(size * 0.40f)
                        )
                    }
                },
                error = {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CatchingPokemon,
                            contentDescription = contentDescription,
                            tint = primaryType.color.copy(alpha = 0.70f),
                            modifier = Modifier.size(size * 0.44f)
                        )
                    }
                }
            )
        } else {
            Icon(
                imageVector = Icons.Default.CatchingPokemon,
                contentDescription = contentDescription,
                tint = primaryType.color,
                modifier = Modifier.size(size * 0.44f)
            )
        }

        if (shiny && !clean) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(20.dp),
                shape = CircleShape,
                color = colors.mauve
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Chromatique",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        val itemUrl = remember(heldItem) { heldItem?.let { SpriteResolver.resolveItemUrl(it) } }
        if (itemUrl != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(if (size <= 56.dp) 18.dp else 26.dp),
                shape = CircleShape,
                color = colors.surfaceCard,
                border = BorderStroke(1.dp, colors.hairline)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    SubcomposeAsyncImage(
                        model = itemUrl,
                        contentDescription = heldItem,
                        modifier = Modifier.size(if (size <= 56.dp) 14.dp else 19.dp),
                        filterQuality = FilterQuality.None,
                        error = { Icon(Icons.Outlined.Inventory2, heldItem, tint = colors.textSecondary) }
                    )
                }
            }
        }
    }
}

/**
 * Clean official Pokémon Type badge with crisp vector type emblem.
 */
@Composable
fun TypeBadge(
    type: PokemonType,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onVibrantSurface: Boolean = false
) {
    val colors = PokeMetaTheme.colors
    val pillBg = when {
        onVibrantSurface -> Color.Black.copy(alpha = 0.45f)
        colors.isDark -> type.color.copy(alpha = 0.22f)
        else -> type.color.copy(alpha = 0.12f)
    }
    val labelColor = when {
        onVibrantSurface -> Color.White
        colors.isDark -> type.color.lighten(0.32f)
        else -> colors.textPrimary
    }

    Surface(
        modifier = modifier,
        shape = PillShape,
        color = pillBg
    ) {
        Row(
            modifier = Modifier.padding(
                start = if (compact) 4.dp else 5.dp,
                end = if (compact) 7.dp else 9.dp,
                top = 3.dp,
                bottom = 3.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp)
        ) {
            PokemonTypeLogo(
                type = type,
                size = if (compact) 14.dp else 16.dp,
                withBadgeCircle = true
            )
            Text(
                text = if (compact) type.shortFr else type.nameFr,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (compact) 10.sp else 11.sp
                ),
                color = labelColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Clean Uber-style legality status tag.
 */
@Composable
fun LegalityBadge(
    status: LegalityStatus,
    restrictedCounter: String? = null,
    modifier: Modifier = Modifier,
    onVibrantSurface: Boolean = false
) {
    val colors = PokeMetaTheme.colors
    val (bg, fg) = when (status) {
        LegalityStatus.LEGAL -> colors.legalSoft to colors.electricGreenOnSoft
        LegalityStatus.RESTRICTED -> colors.mauveSoft to colors.mauveOnSoft
        LegalityStatus.BANNED -> colors.criticalSoft to colors.critical
        else -> colors.watchSoft to colors.watch
    }
    val text = if (status == LegalityStatus.RESTRICTED && restrictedCounter != null) {
        "Restreint $restrictedCounter"
    } else status.labelFr

    Surface(
        modifier = modifier,
        shape = PillShape,
        color = bg
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/**
 * Clean Uber Base flat linear progress gauge with tabular numeric readout.
 */
@Composable
fun PokeMetaStatGauge(
    label: String,
    value: Int,
    maxValue: Int = 100,
    accentColor: Color = PokeMetaTheme.colors.electricGreen,
    modifier: Modifier = Modifier
) {
    val colors = PokeMetaTheme.colors
    val target = (value.toFloat() / maxValue.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedRatio by animateFloatAsState(
        targetValue = target,
        animationSpec = androidx.compose.animation.core.tween(if (LocalDisplay.current.animations) 230 else 0),
        label = "uberStatGauge"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "$value/$maxValue",
                style = MonoStatStyle.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(PillShape)
                .background(colors.surfaceMuted)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedRatio.coerceAtLeast(0.02f))
                    .clip(PillShape)
                    .background(accentColor)
            )
        }
    }
}

/**
 * Clean editorial Radar Chart (Uber data-viz style: crisp lines, clean polygon, zero neon blur).
 */
@Composable
fun PokeMetaRadarChart(
    axes: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    if (axes.size < 3) return
    val colors = PokeMetaTheme.colors

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(166.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * 0.45f
            val n = axes.size

            for (ring in 4 downTo 1) {
                val r = radius * (ring / 4f)
                val ringPath = Path()
                for (i in 0 until n) {
                    val angle = (-PI / 2.0 + 2.0 * PI * i / n).toFloat()
                    val pt = Offset(center.x + r * cos(angle), center.y + r * sin(angle))
                    if (i == 0) ringPath.moveTo(pt.x, pt.y) else ringPath.lineTo(pt.x, pt.y)
                }
                ringPath.close()
                drawPath(ringPath, color = colors.hairline, style = Stroke(1.dp.toPx()))
            }

            for (i in 0 until n) {
                val angle = (-PI / 2.0 + 2.0 * PI * i / n).toFloat()
                val end = Offset(center.x + radius * cos(angle), center.y + radius * sin(angle))
                drawLine(colors.hairline, center, end, strokeWidth = 1.dp.toPx())
            }

            val dataPath = Path()
            val vertices = mutableListOf<Offset>()
            axes.forEachIndexed { i, (_, score) ->
                val ratio = (score / 100f).coerceIn(0.10f, 1f)
                val angle = (-PI / 2.0 + 2.0 * PI * i / n).toFloat()
                val pt = Offset(center.x + radius * ratio * cos(angle), center.y + radius * ratio * sin(angle))
                vertices.add(pt)
                if (i == 0) dataPath.moveTo(pt.x, pt.y) else dataPath.lineTo(pt.x, pt.y)
            }
            dataPath.close()
            drawPath(
                path = dataPath,
                color = colors.electricGreen.copy(alpha = if (colors.isDark) 0.24f else 0.16f)
            )
            drawPath(
                path = dataPath,
                color = colors.electricGreen,
                style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
            )

            vertices.forEach { v ->
                drawCircle(color = colors.surfaceCard, radius = 4.5.dp.toPx(), center = v)
                drawCircle(color = colors.electricGreen, radius = 2.8.dp.toPx(), center = v)
            }
        }

        val placements = listOf(
            Alignment.TopCenter,
            Alignment.CenterEnd,
            Alignment.BottomEnd,
            Alignment.BottomStart,
            Alignment.CenterStart
        )
        axes.take(5).forEachIndexed { idx, (label, score) ->
            Surface(
                modifier = Modifier
                    .align(placements[idx])
                    .padding(2.dp),
                shape = SoftChipShape,
                color = colors.surfaceSubtle
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = colors.textSecondary
                    )
                    Text(
                        text = "$score",
                        style = MonoStatStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                }
            }
        }
    }
}
