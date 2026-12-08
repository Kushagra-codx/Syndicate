package com.example.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.model.Role
import com.example.ui.theme.AgedBrass
import com.example.ui.theme.AgedBrassDeep
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.OxbloodCrimson
import com.example.ui.theme.OxbloodText
import com.example.ui.theme.ParchmentCream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RoleEmblem(
    role: Role,
    modifier: Modifier = Modifier,
    inkColor: Color = ParchmentCream,
    accentColor: Color = when (role) {
        Role.MAFIA -> OxbloodText
        Role.GODFATHER -> OxbloodText
        Role.DOCTOR -> ParchmentCream
        Role.DETECTIVE -> AgedBrass
        Role.VIGILANTE -> OxbloodText
        Role.JESTER -> AgedBrass
        Role.CITIZEN -> AgedBrass
    }
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val minDim = size.minDimension

            when (role) {
                Role.MAFIA -> {
                    val sw = minDim * 0.055f
                    val hat = Path().apply {
                        moveTo(w * 0.25f, h * 0.50f)
                        lineTo(w * 0.34f, h * 0.22f)
                        lineTo(w * 0.50f, h * 0.27f)
                        lineTo(w * 0.66f, h * 0.21f)
                        lineTo(w * 0.75f, h * 0.50f)
                        close()
                    }
                    val brim = Path().apply {
                        moveTo(w * 0.10f, h * 0.54f)
                        quadraticTo(w * 0.50f, h * 0.45f, w * 0.90f, h * 0.52f)
                        quadraticTo(w * 0.50f, h * 0.60f, w * 0.10f, h * 0.54f)
                        close()
                    }
                    val ribbonTopLeft = Offset(w * 0.27f, h * 0.41f)
                    val ribbonSize = Size(w * 0.46f, h * 0.085f)
                    val cy = h * 0.75f
                    val r = minDim * 0.145f
                    val center = Offset(w * 0.5f, cy)
                    val stroke = Stroke(sw)
                    val hStart = Offset(w * 0.5f - r * 1.45f, cy)
                    val hEnd = Offset(w * 0.5f + r * 1.45f, cy)
                    val vStart = Offset(w * 0.5f, cy - r * 1.45f)
                    val vEnd = Offset(w * 0.5f, cy + r * 1.45f)

                    onDrawBehind {
                        drawPath(hat, color = inkColor)
                        drawRect(color = OxbloodCrimson, topLeft = ribbonTopLeft, size = ribbonSize)
                        drawPath(brim, color = inkColor)
                        drawCircle(color = accentColor, radius = r, center = center, style = stroke)
                        drawLine(accentColor, hStart, hEnd, strokeWidth = sw)
                        drawLine(accentColor, vStart, vEnd, strokeWidth = sw)
                    }
                }

                Role.GODFATHER -> {
                    val sw = minDim * 0.05f
                    val outerStroke = Stroke(sw)
                    val innerStroke = Stroke(sw * 0.55f)
                    val outerR = minDim * 0.44f
                    val innerR = minDim * 0.37f
                    val crown = Path().apply {
                        moveTo(w * 0.24f, h * 0.64f)
                        lineTo(w * 0.20f, h * 0.36f)
                        lineTo(w * 0.38f, h * 0.49f)
                        lineTo(w * 0.50f, h * 0.27f)
                        lineTo(w * 0.62f, h * 0.49f)
                        lineTo(w * 0.80f, h * 0.36f)
                        lineTo(w * 0.76f, h * 0.64f)
                        close()
                    }
                    val bandTopLeft = Offset(w * 0.24f, h * 0.67f)
                    val bandSize = Size(w * 0.52f, h * 0.075f)
                    val jewelCenter = Offset(w * 0.50f, h * 0.53f)
                    val jewelR = minDim * 0.06f

                    onDrawBehind {
                        drawCircle(color = AgedBrass, radius = outerR, style = outerStroke)
                        drawCircle(color = AgedBrassDeep, radius = innerR, style = innerStroke)
                        drawPath(crown, color = AgedBrass)
                        drawRect(color = inkColor, topLeft = bandTopLeft, size = bandSize)
                        drawCircle(color = accentColor, radius = jewelR, center = jewelCenter)
                    }
                }

                Role.DOCTOR -> {
                    val sw = minDim * 0.05f
                    val diamond = Path().apply {
                        moveTo(w * 0.50f, h * 0.08f)
                        lineTo(w * 0.92f, h * 0.50f)
                        lineTo(w * 0.50f, h * 0.92f)
                        lineTo(w * 0.08f, h * 0.50f)
                        close()
                    }
                    val stroke = Stroke(width = sw, join = StrokeJoin.Miter)
                    val barThickness = minDim * 0.16f
                    val barLength = minDim * 0.48f
                    val vTopLeft = Offset((w - barThickness) / 2f, (h - barLength) / 2f)
                    val vSize = Size(barThickness, barLength)
                    val hTopLeft = Offset((w - barLength) / 2f, (h - barThickness) / 2f)
                    val hSize = Size(barLength, barThickness)
                    val corner = CornerRadius(2f, 2f)
                    val centerDot = Offset(w * 0.50f, h * 0.50f)
                    val dotR = minDim * 0.045f

                    onDrawBehind {
                        drawPath(diamond, color = AgedBrass, style = stroke)
                        drawRoundRect(color = accentColor, topLeft = vTopLeft, size = vSize, cornerRadius = corner)
                        drawRoundRect(color = accentColor, topLeft = hTopLeft, size = hSize, cornerRadius = corner)
                        drawCircle(color = ObsidianBase, radius = dotR, center = centerDot)
                    }
                }

                Role.DETECTIVE -> {
                    val sw = minDim * 0.065f
                    val lensCenter = Offset(w * 0.44f, h * 0.43f)
                    val lensRadius = minDim * 0.27f
                    val outerStroke = Stroke(width = sw)
                    val innerStroke = Stroke(width = sw * 0.4f)
                    val innerColor = inkColor.copy(alpha = 0.7f)
                    val handleStart = Offset(lensCenter.x + lensRadius * 0.72f, lensCenter.y + lensRadius * 0.72f)
                    val handleEnd = Offset(w * 0.84f, h * 0.84f)
                    val inlayStart = Offset(handleStart.x + w * 0.04f, handleStart.y + h * 0.04f)
                    val inlayEnd = Offset(handleEnd.x - w * 0.04f, handleEnd.y - h * 0.04f)

                    onDrawBehind {
                        drawCircle(color = accentColor, radius = lensRadius, center = lensCenter, style = outerStroke)
                        drawCircle(color = innerColor, radius = lensRadius * 0.62f, center = lensCenter, style = innerStroke)
                        drawCircle(color = accentColor, radius = lensRadius * 0.18f, center = lensCenter)
                        drawLine(color = accentColor, start = handleStart, end = handleEnd, strokeWidth = sw * 1.45f, cap = StrokeCap.Square)
                        drawLine(color = inkColor, start = inlayStart, end = inlayEnd, strokeWidth = sw * 0.4f, cap = StrokeCap.Square)
                    }
                }

                Role.VIGILANTE -> {
                    val cx = w / 2f
                    val cy = h / 2f
                    val center = Offset(cx, cy)
                    val r = minDim * 0.40f
                    val sw = minDim * 0.055f
                    val outerStroke = Stroke(width = sw)
                    val chamberStroke = Stroke(width = sw * 0.7f)
                    val chamberColor = inkColor.copy(alpha = 0.75f)
                    val chamberOrbit = r * 0.56f
                    val chamberR = r * 0.19f
                    val chamberCenters = List(6) { i ->
                        val angle = (i * PI / 3.0) - (PI / 2.0)
                        Offset(
                            cx + (cos(angle) * chamberOrbit).toFloat(),
                            cy + (sin(angle) * chamberOrbit).toFloat()
                        )
                    }

                    onDrawBehind {
                        drawCircle(color = AgedBrass, radius = r, center = center, style = outerStroke)
                        drawCircle(color = AgedBrass, radius = r * 0.20f, center = center)
                        chamberCenters.forEachIndexed { idx, pos ->
                            if (idx == 0) {
                                drawCircle(color = accentColor, radius = chamberR, center = pos)
                                drawCircle(color = AgedBrass, radius = chamberR * 0.45f, center = pos)
                            } else {
                                drawCircle(color = chamberColor, radius = chamberR, center = pos, style = chamberStroke)
                            }
                        }
                    }
                }

                Role.JESTER -> {
                    val sw = minDim * 0.05f
                    val cap = Path().apply {
                        moveTo(w * 0.22f, h * 0.64f)
                        quadraticTo(w * 0.14f, h * 0.34f, w * 0.20f, h * 0.24f)
                        quadraticTo(w * 0.35f, h * 0.32f, w * 0.42f, h * 0.48f)
                        lineTo(w * 0.50f, h * 0.20f)
                        lineTo(w * 0.58f, h * 0.48f)
                        quadraticTo(w * 0.65f, h * 0.32f, w * 0.80f, h * 0.24f)
                        quadraticTo(w * 0.86f, h * 0.34f, w * 0.78f, h * 0.64f)
                        close()
                    }
                    val capStroke = Stroke(width = sw, join = StrokeJoin.Miter)
                    val midDiamond = Path().apply {
                        moveTo(w * 0.50f, h * 0.50f)
                        lineTo(w * 0.62f, h * 0.64f)
                        lineTo(w * 0.50f, h * 0.78f)
                        lineTo(w * 0.38f, h * 0.64f)
                        close()
                    }
                    val bellR = minDim * 0.065f
                    val leftBell = Offset(w * 0.18f, h * 0.24f)
                    val midBell = Offset(w * 0.50f, h * 0.18f)
                    val rightBell = Offset(w * 0.82f, h * 0.24f)
                    val collarStart = Offset(w * 0.20f, h * 0.82f)
                    val collarEnd = Offset(w * 0.80f, h * 0.82f)

                    onDrawBehind {
                        drawPath(cap, color = inkColor, style = capStroke)
                        drawPath(midDiamond, color = accentColor)
                        drawCircle(color = accentColor, radius = bellR, center = leftBell)
                        drawCircle(color = OxbloodText, radius = bellR, center = midBell)
                        drawCircle(color = accentColor, radius = bellR, center = rightBell)
                        drawLine(AgedBrass, collarStart, collarEnd, strokeWidth = sw)
                    }
                }

                Role.CITIZEN -> {
                    val sw = minDim * 0.055f
                    val shield = Path().apply {
                        moveTo(w * 0.22f, h * 0.18f)
                        lineTo(w * 0.78f, h * 0.18f)
                        lineTo(w * 0.78f, h * 0.52f)
                        quadraticTo(w * 0.78f, h * 0.76f, w * 0.50f, h * 0.88f)
                        quadraticTo(w * 0.22f, h * 0.76f, w * 0.22f, h * 0.52f)
                        close()
                    }
                    val shieldStroke = Stroke(width = sw, join = StrokeJoin.Miter)
                    val pStroke = sw * 0.9f
                    val lStart = Offset(w * 0.36f, h * 0.32f)
                    val lEnd = Offset(w * 0.36f, h * 0.62f)
                    val mStart = Offset(w * 0.50f, h * 0.28f)
                    val mEnd = Offset(w * 0.50f, h * 0.72f)
                    val rStart = Offset(w * 0.64f, h * 0.32f)
                    val rEnd = Offset(w * 0.64f, h * 0.62f)

                    onDrawBehind {
                        drawPath(shield, color = inkColor, style = shieldStroke)
                        drawLine(accentColor, lStart, lEnd, strokeWidth = pStroke)
                        drawLine(inkColor, mStart, mEnd, strokeWidth = pStroke)
                        drawLine(accentColor, rStart, rEnd, strokeWidth = pStroke)
                    }
                }
            }
        }
    )
}

@Composable
fun DossierSealEmblem(
    modifier: Modifier = Modifier,
    primaryColor: Color = ParchmentCream,
    accentColor: Color = AgedBrass
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val center = Offset(cx, cy)
            val r = size.minDimension * 0.44f
            val strokeThin = Stroke(width = size.minDimension * 0.024f)
            val strokeMed = Stroke(width = size.minDimension * 0.04f)
            val starStroke = Stroke(width = size.minDimension * 0.04f, join = StrokeJoin.Miter)
            val starPath = Path().apply {
                val points = 8
                for (i in 0 until points * 2) {
                    val angle = (i * PI / points) - (PI / 2.0)
                    val rad = if (i % 2 == 0) r * 0.68f else r * 0.28f
                    val x = cx + (cos(angle) * rad).toFloat()
                    val y = cy + (sin(angle) * rad).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }

            onDrawBehind {
                drawCircle(color = accentColor, radius = r, center = center, style = strokeMed)
                drawCircle(color = AgedBrassDeep, radius = r * 0.84f, center = center, style = strokeThin)
                drawPath(starPath, color = primaryColor, style = starStroke)
                drawCircle(color = accentColor, radius = r * 0.17f, center = center)
                drawCircle(color = OxbloodCrimson, radius = r * 0.08f, center = center)
            }
        }
    )
}
