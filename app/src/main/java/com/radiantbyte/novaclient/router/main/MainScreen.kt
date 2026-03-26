package com.radiantbyte.novaclient.router.main

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.radiantbyte.novaclient.R
import com.radiantbyte.novaclient.ui.theme.NovaColors
import com.radiantbyte.novaclient.viewmodel.MainScreenViewModel

// ==================== Color Theme (Green Tone) ====================
object GreenTheme {
    val Primary = Color(0xFF10B981)      // Emerald Green
    val PrimaryDark = Color(0xFF059669)  // Dark Emerald
    val PrimaryLight = Color(0xFF34D399) // Light Emerald
    val SecondaryBg = Color(0xFF0F3B3B)  // Dark Green BG
    val BorderLight = Color(0xFF34D399).copy(alpha = 0.3f)
    val TextPrimary = Color.White
    val TextSecondary = Color(0xFF9CA3AF)
}

@Immutable
enum class MainScreenPages(
    val label: String,
    val icon: ImageVector,
    val content: @Composable () -> Unit
) {
    HomePage(
        label = "Home",
        icon = Icons.Rounded.Home,
        content = { HomePageContent() }
    ),
    AccountPage(
        label = "Account",
        icon = Icons.Rounded.AccountCircle,
        content = { AccountPageContent() }
    ),
    ServerPage(
        label = "Servers",
        icon = Icons.Rounded.Storage,
        content = { ServerPageContent() }
    ),
    RealmsPage(
        label = "Realms",
        icon = Icons.Rounded.Cloud,
        content = { RealmsPageContent() }
    ),
    SettingsPage(
        label = "Settings",
        icon = Icons.Rounded.Settings,
        content = { SettingsPageContent() }
    )
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun MainScreen() {
    val mainScreenViewModel: MainScreenViewModel = viewModel()
    val selectedPage by mainScreenViewModel.selectedPage.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NovaColors.Background)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // ==================== Navigation Bar (Horizontal Tabs) ====================
            NavigationTabBar(
                pages = MainScreenPages.entries,
                selectedPage = selectedPage,
                onPageSelected = { page ->
                    if (selectedPage != page) {
                        mainScreenViewModel.selectPage(page)
                    }
                }
            )

            // ==================== Main Content Area ====================
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = selectedPage,
                    transitionSpec = {
                        slideInHorizontally(
                            initialOffsetX = { it },
                            animationSpec = tween(400, easing = FastOutSlowInEasing)
                        ) + fadeIn(animationSpec = tween(400)) togetherWith
                                slideOutHorizontally(
                                    targetOffsetX = { -it },
                                    animationSpec = tween(400, easing = FastOutSlowInEasing)
                                ) + fadeOut(animationSpec = tween(400))
                    },
                    label = "page_transition",
                    modifier = Modifier.fillMaxSize()
                ) { currentPage ->
                    currentPage.content()
                }
            }
        }
    }
}

@Composable
private fun NavigationTabBar(
    pages: List<MainScreenPages>,
    selectedPage: MainScreenPages,
    onPageSelected: (MainScreenPages) -> Unit
) {
    val tabItemHeight = 60.dp
    val horizontalPadding = 12.dp
    val cardHeight = 48.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(tabItemHeight)
            .background(
                color = GreenTheme.SecondaryBg.copy(alpha = 0.8f),
                shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
            )
            .border(
                width = 1.5.dp,
                color = GreenTheme.BorderLight,
                shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
            )
            .padding(horizontal = horizontalPadding, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            pages.forEach { page ->
                NavigationTabItem(
                    page = page,
                    isSelected = selectedPage == page,
                    onClick = { onPageSelected(page) },
                    modifier = Modifier
                        .weight(1f)
                        .height(cardHeight)
                )
            }
        }
    }
}

@Composable
private fun NavigationTabItem(
    page: MainScreenPages,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) {
            GreenTheme.Primary
        } else {
            Color(0xFF1F1F1F).copy(alpha = 0.5f)
        },
        animationSpec = tween(300, easing = FastOutSlowInEasing)
    )

    val textColor by animateColorAsState(
        targetValue = if (isSelected) {
            GreenTheme.TextPrimary
        } else {
            GreenTheme.TextSecondary
        },
        animationSpec = tween(300, easing = FastOutSlowInEasing)
    )

    val borderColor by animateColorAsState(
        targetValue = if (isSelected) {
            GreenTheme.PrimaryLight
        } else {
            GreenTheme.BorderLight
        },
        animationSpec = tween(300, easing = FastOutSlowInEasing)
    )

    val elevationValue by animateDpAsState(
        targetValue = if (isSelected) 6.dp else 0.dp,
        animationSpec = tween(300, easing = FastOutSlowInEasing)
    )

    Card(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .border(
                width = 1.5.dp,
                color = borderColor,
                shape = RoundedCornerShape(10.dp)
            ),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = bgColor
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = elevationValue
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = page.icon,
                    contentDescription = page.label,
                    tint = textColor,
                    modifier = Modifier.size(20.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = page.label,
                    color = textColor,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = if (isSelected) 13.sp else 12.sp,
                    maxLines = 1
                )
            }
        }
    }
}