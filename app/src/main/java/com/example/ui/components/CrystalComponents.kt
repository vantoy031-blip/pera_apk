package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CrystalAqua
import com.example.ui.theme.CrystalAquaDark
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.ParaTheme
import com.example.ui.theme.SoftPurple
import com.example.ui.theme.SunshineYellow

/**
 * Full-screen luminous iridescent crystal atmosphere background.
 */
@Composable
fun CrystalBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = ParaTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(colors.bgTop, colors.bgMid, colors.bgBottomLeft)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Soft floating iridescent crystal orbs
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.orbAqua, Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.08f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.12f, size.height * 0.08f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.orbPurple, Color.Transparent),
                    center = Offset(size.width * 0.92f, size.height * 0.24f),
                    radius = size.width * 0.58f
                ),
                radius = size.width * 0.58f,
                center = Offset(size.width * 0.92f, size.height * 0.24f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.orbLime, Color.Transparent),
                    center = Offset(size.width * 0.18f, size.height * 0.72f),
                    radius = size.width * 0.55f
                ),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.18f, size.height * 0.72f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.orbYellow, Color.Transparent),
                    center = Offset(size.width * 0.86f, size.height * 0.85f),
                    radius = size.width * 0.50f
                ),
                radius = size.width * 0.50f,
                center = Offset(size.width * 0.86f, size.height * 0.85f)
            )
        }
        content()
    }
}

/**
 * Frosted crystal glass card with layered depth, specular top highlight, and crisp readability.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    strong: Boolean = false,
    tintColor: Color? = null,
    borderColor: Color? = null,
    elevation: Dp = 8.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val colors = ParaTheme.colors
    val baseFill = tintColor ?: if (strong) colors.glassSurfaceStrong else colors.glassSurface
    val rimBorder = borderColor ?: colors.glassBorder
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.975f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glass_card_scale"
    )

    val clickMod = if (onClick != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = CrystalCyan.copy(alpha = 0.25f)),
                onClick = onClick
            )
    } else Modifier

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = if (colors.isDark) Color(0xFF000000) else Color(0xFF0088B8).copy(alpha = 0.16f),
                spotColor = if (colors.isDark) Color(0xFF00B8D9).copy(alpha = 0.2f) else Color(0xFF0088B8).copy(alpha = 0.18f)
            )
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        baseFill,
                        baseFill.copy(alpha = (baseFill.alpha - 0.10f).coerceAtLeast(0.55f))
                    ),
                    start = Offset.Zero,
                    end = Offset(600f, 600f)
                )
            )
            .border(
                border = BorderStroke(
                    width = 1.25.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            rimBorder,
                            colors.glassBorderSubtle,
                            rimBorder.copy(alpha = 0.45f)
                        )
                    )
                ),
                shape = shape
            )
            .drawBehind {
                // Glossy crystal specular top highlight line
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (colors.isDark) 0.14f else 0.55f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.28f
                    ),
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                )
            }
            .then(clickMod)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Organic leaf-inspired crystal glass card used in Reports & Analytics.
 */
fun LeafCardShape(flip: Boolean = false): Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val rLarge = minOf(w, h) * 0.28f
    val rSmall = 14f
    if (!flip) {
        moveTo(rSmall, 0f)
        lineTo(w - rLarge, 0f)
        quadraticTo(w, 0f, w, rLarge)
        lineTo(w, h - rSmall)
        quadraticTo(w, h, w - rSmall, h)
        lineTo(rLarge, h)
        quadraticTo(0f, h, 0f, h - rLarge)
        lineTo(0f, rSmall)
        quadraticTo(0f, 0f, rSmall, 0f)
    } else {
        moveTo(rLarge, 0f)
        lineTo(w - rSmall, 0f)
        quadraticTo(w, 0f, w, rSmall)
        lineTo(w, h - rLarge)
        quadraticTo(w, h, w - rLarge, h)
        lineTo(rSmall, h)
        quadraticTo(0f, h, 0f, h - rSmall)
        lineTo(0f, rLarge)
        quadraticTo(0f, 0f, rLarge, 0f)
    }
    close()
}

/**
 * Floating glossy crystal button with press animation and iridescent edge highlight.
 */
@Composable
fun CrystalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    gradientColors: List<Color> = listOf(CrystalCyan, CrystalAqua, SoftPurple),
    contentColor: Color = Color.White,
    shape: Shape = RoundedCornerShape(22.dp),
    testTag: String? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "crystal_btn_scale"
    )
    val effectiveColors = if (enabled) gradientColors else listOf(Color(0xFF9FB4C7), Color(0xFF8399AE))
    val baseModifier = if (testTag != null) modifier.testTag(testTag) else modifier

    Box(
        modifier = baseModifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 48.dp)
            .shadow(
                elevation = if (pressed) 3.dp else 10.dp,
                shape = shape,
                ambientColor = effectiveColors.first().copy(alpha = 0.45f),
                spotColor = effectiveColors.last().copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = effectiveColors,
                    start = Offset.Zero,
                    end = Offset(400f, 200f)
                )
            )
            .border(
                width = 1.4.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.92f),
                        Color.White.copy(alpha = 0.25f),
                        Color.White.copy(alpha = 0.72f)
                    )
                ),
                shape = shape
            )
            .drawBehind {
                // Crystal top glossy reflection pill
                val path = Path().apply {
                    moveTo(size.width * 0.08f, size.height * 0.14f)
                    lineTo(size.width * 0.92f, size.height * 0.14f)
                    quadraticTo(size.width * 0.95f, size.height * 0.40f, size.width * 0.85f, size.height * 0.44f)
                    lineTo(size.width * 0.15f, size.height * 0.44f)
                    quadraticTo(size.width * 0.05f, size.height * 0.40f, size.width * 0.08f, size.height * 0.14f)
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.42f),
                            Color.White.copy(alpha = 0.04f)
                        )
                    )
                )
            }
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White.copy(alpha = 0.35f)),
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides contentColor
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    }
}

@Composable
fun CrystalSecondaryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selectedGradient: List<Color> = listOf(CrystalAqua, CrystalAquaDark),
    testTag: String? = null
) {
    val colors = ParaTheme.colors
    val shape = RoundedCornerShape(18.dp)
    val baseMod = if (testTag != null) modifier.testTag(testTag) else modifier

    Surface(
        modifier = baseMod
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(shape)
            .clickable(role = Role.Tab, onClick = onClick),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) Color.White.copy(alpha = 0.9f) else colors.glassBorderSubtle
        ),
        shadowElevation = if (selected) 6.dp else 0.dp
    ) {
        Box(
            modifier = Modifier
                .background(
                    if (selected) {
                        Brush.linearGradient(selectedGradient)
                    } else {
                        Brush.linearGradient(
                            listOf(colors.glassSurface, colors.glassSurface.copy(alpha = 0.72f))
                        )
                    }
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (selected) Color.White else colors.textSecondary
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp
                    ),
                    color = if (selected) Color.White else colors.textPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun GlassBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = color,
            maxLines = 1
        )
    }
}

/**
 * Simple horizontal crystal progress bar with rounded pill ends.
 */
@Composable
fun CrystalProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp,
    trackColor: Color = ParaTheme.colors.glassBorderSubtle,
    gradient: List<Color> = listOf(LimeGreen, CrystalCyan, SunshineYellow)
) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .heightIn(min = height)
            .clip(RoundedCornerShape(height))
    ) {
        val corner = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = trackColor.copy(alpha = 0.4f), cornerRadius = corner)
        if (clamped > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(gradient),
                size = size.copy(width = (size.width * clamped).coerceAtLeast(size.height)),
                cornerRadius = corner
            )
            // Gloss line
            drawRoundRect(
                color = Color.White.copy(alpha = 0.35f),
                topLeft = Offset(2f, size.height * 0.15f),
                size = size.copy(
                    width = ((size.width * clamped) - 4f).coerceAtLeast(0f),
                    height = size.height * 0.25f
                ),
                cornerRadius = corner
            )
        }
        drawRoundRect(
            color = Color.White.copy(alpha = 0.55f),
            cornerRadius = corner,
            style = Stroke(width = 1.dp.toPx())
        )
    }
}
