package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CrystalAqua
import com.example.ui.theme.CrystalAquaDark
import com.example.ui.theme.CrystalCyan
import com.example.ui.theme.LimeGreen
import com.example.ui.theme.ParaTheme
import com.example.ui.theme.SoftPurple

enum class MainTab(
    val route: String,
    val labelBn: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val tag: String
) {
    HOME("home", "হোম", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    TRANSACTIONS("transactions", "লেনদেন", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_transactions"),
    ADD("add", "যোগ", Icons.Rounded.Add, Icons.Rounded.Add, "nav_add"),
    PEOPLE("people", "মানুষজন", Icons.Rounded.Group, Icons.Outlined.Group, "nav_people"),
    REPORTS("reports", "রিপোর্ট", Icons.Rounded.Assessment, Icons.Outlined.Assessment, "nav_reports")
}

@Composable
fun FloatingGlassBottomNav(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ParaTheme.colors

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Glass bar container
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = CrystalAqua.copy(alpha = if (colors.isDark) 0.45f else 0.28f),
                    spotColor = SoftPurple.copy(alpha = if (colors.isDark) 0.35f else 0.22f)
                )
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            colors.glassSurfaceStrong,
                            colors.glassSurface
                        )
                    )
                )
                .border(
                    BorderStroke(
                        1.4.dp,
                        Brush.linearGradient(
                            listOf(
                                colors.glassBorder,
                                colors.glassBorderSubtle,
                                colors.glassBorder
                            )
                        )
                    ),
                    RoundedCornerShape(28.dp)
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                NavTabItem(
                    tab = MainTab.HOME,
                    selected = selectedTab == MainTab.HOME,
                    onClick = { onSelectTab(MainTab.HOME) },
                    modifier = Modifier.weight(1f)
                )
                NavTabItem(
                    tab = MainTab.TRANSACTIONS,
                    selected = selectedTab == MainTab.TRANSACTIONS,
                    onClick = { onSelectTab(MainTab.TRANSACTIONS) },
                    modifier = Modifier.weight(1f)
                )
                // Spacer slot for central prominent floating Add button
                Box(modifier = Modifier.weight(1.05f))
                NavTabItem(
                    tab = MainTab.PEOPLE,
                    selected = selectedTab == MainTab.PEOPLE,
                    onClick = { onSelectTab(MainTab.PEOPLE) },
                    modifier = Modifier.weight(1f)
                )
                NavTabItem(
                    tab = MainTab.REPORTS,
                    selected = selectedTab == MainTab.REPORTS,
                    onClick = { onSelectTab(MainTab.REPORTS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Prominent floating crystal Add Transaction button
        Box(
            modifier = Modifier
                .offset(y = (-14).dp)
                .size(62.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = CrystalCyan,
                    spotColor = SoftPurple
                )
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(CrystalCyan, CrystalAqua, LimeGreen)
                    )
                )
                .border(2.5.dp, Color.White, CircleShape)
                .clickable(
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = Color.White.copy(alpha = 0.45f)),
                    onClick = onAddClick
                )
                .testTag(MainTab.ADD.tag),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "নতুন লেনদেন যোগ করুন",
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
private fun NavTabItem(
    tab: MainTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ParaTheme.colors
    val iconColor by animateColorAsState(
        targetValue = if (selected) CrystalAquaDark else colors.textSecondary,
        label = "nav_color"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "nav_scale"
    )
    val activeBg = if (colors.isDark) CrystalCyan.copy(alpha = 0.22f) else CrystalAqua.copy(alpha = 0.16f)

    Column(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) activeBg else Color.Transparent)
            .clickable(
                role = Role.Tab,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = CrystalCyan.copy(alpha = 0.25f)),
                onClick = onClick
            )
            .testTag(tab.tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
            contentDescription = tab.labelBn,
            tint = if (selected && colors.isDark) CrystalCyan else iconColor,
            modifier = Modifier
                .size(23.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        )
        Text(
            text = tab.labelBn,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.sp
            ),
            color = if (selected && colors.isDark) CrystalCyan else iconColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
