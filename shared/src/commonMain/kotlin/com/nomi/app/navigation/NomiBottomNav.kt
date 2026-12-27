package com.nomi.app.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.theme.LocalIsDarkTheme
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiTextStyles
import com.nomi.app.navigation.MainTab
import com.nomi.app.resources.Res
import com.nomi.app.resources.nav_home
import com.nomi.app.resources.nav_profile
import com.nomi.app.resources.nav_statistics
import org.jetbrains.compose.resources.stringResource

/**
 * Floating glassmorphic bottom navigation bar.
 *
 * Detached from the screen edges, semi-transparent layered "glass" surface with a
 * gradient highlight and hairline border, soft shadow, and spring-based
 * micro-interactions (icon pop + expanding pill behind the selected tab).
 *
 * Content is expected to scroll underneath — the translucent surface tints it.
 */
@Composable
fun NomiBottomNav(
    currentTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(28.dp)

    // Glass layers: translucent base + top-down white sheen, like light hitting glass
    val glassBase = NomiColors.Surface.copy(alpha = if (isDark) 0.82f else 0.78f)
    val glassSheen = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.07f else 0.55f),
            Color.White.copy(alpha = 0f)
        )
    )
    val glassBorder = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.18f else 0.9f),
            NomiColors.NavBorder.copy(alpha = 0.4f)
        )
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp)
            .padding(bottom = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = shape,
                    ambientColor = NomiColors.ShadowColor,
                    spotColor = NomiColors.ShadowColor
                )
                .clip(shape)
                .background(glassBase)
                .background(glassSheen)
                .border(width = 1.dp, brush = glassBorder, shape = shape)
        ) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    NavItem(
                        tab = tab,
                        isSelected = currentTab == tab,
                        onClick = { onTabSelected(tab) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun NavItem(
    tab: MainTab,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // Springy pop on selection, gentle squash while pressed
    val iconScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.88f
            isSelected -> 1.12f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    )

    // Pill expands from the center behind the selected icon
    val pillProgress by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    )

    val contentColor by animateColorAsState(
        targetValue = if (isSelected) NomiColors.NavActive
        else NomiColors.NavInactive.copy(alpha = 0.5f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
    )
    val pillColor = NomiColors.NavActiveBg

    Column(
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier.size(48.dp, 30.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        scaleX = pillProgress
                        scaleY = 0.6f + 0.4f * pillProgress
                        alpha = pillProgress
                    }
                    .clip(RoundedCornerShape(100.dp))
                    .background(pillColor)
            )
            Box(
                modifier = Modifier.graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
            ) {
                when (tab) {
                    MainTab.Home -> HomeIcon(color = contentColor)
                    MainTab.Statistics -> StatisticsIcon(color = contentColor)
                    MainTab.Profile -> ProfileIcon(color = contentColor)
                }
            }
        }

        val label = when (tab) {
            MainTab.Home -> stringResource(Res.string.nav_home)
            MainTab.Statistics -> stringResource(Res.string.nav_statistics)
            MainTab.Profile -> stringResource(Res.string.nav_profile)
        }
        Text(
            text = label,
            style = NomiTextStyles.navLabel.copy(
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold
            ),
            color = contentColor
        )
    }
}

/**
 * Home icon - card with lines
 */
@Composable
private fun HomeIcon(color: Color) {
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Card shape
        Box(
            modifier = Modifier
                .size(14.dp, 9.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        // Line below
        Box(
            modifier = Modifier
                .size(14.dp, 3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color.copy(alpha = color.alpha * 0.5f))
        )
    }
}

/**
 * Statistics icon - bar chart
 */
@Composable
private fun StatisticsIcon(color: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.padding(bottom = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(4.dp, 9.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Box(
            modifier = Modifier
                .size(4.dp, 16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Box(
            modifier = Modifier
                .size(4.dp, 12.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
    }
}

/**
 * Profile icon - avatar shape
 */
@Composable
private fun ProfileIcon(color: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.padding(bottom = 2.dp)
    ) {
        // Head circle
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        // Body shape
        Box(
            modifier = Modifier
                .size(16.dp, 8.dp)
                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                .background(color)
        )
    }
}
