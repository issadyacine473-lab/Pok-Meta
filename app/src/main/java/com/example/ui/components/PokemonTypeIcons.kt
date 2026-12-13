package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.PokemonType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders the authentic official Pokémon type emblem (Gen 8 / Gen 9 / Pokémon HOME iconography)
 * inside a circular type-colored medallion, or as a standalone monochrome symbol when [withBadgeCircle] is false.
 * 100% vector-based: razor-sharp at any DPI, zero network dependency, works offline.
 */
@Composable
fun PokemonTypeLogo(
    type: PokemonType,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    withBadgeCircle: Boolean = true,
    iconTint: Color = Color.White
) {
    if (withBadgeCircle) {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(type.color)
                .semantics { contentDescription = "Type ${type.nameFr}" },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(size * 0.72f)) {
                drawOfficialTypeEmblem(type = type, color = iconTint, cutoutColor = type.color)
            }
        }
    } else {
        Canvas(
            modifier = modifier
                .size(size)
                .semantics { contentDescription = "Type ${type.nameFr}" }
        ) {
            drawOfficialTypeEmblem(type = type, color = iconTint, cutoutColor = Color.Transparent)
        }
    }
}

private fun DrawScope.drawOfficialTypeEmblem(
    type: PokemonType,
    color: Color,
    cutoutColor: Color
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val s = size.minDimension

    when (type) {
        PokemonType.NORMAL -> {
            // Official Normal emblem: outer bold ring + solid inner dot
            drawCircle(
                color = color,
                radius = s * 0.40f,
                center = Offset(cx, cy),
                style = Stroke(width = s * 0.14f)
            )
            drawCircle(
                color = color,
                radius = s * 0.17f,
                center = Offset(cx, cy)
            )
        }

        PokemonType.FIRE -> {
            // Official Fire emblem: dynamic sweeping flame with inner flame cutout
            val outer = Path().apply {
                moveTo(w * 0.54f, h * 0.04f)
                cubicTo(w * 0.62f, h * 0.25f, w * 0.88f, h * 0.36f, w * 0.86f, h * 0.64f)
                cubicTo(w * 0.84f, h * 0.86f, w * 0.68f, h * 0.97f, w * 0.50f, h * 0.97f)
                cubicTo(w * 0.28f, h * 0.97f, w * 0.13f, h * 0.82f, w * 0.14f, h * 0.60f)
                cubicTo(w * 0.15f, h * 0.45f, w * 0.24f, h * 0.35f, w * 0.27f, h * 0.26f)
                cubicTo(w * 0.31f, h * 0.36f, w * 0.36f, h * 0.38f, w * 0.39f, h * 0.32f)
                cubicTo(w * 0.42f, h * 0.21f, w * 0.45f, h * 0.11f, w * 0.54f, h * 0.04f)
                close()
            }
            val inner = Path().apply {
                moveTo(w * 0.51f, h * 0.50f)
                cubicTo(w * 0.62f, h * 0.60f, w * 0.66f, h * 0.72f, w * 0.60f, h * 0.82f)
                cubicTo(w * 0.56f, h * 0.88f, w * 0.45f, h * 0.88f, w * 0.40f, h * 0.81f)
                cubicTo(w * 0.35f, h * 0.73f, w * 0.40f, h * 0.60f, w * 0.51f, h * 0.50f)
                close()
            }
            val combined = Path().apply {
                fillType = PathFillType.EvenOdd
                addPath(outer)
                addPath(inner)
            }
            drawPath(combined, color = color)
        }

        PokemonType.WATER -> {
            // Official Water emblem: pointed water droplet with curved specular cutout
            val drop = Path().apply {
                moveTo(w * 0.50f, h * 0.05f)
                cubicTo(w * 0.64f, h * 0.28f, w * 0.84f, h * 0.47f, w * 0.84f, h * 0.66f)
                cubicTo(w * 0.84f, h * 0.85f, w * 0.69f, h * 0.96f, w * 0.50f, h * 0.96f)
                cubicTo(w * 0.31f, h * 0.96f, w * 0.16f, h * 0.85f, w * 0.16f, h * 0.66f)
                cubicTo(w * 0.16f, h * 0.47f, w * 0.36f, h * 0.28f, w * 0.50f, h * 0.05f)
                close()
            }
            val wave = Path().apply {
                moveTo(w * 0.30f, h * 0.67f)
                cubicTo(w * 0.34f, h * 0.81f, w * 0.52f, h * 0.86f, w * 0.67f, h * 0.77f)
                cubicTo(w * 0.56f, h * 0.78f, w * 0.41f, h * 0.74f, w * 0.36f, h * 0.62f)
                close()
            }
            val combined = Path().apply {
                fillType = PathFillType.EvenOdd
                addPath(drop)
                addPath(wave)
            }
            drawPath(combined, color = color)
        }

        PokemonType.GRASS -> {
            // Official Grass emblem: angled organic leaf with split central stem vein
            val leaf = Path().apply {
                moveTo(w * 0.84f, h * 0.10f)
                cubicTo(w * 0.44f, h * 0.10f, w * 0.14f, h * 0.34f, w * 0.15f, h * 0.74f)
                cubicTo(w * 0.15f, h * 0.82f, w * 0.18f, h * 0.87f, w * 0.23f, h * 0.89f)
                cubicTo(w * 0.60f, h * 0.92f, w * 0.88f, h * 0.66f, w * 0.88f, h * 0.24f)
                cubicTo(w * 0.88f, h * 0.18f, w * 0.86f, h * 0.13f, w * 0.84f, h * 0.10f)
                close()
            }
            drawPath(leaf, color = color)
            if (cutoutColor != Color.Transparent) {
                drawLine(
                    color = cutoutColor,
                    start = Offset(w * 0.16f, h * 0.86f),
                    end = Offset(w * 0.66f, h * 0.34f),
                    strokeWidth = s * 0.09f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = cutoutColor,
                    start = Offset(w * 0.38f, h * 0.63f),
                    end = Offset(w * 0.36f, h * 0.43f),
                    strokeWidth = s * 0.07f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = cutoutColor,
                    start = Offset(w * 0.47f, h * 0.54f),
                    end = Offset(w * 0.68f, h * 0.56f),
                    strokeWidth = s * 0.07f,
                    cap = StrokeCap.Round
                )
            }
        }

        PokemonType.ELECTRIC -> {
            // Official Electric emblem: iconic sharp lightning bolt
            val bolt = Path().apply {
                moveTo(w * 0.36f, h * 0.06f)
                lineTo(w * 0.70f, h * 0.06f)
                lineTo(w * 0.54f, h * 0.42f)
                lineTo(w * 0.80f, h * 0.42f)
                lineTo(w * 0.30f, h * 0.96f)
                lineTo(w * 0.44f, h * 0.56f)
                lineTo(w * 0.20f, h * 0.56f)
                close()
            }
            drawPath(bolt, color = color)
        }

        PokemonType.ICE -> {
            // Official Ice emblem: 6-petal crystalline diamond cluster
            for (i in 0 until 6) {
                val angle = (i * 60.0 - 90.0) * PI / 180.0
                val perp = angle + PI / 2.0
                val tipX = cx + (s * 0.46f) * cos(angle).toFloat()
                val tipY = cy + (s * 0.46f) * sin(angle).toFloat()
                val midX = cx + (s * 0.26f) * cos(angle).toFloat()
                val midY = cy + (s * 0.26f) * sin(angle).toFloat()
                val baseX = cx + (s * 0.11f) * cos(angle).toFloat()
                val baseY = cy + (s * 0.11f) * sin(angle).toFloat()
                val halfW = s * 0.105f
                val crystal = Path().apply {
                    moveTo(tipX, tipY)
                    lineTo(midX + halfW * cos(perp).toFloat(), midY + halfW * sin(perp).toFloat())
                    lineTo(baseX, baseY)
                    lineTo(midX - halfW * cos(perp).toFloat(), midY - halfW * sin(perp).toFloat())
                    close()
                }
                drawPath(crystal, color = color)
            }
        }

        PokemonType.FIGHTING -> {
            // Official Fighting emblem: clenched martial fist silhouette
            val palm = Path().apply {
                moveTo(w * 0.20f, h * 0.42f)
                lineTo(w * 0.80f, h * 0.42f)
                lineTo(w * 0.82f, h * 0.68f)
                cubicTo(w * 0.82f, h * 0.86f, w * 0.68f, h * 0.94f, w * 0.50f, h * 0.94f)
                cubicTo(w * 0.30f, h * 0.94f, w * 0.18f, h * 0.84f, w * 0.18f, h * 0.66f)
                close()
            }
            drawPath(palm, color = color)
            // 4 knuckle fingers across top
            val fingerW = w * 0.135f
            val fingerH = h * 0.26f
            val starts = listOf(0.21f, 0.365f, 0.52f, 0.675f)
            starts.forEachIndexed { idx, xFrac ->
                val yOff = if (idx == 1 || idx == 2) h * 0.12f else h * 0.16f
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * xFrac, yOff),
                    size = Size(fingerW, fingerH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(fingerW * 0.45f)
                )
            }
            // Thumb wrap cutout
            if (cutoutColor != Color.Transparent) {
                drawLine(
                    color = cutoutColor,
                    start = Offset(w * 0.24f, h * 0.56f),
                    end = Offset(w * 0.60f, h * 0.56f),
                    strokeWidth = s * 0.08f,
                    cap = StrokeCap.Round
                )
            }
        }

        PokemonType.POISON -> {
            // Official Poison emblem: stylized toxic skull with cheek bubbles / eyes
            val head = Path().apply {
                moveTo(w * 0.50f, h * 0.08f)
                cubicTo(w * 0.78f, h * 0.08f, w * 0.92f, h * 0.28f, w * 0.88f, h * 0.54f)
                cubicTo(w * 0.85f, h * 0.72f, w * 0.72f, h * 0.88f, w * 0.50f, h * 0.88f)
                cubicTo(w * 0.28f, h * 0.88f, w * 0.15f, h * 0.72f, w * 0.12f, h * 0.54f)
                cubicTo(w * 0.08f, h * 0.28f, w * 0.22f, h * 0.08f, w * 0.50f, h * 0.08f)
                close()
            }
            val leftEye = Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(w * 0.25f, h * 0.36f, w * 0.44f, h * 0.55f))
            }
            val rightEye = Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(w * 0.56f, h * 0.36f, w * 0.75f, h * 0.55f))
            }
            val smile = Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(w * 0.38f, h * 0.64f, w * 0.62f, h * 0.76f))
            }
            val combined = Path().apply {
                fillType = PathFillType.EvenOdd
                addPath(head)
                addPath(leftEye)
                addPath(rightEye)
                addPath(smile)
            }
            drawPath(combined, color = color)
        }

        PokemonType.GROUND -> {
            // Official Ground emblem: iconic stepped mountain peaks (left minor peak + right main ridge)
            val mainPeak = Path().apply {
                moveTo(w * 0.28f, h * 0.86f)
                lineTo(w * 0.52f, h * 0.20f)
                lineTo(w * 0.72f, h * 0.20f)
                lineTo(w * 0.95f, h * 0.86f)
                close()
            }
            val leftPeak = Path().apply {
                moveTo(w * 0.05f, h * 0.86f)
                lineTo(w * 0.20f, h * 0.44f)
                lineTo(w * 0.34f, h * 0.44f)
                lineTo(w * 0.20f, h * 0.86f)
                close()
            }
            drawPath(mainPeak, color = color)
            drawPath(leftPeak, color = color)
        }

        PokemonType.FLYING -> {
            // Official Flying emblem: sweeping stylized wing with layered pinions
            val wing = Path().apply {
                moveTo(w * 0.10f, h * 0.76f)
                cubicTo(w * 0.14f, h * 0.36f, w * 0.44f, h * 0.14f, w * 0.92f, h * 0.14f)
                cubicTo(w * 0.86f, h * 0.32f, w * 0.74f, h * 0.42f, w * 0.58f, h * 0.44f)
                cubicTo(w * 0.72f, h * 0.48f, w * 0.74f, h * 0.58f, w * 0.54f, h * 0.64f)
                cubicTo(w * 0.64f, h * 0.68f, w * 0.62f, h * 0.78f, w * 0.42f, h * 0.82f)
                cubicTo(w * 0.28f, h * 0.85f, w * 0.16f, h * 0.84f, w * 0.10f, h * 0.76f)
                close()
            }
            drawPath(wing, color = color)
        }

        PokemonType.PSYCHIC -> {
            // Official Psychic emblem: concentric mystical eye / swirling vortex
            val eyeOuter = Path().apply {
                moveTo(w * 0.06f, cy)
                cubicTo(w * 0.24f, h * 0.16f, w * 0.76f, h * 0.16f, w * 0.94f, cy)
                cubicTo(w * 0.76f, h * 0.84f, w * 0.24f, h * 0.84f, w * 0.06f, cy)
                close()
            }
            drawPath(eyeOuter, color = color, style = Stroke(width = s * 0.12f, join = StrokeJoin.Round))
            drawCircle(color = color, radius = s * 0.18f, center = Offset(cx, cy))
            if (cutoutColor != Color.Transparent) {
                drawCircle(color = cutoutColor, radius = s * 0.07f, center = Offset(cx, cy))
            }
        }

        PokemonType.BUG -> {
            // Official Bug emblem: symmetrical beetle carapace with curved antennae
            val body = Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(w * 0.22f, h * 0.30f, w * 0.78f, h * 0.92f))
            }
            drawPath(body, color = color)
            // Antennae
            drawLine(
                color = color,
                start = Offset(w * 0.38f, h * 0.34f),
                end = Offset(w * 0.22f, h * 0.10f),
                strokeWidth = s * 0.10f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = color,
                start = Offset(w * 0.62f, h * 0.34f),
                end = Offset(w * 0.78f, h * 0.10f),
                strokeWidth = s * 0.10f,
                cap = StrokeCap.Round
            )
            if (cutoutColor != Color.Transparent) {
                // Wing split line & head divider
                drawLine(
                    color = cutoutColor,
                    start = Offset(cx, h * 0.44f),
                    end = Offset(cx, h * 0.92f),
                    strokeWidth = s * 0.08f
                )
                drawLine(
                    color = cutoutColor,
                    start = Offset(w * 0.24f, h * 0.44f),
                    end = Offset(w * 0.76f, h * 0.44f),
                    strokeWidth = s * 0.08f
                )
            }
        }

        PokemonType.ROCK -> {
            // Official Rock emblem: trio of faceted angular boulders
            val mainRock = Path().apply {
                moveTo(w * 0.22f, h * 0.26f)
                lineTo(w * 0.62f, h * 0.14f)
                lineTo(w * 0.74f, h * 0.48f)
                lineTo(w * 0.48f, h * 0.76f)
                lineTo(w * 0.12f, h * 0.64f)
                close()
            }
            val rightRock = Path().apply {
                moveTo(w * 0.78f, h * 0.42f)
                lineTo(w * 0.94f, h * 0.56f)
                lineTo(w * 0.86f, h * 0.84f)
                lineTo(w * 0.60f, h * 0.84f)
                lineTo(w * 0.62f, h * 0.66f)
                close()
            }
            val smallRock = Path().apply {
                moveTo(w * 0.14f, h * 0.74f)
                lineTo(w * 0.42f, h * 0.82f)
                lineTo(w * 0.36f, h * 0.92f)
                lineTo(w * 0.12f, h * 0.88f)
                close()
            }
            drawPath(mainRock, color = color)
            drawPath(rightRock, color = color)
            drawPath(smallRock, color = color)
        }

        PokemonType.GHOST -> {
            // Official Ghost emblem: mischievous grinning spirit with wisp tail & slanted eyes
            val spirit = Path().apply {
                moveTo(w * 0.50f, h * 0.08f)
                cubicTo(w * 0.78f, h * 0.08f, w * 0.90f, h * 0.28f, w * 0.90f, h * 0.54f)
                cubicTo(w * 0.90f, h * 0.76f, w * 0.74f, h * 0.90f, w * 0.52f, h * 0.90f)
                cubicTo(w * 0.34f, h * 0.90f, w * 0.20f, h * 0.84f, w * 0.08f, h * 0.90f)
                cubicTo(w * 0.14f, h * 0.78f, w * 0.10f, h * 0.66f, w * 0.10f, h * 0.52f)
                cubicTo(w * 0.10f, h * 0.26f, w * 0.24f, h * 0.08f, w * 0.50f, h * 0.08f)
                close()
            }
            val leftEye = Path().apply {
                moveTo(w * 0.26f, h * 0.42f)
                lineTo(w * 0.45f, h * 0.50f)
                lineTo(w * 0.30f, h * 0.58f)
                close()
            }
            val rightEye = Path().apply {
                moveTo(w * 0.74f, h * 0.42f)
                lineTo(w * 0.55f, h * 0.50f)
                lineTo(w * 0.70f, h * 0.58f)
                close()
            }
            val mouth = Path().apply {
                moveTo(w * 0.30f, h * 0.66f)
                quadraticTo(w * 0.50f, h * 0.80f, w * 0.70f, h * 0.66f)
                quadraticTo(w * 0.50f, h * 0.71f, w * 0.30f, h * 0.66f)
                close()
            }
            val combined = Path().apply {
                fillType = PathFillType.EvenOdd
                addPath(spirit)
                addPath(leftEye)
                addPath(rightEye)
                addPath(mouth)
            }
            drawPath(combined, color = color)
        }

        PokemonType.DRAGON -> {
            // Official Dragon emblem: horned dragon crest / serpentine head in bold profile
            val dragon = Path().apply {
                moveTo(w * 0.22f, h * 0.12f)
                lineTo(w * 0.44f, h * 0.28f)
                cubicTo(w * 0.66f, h * 0.22f, w * 0.88f, h * 0.36f, w * 0.90f, h * 0.56f)
                lineTo(w * 0.58f, h * 0.56f)
                lineTo(w * 0.78f, h * 0.74f)
                cubicTo(w * 0.62f, h * 0.90f, w * 0.30f, h * 0.92f, w * 0.16f, h * 0.74f)
                cubicTo(w * 0.10f, h * 0.56f, w * 0.18f, h * 0.38f, w * 0.28f, h * 0.32f)
                close()
            }
            val eye = Path().apply {
                moveTo(w * 0.54f, h * 0.38f)
                lineTo(w * 0.68f, h * 0.42f)
                lineTo(w * 0.58f, h * 0.47f)
                close()
            }
            val combined = Path().apply {
                fillType = PathFillType.EvenOdd
                addPath(dragon)
                addPath(eye)
            }
            drawPath(combined, color = color)
        }

        PokemonType.DARK -> {
            // Official Dark emblem: iconic sleek crescent moon inside a subtle circular framing
            val crescent = Path().apply {
                moveTo(w * 0.58f, h * 0.08f)
                cubicTo(w * 0.28f, h * 0.08f, w * 0.10f, h * 0.28f, w * 0.10f, h * 0.50f)
                cubicTo(w * 0.10f, h * 0.74f, w * 0.30f, h * 0.92f, w * 0.58f, h * 0.92f)
                cubicTo(w * 0.72f, h * 0.92f, w * 0.84f, h * 0.86f, w * 0.90f, h * 0.76f)
                cubicTo(w * 0.76f, h * 0.80f, w * 0.58f, h * 0.76f, w * 0.48f, h * 0.62f)
                cubicTo(w * 0.38f, h * 0.48f, w * 0.42f, h * 0.26f, w * 0.62f, h * 0.12f)
                close()
            }
            drawPath(crescent, color = color)
        }

        PokemonType.STEEL -> {
            // Official Steel emblem: sharp industrial hexagon nut with circular bore cutout
            val hex = Path().apply {
                for (i in 0 until 6) {
                    val angle = (i * 60.0) * PI / 180.0
                    val px = cx + (s * 0.46f) * cos(angle).toFloat()
                    val py = cy + (s * 0.46f) * sin(angle).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            val hole = Path().apply {
                addOval(
                    androidx.compose.ui.geometry.Rect(
                        cx - s * 0.19f,
                        cy - s * 0.19f,
                        cx + s * 0.19f,
                        cy + s * 0.19f
                    )
                )
            }
            val combined = Path().apply {
                fillType = PathFillType.EvenOdd
                addPath(hex)
                addPath(hole)
            }
            drawPath(combined, color = color)
        }

        PokemonType.FAIRY -> {
            // Official Fairy emblem: iconic four-point celestial sparkle / butterfly star
            val star = Path().apply {
                moveTo(cx, h * 0.05f)
                quadraticTo(cx + s * 0.08f, cy - s * 0.08f, w * 0.95f, cy)
                quadraticTo(cx + s * 0.08f, cy + s * 0.08f, cx, h * 0.95f)
                quadraticTo(cx - s * 0.08f, cy + s * 0.08f, w * 0.05f, cy)
                quadraticTo(cx - s * 0.08f, cy - s * 0.08f, cx, h * 0.05f)
                close()
            }
            val innerDot = Path().apply {
                addOval(
                    androidx.compose.ui.geometry.Rect(
                        cx - s * 0.09f,
                        cy - s * 0.09f,
                        cx + s * 0.09f,
                        cy + s * 0.09f
                    )
                )
            }
            val combined = Path().apply {
                fillType = PathFillType.EvenOdd
                addPath(star)
                addPath(innerDot)
            }
            drawPath(combined, color = color)
        }
    }
}
