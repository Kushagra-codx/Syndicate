package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.DossierSealEmblem
import com.example.ui.theme.AgedBrass
import com.example.ui.theme.AgedBrassDeep
import com.example.ui.theme.DmSansFontFamily
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.OxbloodCrimson
import com.example.ui.theme.OxbloodText
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SootSurface
import com.example.ui.theme.WarmBrassMuted
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

@Immutable
private data class DustMoteSpec(
    val xSeed: Float,
    val ySeed: Float,
    val depth: Float, // 0.35f (far) .. 1.0f (near)
    val phase: Float,
    val radiusPx: Float,
    val isCrimsonTint: Boolean
)

@Immutable
private data class BuildingSpec(
    val xFraction: Float,
    val widthFraction: Float,
    val heightFraction: Float,
    val layer: Int, // 0 = far skyline, 1 = mid skyline
    val windowCols: Int,
    val windowRows: Int,
    val seed: Int
)

@Immutable
private data class FloatingDossierSpec(
    val xFraction: Float,
    val yFraction: Float,
    val widthDp: Dp,
    val heightDp: Dp,
    val baseRotX: Float,
    val baseRotY: Float,
    val baseRotZ: Float,
    val swingX: Float,
    val swingY: Float,
    val driftSpeed: Float,
    val phase: Float,
    val depthAlpha: Float,
    val accentCrimson: Boolean
)

private val DustMotes: List<DustMoteSpec> = List(38) { i ->
    val seed1 = ((i * 37 + 13) % 100) / 100f
    val seed2 = ((i * 61 + 29) % 100) / 100f
    val depthTier = when (i % 3) {
        0 -> 0.40f
        1 -> 0.72f
        else -> 1.0f
    }
    DustMoteSpec(
        xSeed = seed1,
        ySeed = seed2,
        depth = depthTier,
        phase = i * 0.73f,
        radiusPx = 1.6f + depthTier * 2.8f,
        isCrimsonTint = i % 6 == 0
    )
}

private val NoirSkyline: List<BuildingSpec> = listOf(
    // Far skyline silhouettes (layer 0)
    BuildingSpec(-0.04f, 0.13f, 0.18f, 0, 2, 5, 11),
    BuildingSpec(0.08f, 0.11f, 0.25f, 0, 2, 7, 23),
    BuildingSpec(0.18f, 0.14f, 0.20f, 0, 3, 5, 31),
    BuildingSpec(0.31f, 0.10f, 0.28f, 0, 2, 8, 43),
    BuildingSpec(0.42f, 0.16f, 0.22f, 0, 3, 6, 59),
    BuildingSpec(0.57f, 0.12f, 0.27f, 0, 2, 7, 67),
    BuildingSpec(0.69f, 0.14f, 0.19f, 0, 3, 5, 79),
    BuildingSpec(0.82f, 0.12f, 0.24f, 0, 2, 6, 89),
    BuildingSpec(0.92f, 0.14f, 0.17f, 0, 2, 4, 97),
    // Mid foreground skyline (layer 1 - moves faster for parallax)
    BuildingSpec(-0.06f, 0.14f, 0.14f, 1, 3, 4, 17),
    BuildingSpec(0.12f, 0.10f, 0.17f, 1, 2, 5, 29),
    BuildingSpec(0.26f, 0.12f, 0.12f, 1, 2, 3, 41),
    BuildingSpec(0.64f, 0.11f, 0.15f, 1, 2, 4, 53),
    BuildingSpec(0.77f, 0.13f, 0.19f, 1, 3, 5, 71),
    BuildingSpec(0.89f, 0.15f, 0.13f, 1, 3, 4, 83)
)

private val FloatingDossiers: List<FloatingDossierSpec> = listOf(
    FloatingDossierSpec(
        xFraction = 0.03f,
        yFraction = 0.11f,
        widthDp = 108.dp,
        heightDp = 148.dp,
        baseRotX = 22f,
        baseRotY = 28f,
        baseRotZ = -12f,
        swingX = 14f,
        swingY = 18f,
        driftSpeed = 0.72f,
        phase = 0.3f,
        depthAlpha = 0.86f,
        accentCrimson = true
    ),
    FloatingDossierSpec(
        xFraction = 0.72f,
        yFraction = 0.12f,
        widthDp = 96.dp,
        heightDp = 134.dp,
        baseRotX = 18f,
        baseRotY = -30f,
        baseRotZ = 10f,
        swingX = 12f,
        swingY = 16f,
        driftSpeed = 0.64f,
        phase = 1.9f,
        depthAlpha = 0.78f,
        accentCrimson = false
    ),
    FloatingDossierSpec(
        xFraction = 0.02f,
        yFraction = 0.70f,
        widthDp = 104.dp,
        heightDp = 142.dp,
        baseRotX = -20f,
        baseRotY = 24f,
        baseRotZ = 9f,
        swingX = 13f,
        swingY = 15f,
        driftSpeed = 0.58f,
        phase = 3.4f,
        depthAlpha = 0.80f,
        accentCrimson = false
    ),
    FloatingDossierSpec(
        xFraction = 0.70f,
        yFraction = 0.68f,
        widthDp = 114.dp,
        heightDp = 154.dp,
        baseRotX = -18f,
        baseRotY = -26f,
        baseRotZ = -11f,
        swingX = 15f,
        swingY = 17f,
        driftSpeed = 0.76f,
        phase = 4.8f,
        depthAlpha = 0.88f,
        accentCrimson = true
    )
)

@Composable
fun TitleScreen(
    caseNumber: Int,
    isActive: Boolean,
    onPlayClick: () -> Unit
) {
    val elapsedSeconds = remember { mutableFloatStateOf(0f) }

    // Single frame-synchronized clock; stops completely once user taps PLAY and leaves TitleScreen
    LaunchedEffect(isActive) {
        if (!isActive) return@LaunchedEffect
        var lastNanos = 0L
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val deltaSec = ((frameNanos - lastNanos).coerceAtMost(50_000_000L)) / 1_000_000_000f
                    elapsedSeconds.floatValue += deltaSec
                }
                lastNanos = frameNanos
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBase)
            .testTag("title_screen_root")
    ) {
        // Layer 1 & 3: 3D receding noir city grid, parallax skyline, sweeping searchlights & dust
        NoirPerspectiveBackdrop(
            elapsedSeconds = elapsedSeconds,
            modifier = Modifier.fillMaxSize()
        )

        // Layer 2: 3D-tilted floating noir dossier cards using GPU graphicsLayer 3D projection
        FloatingDossierPlanes(
            elapsedSeconds = elapsedSeconds,
            modifier = Modifier.fillMaxSize()
        )

        // Layer 4: Tight center-only radial scrim directly behind the title/button so edges stay vivid
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val centerScrim = Brush.radialGradient(
                        0.0f to ObsidianBase.copy(alpha = 0.78f),
                        0.32f to ObsidianBase.copy(alpha = 0.56f),
                        0.58f to Color.Transparent,
                        1.0f to Color.Transparent,
                        center = Offset(size.width * 0.5f, size.height * 0.50f),
                        radius = size.maxDimension * 0.56f
                    )
                    onDrawBehind {
                        drawRect(brush = centerScrim)
                    }
                }
        )

        // Foreground Editorial Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top subtle dossier classification strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    thickness = 1.dp,
                    color = AgedBrassDeep.copy(alpha = 0.9f)
                )
                Text(
                    text = "  CASE $caseNumber · CONFIDENTIAL  ",
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        letterSpacing = 2.2.sp
                    ),
                    color = WarmBrassMuted
                )
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    thickness = 1.dp,
                    color = AgedBrassDeep.copy(alpha = 0.9f)
                )
            }

            // Centerpiece Title + Play Button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DossierSealEmblem(
                    modifier = Modifier.size(68.dp),
                    primaryColor = ParchmentCream,
                    accentColor = AgedBrass
                )

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = "TRUST NO ONE",
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        letterSpacing = 4.sp
                    ),
                    color = WarmBrassMuted,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "SYNDICATE",
                    style = TextStyle(
                        fontFamily = FrauncesFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 48.sp,
                        lineHeight = 52.sp,
                        letterSpacing = 3.5.sp
                    ),
                    color = AgedBrass,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.testTag("title_screen_heading")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Fine brass editorial rule with crimson accent diamond center
                Row(
                    modifier = Modifier.width(168.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        thickness = 1.dp,
                        color = AgedBrass.copy(alpha = 0.75f)
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 10.dp)
                            .size(6.dp)
                            .graphicsLayer { rotationZ = 45f }
                            .background(OxbloodCrimson)
                            .border(0.75.dp, AgedBrass)
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        thickness = 1.dp,
                        color = AgedBrass.copy(alpha = 0.75f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "CLANDESTINE PASS & PLAY DOSSIER",
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 10.sp,
                        letterSpacing = 2.sp
                    ),
                    color = ParchmentCream.copy(alpha = 0.80f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(42.dp))

                TitlePlayButton(
                    onClick = onPlayClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 280.dp)
                )
            }

            // Bottom subtle archival edition mark
            Text(
                text = "OFFLINE TABLETOP EDITION · SILENT HAPTICS",
                style = MaterialTheme.typography.labelSmall,
                color = WarmBrassMuted.copy(alpha = 0.75f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun TitlePlayButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = spring(stiffness = 620f, dampingRatio = 0.78f),
        label = "title_play_scale"
    )

    // Outer double-ruled brass editorial frame
    Box(
        modifier = modifier
            .graphicsLayer {
                val scale = scaleState.value
                scaleX = scale
                scaleY = scale
            }
            .border(1.dp, AgedBrass.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
            .padding(4.dp)
    ) {
        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
            interactionSource = interactionSource,
            shape = RoundedCornerShape(3.dp),
            color = AgedBrass,
            border = BorderStroke(1.dp, ParchmentCream.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .testTag("title_play_button")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "PLAY",
                    style = TextStyle(
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        letterSpacing = 5.sp
                    ),
                    color = ObsidianBase
                )
            }
        }
    }
}

@Composable
private fun NoirPerspectiveBackdrop(
    elapsedSeconds: State<Float>,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val horizonY = h * 0.47f

            // Pre-cached Brushes (zero per-frame heap allocations)
            val skyGradient = Brush.verticalGradient(
                0.0f to ObsidianBase,
                0.34f to Color(0xFF171411),
                0.47f to Color(0xFF281815),
                0.56f to Color(0xFF151210),
                1.0f to ObsidianBase
            )
            val crimsonHorizonGlow = Brush.radialGradient(
                0.0f to OxbloodCrimson.copy(alpha = 0.42f),
                0.42f to AgedBrass.copy(alpha = 0.18f),
                1.0f to Color.Transparent,
                center = Offset(w * 0.5f, horizonY),
                radius = w * 0.92f
            )
            val beamBrush1 = Brush.verticalGradient(
                0.0f to AgedBrass.copy(alpha = 0.04f),
                0.52f to AgedBrass.copy(alpha = 0.16f),
                1.0f to AgedBrass.copy(alpha = 0.30f),
                startY = 0f,
                endY = horizonY
            )
            val beamBrush2 = Brush.verticalGradient(
                0.0f to OxbloodCrimson.copy(alpha = 0.03f),
                0.52f to AgedBrass.copy(alpha = 0.12f),
                1.0f to OxbloodCrimson.copy(alpha = 0.24f),
                startY = 0f,
                endY = horizonY
            )

            // Reusable Paths for searchlight cones (zero per-frame allocations)
            val beamPath1 = Path()
            val beamPath2 = Path()

            val farBuildingColor = Color(0xFF13110F)
            val midBuildingColor = Color(0xFF1A1714)
            val farEdgeColor = AgedBrassDeep.copy(alpha = 0.55f)
            val midEdgeColor = AgedBrass.copy(alpha = 0.42f)
            val litWindowGold = AgedBrass.copy(alpha = 0.55f)
            val litWindowCrimson = OxbloodText.copy(alpha = 0.45f)

            onDrawBehind {
                val t = elapsedSeconds.value

                // 1. Nocturnal sky + crimson/brass horizon atmosphere
                drawRect(brush = skyGradient)
                drawRect(brush = crimsonHorizonGlow)

                // Continuous gentle 3D camera sway for unmistakable parallax depth
                val cameraSway = sin(t * 0.45f)
                val vanishX = w * 0.5f + cameraSway * (w * 0.09f)

                // 2. Two sweeping 1950s noir searchlight cones rising behind the skyline
                val beam1OriginX = w * 0.20f
                val beam1Sweep = sin(t * 0.52f + 0.4f) * (w * 0.42f)
                beamPath1.reset()
                beamPath1.moveTo(beam1OriginX - 12f, horizonY)
                beamPath1.lineTo(beam1OriginX + 12f, horizonY)
                beamPath1.lineTo(beam1OriginX + beam1Sweep + w * 0.24f, 0f)
                beamPath1.lineTo(beam1OriginX + beam1Sweep - w * 0.12f, 0f)
                beamPath1.close()
                drawPath(path = beamPath1, brush = beamBrush1)

                val beam2OriginX = w * 0.80f
                val beam2Sweep = cos(t * 0.43f + 1.1f) * (w * 0.40f)
                beamPath2.reset()
                beamPath2.moveTo(beam2OriginX - 12f, horizonY)
                beamPath2.lineTo(beam2OriginX + 12f, horizonY)
                beamPath2.lineTo(beam2OriginX + beam2Sweep + w * 0.14f, 0f)
                beamPath2.lineTo(beam2OriginX + beam2Sweep - w * 0.22f, 0f)
                beamPath2.close()
                drawPath(path = beamPath2, brush = beamBrush2)

                // 3. Multi-layer 3D Parallax Noir Skyline Silhouettes with lit warm-gold windows
                NoirSkyline.forEach { b ->
                    val parallaxShift = if (b.layer == 0) {
                        -cameraSway * (w * 0.025f)
                    } else {
                        -cameraSway * (w * 0.06f)
                    }
                    val bx = b.xFraction * w + parallaxShift
                    val bw = b.widthFraction * w
                    val bh = b.heightFraction * h
                    val by = horizonY - bh

                    drawRect(
                        color = if (b.layer == 0) farBuildingColor else midBuildingColor,
                        topLeft = Offset(bx, by),
                        size = Size(bw, bh)
                    )
                    // Subtle brass rooftop & edge rim highlight
                    drawLine(
                        color = if (b.layer == 0) farEdgeColor else midEdgeColor,
                        start = Offset(bx, by),
                        end = Offset(bx + bw, by),
                        strokeWidth = 1.4f
                    )
                    drawLine(
                        color = (if (b.layer == 0) farEdgeColor else midEdgeColor).copy(alpha = 0.4f),
                        start = Offset(bx, by),
                        end = Offset(bx, horizonY),
                        strokeWidth = 1f
                    )

                    // Sparse warm-gold lit noir office windows
                    val padX = bw * 0.18f
                    val padY = bh * 0.12f
                    val stepX = (bw - padX * 2f) / b.windowCols.coerceAtLeast(1)
                    val stepY = (bh - padY * 2f) / b.windowRows.coerceAtLeast(1)
                    val winW = (stepX * 0.46f).coerceAtLeast(2.5f)
                    val winH = (stepY * 0.36f).coerceAtLeast(2.5f)

                    for (r in 0 until b.windowRows) {
                        for (c in 0 until b.windowCols) {
                            val hash = (b.seed + r * 17 + c * 31) % 11
                            if (hash < 4) {
                                drawRect(
                                    color = if (hash == 0) litWindowCrimson else litWindowGold,
                                    topLeft = Offset(bx + padX + c * stepX, by + padY + r * stepY),
                                    size = Size(winW, winH)
                                )
                            }
                        }
                    }
                }

                // 4. Crisp glowing brass horizon bar
                drawLine(
                    color = AgedBrass.copy(alpha = 0.58f),
                    start = Offset(0f, horizonY),
                    end = Offset(w, horizonY),
                    strokeWidth = 1.8f
                )

                // 5. Receding 3D perspective noir city avenue grid (infinitely advancing toward viewer)
                val floorHeight = h - horizonY
                val longitudinalCount = 10
                for (i in -longitudinalCount..longitudinalCount) {
                    val normalized = i / longitudinalCount.toFloat()
                    val topX = vanishX + normalized * (w * 0.055f)
                    val bottomX = vanishX + normalized * w * 2.2f
                    val distFactor = (1f - abs(normalized)).coerceIn(0.20f, 1f)
                    drawLine(
                        color = AgedBrass.copy(alpha = 0.16f + distFactor * 0.36f),
                        start = Offset(topX, horizonY),
                        end = Offset(bottomX, h),
                        strokeWidth = 1.1f + distFactor * 0.8f
                    )
                }

                val rowCount = 14
                val scrollPhase = (t * 0.42f) % 1f
                for (row in 0 until rowCount) {
                    val linearProgress = (row + scrollPhase) / rowCount.toFloat()
                    val perspectiveY = horizonY + floorHeight * linearProgress.pow(2.4f)
                    val alpha = (0.08f + linearProgress * 0.58f).coerceIn(0.08f, 0.66f)
                    drawLine(
                        color = AgedBrass.copy(alpha = alpha),
                        start = Offset(0f, perspectiveY),
                        end = Offset(w, perspectiveY),
                        strokeWidth = 0.9f + linearProgress * 1.4f
                    )
                }

                // 6. Multi-depth drifting golden & crimson dust motes
                val twoPi = (2.0 * PI).toFloat()
                DustMotes.forEach { mote ->
                    val yProgress = mote.ySeed - t * (0.030f + mote.depth * 0.055f)
                    val wrappedY = ((yProgress % 1f) + 1f) % 1f
                    val swayX = sin(t * (0.55f + mote.depth * 0.45f) + mote.phase) * (20f * mote.depth)
                    val px = mote.xSeed * w + swayX - cameraSway * (18f * mote.depth)
                    val py = wrappedY * h
                    val twinkle = 0.55f + 0.45f * sin(t * 1.6f + mote.phase * twoPi * 0.2f)
                    val alpha = (0.24f + mote.depth * 0.48f) * twinkle
                    drawCircle(
                        color = if (mote.isCrimsonTint) {
                            OxbloodText.copy(alpha = alpha)
                        } else {
                            AgedBrass.copy(alpha = alpha)
                        },
                        radius = mote.radiusPx,
                        center = Offset(px, py)
                    )
                }
            }
        }
    )
}

@Composable
private fun FloatingDossierPlanes(
    elapsedSeconds: State<Float>,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier) {
        val containerW = maxWidth
        val containerH = maxHeight

        FloatingDossiers.forEach { spec ->
            Box(
                modifier = Modifier
                    .offset(
                        x = containerW * spec.xFraction,
                        y = containerH * spec.yFraction
                    )
                    .size(width = spec.widthDp, height = spec.heightDp)
                    .graphicsLayer {
                        val t = elapsedSeconds.value
                        cameraDistance = 11f * density
                        rotationX = spec.baseRotX + sin(t * spec.driftSpeed + spec.phase) * spec.swingX
                        rotationY = spec.baseRotY + cos(t * (spec.driftSpeed * 0.85f) + spec.phase) * spec.swingY
                        rotationZ = spec.baseRotZ + sin(t * 0.38f + spec.phase) * 6f
                        translationY = sin(t * (spec.driftSpeed * 1.1f) + spec.phase) * 26f
                        translationX = cos(t * (spec.driftSpeed * 0.7f) + spec.phase) * 14f
                        alpha = spec.depthAlpha
                    }
                    .drawWithCache {
                        val borderStroke = Stroke(width = 1.6f)
                        val hairlineStroke = Stroke(width = 1.0f)
                        val cardFill = SootSurface.copy(alpha = 0.92f)
                        val accentLineColor = if (spec.accentCrimson) {
                            OxbloodCrimson
                        } else {
                            AgedBrass.copy(alpha = 0.75f)
                        }
                        val borderColor = AgedBrass.copy(alpha = 0.88f)
                        val innerColor = AgedBrassDeep.copy(alpha = 0.85f)
                        val diamondPath = Path().apply {
                            val cx = size.width * 0.5f
                            val cy = size.height * 0.52f
                            val r = size.minDimension * 0.19f
                            moveTo(cx, cy - r)
                            lineTo(cx + r, cy)
                            lineTo(cx, cy + r)
                            lineTo(cx - r, cy)
                            close()
                        }

                        onDrawBehind {
                            drawRect(color = cardFill)
                            drawRect(color = borderColor, style = borderStroke)
                            val inset = 8.dp.toPx()
                            drawRect(
                                color = innerColor,
                                topLeft = Offset(inset, inset),
                                size = Size(
                                    size.width - inset * 2,
                                    size.height - inset * 2
                                ),
                                style = hairlineStroke
                            )
                            // Top crimson or brass classification bar
                            drawLine(
                                color = accentLineColor,
                                start = Offset(inset * 1.8f, inset * 2.3f),
                                end = Offset(size.width - inset * 1.8f, inset * 2.3f),
                                strokeWidth = 2.5.dp.toPx()
                            )
                            // Center embossed noir emblem diamond
                            drawPath(
                                path = diamondPath,
                                color = accentLineColor.copy(alpha = 0.55f)
                            )
                            drawPath(
                                path = diamondPath,
                                color = AgedBrass.copy(alpha = 0.85f),
                                style = hairlineStroke
                            )
                            // Bottom dossier redaction lines
                            for (lineIdx in 0..1) {
                                val yPos = size.height * (0.76f + lineIdx * 0.08f)
                                val endX = if (lineIdx == 1) size.width * 0.64f else size.width - inset * 2f
                                drawLine(
                                    color = AgedBrassDeep.copy(alpha = 0.75f),
                                    start = Offset(inset * 2f, yPos),
                                    end = Offset(endX, yPos),
                                    strokeWidth = 1.2.dp.toPx()
                                )
                            }
                        }
                    }
            )
        }
    }
}
