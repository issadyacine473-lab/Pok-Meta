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
import androidx.compose.ui.composed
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
 * Tactile spring-scale micro-interaction for premium interactive surfaces.
 */
fun Modifier.bounceClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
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
            onClick = onClick
        )
}

/**
 * Textured Esports & Pokémon Stadium Backdrop:
 * Subtle emerald-teal & cosmic-violet atmospheric spotlights layered over a
 * geometric tactical dot-matrix and oversized faint Pokéball stadium arcs.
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
            .background(
                Brush.verticalGradient(
                    listOf(
                        colors.canvasBg,
                        colors.canvasBgSecondary,
                        colors.canvasBg
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. Rich Emerald top-left stadium spotlight
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.electricGreenVivid.copy(alpha = if (colors.isDark) 0.16f else 0.15f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.12f, h * 0.04f),
                    radius = w * 0.85f
                )
            )

            // 2. Cosmic Violet top-right AI aura
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.mauve.copy(alpha = if (colors.isDark) 0.18f else 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.92f, h * 0.12f),
                    radius = w * 0.78f
                )
            )

            // 3. Lower subtle emerald rim glow
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.electricGreen.copy(alpha = if (colors.isDark) 0.09f else 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.75f, h * 0.88f),
                    radius = w * 0.90f
                )
            )

            // 4. Subtle geometric tactical dot grid
            val dotStep = 28.dp.toPx()
            val dotColor = if (colors.isDark) {
                Color(0xFFFFFFFF).copy(alpha = 0.045f)
            } else {
                Color(0xFF065F46).copy(alpha = 0.055f)
            }
            val dotR = 1.1.dp.toPx()
            var y = dotStep * 0.5f
            while (y < h) {
                var x = dotStep * 0.5f
                while (x < w) {
                    drawCircle(color = dotColor, radius = dotR, center = Offset(x, y))
                    x += dotStep
                }
                y += dotStep
            }

            // 5. Large architectural Pokéball stadium arc watermark in top-right
            val arcCenter = Offset(w * 0.94f, h * 0.09f)
            val arcRadius = w * 0.38f
            val arcColor = if (colors.isDark) {
                colors.electricGreenVivid.copy(alpha = 0.05f)
            } else {
                colors.electricGreenDeep.copy(alpha = 0.055f)
            }
            drawCircle(
                color = arcColor,
                radius = arcRadius,
                center = arcCenter,
                style = Stroke(width = 16.dp.toPx())
            )
            drawCircle(
                color = arcColor,
                radius = arcRadius * 0.30f,
                center = arcCenter,
                style = Stroke(width = 10.dp.toPx())
            )
            drawLine(
                color = arcColor,
                start = Offset(arcCenter.x - arcRadius, arcCenter.y),
                end = Offset(arcCenter.x - arcRadius * 0.32f, arcCenter.y),
                strokeWidth = 10.dp.toPx()
            )
        }
        content()
    }
}

/**
 * Signature PokéMeta Pro Emblem: glowing Emerald top arc + Cosmic Violet bottom arc + luminous core.
 */
@Composable
fun PokeMetaLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    val colors = PokeMetaTheme.colors
    Canvas(modifier = modifier.size(size)) {
        val d = this.size.minDimension
        val center = Offset(d / 2f, d / 2f)
        // Subtle ambient halo
        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    colors.electricGreenVivid.copy(alpha = 0.32f),
                    Color.Transparent
                ),
                center = center,
                radius = d * 0.58f
            )
        )
        val stroke = d * 0.14f
        val pad = stroke / 2f + d * 0.04f
        val arcSize = Size(d - pad * 2f, d - pad * 2f)
        // Top arc — Signature Emerald gradient
        drawArc(
            brush = Brush.linearGradient(listOf(colors.electricGreenVivid, colors.electricGreen)),
            startAngle = 190f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        // Bottom arc — Futuristic Violet gradient
        drawArc(
            brush = Brush.linearGradient(listOf(colors.mauveVivid, colors.mauve)),
            startAngle = 10f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        // Glowing central tactical core
        drawCircle(
            color = colors.surfaceCard,
            radius = d * 0.19f,
            center = center
        )
        drawCircle(
            brush = Brush.linearGradient(listOf(colors.electricGreenVivid, colors.mauveVivid)),
            radius = d * 0.13f,
            center = center
        )
    }
}

/**
 * Elevated Bento Pro Surface with subtle hairline border, crisp depth shadow, and optional accent rim.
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
        modifier = modifier.shadow(
            elevation = if (colors.isDark) 6.dp else 10.dp,
            shape = shape,
            ambientColor = if (colors.isDark) Color.Black.copy(alpha = 0.55f) else Color(0xFF0A2E22).copy(alpha = 0.12f),
            spotColor = if (colors.isDark) Color.Black.copy(alpha = 0.50f) else Color(0xFF0A2E22).copy(alpha = 0.10f)
        ),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, resolvedBorder)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Futuristic Cosmic-Violet AI Container Card with subtle orbital/neural glow canvas.
 */
@Composable
fun PokeMetaAiSurfaceCard(
    modifier: Modifier = Modifier,
    shape: Shape = BentoCardShape,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = PokeMetaTheme.colors
    Surface(
        modifier = modifier.shadow(
            elevation = 14.dp,
            shape = shape,
            ambientColor = colors.mauve.copy(alpha = 0.35f),
            spotColor = colors.mauve.copy(alpha = 0.32f)
        ),
        shape = shape,
        color = colors.aiSurfaceStart,
        border = BorderStroke(1.2.dp, colors.aiBorder)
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
            Canvas(modifier = Modifier.matchParentSize()) {
                // Luminous violet energy halo
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            Color(0xFFC084FC).copy(alpha = 0.28f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.18f),
                        radius = size.width * 0.55f
                    )
                )
                // Futuristic emerald counter-glint
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            Color(0xFF00E082).copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.92f),
                        radius = size.width * 0.48f
                    )
                )
                // Subtle orbital neural rings
                val ringCenter = Offset(size.width * 0.90f, size.height * 0.18f)
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.minDimension * 0.42f,
                    center = ringCenter,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = size.minDimension * 0.68f,
                    center = ringCenter,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content
            )
        }
    }
}

/**
 * High-impact Pokémon sprite renderer with luminous elemental aura, ground contact shadow,
 * optional Pokéball watermark, cascading fallback URLs (Artwork / HOME 3D / HD-2D),
 * Shiny star badge, and crisp floating held-item emblem.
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
    onVibrantBackground: Boolean = false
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
            // Luminous glow behind sprite
            val haloColor = if (onVibrantBackground) Color.White else primaryType.color
            val haloAlpha = when {
                onVibrantBackground -> 0.32f
                colors.isDark -> 0.30f
                else -> 0.22f
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        haloColor.copy(alpha = haloAlpha),
                        Color.Transparent
                    ),
                    center = Offset(this.size.width * 0.5f, this.size.height * 0.46f),
                    radius = this.size.minDimension * 0.56f
                )
            )

            // Crisp architectural Pokéball watermark
            if (showWatermark) {
                val wmColor = if (onVibrantBackground) {
                    Color.White.copy(alpha = 0.16f)
                } else {
                    primaryType.color.copy(alpha = if (colors.isDark) 0.15f else 0.11f)
                }
                val r = this.size.minDimension * 0.44f
                val c = Offset(this.size.width * 0.50f, this.size.height * 0.46f)
                val sw = r * 0.13f
                drawCircle(color = wmColor, radius = r, center = c, style = Stroke(sw))
                drawLine(wmColor, Offset(c.x - r, c.y), Offset(c.x - r * 0.3f, c.y), strokeWidth = sw)
                drawLine(wmColor, Offset(c.x + r * 0.3f, c.y), Offset(c.x + r, c.y), strokeWidth = sw)
                drawCircle(color = wmColor, radius = r * 0.28f, center = c, style = Stroke(sw))
            }

            // Grounded contact shadow ellipse
            drawOval(
                color = Color(0xFF060B0F).copy(
                    alpha = when {
                        onVibrantBackground -> 0.26f
                        colors.isDark -> 0.44f
                        else -> 0.16f
                    }
                ),
                topLeft = Offset(this.size.width * 0.18f, this.size.height * 0.84f),
                size = Size(this.size.width * 0.64f, this.size.height * 0.11f)
            )
        }

        if (currentUrl != null) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(currentUrl)
                    .crossfade(180)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                filterQuality = if (spriteMode == SpriteMode.HD_2D) FilterQuality.None else FilterQuality.High,
                modifier = Modifier
                    .fillMaxSize(0.95f)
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
                            tint = if (onVibrantBackground) Color.White.copy(alpha = 0.45f) else primaryType.color.copy(alpha = 0.35f),
                            modifier = Modifier.size(size * 0.42f)
                        )
                    }
                },
                error = {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CatchingPokemon,
                            contentDescription = contentDescription,
                            tint = if (onVibrantBackground) Color.White.copy(alpha = 0.8f) else primaryType.color.copy(alpha = 0.75f),
                            modifier = Modifier.size(size * 0.46f)
                        )
                    }
                }
            )
        } else {
            Icon(
                imageVector = Icons.Default.CatchingPokemon,
                contentDescription = contentDescription,
                tint = if (onVibrantBackground) Color.White else primaryType.color,
                modifier = Modifier.size(size * 0.46f)
            )
        }

        if (shiny) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(22.dp)
                    .shadow(4.dp, CircleShape),
                shape = CircleShape,
                color = colors.mauve
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Chromatique",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        val itemUrl = remember(heldItem) { heldItem?.let { SpriteResolver.resolveItemUrl(it) } }
        if (itemUrl != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(28.dp)
                    .shadow(5.dp, CircleShape),
                shape = CircleShape,
                color = colors.surfaceCard,
                border = BorderStroke(1.5.dp, primaryType.color.copy(alpha = 0.65f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    SubcomposeAsyncImage(
                        model = itemUrl,
                        contentDescription = heldItem,
                        modifier = Modifier.size(21.dp),
                        filterQuality = FilterQuality.None
                    )
                }
            }
        }
    }
}

/**
 * High-contrast Official Pokémon Type Badge with crisp real vector type emblem.
 * Supports `onVibrantSurface` (sleek dark translucent glass pill on elemental hero headers).
 */
@Composable
fun TypeBadge(
    type: PokemonType,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onVibrantSurface: Boolean = false
) {
    val isDark = PokeMetaTheme.colors.isDark
    val pillBg = when {
        onVibrantSurface -> Color(0xFF0B1117).copy(alpha = 0.42f)
        isDark -> type.color.copy(alpha = 0.28f)
        else -> type.color.copy(alpha = 0.16f)
    }
    val borderCol = when {
        onVibrantSurface -> Color.White.copy(alpha = 0.30f)
        else -> type.color.copy(alpha = if (isDark) 0.50f else 0.36f)
    }
    val labelColor = when {
        onVibrantSurface -> Color.White
        isDark -> type.color.lighten(0.32f)
        else -> Color(0xFF0E171D)
    }

    Surface(
        modifier = modifier,
        shape = PillShape,
        color = pillBg,
        border = BorderStroke(0.9.dp, borderCol)
    ) {
        Row(
            modifier = Modifier.padding(
                start = if (compact) 4.dp else 5.dp,
                end = if (compact) 7.dp else 10.dp,
                top = 3.dp,
                bottom = 3.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp)
        ) {
            PokemonTypeLogo(
                type = type,
                size = if (compact) 15.dp else 18.dp,
                withBadgeCircle = true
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
 * Crisp esports legality pill badge.
 */
@Composable
fun LegalityBadge(
    status: LegalityStatus,
    restrictedCounter: String? = null,
    modifier: Modifier = Modifier,
    onVibrantSurface: Boolean = false
) {
    val colors = PokeMetaTheme.colors
    val (bg, fg, border) = when {
        onVibrantSurface -> when (status) {
            LegalityStatus.LEGAL -> Triple(Color(0xFF022C22).copy(alpha = 0.72f), Color(0xFF6EE7B7), Color(0xFF34D399).copy(alpha = 0.55f))
            LegalityStatus.RESTRICTED -> Triple(Color(0xFF2E1065).copy(alpha = 0.78f), Color(0xFFE9D5FF), Color(0xFFC084FC).copy(alpha = 0.55f))
            LegalityStatus.BANNED -> Triple(Color(0xFF4C0519).copy(alpha = 0.82f), Color(0xFFFDA4AF), Color(0xFFFB7185).copy(alpha = 0.65f))
            else -> Triple(Color(0xFF451A03).copy(alpha = 0.80f), Color(0xFFFDE68A), Color(0xFFFBBF24).copy(alpha = 0.60f))
        }
        else -> when (status) {
            LegalityStatus.LEGAL -> Triple(colors.legalSoft, colors.electricGreenOnSoft, colors.legal.copy(alpha = 0.35f))
            LegalityStatus.RESTRICTED -> Triple(colors.mauveSoft, colors.mauveOnSoft, colors.mauve.copy(alpha = 0.38f))
            LegalityStatus.BANNED -> Triple(colors.criticalSoft, colors.critical, colors.critical.copy(alpha = 0.40f))
            else -> Triple(colors.watchSoft, colors.watch, colors.watch.copy(alpha = 0.40f))
        }
    }
    val text = if (status == LegalityStatus.RESTRICTED && restrictedCounter != null) {
        "Restreint $restrictedCounter"
    } else status.labelFr

    Surface(
        modifier = modifier,
        shape = PillShape,
        color = bg,
        border = BorderStroke(0.9.dp, border)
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
 * Expressive Esports Gradient Progress Gauge with spring animation, luminous end highlight,
 * and bold monospace score pill.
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
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "pokeMetaProGauge"
    )
    val endColor = accentColor.lighten(0.24f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = PillShape,
                color = accentColor.copy(alpha = if (colors.isDark) 0.22f else 0.14f)
            ) {
                Text(
                    text = "$value/$maxValue",
                    style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                    color = if (colors.isDark) endColor else accentColor.darken(0.22f),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(PillShape)
                .background(colors.surfaceMuted)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedRatio.coerceAtLeast(0.03f))
                    .clip(PillShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(accentColor.darken(0.10f), accentColor, endColor)
                        )
                    )
            )
        }
    }
}

/**
 * High-contrast Esports Tactical Radar Chart with luminous Emerald-to-Violet gradient polygon,
 * shaded concentric spider rings, glowing vertex orbs, and distinct floating score pills.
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
            .height(232.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(174.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * 0.45f
            val n = axes.size

            // Shaded concentric radar webs (outer to inner)
            for (ring in 4 downTo 1) {
                val r = radius * (ring / 4f)
                val ringPath = Path()
                for (i in 0 until n) {
                    val angle = (-PI / 2.0 + 2.0 * PI * i / n).toFloat()
                    val pt = Offset(center.x + r * cos(angle), center.y + r * sin(angle))
                    if (i == 0) ringPath.moveTo(pt.x, pt.y) else ringPath.lineTo(pt.x, pt.y)
                }
                ringPath.close()
                if (ring % 2 == 0) {
                    drawPath(
                        ringPath,
                        color = colors.electricGreen.copy(alpha = if (colors.isDark) 0.05f else 0.045f)
                    )
                }
                drawPath(ringPath, color = colors.hairline, style = Stroke(1.1.dp.toPx()))
            }

            // Tactical spokes
            for (i in 0 until n) {
                val angle = (-PI / 2.0 + 2.0 * PI * i / n).toFloat()
                val end = Offset(center.x + radius * cos(angle), center.y + radius * sin(angle))
                drawLine(colors.hairline, center, end, strokeWidth = 1.dp.toPx())
            }

            // Luminous Data Polygon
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
                brush = Brush.linearGradient(
                    listOf(
                        colors.electricGreenVivid.copy(alpha = if (colors.isDark) 0.36f else 0.30f),
                        colors.mauveVivid.copy(alpha = if (colors.isDark) 0.34f else 0.28f)
                    )
                )
            )
            // Outer glow stroke
            drawPath(
                path = dataPath,
                brush = Brush.linearGradient(listOf(colors.electricGreenVivid, colors.mauveVivid)),
                style = Stroke(width = 6.dp.toPx(), join = StrokeJoin.Round),
                alpha = 0.22f
            )
            // Crisp neon core stroke
            drawPath(
                path = dataPath,
                brush = Brush.linearGradient(listOf(colors.electricGreen, colors.mauve)),
                style = Stroke(width = 2.6.dp.toPx(), join = StrokeJoin.Round)
            )

            vertices.forEachIndexed { idx, v ->
                val dotColor = if (idx % 2 == 0) colors.electricGreen else colors.mauve
                drawCircle(color = dotColor.copy(alpha = 0.28f), radius = 7.dp.toPx(), center = v)
                drawCircle(color = colors.surfaceCard, radius = 4.8.dp.toPx(), center = v)
                drawCircle(color = dotColor, radius = 3.dp.toPx(), center = v)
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
            val accent = if (idx % 2 == 0) colors.electricGreen else colors.mauve
            Surface(
                modifier = Modifier
                    .align(placements[idx])
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                shape = SoftChipShape,
                color = colors.surfaceElevated.copy(alpha = 0.94f),
                border = BorderStroke(0.8.dp, accent.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = colors.textSecondary
                    )
                    Text(
                        text = "$score",
                        style = MonoStatStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.ExtraBold),
                        color = accent
                    )
                }
            }
        }
    }
}
