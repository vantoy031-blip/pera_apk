package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Help
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.SentimentDissatisfied
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CrystalAqua
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.ParaTheme
import com.example.ui.theme.SoftPurple
import com.example.ui.theme.SunshineYellow
import com.example.ui.theme.CoralPayable
import kotlin.math.roundToInt

/**
 * Exact 8 PARA BUDDY emotional states specified for the brand character system.
 * Preserves the exact uploaded IMAGE 02 mascot while adding expressive motion & reaction badges.
 */
enum class BuddyMood(
    val badgeIcon: ImageVector,
    val badgeColor: Color,
    val defaultMessageBn: String
) {
    HAPPY(
        badgeIcon = Icons.Rounded.CheckCircle,
        badgeColor = LimeGreen,
        defaultMessageBn = "টাকা আসছে, প্যারা কমছে!"
    ),
    WORRIED(
        badgeIcon = Icons.Rounded.SentimentDissatisfied,
        badgeColor = CoralPayable,
        defaultMessageBn = "এই পাওনাটা কিন্তু এখনো বাকি!"
    ),
    EXCITED(
        badgeIcon = Icons.Rounded.AutoAwesome,
        badgeColor = SunshineYellow,
        defaultMessageBn = "যাক! অবশেষে টাকা ফেরত এলো!"
    ),
    THINKING(
        badgeIcon = Icons.Rounded.Lightbulb,
        badgeColor = CrystalAqua,
        defaultMessageBn = "ভাই, হিসাবটা একটু দেখে নাও!"
    ),
    SLEEPING(
        badgeIcon = Icons.Rounded.NightsStay,
        badgeColor = SoftPurple,
        defaultMessageBn = "সব হিসাব ঠিক! আজকে শান্তিতে ঘুমাও!"
    ),
    CELEBRATING(
        badgeIcon = Icons.Rounded.Celebration,
        badgeColor = SunshineYellow,
        defaultMessageBn = "অভিনন্দন! সব প্যারা শেষ!"
    ),
    CONFUSED(
        badgeIcon = Icons.Rounded.Help,
        badgeColor = CrystalCyan,
        defaultMessageBn = "এখনো কোনো প্যারা তৈরি হয়নি!"
    ),
    COOL(
        badgeIcon = Icons.Rounded.Verified,
        badgeColor = CrystalAqua,
        defaultMessageBn = "বাহ! হিসাব একদম ঝকঝকে!"
    )
}

/**
 * Displays the EXACT uploaded ORIGINAL PARA LOGO (IMAGE 01) without any distortion or redesign.
 */
@Composable
fun OriginalParaLogo(
    modifier: Modifier = Modifier,
    size: Dp = 52.dp
) {
    Image(
        painter = painterResource(id = R.drawable.para_logo),
        contentDescription = stringResource(R.string.cd_para_logo),
        modifier = modifier.size(size),
        contentScale = ContentScale.Fit
    )
}

/**
 * Displays the EXACT uploaded PARA BUDDY mascot (IMAGE 02) with mood-based gentle animation
 * and crisp floating reaction badge preserving exact character identity.
 */
@Composable
fun ParaBuddyMascot(
    mood: BuddyMood,
    modifier: Modifier = Modifier,
    size: Dp = 110.dp,
    animate: Boolean = true,
    showMoodBadge: Boolean = true
) {
    val infinite = rememberInfiniteTransition(label = "para_buddy_motion")
    val floatY by infinite.animateFloat(
        initialValue = if (animate) -5f else 0f,
        targetValue = if (animate) 5f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mood) {
                    BuddyMood.EXCITED, BuddyMood.CELEBRATING -> 650
                    BuddyMood.SLEEPING -> 2200
                    else -> 1400
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )
    val tilt by infinite.animateFloat(
        initialValue = when {
            !animate -> 0f
            mood == BuddyMood.WORRIED || mood == BuddyMood.CONFUSED -> -5f
            mood == BuddyMood.CELEBRATING || mood == BuddyMood.EXCITED -> -6f
            mood == BuddyMood.SLEEPING -> 3f
            else -> -2.2f
        },
        targetValue = when {
            !animate -> 0f
            mood == BuddyMood.WORRIED || mood == BuddyMood.CONFUSED -> 5f
            mood == BuddyMood.CELEBRATING || mood == BuddyMood.EXCITED -> 6f
            mood == BuddyMood.SLEEPING -> 6f
            else -> 2.2f
        },
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mood) {
                    BuddyMood.WORRIED -> 420
                    BuddyMood.CELEBRATING, BuddyMood.EXCITED -> 550
                    else -> 1800
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tilt"
    )

    val glowAlpha by infinite.animateFloat(
        initialValue = if (animate) 0.25f else 0.35f,
        targetValue = if (animate) 0.55f else 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Soft iridescent crystal halo behind mascot
        Box(
            modifier = Modifier
                .size(size * 0.88f)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            mood.badgeColor.copy(alpha = glowAlpha),
                            CrystalCyan.copy(alpha = glowAlpha * 0.45f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Exact uploaded PARA BUDDY mascot image
        Image(
            painter = painterResource(id = R.drawable.para_buddy),
            contentDescription = stringResource(R.string.cd_para_buddy),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = floatY
                    rotationZ = tilt
                },
            contentScale = ContentScale.Fit
        )

        if (showMoodBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(-4, (floatY * 0.6f).roundToInt() + 2) }
                    .size((size * 0.28f).coerceIn(26.dp, 38.dp))
                    .shadow(6.dp, CircleShape, ambientColor = mood.badgeColor)
                    .clip(CircleShape)
                    .background(mood.badgeColor)
                    .border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = mood.badgeIcon,
                    contentDescription = mood.name,
                    tint = Color.White,
                    modifier = Modifier.size((size * 0.16f).coerceIn(15.dp, 22.dp))
                )
            }
        }
    }
}

/**
 * Playful glass speech bubble paired with PARA BUDDY.
 */
@Composable
fun BuddyBannerCard(
    mood: BuddyMood,
    message: String,
    subtitle: String? = null,
    animate: Boolean = true,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null
) {
    val colors = ParaTheme.colors
    GlassCard(
        modifier = modifier,
        tintColor = if (colors.isDark) colors.glassSurface else Color(0xE0FFFFFF),
        borderColor = mood.badgeColor.copy(alpha = 0.5f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ParaBuddyMascot(
                mood = mood,
                size = 76.dp,
                animate = animate
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(mood.badgeColor.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        ),
                        color = colors.textPrimary
                    )
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                if (action != null) {
                    Box(modifier = Modifier.padding(top = 4.dp)) {
                        action()
                    }
                }
            }
        }
    }
}
