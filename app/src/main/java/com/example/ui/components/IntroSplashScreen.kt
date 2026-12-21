package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CrystalAqua
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.ParaTheme
import com.example.ui.theme.SoftPurple
import com.example.ui.theme.SunshineYellow
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/**
 * 6-Scene cinematic funny PARA intro animation (~4 seconds).
 * Scene 1: PARA BUDDY appears checking empty wallet
 * Scene 2: Coins & symbols orbit around the mascot
 * Scene 3: Mascot looks confused & reacts humorously
 * Scene 4: Playful crystal particle burst
 * Scene 5: Reveal ORIGINAL uploaded PARA LOGO
 * Scene 6: Show slogan "হিসাবের প্যারা, এবার কন্ট্রোলে!"
 */
@Composable
fun IntroSplashScreen(
    onFinished: () -> Unit,
    onRevealSound: () -> Unit = {}
) {
    val colors = ParaTheme.colors
    var scene by remember { mutableIntStateOf(1) }
    val burstProgress = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.3f) }

    LaunchedEffect(Unit) {
        delay(650)
        scene = 2
        delay(650)
        scene = 3
        delay(700)
        scene = 4
        burstProgress.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
        scene = 5
        onRevealSound()
        logoScale.animateTo(
            1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
        delay(400)
        scene = 6
        delay(1050)
        onFinished()
    }

    CrystalBackground(
        modifier = Modifier
            .fillMaxSize()
            .testTag("intro_splash_screen")
    ) {
        // Animated coin / crystal particle layer
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.44f)
            if (scene in 2..3) {
                val count = 8
                val baseRadius = size.minDimension * 0.30f
                for (i in 0 until count) {
                    val angle = (i * 45.0 + scene * 25.0) * (Math.PI / 180.0)
                    val p = Offset(
                        x = center.x + (cos(angle) * baseRadius).toFloat(),
                        y = center.y + (sin(angle) * baseRadius * 0.7f).toFloat()
                    )
                    drawCircle(
                        color = if (i % 2 == 0) SunshineYellow else CrystalCyan,
                        radius = if (i % 2 == 0) 14f else 10f,
                        center = p
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.8f),
                        radius = if (i % 2 == 0) 5f else 4f,
                        center = Offset(p.x - 3f, p.y - 3f)
                    )
                }
            }
            if (scene == 4) {
                val progress = burstProgress.value
                val count = 18
                for (i in 0 until count) {
                    val angle = (i * (360.0 / count)) * (Math.PI / 180.0)
                    val dist = progress * size.minDimension * 0.52f
                    val p = Offset(
                        x = center.x + (cos(angle) * dist).toFloat(),
                        y = center.y + (sin(angle) * dist).toFloat()
                    )
                    val c = when (i % 4) {
                        0 -> CrystalCyan
                        1 -> SunshineYellow
                        2 -> LimeGreen
                        else -> SoftPurple
                    }
                    drawCircle(
                        color = c.copy(alpha = (1f - progress).coerceIn(0f, 1f)),
                        radius = (18f * (1f - progress * 0.5f)).coerceAtLeast(4f),
                        center = p
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AnimatedContent(
                targetState = scene,
                transitionSpec = {
                    (fadeIn(tween(280)) + scaleIn(initialScale = 0.85f)) togetherWith fadeOut(tween(220))
                },
                label = "intro_scene"
            ) { activeScene ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (activeScene) {
                        1 -> {
                            ParaBuddyMascot(mood = BuddyMood.THINKING, size = 185.dp)
                            Text(
                                text = "পকেটটা একটু চেক করি...",
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                        2 -> {
                            ParaBuddyMascot(mood = BuddyMood.EXCITED, size = 195.dp)
                            Text(
                                text = "৳ কয়েনগুলো কোথায় উড়ে যাচ্ছে?!",
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                        3 -> {
                            ParaBuddyMascot(mood = BuddyMood.CONFUSED, size = 195.dp)
                            Text(
                                text = "উফ! কার কাছে যেন কত পাইলাম?",
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                        4 -> {
                            Box(
                                modifier = Modifier
                                    .size(160.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(CrystalCyan.copy(alpha = 0.5f), SoftPurple.copy(alpha = 0.2f), Color.Transparent)
                                        )
                                    )
                            )
                            Text(
                                text = "ক্লিন হিসাবের জাদু!",
                                style = MaterialTheme.typography.titleLarge,
                                color = CrystalAqua
                            )
                        }
                        5, 6 -> {
                            Box(
                                modifier = Modifier
                                    .size(210.dp)
                                    .graphicsLayer {
                                        scaleX = logoScale.value
                                        scaleY = logoScale.value
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                OriginalParaLogo(size = 205.dp)
                            }
                            if (activeScene == 6) {
                                GlassCard(
                                    shape = RoundedCornerShape(24.dp),
                                    borderColor = CrystalCyan.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = stringResource(R.string.brand_slogan),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp
                                        ),
                                        color = colors.textPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.developer_credit),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Skip Intro button (accessible 48dp touch target)
        TextButton(
            onClick = onFinished,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(12.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(colors.glassSurface.copy(alpha = 0.75f))
                .border(1.dp, colors.glassBorder, RoundedCornerShape(18.dp))
                .testTag("skip_intro_button")
        ) {
            Text(
                text = "স্কিপ",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary
            )
        }
    }
}
