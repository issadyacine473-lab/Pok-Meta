package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
 * Clean warm editorial Beige (light) / Soft Slate-Plum (dark) canvas with ultra-subtle
 * electric-green & mauve editorial atmospheric wash.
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
            .background(colors.canvasBg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.mauve.copy(alpha = if (colors.isDark) 0.10f else 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.05f),
                    radius = size.width * 0.85f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.electricGreenVivid.copy(alpha = if (colors.isDark) 0.07f else 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.10f, size.height * 0.18f),
                    radius = size.width * 0.72f
                )
            )
        }
        content()
    }
}

/**
 * Minimalist geometric PokéMeta emblem (Electric Green top arc + Mauve bottom arc).
 */
@Composable
fun PokeMetaLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    val colors = PokeMetaTheme.colors
    Canvas(modifier = modifier.size(size)) {
        val d = this.size.minDimension
        val stroke = d * 0.14f
        val pad = stroke / 2f
        val arcSize = Size(d - stroke, d - stroke)
        // Top arc — Electric Green
        drawArc(
            color = colors.electricGreen,
            startAngle = 192f,
            sweepAngle = 156f,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        // Bottom arc — Mauve
        drawArc(
            color = colors.mauve,
            startAngle = 12f,
            sweepAngle = 156f,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        // Minimal central core
        drawCircle(
            color = colors.mauve,
            radius = d * 0.14f,
            center = Offset(d / 2f, d / 2f)
        )
    }
}

/**
 * Soft Bento surface (rounded-3xl, diffused shadow, zero wireframe clutter).
 */
@Composable
fun PokeMetaBentoCard(
    modifier: Modifier = Modifier,
    containerColor: Color = PokeMetaTheme.colors.surfaceCard,
    shape: Shape = BentoCardShape,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = PokeMetaTheme.colors
    Surface(
        modifier = modifier.shadow(
            elevation = if (colors.isDark) 2.dp else 6.dp,
            shape = shape,
            ambientColor = Color(0xFF17161D).copy(alpha = 0.08f),
            spotColor = Color(0xFF17161D).copy(alpha = 0.06f)
        ),
        shape = shape,
        color = containerColor
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Reliable Pokémon sprite renderer with soft ground shadow, optional subtle Pokéball watermark,
 * cascading fallback URLs across Artwork / HOME 3D / HD-2D, Shiny star, and floating item pill.
 */
@Composable
fun PokemonSprite(
    pokemonId: Int,
    contentDescription: String,
    primaryType: PokemonType,
    spriteMode: SpriteMode,
    shiny: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    heldItem: String? = null,
    showWatermark: Boolean = false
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
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Ultra-soft type-tinted halo behind the sprite (airy, never neon)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryType.color.copy(alpha = if (colors.isDark) 0.22f else 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(this.size.width * 0.5f, this.size.height * 0.48f),
                    radius = this.size.minDimension * 0.52f
                )
            )

            // Discreet minimalist Pokéball watermark (6-8% opacity)
            if (showWatermark) {
                val wmColor = primaryType.color.copy(alpha = if (colors.isDark) 0.12f else 0.09f)
                val r = this.size.minDimension * 0.42f
                val c = Offset(this.size.width * 0.52f, this.size.height * 0.46f)
                val sw = r * 0.14f
                drawCircle(color = wmColor, radius = r, center = c, style = Stroke(sw))
                drawLine(wmColor, Offset(c.x - r, c.y), Offset(c.x - r * 0.3f, c.y), strokeWidth = sw)
                drawLine(wmColor, Offset(c.x + r * 0.3f, c.y), Offset(c.x + r, c.y), strokeWidth = sw)
                drawCircle(color = wmColor, radius = r * 0.28f, center = c, style = Stroke(sw))
            }

            // Realistic soft elliptical ground shadow
            drawOval(
                color = Color(0xFF1A1625).copy(alpha = if (colors.isDark) 0.36f else 0.13f),
                topLeft = Offset(this.size.width * 0.20f, this.size.height * 0.83f),
                size = Size(this.size.width * 0.60f, this.size.height * 0.12f)
            )
        }

        if (currentUrl != null) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(currentUrl)
                    .crossfade(160)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                filterQuality = if (spriteMode == SpriteMode.HD_2D) FilterQuality.None else FilterQuality.High,
                modifier = Modifier
                    .fillMaxSize(0.92f)
                    .padding(bottom = 3.dp),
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
                            tint = primaryType.color.copy(alpha = 0.28f),
                            modifier = Modifier.size(size * 0.42f)
                        )
                    }
                },
                error = {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CatchingPokemon,
                            contentDescription = contentDescription,
                            tint = primaryType.color.copy(alpha = 0.65f),
                            modifier = Modifier.size(size * 0.46f)
                        )
                    }
                }
            )
        } else {
            Icon(
                imageVector = Icons.Default.CatchingPokemon,
                contentDescription = contentDescription,
                tint = primaryType.color,
                modifier = Modifier.size(size * 0.46f)
            )
        }

        if (shiny) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(20.dp),
                shape = CircleShape,
                color = colors.mauveSoft
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Chromatique",
                        tint = colors.mauve,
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
                    .size(26.dp)
                    .shadow(3.dp, CircleShape),
                shape = CircleShape,
                color = colors.surfaceCard
            ) {
                Box(contentAlignment = Alignment.Center) {
                    SubcomposeAsyncImage(
                        model = itemUrl,
                        contentDescription = heldItem,
                        modifier = Modifier.size(20.dp),
                        filterQuality = FilterQuality.None
                    )
                }
            }
        }
    }
}

/**
 * Soft solid pastel type pill (zero wireframe outline).
 */
@Composable
fun TypeBadge(
    type: PokemonType,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val isDark = PokeMetaTheme.colors.isDark
    val pillBg = type.color.copy(alpha = if (isDark) 0.24f else 0.16f)
    val labelColor = if (isDark) type.color.copy(alpha = 0.95f) else Color(0xFF1F1C26)

    Surface(
        modifier = modifier,
        shape = PillShape,
        color = pillBg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 7.dp else 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(type.color)
            )
            Text(
                text = if (compact) type.shortFr else type.nameFr,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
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
 * Clean solid pastel legality badge (Mauve for Restricted, Electric Green for Legal, Rose for Banned).
 */
@Composable
fun LegalityBadge(
    status: LegalityStatus,
    restrictedCounter: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = PokeMetaTheme.colors
    val (bg, fg) = when (status) {
        LegalityStatus.LEGAL -> colors.legalSoft to colors.electricGreenOnSoft
        LegalityStatus.RESTRICTED -> colors.mauveSoft to colors.mauveOnSoft
        LegalityStatus.BANNED -> colors.criticalSoft to colors.critical
        LegalityStatus.OUT_OF_FORMAT -> colors.watchSoft to colors.watch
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
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

/**
 * Smooth editorial pill progress gauge (replacing retro segmented bars).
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
    val animatedRatio by animateFloatAsState(
        targetValue = (value.toFloat() / maxValue.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "pokeMetaGauge"
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$value/$maxValue",
                style = MonoStatStyle,
                color = colors.textPrimary
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(PillShape)
                .background(colors.surfaceMuted)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedRatio)
                    .clip(PillShape)
                    .background(accentColor)
            )
        }
    }
}

/**
 * Editorial Mauve & Electric Green Radar Chart matching PokéMeta's signature palette.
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
            .height(216.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(164.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * 0.44f
            val n = axes.size

            // Concentric soft pentagons
            for (ring in 1..4) {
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

            // Spokes
            for (i in 0 until n) {
                val angle = (-PI / 2.0 + 2.0 * PI * i / n).toFloat()
                val end = Offset(center.x + radius * cos(angle), center.y + radius * sin(angle))
                drawLine(colors.hairline, center, end, strokeWidth = 1.dp.toPx())
            }

            // Data polygon (Mauve fill + Electric Green / Mauve gradient stroke)
            val dataPath = Path()
            val vertices = mutableListOf<Offset>()
            axes.forEachIndexed { i, (_, score) ->
                val ratio = (score / 100f).coerceIn(0.08f, 1f)
                val angle = (-PI / 2.0 + 2.0 * PI * i / n).toFloat()
                val pt = Offset(center.x + radius * ratio * cos(angle), center.y + radius * ratio * sin(angle))
                vertices.add(pt)
                if (i == 0) dataPath.moveTo(pt.x, pt.y) else dataPath.lineTo(pt.x, pt.y)
            }
            dataPath.close()
            drawPath(
                path = dataPath,
                brush = Brush.linearGradient(
                    listOf(
                        colors.mauve.copy(alpha = 0.28f),
                        colors.electricGreen.copy(alpha = 0.22f)
                    )
                )
            )
            drawPath(
                path = dataPath,
                brush = Brush.linearGradient(listOf(colors.mauve, colors.electricGreen)),
                style = Stroke(width = 2.5.dp.toPx())
            )

            vertices.forEachIndexed { idx, v ->
                val dotColor = if (idx % 2 == 0) colors.electricGreen else colors.mauve
                drawCircle(color = colors.surfaceCard, radius = 4.5.dp.toPx(), center = v)
                drawCircle(color = dotColor, radius = 2.8.dp.toPx(), center = v)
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
            Column(
                modifier = Modifier
                    .align(placements[idx])
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
                Text(
                    text = "$score",
                    style = MonoStatStyle.copy(fontSize = 12.sp),
                    color = if (idx % 2 == 0) colors.electricGreen else colors.mauve
                )
            }
        }
    }
}
