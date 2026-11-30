package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.R
import com.example.ui.components.NexoraCreatorCredit
import com.example.ui.components.OfficialLogo
import com.example.ui.theme.NexoraCyan
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val LaunchObsidianTop = Color(0xFF04060E)
private val LaunchObsidianMid = Color(0xFF0A1022)
private val LaunchObsidianBottom = Color(0xFF03050B)
private val LaunchChampagneGold = Color(0xFFF5C76B)
private val LaunchElectricBlue = Color(0xFF3B82F6)
private val LaunchRoyalViolet = Color(0xFF8B5CF6)

/**
 * Cinematic NEXORA LEARN App Launch Animation Screen.
 * Plays a multi-stage orbital crest ignition, Lottie aura burst, brand reveal,
 * and smooth portal zoom transition before entering the app.
 */
@Composable
fun SplashScreen(
    modifier: Modifier = Modifier,
    onSplashFinished: () -> Unit = {}
) {
    // Stage states & animatables
    val logoScale = remember { Animatable(0.38f) }
    val logoAlpha = remember { Animatable(0f) }
    val shockwaveProgress = remember { Animatable(0f) }
    val loadProgress = remember { Animatable(0f) }
    val portalExitScale = remember { Animatable(1f) }
    val portalExitAlpha = remember { Animatable(1f) }

    var showBrandTitle by remember { mutableStateOf(false) }
    var showTopperBadge by remember { mutableStateOf(false) }
    var showFeaturePills by remember { mutableStateOf(false) }
    var statusStageIndex by remember { mutableIntStateOf(0) }

    val statusMessages = remember {
        listOf(
            "Initializing NEXORA Genius Workspace...",
            "Loading 7 GSEB Commerce Subjects & AI Coach...",
            "Ready for 90+ Board Mastery ✨"
        )
    }

    // Continuous ambient orbital rotation
    val infiniteTransition = rememberInfiniteTransition(label = "splash_orbital_motion")
    val orbitAngleDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle_deg"
    )
    val auraPulse by infiniteTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_pulse"
    )

    val lottieComposition by rememberLottieComposition(
        LottieCompositionSpec.RawRes(R.raw.lottie_app_launch)
    )
    val lottieProgress by animateLottieCompositionAsState(
        composition = lottieComposition,
        isPlaying = true,
        iterations = 2
    )

    LaunchedEffect(Unit) {
        // Phase 1: Logo & shockwave ignition
        launch {
            logoAlpha.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            shockwaveProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(950, easing = FastOutSlowInEasing)
            )
        }
        launch {
            loadProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1850, easing = FastOutSlowInEasing)
            )
        }

        // Phase 2: Staggered typography & badge reveal
        delay(260)
        showBrandTitle = true
        delay(220)
        showTopperBadge = true
        statusStageIndex = 1
        delay(240)
        showFeaturePills = true
        delay(550)
        statusStageIndex = 2

        // Phase 3: Hold briefly at 100%, then portal zoom-out into app
        delay(480)
        launch {
            portalExitScale.animateTo(
                targetValue = 1.12f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
        }
        portalExitAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
        )
        onSplashFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(LaunchObsidianTop, LaunchObsidianMid, LaunchObsidianBottom)
                )
            )
            .graphicsLayer {
                scaleX = portalExitScale.value
                scaleY = portalExitScale.value
                alpha = portalExitAlpha.value
            }
            .drawBehind {
                // Architectural starlight grid
                val step = 36.dp.toPx()
                val gridLineColor = Color.White.copy(alpha = 0.025f)
                var x = 0f
                while (x <= size.width) {
                    drawLine(
                        color = gridLineColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f
                    )
                    x += step
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(
                        color = gridLineColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += step
                }

                val center = Offset(size.width / 2f, size.height * 0.40f)

                // Ambient radial glow behind emblem
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NexoraCyan.copy(alpha = 0.20f),
                            LaunchRoyalViolet.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension * 0.56f * auraPulse
                    ),
                    center = center,
                    radius = size.minDimension * 0.56f * auraPulse
                )

                // Expanding ignition shockwave ring
                val wave = shockwaveProgress.value
                if (wave in 0.01f..0.99f) {
                    drawCircle(
                        color = LaunchChampagneGold.copy(alpha = (1f - wave) * 0.55f),
                        radius = (70.dp.toPx()) + (wave * 170.dp.toPx()),
                        center = center,
                        style = Stroke(width = (3.dp.toPx() * (1f - wave)).coerceAtLeast(1f))
                    )
                }
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("splash_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // 1. Center Orbital Emblem + Lottie Launch Corona
            Box(
                modifier = Modifier.size(230.dp),
                contentAlignment = Alignment.Center
            ) {
                // Bundled Lottie Launch Aura
                LottieAnimation(
                    composition = lottieComposition,
                    progress = { lottieProgress },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("splash_launch_lottie")
                )

                // Dual Counter-Rotating Orbital Rings + Energy Satellites
                Canvas(
                    modifier = Modifier
                        .size(204.dp)
                        .graphicsLayer {
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                            alpha = logoAlpha.value
                        }
                ) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val outerRadius = size.minDimension / 2f - 6.dp.toPx()
                    val innerRadius = outerRadius - 18.dp.toPx()

                    // Subtle base tracks
                    drawCircle(
                        color = Color.White.copy(alpha = 0.08f),
                        radius = outerRadius,
                        center = c,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                    drawCircle(
                        color = LaunchChampagneGold.copy(alpha = 0.14f),
                        radius = innerRadius,
                        center = c,
                        style = Stroke(width = 1.dp.toPx())
                    )

                    // Sweeping glowing cyan arc
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                NexoraCyan.copy(alpha = 0.85f),
                                LaunchChampagneGold,
                                Color.Transparent
                            ),
                            center = c
                        ),
                        startAngle = orbitAngleDeg,
                        sweepAngle = 115f,
                        useCenter = false,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Orbiting gold & cyan nodes
                    val rad1 = Math.toRadians(orbitAngleDeg.toDouble())
                    val node1 = Offset(
                        x = c.x + (outerRadius * cos(rad1)).toFloat(),
                        y = c.y + (outerRadius * sin(rad1)).toFloat()
                    )
                    drawCircle(
                        color = LaunchChampagneGold.copy(alpha = 0.35f),
                        radius = 8.dp.toPx(),
                        center = node1
                    )
                    drawCircle(
                        color = LaunchChampagneGold,
                        radius = 3.8.dp.toPx(),
                        center = node1
                    )

                    val rad2 = Math.toRadians((-orbitAngleDeg * 1.3f + 180f).toDouble())
                    val node2 = Offset(
                        x = c.x + (innerRadius * cos(rad2)).toFloat(),
                        y = c.y + (innerRadius * sin(rad2)).toFloat()
                    )
                    drawCircle(
                        color = NexoraCyan.copy(alpha = 0.35f),
                        radius = 7.dp.toPx(),
                        center = node2
                    )
                    drawCircle(
                        color = NexoraCyan,
                        radius = 3.2.dp.toPx(),
                        center = node2
                    )
                }

                // Official NEXORA Logo with Spring Scale Reveal
                Box(
                    modifier = Modifier.graphicsLayer {
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                        alpha = logoAlpha.value
                    }
                ) {
                    OfficialLogo(size = 122.dp)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Animated NEXORA LEARN Wordmark
            AnimatedVisibility(
                visible = showBrandTitle,
                enter = fadeIn(tween(420)) +
                    slideInVertically(tween(420, easing = FastOutSlowInEasing)) { it / 2 } +
                    scaleIn(initialScale = 0.92f, animationSpec = tween(420))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NEXORA LEARN",
                        color = Color.White,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 3.2.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "તમારી મહેનત • સ્માર્ટ સિસ્ટમ • 90+ બોર્ડ ટોપર",
                        color = Color(0xFFB4C3DC),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.4.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Genius Topper Edition Golden Badge Pill
            AnimatedVisibility(
                visible = showTopperBadge,
                enter = fadeIn(tween(380)) +
                    slideInVertically(tween(380, easing = FastOutSlowInEasing)) { it / 2 }
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = LaunchChampagneGold.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, LaunchChampagneGold.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(LaunchChampagneGold)
                        )
                        Text(
                            text = "GENIUS TOPPER EDITION • CLASS 12 COMMERCE",
                            color = LaunchChampagneGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.2.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 4. Staggered Feature Pills
            AnimatedVisibility(
                visible = showFeaturePills,
                enter = fadeIn(tween(360)) + slideInVertically(tween(360)) { it / 2 }
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LaunchFeaturePill(text = "7 GSEB Subjects", accent = NexoraCyan)
                    LaunchFeaturePill(text = "Nexora AI Coach", accent = LaunchRoyalViolet)
                    LaunchFeaturePill(text = "Live XP & Ranks", accent = LaunchChampagneGold)
                }
            }

            Spacer(modifier = Modifier.height(34.dp))

            // 5. Sleek Animated Launch Progress Bar + Live Status Text
            Column(
                modifier = Modifier.fillMaxWidth(0.82f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedContent(
                        targetState = statusMessages[statusStageIndex.coerceIn(0, statusMessages.lastIndex)],
                        transitionSpec = {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                        },
                        label = "splash_status_text",
                        modifier = Modifier.weight(1f)
                    ) { message ->
                        Text(
                            text = message,
                            color = Color(0xFF94A3B8),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "${(loadProgress.value * 100).roundToInt()}%",
                        color = NexoraCyan,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(loadProgress.value.coerceIn(0.04f, 1f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        NexoraCyan,
                                        LaunchElectricBlue,
                                        LaunchChampagneGold
                                    )
                                )
                            )
                    )
                }
            }
        }

        // Creator Credit Footer
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
                .graphicsLayer { alpha = logoAlpha.value }
        ) {
            NexoraCreatorCredit()
        }
    }
}

@Composable
private fun LaunchFeaturePill(
    text: String,
    accent: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0E172E).copy(alpha = 0.85f))
            .border(1.dp, accent.copy(alpha = 0.32f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = accent,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
