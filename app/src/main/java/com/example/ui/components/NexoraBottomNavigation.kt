package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.animation.bounceClick
import com.example.ui.theme.*

enum class NexoraTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val color: Color,
    val testTag: String
) {
    HOME(
        route = "tab_home",
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        color = CategoryHome,
        testTag = "nav_tab_home"
    ),
    PLANNER(
        route = "tab_planner",
        label = "Planner",
        selectedIcon = Icons.Filled.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        color = CategoryPlanner,
        testTag = "nav_tab_planner"
    ),
    LEADERBOARD(
        route = "tab_leaderboard",
        label = "Study Hub",
        selectedIcon = Icons.Filled.WorkspacePremium,
        unselectedIcon = Icons.Outlined.WorkspacePremium,
        color = CategoryStats,
        testTag = "nav_tab_leaderboard"
    ),
    SUBJECTS(
        route = "tab_subjects",
        label = "Subjects",
        selectedIcon = Icons.Filled.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook,
        color = CategorySubjects,
        testTag = "nav_tab_subjects"
    ),
    PROFILE(
        route = "tab_profile",
        label = "Profile",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        color = CategoryProfile,
        testTag = "nav_tab_profile"
    )
}

@Composable
fun NexoraBottomNavigationBar(
    currentTab: NexoraTab,
    onTabSelected: (NexoraTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag("nexora_bottom_navigation"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .height(64.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = RoundedCornerShape(34.dp),
                    spotColor = Color.Black.copy(alpha = 0.28f),
                    ambientColor = Color.Black.copy(alpha = 0.14f)
                )
                .background(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(34.dp)
                )
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(34.dp)
                )
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NexoraTab.entries.forEach { tab ->
                val isSelected = tab == currentTab

                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) tab.color else NexoraTextMuted.copy(alpha = 0.75f),
                    animationSpec = tween(durationMillis = 200),
                    label = "tabIconTint"
                )

                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) NexoraTextPrimary else NexoraTextMuted.copy(alpha = 0.75f),
                    animationSpec = tween(durationMillis = 200),
                    label = "tabLabelColor"
                )

                val indicatorAlpha by animateColorAsState(
                    targetValue = if (isSelected) tab.color.copy(alpha = 0.15f) else Color.Transparent,
                    animationSpec = tween(durationMillis = 200),
                    label = "tabBgColor"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .bounceClick { onTabSelected(tab) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(indicatorAlpha, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = iconTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        color = labelColor,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = 0.1.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
