package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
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
    Canvas(modifier = modifier) {
        when (role) {
            Role.MAFIA -> drawMafiaEmblem(inkColor, accentColor)
            Role.GODFATHER -> drawGodfatherEmblem(inkColor, accentColor)
            Role.DOCTOR -> drawDoctorEmblem(inkColor, accentColor)
            Role.DETECTIVE -> drawDetectiveEmblem(inkColor, accentColor)
            Role.VIGILANTE -> drawVigilanteEmblem(inkColor, accentColor)
            Role.JESTER -> drawJesterEmblem(inkColor, accentColor)
            Role.CITIZEN -> drawCitizenEmblem(inkColor, accentColor)
        }
    }
}

@Composable
fun DossierSealEmblem(
    modifier: Modifier = Modifier,
    primaryColor: Color = ParchmentCream,
    accentColor: Color = AgedBrass
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.44f
        val strokeThin = size.minDimension * 0.024f
        val strokeMed = size.minDimension * 0.04f

        drawCircle(
            color = accentColor,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = strokeMed)
        )
        drawCircle(
            color = AgedBrassDeep,
            radius = r * 0.84f,
            center = Offset(cx, cy),
            style = Stroke(width = strokeThin)
        )

        val starPath = Path()
        val points = 8
        for (i in 0 until points * 2) {
            val angle = (i * PI / points) - (PI / 2.0)
            val rad = if (i % 2 == 0) r * 0.68f else r * 0.28f
            val x = cx + (cos(angle) * rad).toFloat()
            val y = cy + (sin(angle) * rad).toFloat()
            if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
        }
        starPath.close()
        drawPath(starPath, color = primaryColor, style = Stroke(width = strokeMed, join = StrokeJoin.Miter))

        drawCircle(color = accentColor, radius = r * 0.17f, center = Offset(cx, cy))
        drawCircle(color = OxbloodCrimson, radius = r * 0.08f, center = Offset(cx, cy))
    }
}

private fun DrawScope.drawMafiaEmblem(ink: Color, accent: Color) {
    val w = size.width
    val h = size.height
    val sw = size.minDimension * 0.055f

    val hat = Path().apply {
        moveTo(w * 0.25f, h * 0.50f)
        lineTo(w * 0.34f, h * 0.22f)
        lineTo(w * 0.50f, h * 0.27f)
        lineTo(w * 0.66f, h * 0.21f)
        lineTo(w * 0.75f, h * 0.50f)
        close()
    }
    drawPath(hat, color = ink)

    drawRect(
        color = OxbloodCrimson,
        topLeft = Offset(w * 0.27f, h * 0.41f),
        size = Size(w * 0.46f, h * 0.085f)
    )

    val brim = Path().apply {
        moveTo(w * 0.10f, h * 0.54f)
        quadraticTo(w * 0.50f, h * 0.45f, w * 0.90f, h * 0.52f)
        quadraticTo(w * 0.50f, h * 0.60f, w * 0.10f, h * 0.54f)
        close()
    }
    drawPath(brim, color = ink)

    val cy = h * 0.75f
    val r = size.minDimension * 0.145f
    drawCircle(color = accent, radius = r, center = Offset(w * 0.5f, cy), style = Stroke(sw))
    drawLine(accent, Offset(w * 0.5f - r * 1.45f, cy), Offset(w * 0.5f + r * 1.45f, cy), strokeWidth = sw)
    drawLine(accent, Offset(w * 0.5f, cy - r * 1.45f), Offset(w * 0.5f, cy + r * 1.45f), strokeWidth = sw)
}

private fun DrawScope.drawGodfatherEmblem(ink: Color, accent: Color) {
    val w = size.width
    val h = size.height
    val sw = size.minDimension * 0.05f

    drawCircle(color = AgedBrass, radius = size.minDimension * 0.44f, style = Stroke(sw))
    drawCircle(color = AgedBrassDeep, radius = size.minDimension * 0.37f, style = Stroke(sw * 0.55f))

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
    drawPath(crown, color = AgedBrass)

    drawRect(
        color = ink,
        topLeft = Offset(w * 0.24f, h * 0.67f),
        size = Size(w * 0.52f, h * 0.075f)
    )
    drawCircle(color = accent, radius = size.minDimension * 0.06f, center = Offset(w * 0.50f, h * 0.53f))
}

private fun DrawScope.drawDoctorEmblem(ink: Color, accent: Color) {
    val w = size.width
    val h = size.height
    val sw = size.minDimension * 0.05f

    val diamond = Path().apply {
        moveTo(w * 0.50f, h * 0.08f)
        lineTo(w * 0.92f, h * 0.50f)
        lineTo(w * 0.50f, h * 0.92f)
        lineTo(w * 0.08f, h * 0.50f)
        close()
    }
    drawPath(diamond, color = AgedBrass, style = Stroke(width = sw, join = StrokeJoin.Miter))

    val barThickness = size.minDimension * 0.16f
    val barLength = size.minDimension * 0.48f
    drawRoundRect(
        color = accent,
        topLeft = Offset((w - barThickness) / 2f, (h - barLength) / 2f),
        size = Size(barThickness, barLength),
        cornerRadius = CornerRadius(2f, 2f)
    )
    drawRoundRect(
        color = accent,
        topLeft = Offset((w - barLength) / 2f, (h - barThickness) / 2f),
        size = Size(barLength, barThickness),
        cornerRadius = CornerRadius(2f, 2f)
    )
    drawCircle(color = ObsidianBase, radius = size.minDimension * 0.045f, center = Offset(w * 0.50f, h * 0.50f))
}

private fun DrawScope.drawDetectiveEmblem(ink: Color, accent: Color) {
    val w = size.width
    val h = size.height
    val sw = size.minDimension * 0.065f
    val lensCenter = Offset(w * 0.44f, h * 0.43f)
    val lensRadius = size.minDimension * 0.27f

    drawCircle(
        color = accent,
        radius = lensRadius,
        center = lensCenter,
        style = Stroke(width = sw)
    )
    drawCircle(
        color = ink.copy(alpha = 0.7f),
        radius = lensRadius * 0.62f,
        center = lensCenter,
        style = Stroke(width = sw * 0.4f)
    )
    drawCircle(
        color = accent,
        radius = lensRadius * 0.18f,
        center = lensCenter
    )

    val handleStart = Offset(
        lensCenter.x + lensRadius * 0.72f,
        lensCenter.y + lensRadius * 0.72f
    )
    val handleEnd = Offset(w * 0.84f, h * 0.84f)
    drawLine(
        color = accent,
        start = handleStart,
        end = handleEnd,
        strokeWidth = sw * 1.45f,
        cap = StrokeCap.Square
    )
    drawLine(
        color = ink,
        start = Offset(handleStart.x + w * 0.04f, handleStart.y + h * 0.04f),
        end = Offset(handleEnd.x - w * 0.04f, handleEnd.y - h * 0.04f),
        strokeWidth = sw * 0.4f,
        cap = StrokeCap.Square
    )
}

private fun DrawScope.drawVigilanteEmblem(ink: Color, accent: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension * 0.40f
    val sw = size.minDimension * 0.055f

    drawCircle(color = AgedBrass, radius = r, center = Offset(cx, cy), style = Stroke(width = sw))
    drawCircle(color = AgedBrass, radius = r * 0.20f, center = Offset(cx, cy))

    val chamberOrbit = r * 0.56f
    val chamberR = r * 0.19f
    for (i in 0 until 6) {
        val angle = (i * PI / 3.0) - (PI / 2.0)
        val x = cx + (cos(angle) * chamberOrbit).toFloat()
        val y = cy + (sin(angle) * chamberOrbit).toFloat()
        if (i == 0) {
            drawCircle(color = accent, radius = chamberR, center = Offset(x, y))
            drawCircle(color = AgedBrass, radius = chamberR * 0.45f, center = Offset(x, y))
        } else {
            drawCircle(
                color = ink.copy(alpha = 0.75f),
                radius = chamberR,
                center = Offset(x, y),
                style = Stroke(width = sw * 0.7f)
            )
        }
    }
}

private fun DrawScope.drawJesterEmblem(ink: Color, accent: Color) {
    val w = size.width
    val h = size.height
    val sw = size.minDimension * 0.05f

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
    drawPath(cap, color = ink, style = Stroke(width = sw, join = StrokeJoin.Miter))

    val midDiamond = Path().apply {
        moveTo(w * 0.50f, h * 0.50f)
        lineTo(w * 0.62f, h * 0.64f)
        lineTo(w * 0.50f, h * 0.78f)
        lineTo(w * 0.38f, h * 0.64f)
        close()
    }
    drawPath(midDiamond, color = accent)

    val bellR = size.minDimension * 0.065f
    drawCircle(color = accent, radius = bellR, center = Offset(w * 0.18f, h * 0.24f))
    drawCircle(color = OxbloodText, radius = bellR, center = Offset(w * 0.50f, h * 0.18f))
    drawCircle(color = accent, radius = bellR, center = Offset(w * 0.82f, h * 0.24f))

    drawLine(AgedBrass, Offset(w * 0.20f, h * 0.82f), Offset(w * 0.80f, h * 0.82f), strokeWidth = sw)
}

private fun DrawScope.drawCitizenEmblem(ink: Color, accent: Color) {
    val w = size.width
    val h = size.height
    val sw = size.minDimension * 0.055f

    val shield = Path().apply {
        moveTo(w * 0.22f, h * 0.18f)
        lineTo(w * 0.78f, h * 0.18f)
        lineTo(w * 0.78f, h * 0.52f)
        quadraticTo(w * 0.78f, h * 0.76f, w * 0.50f, h * 0.88f)
        quadraticTo(w * 0.22f, h * 0.76f, w * 0.22f, h * 0.52f)
        close()
    }
    drawPath(shield, color = ink, style = Stroke(width = sw, join = StrokeJoin.Miter))

    drawLine(accent, Offset(w * 0.36f, h * 0.32f), Offset(w * 0.36f, h * 0.62f), strokeWidth = sw * 0.9f)
    drawLine(ink, Offset(w * 0.50f, h * 0.28f), Offset(w * 0.50f, h * 0.72f), strokeWidth = sw * 0.9f)
    drawLine(accent, Offset(w * 0.64f, h * 0.32f), Offset(w * 0.64f, h * 0.62f), strokeWidth = sw * 0.9f)
}
