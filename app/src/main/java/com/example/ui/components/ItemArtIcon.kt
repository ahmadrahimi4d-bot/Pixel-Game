package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R

/**
 * High-contrast RPG item icon renderer using dedicated painted PNG icons where available
 * and richly shaded multi-layer vector silhouettes for Stone Age tools & materials.
 */
@Composable
fun ItemArtIcon(
    itemId: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    when (itemId) {
        "FIST", "fist" -> Image(
            painter = painterResource(id = R.drawable.ui_icon_fist),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier,
        )
        "wooden_club", "CLUB" -> Image(
            painter = painterResource(id = R.drawable.ui_icon_club),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier,
        )
        "LOCKED" -> Image(
            painter = painterResource(id = R.drawable.ui_icon_lock),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier,
        )
        else -> Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val outlineCol = Color(0xFF14181E)
                val woodShaft = Brush.linearGradient(listOf(Color(0xFFA97447), Color(0xFF6B4223)))
                val stoneBlade = Brush.linearGradient(listOf(Color(0xFFB9CDD6), Color(0xFF5D7280)))
                val stoneEdge = Color(0xFFE2F4FA)
                val ropeCol = Color(0xFFD8A866)

                when (itemId) {
                    "stone_axe" -> {
                        rotate(-38f) {
                            drawRoundRect(
                                brush = woodShaft,
                                topLeft = Offset(w * 0.44f, h * 0.14f),
                                size = Size(w * 0.13f, h * 0.76f),
                                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                            )
                            val head = Path().apply {
                                moveTo(w * 0.45f, h * 0.18f)
                                lineTo(w * 0.78f, h * 0.13f)
                                quadraticTo(w * 0.87f, h * 0.28f, w * 0.77f, h * 0.44f)
                                lineTo(w * 0.45f, h * 0.36f)
                                close()
                            }
                            drawPath(head, brush = stoneBlade)
                            drawPath(head, color = stoneEdge, style = Stroke(width = w * 0.03f, join = StrokeJoin.Round))
                            drawLine(
                                color = ropeCol,
                                start = Offset(w * 0.41f, h * 0.22f),
                                end = Offset(w * 0.60f, h * 0.36f),
                                strokeWidth = w * 0.055f,
                                cap = StrokeCap.Round,
                            )
                        }
                    }

                    "stone_pickaxe" -> {
                        rotate(-36f) {
                            drawRoundRect(
                                brush = woodShaft,
                                topLeft = Offset(w * 0.44f, h * 0.18f),
                                size = Size(w * 0.13f, h * 0.72f),
                                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                            )
                            val arc = Path().apply {
                                moveTo(w * 0.14f, h * 0.34f)
                                quadraticTo(w * 0.50f, h * 0.10f, w * 0.86f, h * 0.34f)
                                lineTo(w * 0.77f, h * 0.39f)
                                quadraticTo(w * 0.50f, h * 0.23f, w * 0.23f, h * 0.39f)
                                close()
                            }
                            drawPath(arc, brush = stoneBlade)
                            drawPath(arc, color = stoneEdge, style = Stroke(width = w * 0.028f, join = StrokeJoin.Round))
                            drawCircle(ropeCol, radius = w * 0.07f, center = Offset(w * 0.50f, h * 0.25f))
                        }
                    }

                    "stone_shovel" -> {
                        rotate(-36f) {
                            drawRoundRect(
                                brush = woodShaft,
                                topLeft = Offset(w * 0.44f, h * 0.36f),
                                size = Size(w * 0.12f, h * 0.54f),
                                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                            )
                            val spade = Path().apply {
                                moveTo(w * 0.30f, h * 0.14f)
                                lineTo(w * 0.70f, h * 0.14f)
                                lineTo(w * 0.68f, h * 0.42f)
                                quadraticTo(w * 0.50f, h * 0.52f, w * 0.32f, h * 0.42f)
                                close()
                            }
                            drawPath(spade, brush = stoneBlade)
                            drawPath(spade, color = stoneEdge, style = Stroke(width = w * 0.028f, join = StrokeJoin.Round))
                            drawLine(ropeCol, Offset(w * 0.41f, h * 0.42f), Offset(w * 0.59f, h * 0.42f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
                        }
                    }

                    "stone_sickle" -> {
                        rotate(-28f) {
                            drawRoundRect(
                                brush = woodShaft,
                                topLeft = Offset(w * 0.44f, h * 0.48f),
                                size = Size(w * 0.12f, h * 0.42f),
                                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                            )
                            val crescent = Path().apply {
                                moveTo(w * 0.48f, h * 0.52f)
                                cubicTo(w * 0.22f, h * 0.36f, w * 0.26f, h * 0.12f, w * 0.78f, h * 0.18f)
                                cubicTo(w * 0.45f, h * 0.24f, w * 0.40f, h * 0.38f, w * 0.56f, h * 0.50f)
                                close()
                            }
                            drawPath(crescent, brush = stoneBlade)
                            drawPath(crescent, color = stoneEdge, style = Stroke(width = w * 0.028f, join = StrokeJoin.Round))
                            drawLine(ropeCol, Offset(w * 0.42f, h * 0.52f), Offset(w * 0.58f, h * 0.52f), strokeWidth = w * 0.05f, cap = StrokeCap.Round)
                        }
                    }

                    "stone_spear" -> {
                        rotate(-40f) {
                            drawRoundRect(
                                brush = woodShaft,
                                topLeft = Offset(w * 0.45f, h * 0.26f),
                                size = Size(w * 0.10f, h * 0.66f),
                                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                            )
                            val tip = Path().apply {
                                moveTo(w * 0.50f, h * 0.05f)
                                lineTo(w * 0.66f, h * 0.28f)
                                lineTo(w * 0.50f, h * 0.34f)
                                lineTo(w * 0.34f, h * 0.28f)
                                close()
                            }
                            drawPath(tip, brush = stoneBlade)
                            drawPath(tip, color = Color(0xFF69F0DF), style = Stroke(width = w * 0.03f, join = StrokeJoin.Round))
                            drawLine(ropeCol, Offset(w * 0.41f, h * 0.33f), Offset(w * 0.59f, h * 0.33f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
                        }
                    }

                    "flint" -> {
                        val shard = Path().apply {
                            moveTo(w * 0.52f, h * 0.12f)
                            lineTo(w * 0.80f, h * 0.36f)
                            lineTo(w * 0.72f, h * 0.78f)
                            lineTo(w * 0.26f, h * 0.84f)
                            lineTo(w * 0.18f, h * 0.44f)
                            close()
                        }
                        drawPath(shard, brush = Brush.linearGradient(listOf(Color(0xFF7FA3B5), Color(0xFF334857))))
                        val facet = Path().apply {
                            moveTo(w * 0.52f, h * 0.12f)
                            lineTo(w * 0.58f, h * 0.52f)
                            lineTo(w * 0.26f, h * 0.84f)
                            lineTo(w * 0.18f, h * 0.44f)
                            close()
                        }
                        drawPath(facet, color = Color(0xFF9AC5D8).copy(alpha = 0.55f))
                        drawPath(shard, color = Color(0xFF7BE8EB), style = Stroke(width = w * 0.032f, join = StrokeJoin.Round))
                    }

                    "branch" -> {
                        drawLine(Color(0xFF8C5A34), Offset(w * 0.16f, h * 0.80f), Offset(w * 0.84f, h * 0.22f), strokeWidth = w * 0.14f, cap = StrokeCap.Round)
                        drawLine(Color(0xFF6E4323), Offset(w * 0.45f, h * 0.55f), Offset(w * 0.36f, h * 0.24f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                        drawCircle(Color(0xFF55B85B), radius = w * 0.09f, center = Offset(w * 0.82f, h * 0.22f))
                        drawCircle(Color(0xFF7AD97B), radius = w * 0.07f, center = Offset(w * 0.34f, h * 0.22f))
                    }

                    "fiber" -> {
                        for (i in -1..1) {
                            val shift = i * w * 0.14f
                            val blade = Path().apply {
                                moveTo(w * 0.48f + shift * 0.3f, h * 0.84f)
                                quadraticTo(w * 0.35f + shift, h * 0.48f, w * 0.52f + shift * 1.4f, h * 0.16f)
                                quadraticTo(w * 0.55f + shift, h * 0.48f, w * 0.56f + shift * 0.3f, h * 0.84f)
                                close()
                            }
                            drawPath(blade, brush = Brush.verticalGradient(listOf(Color(0xFF86E26E), Color(0xFF2D7838))))
                        }
                        drawLine(ropeCol, Offset(w * 0.34f, h * 0.72f), Offset(w * 0.66f, h * 0.72f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                    }

                    "rope" -> {
                        drawCircle(
                            color = Color(0xFFC9914A),
                            radius = w * 0.30f,
                            style = Stroke(width = w * 0.14f),
                        )
                        drawCircle(
                            color = Color(0xFFF0C684),
                            radius = w * 0.30f,
                            style = Stroke(width = w * 0.045f),
                        )
                        drawLine(Color(0xFF875A26), Offset(w * 0.22f, h * 0.50f), Offset(w * 0.78f, h * 0.50f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
                    }

                    "wood" -> {
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(Color(0xFF9A6438), Color(0xFF5D381B))),
                            topLeft = Offset(w * 0.14f, h * 0.28f),
                            size = Size(w * 0.72f, h * 0.46f),
                            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                        )
                        drawCircle(Color(0xFFDDAE78), radius = w * 0.18f, center = Offset(w * 0.72f, h * 0.51f))
                        drawCircle(Color(0xFF8C5932), radius = w * 0.10f, center = Offset(w * 0.72f, h * 0.51f), style = Stroke(width = w * 0.03f))
                    }

                    "plank" -> {
                        for (i in 0..1) {
                            val top = h * (0.24f + i * 0.30f)
                            drawRoundRect(
                                brush = Brush.horizontalGradient(listOf(Color(0xFFD6A064), Color(0xFFA76F3C))),
                                topLeft = Offset(w * 0.12f, top),
                                size = Size(w * 0.76f, h * 0.22f),
                                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                            )
                            drawRoundRect(
                                color = outlineCol.copy(alpha = 0.45f),
                                topLeft = Offset(w * 0.12f, top),
                                size = Size(w * 0.76f, h * 0.22f),
                                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                                style = Stroke(width = w * 0.025f),
                            )
                        }
                    }

                    "bark" -> {
                        val p = Path().apply {
                            moveTo(w * 0.26f, h * 0.16f)
                            lineTo(w * 0.76f, h * 0.22f)
                            lineTo(w * 0.68f, h * 0.84f)
                            lineTo(w * 0.22f, h * 0.76f)
                            close()
                        }
                        drawPath(p, brush = Brush.verticalGradient(listOf(Color(0xFF7D5030), Color(0xFF472B17))))
                        drawLine(Color(0xFFA47047), Offset(w * 0.42f, h * 0.24f), Offset(w * 0.38f, h * 0.74f), strokeWidth = w * 0.04f, cap = StrokeCap.Round)
                    }

                    "stone" -> {
                        val rock = Path().apply {
                            moveTo(w * 0.20f, h * 0.64f)
                            lineTo(w * 0.32f, h * 0.24f)
                            lineTo(w * 0.68f, h * 0.20f)
                            lineTo(w * 0.84f, h * 0.54f)
                            lineTo(w * 0.66f, h * 0.82f)
                            lineTo(w * 0.26f, h * 0.80f)
                            close()
                        }
                        drawPath(rock, brush = Brush.linearGradient(listOf(Color(0xFFA7B7C2), Color(0xFF5A6873))))
                        drawPath(rock, color = Color(0xFFD5E1E8), style = Stroke(width = w * 0.03f, join = StrokeJoin.Round))
                    }

                    "clay" -> {
                        drawOval(
                            brush = Brush.verticalGradient(listOf(Color(0xFFC27954), Color(0xFF7D442B))),
                            topLeft = Offset(w * 0.16f, h * 0.32f),
                            size = Size(w * 0.68f, h * 0.46f),
                        )
                        drawOval(
                            color = Color(0xFFE59D77),
                            topLeft = Offset(w * 0.26f, h * 0.38f),
                            size = Size(w * 0.28f, h * 0.16f),
                        )
                    }

                    "rope_trap" -> {
                        // Wooden anchor stake
                        drawLine(
                            color = Color(0xFF7D4E28),
                            start = Offset(w * 0.18f, h * 0.78f),
                            end = Offset(w * 0.28f, h * 0.22f),
                            strokeWidth = w * 0.11f,
                            cap = StrokeCap.Round,
                        )
                        // Snare rope loop
                        drawCircle(
                            color = Color(0xFFD69F56),
                            radius = w * 0.26f,
                            center = Offset(w * 0.58f, h * 0.56f),
                            style = Stroke(width = w * 0.095f),
                        )
                        drawCircle(
                            color = Color(0xFFF3CB8A),
                            radius = w * 0.26f,
                            center = Offset(w * 0.58f, h * 0.56f),
                            style = Stroke(width = w * 0.03f),
                        )
                        // Knot tether & red bait marker
                        drawLine(
                            color = Color(0xFFB57C3A),
                            start = Offset(w * 0.24f, h * 0.56f),
                            end = Offset(w * 0.36f, h * 0.56f),
                            strokeWidth = w * 0.07f,
                            cap = StrokeCap.Round,
                        )
                        drawCircle(
                            color = Color(0xFFE6533C),
                            radius = w * 0.08f,
                            center = Offset(w * 0.58f, h * 0.56f),
                        )
                    }

                    "meat_raw" -> {
                        val cut = Path().apply {
                            moveTo(w * 0.18f, h * 0.46f)
                            cubicTo(w * 0.20f, h * 0.20f, w * 0.64f, h * 0.16f, w * 0.84f, h * 0.38f)
                            cubicTo(w * 0.90f, h * 0.62f, w * 0.62f, h * 0.84f, w * 0.32f, h * 0.78f)
                            cubicTo(w * 0.16f, h * 0.74f, w * 0.14f, h * 0.58f, w * 0.18f, h * 0.46f)
                            close()
                        }
                        drawPath(cut, brush = Brush.linearGradient(listOf(Color(0xFFE05246), Color(0xFF94201E))))
                        drawPath(cut, color = Color(0xFFFFD8C8), style = Stroke(width = w * 0.04f, join = StrokeJoin.Round))
                        // Marbling & bone eye
                        drawCircle(Color(0xFFFFEFE6), radius = w * 0.09f, center = Offset(w * 0.38f, h * 0.52f))
                        drawCircle(Color(0xFF9E2F2B), radius = w * 0.035f, center = Offset(w * 0.38f, h * 0.52f))
                        drawLine(Color(0xFFFFCFC4), Offset(w * 0.54f, h * 0.36f), Offset(w * 0.68f, h * 0.54f), strokeWidth = w * 0.04f, cap = StrokeCap.Round)
                    }

                    "hide" -> {
                        val pelt = Path().apply {
                            moveTo(w * 0.26f, h * 0.16f)
                            lineTo(w * 0.50f, h * 0.24f)
                            lineTo(w * 0.74f, h * 0.16f)
                            lineTo(w * 0.84f, h * 0.38f)
                            lineTo(w * 0.72f, h * 0.58f)
                            lineTo(w * 0.80f, h * 0.82f)
                            lineTo(w * 0.50f, h * 0.76f)
                            lineTo(w * 0.20f, h * 0.82f)
                            lineTo(w * 0.28f, h * 0.58f)
                            lineTo(w * 0.16f, h * 0.38f)
                            close()
                        }
                        drawPath(pelt, brush = Brush.verticalGradient(listOf(Color(0xFFA96B3D), Color(0xFF66381B))))
                        drawPath(pelt, color = Color(0xFFD99E6A), style = Stroke(width = w * 0.035f, join = StrokeJoin.Round))
                    }

                    "fat" -> {
                        drawOval(
                            brush = Brush.verticalGradient(listOf(Color(0xFFFFF0C2), Color(0xFFD6AE5A))),
                            topLeft = Offset(w * 0.16f, h * 0.26f),
                            size = Size(w * 0.68f, h * 0.50f),
                        )
                        drawOval(
                            color = Color(0xFFFFFFFF).copy(alpha = 0.65f),
                            topLeft = Offset(w * 0.26f, h * 0.32f),
                            size = Size(w * 0.28f, h * 0.15f),
                        )
                    }

                    "bone" -> {
                        rotate(-35f) {
                            drawRoundRect(
                                brush = Brush.verticalGradient(listOf(Color(0xFFF6F1E3), Color(0xFFC9BEA8))),
                                topLeft = Offset(w * 0.42f, h * 0.22f),
                                size = Size(w * 0.16f, h * 0.56f),
                                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                            )
                            val knobColor = Color(0xFFF3ECE0)
                            drawCircle(knobColor, radius = w * 0.09f, center = Offset(w * 0.41f, h * 0.22f))
                            drawCircle(knobColor, radius = w * 0.09f, center = Offset(w * 0.59f, h * 0.22f))
                            drawCircle(knobColor, radius = w * 0.09f, center = Offset(w * 0.41f, h * 0.78f))
                            drawCircle(knobColor, radius = w * 0.09f, center = Offset(w * 0.59f, h * 0.78f))
                        }
                    }

                    "sinew" -> {
                        val s1 = Path().apply {
                            moveTo(w * 0.20f, h * 0.76f)
                            cubicTo(w * 0.35f, h * 0.32f, w * 0.65f, h * 0.68f, w * 0.80f, h * 0.24f)
                        }
                        val s2 = Path().apply {
                            moveTo(w * 0.24f, h * 0.82f)
                            cubicTo(w * 0.42f, h * 0.38f, w * 0.68f, h * 0.74f, w * 0.84f, h * 0.30f)
                        }
                        drawPath(s1, color = Color(0xFFE7C286), style = Stroke(width = w * 0.09f, cap = StrokeCap.Round))
                        drawPath(s2, color = Color(0xFFF5DEB2), style = Stroke(width = w * 0.06f, cap = StrokeCap.Round))
                    }

                    "feather" -> {
                        rotate(28f) {
                            val plume = Path().apply {
                                moveTo(w * 0.50f, h * 0.10f)
                                cubicTo(w * 0.74f, h * 0.26f, w * 0.70f, h * 0.62f, w * 0.52f, h * 0.76f)
                                cubicTo(w * 0.32f, h * 0.62f, w * 0.28f, h * 0.26f, w * 0.50f, h * 0.10f)
                                close()
                            }
                            drawPath(plume, brush = Brush.verticalGradient(listOf(Color(0xFF39C992), Color(0xFFCC6E2C))))
                            drawLine(Color(0xFFF4EAD2), Offset(w * 0.50f, h * 0.14f), Offset(w * 0.50f, h * 0.88f), strokeWidth = w * 0.05f, cap = StrokeCap.Round)
                        }
                    }

                    "coin" -> {
                        drawCircle(
                            brush = Brush.radialGradient(listOf(Color(0xFFFFE57F), Color(0xFFC88A1E))),
                            radius = w * 0.38f,
                        )
                        drawCircle(
                            color = Color(0xFFFFF4B8),
                            radius = w * 0.38f,
                            style = Stroke(width = w * 0.045f),
                        )
                        drawCircle(
                            color = Color(0xFF42E6D6),
                            radius = w * 0.11f,
                        )
                    }

                    "WORKSHOP_TOOLS" -> {
                        // Iron & copper anvil base + angled forge hammer
                        val anvil = Path().apply {
                            moveTo(w * 0.14f, h * 0.54f)
                            lineTo(w * 0.84f, h * 0.54f)
                            lineTo(w * 0.72f, h * 0.66f)
                            lineTo(w * 0.64f, h * 0.66f)
                            lineTo(w * 0.70f, h * 0.84f)
                            lineTo(w * 0.30f, h * 0.84f)
                            lineTo(w * 0.36f, h * 0.66f)
                            lineTo(w * 0.24f, h * 0.66f)
                            close()
                        }
                        drawPath(anvil, brush = Brush.verticalGradient(listOf(Color(0xFF9FB5C4), Color(0xFF455764))))
                        drawPath(anvil, color = Color(0xFFDCEBF5), style = Stroke(width = w * 0.03f, join = StrokeJoin.Round))
                        rotate(-38f, pivot = Offset(w * 0.56f, h * 0.34f)) {
                            drawRoundRect(
                                brush = woodShaft,
                                topLeft = Offset(w * 0.51f, h * 0.22f),
                                size = Size(w * 0.10f, h * 0.44f),
                                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
                            )
                            drawRoundRect(
                                brush = Brush.horizontalGradient(listOf(Color(0xFFD69150), Color(0xFF8C4E1F))),
                                topLeft = Offset(w * 0.36f, h * 0.14f),
                                size = Size(w * 0.40f, h * 0.18f),
                                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
                            )
                        }
                    }

                    "BACKPACK" -> {
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(Color(0xFF9D6439), Color(0xFF5D361A))),
                            topLeft = Offset(w * 0.20f, h * 0.22f),
                            size = Size(w * 0.60f, h * 0.64f),
                            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                        )
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(Color(0xFFB87846), Color(0xFF7B4A24))),
                            topLeft = Offset(w * 0.18f, h * 0.18f),
                            size = Size(w * 0.64f, h * 0.28f),
                            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                        )
                        drawRoundRect(
                            color = Color(0xFF341E0F),
                            topLeft = Offset(w * 0.28f, h * 0.54f),
                            size = Size(w * 0.44f, h * 0.24f),
                            cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
                        )
                        drawRoundRect(
                            color = Color(0xFFF0BE68),
                            topLeft = Offset(w * 0.43f, h * 0.40f),
                            size = Size(w * 0.14f, h * 0.11f),
                            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
                        )
                    }

                    "SCANNER" -> {
                        // Handheld glowing cyan sci-fi bio-scanner
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(Color(0xFF8C5A34), Color(0xFF4B2D17))),
                            topLeft = Offset(w * 0.36f, h * 0.56f),
                            size = Size(w * 0.28f, h * 0.34f),
                            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                        )
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(Color(0xFF5D7682), Color(0xFF283740))),
                            topLeft = Offset(w * 0.22f, h * 0.14f),
                            size = Size(w * 0.56f, h * 0.48f),
                            cornerRadius = CornerRadius(w * 0.11f, w * 0.11f),
                        )
                        drawRoundRect(
                            color = Color(0xFF142830),
                            topLeft = Offset(w * 0.28f, h * 0.21f),
                            size = Size(w * 0.44f, h * 0.32f),
                            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                        )
                        val wave = Path().apply {
                            moveTo(w * 0.32f, h * 0.38f)
                            lineTo(w * 0.41f, h * 0.38f)
                            lineTo(w * 0.46f, h * 0.27f)
                            lineTo(w * 0.53f, h * 0.46f)
                            lineTo(w * 0.58f, h * 0.35f)
                            lineTo(w * 0.68f, h * 0.35f)
                        }
                        drawPath(wave, color = Color(0xFF4AF2DF), style = Stroke(width = w * 0.045f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawCircle(Color(0xFF4AF2DF), radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.14f))
                    }

                    "SLOT_AXE" -> {
                        val sil = Color(0xFF5B737E).copy(alpha = 0.46f)
                        rotate(-38f) {
                            drawRoundRect(
                                color = sil,
                                topLeft = Offset(w * 0.44f, h * 0.16f),
                                size = Size(w * 0.12f, h * 0.72f),
                                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                            )
                            val head = Path().apply {
                                moveTo(w * 0.45f, h * 0.18f)
                                lineTo(w * 0.77f, h * 0.14f)
                                quadraticTo(w * 0.85f, h * 0.28f, w * 0.76f, h * 0.43f)
                                lineTo(w * 0.45f, h * 0.35f)
                                close()
                            }
                            drawPath(head, color = sil)
                        }
                    }

                    "SLOT_PICKAXE" -> {
                        val sil = Color(0xFF5B737E).copy(alpha = 0.46f)
                        rotate(-36f) {
                            drawRoundRect(
                                color = sil,
                                topLeft = Offset(w * 0.44f, h * 0.20f),
                                size = Size(w * 0.12f, h * 0.68f),
                                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                            )
                            val arc = Path().apply {
                                moveTo(w * 0.16f, h * 0.35f)
                                quadraticTo(w * 0.50f, h * 0.12f, w * 0.84f, h * 0.35f)
                                lineTo(w * 0.76f, h * 0.40f)
                                quadraticTo(w * 0.50f, h * 0.24f, w * 0.24f, h * 0.40f)
                                close()
                            }
                            drawPath(arc, color = sil)
                        }
                    }

                    "SLOT_SHOVEL" -> {
                        val sil = Color(0xFF5B737E).copy(alpha = 0.46f)
                        rotate(-36f) {
                            drawRoundRect(
                                color = sil,
                                topLeft = Offset(w * 0.44f, h * 0.38f),
                                size = Size(w * 0.12f, h * 0.50f),
                                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                            )
                            val spade = Path().apply {
                                moveTo(w * 0.31f, h * 0.15f)
                                lineTo(w * 0.69f, h * 0.15f)
                                lineTo(w * 0.67f, h * 0.41f)
                                quadraticTo(w * 0.50f, h * 0.51f, w * 0.33f, h * 0.41f)
                                close()
                            }
                            drawPath(spade, color = sil)
                        }
                    }

                    "SLOT_SICKLE" -> {
                        val sil = Color(0xFF5B737E).copy(alpha = 0.46f)
                        rotate(-28f) {
                            drawRoundRect(
                                color = sil,
                                topLeft = Offset(w * 0.44f, h * 0.48f),
                                size = Size(w * 0.12f, h * 0.40f),
                                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                            )
                            val crescent = Path().apply {
                                moveTo(w * 0.48f, h * 0.52f)
                                cubicTo(w * 0.23f, h * 0.36f, w * 0.27f, h * 0.13f, w * 0.77f, h * 0.19f)
                                cubicTo(w * 0.45f, h * 0.25f, w * 0.40f, h * 0.38f, w * 0.56f, h * 0.50f)
                                close()
                            }
                            drawPath(crescent, color = sil)
                        }
                    }

                    "SLOT_WEAPON" -> {
                        val sil = Color(0xFF5B737E).copy(alpha = 0.46f)
                        rotate(-40f) {
                            drawRoundRect(
                                color = sil,
                                topLeft = Offset(w * 0.44f, h * 0.28f),
                                size = Size(w * 0.12f, h * 0.60f),
                                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                            )
                            val tip = Path().apply {
                                moveTo(w * 0.50f, h * 0.08f)
                                lineTo(w * 0.66f, h * 0.30f)
                                lineTo(w * 0.50f, h * 0.35f)
                                lineTo(w * 0.34f, h * 0.30f)
                                close()
                            }
                            drawPath(tip, color = sil)
                        }
                    }

                    "SLOT_UTILITY" -> {
                        val sil = Color(0xFF5B737E).copy(alpha = 0.38f)
                        drawCircle(color = sil, radius = w * 0.27f, style = Stroke(width = w * 0.07f))
                        drawCircle(color = sil, radius = w * 0.09f)
                    }

                    "TAB_ALL" -> {
                        val col = Color(0xFFF3E7D2)
                        val pts = listOf(
                            Offset(w * 0.22f, h * 0.22f),
                            Offset(w * 0.56f, h * 0.22f),
                            Offset(w * 0.22f, h * 0.56f),
                            Offset(w * 0.56f, h * 0.56f),
                        )
                        pts.forEach { tl ->
                            drawRoundRect(
                                color = col,
                                topLeft = tl,
                                size = Size(w * 0.24f, h * 0.24f),
                                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                            )
                        }
                    }

                    "TAB_REPAIR" -> {
                        val metal = Color(0xFFD6E2E8)
                        rotate(-35f) {
                            drawRoundRect(
                                color = metal,
                                topLeft = Offset(w * 0.43f, h * 0.22f),
                                size = Size(w * 0.14f, h * 0.62f),
                                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                            )
                            drawCircle(
                                color = metal,
                                radius = w * 0.20f,
                                center = Offset(w * 0.50f, h * 0.24f),
                                style = Stroke(width = w * 0.09f),
                            )
                        }
                    }

                    "TAB_RESOURCES" -> {
                        val crate = Color(0xFFD9A062)
                        drawRoundRect(
                            color = crate,
                            topLeft = Offset(w * 0.18f, h * 0.22f),
                            size = Size(w * 0.64f, h * 0.56f),
                            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                        )
                        drawLine(Color(0xFF6B4223), Offset(w * 0.18f, h * 0.50f), Offset(w * 0.82f, h * 0.50f), strokeWidth = w * 0.06f)
                        drawLine(Color(0xFF6B4223), Offset(w * 0.50f, h * 0.22f), Offset(w * 0.50f, h * 0.78f), strokeWidth = w * 0.06f)
                    }

                    else -> {
                        drawCircle(color = Color(0xFF64D8CB), radius = w * 0.28f)
                    }
                }
            }
        }
    }
}
