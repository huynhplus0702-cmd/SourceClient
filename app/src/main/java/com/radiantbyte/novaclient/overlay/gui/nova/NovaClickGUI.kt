package com.radiantbyte.novaclient.overlay.gui.nova

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.radiantbyte.novaclient.game.ModuleCategory
import com.radiantbyte.novaclient.game.ModuleManager
import com.radiantbyte.novaclient.game.Module
import com.radiantbyte.novaclient.overlay.OverlayWindow
import com.radiantbyte.novaclient.ui.theme.NovaColors
import com.radiantbyte.novaclient.util.translatedSelf

class NovaClickGUI : OverlayWindow() {

    private val _layoutParams by lazy {
        super.layoutParams.apply {
            flags =
                flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND or WindowManager.LayoutParams.FLAG_DIM_BEHIND
            if (Build.VERSION.SDK_INT >= 31) {
                blurBehindRadius = 15
            }

            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES

            dimAmount = 0.5f
            windowAnimations = android.R.style.Animation_Dialog
            width = WindowManager.LayoutParams.MATCH_PARENT
            height = WindowManager.LayoutParams.MATCH_PARENT
        }
    }

    override val layoutParams: WindowManager.LayoutParams
        get() = _layoutParams

    @Composable
    override fun Content() {
        // ✅ Quy trình 1: Chọn category
        val selectedCategory = remember { mutableStateOf(ModuleCategory.Combat) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(color = Color.Black.copy(alpha = 0.6f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    try {
                        NovaOverlayManager.dismissOverlayWindow(this@NovaClickGUI)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
        ) {
            ElevatedCard(
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.9f)
                    .shadow(
                        elevation = 16.dp,
                        shape = MaterialTheme.shapes.large,
                        ambientColor = NovaColors.Primary.copy(alpha = 0.3f),
                        spotColor = NovaColors.Primary.copy(alpha = 0.3f)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(color = Color(0xFF1a1a2e))
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Duck Modules",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = {
                                try {
                                    NovaOverlayManager.dismissOverlayWindow(this@NovaClickGUI)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    // ✅ Quy trình 1: Category nằm ngang - Click để chọn
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        items(ModuleCategory.entries) { category ->
                            FilterChip(
                                selected = selectedCategory.value === category,
                                onClick = {
                                    // ✅ Quy trình 1: Chọn category
                                    selectedCategory.value = category
                                },
                                label = {
                                    Text(
                                        text = category.displayName.translatedSelf,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selectedCategory.value === category)
                                            Color.White else Color.White.copy(alpha = 0.7f)
                                    )
                                },
                                colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                    containerColor = NovaColors.SurfaceVariant.copy(alpha = 0.3f),
                                    selectedContainerColor = NovaColors.Primary.copy(alpha = 0.3f),
                                    selectedLabelColor = Color.White,
                                    labelColor = Color.White.copy(alpha = 0.7f)
                                )
                            )
                        }
                    }

                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    // ✅ Quy trình 2: Filter module theo category được chọn
                    val selectedModules = remember(selectedCategory.value) {
                        ModuleManager.modules.filter {
                            !it.private && it.category === selectedCategory.value
                        }
                    }

                    LazyRow(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF0f0f1e))
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        items(selectedModules) { module ->
                            NovaModuleCard(module)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun NovaModuleCard(module: Module) {
        var isPressed = remember { mutableStateOf(false) }
        var expandSettings = remember { mutableStateOf(false) }

        val animatedScale = animateFloatAsState(
            targetValue = if (isPressed.value) 0.95f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessHigh),
            label = "card_scale"
        )

        val backgroundColor = animateColorAsState(
            targetValue = if (module.isEnabled)
                NovaColors.Primary.copy(alpha = 0.2f)
            else
                Color.White.copy(alpha = 0.05f),
            animationSpec = tween(300),
            label = "card_bg"
        )

        val rotateArrow = animateFloatAsState(
            targetValue = if (expandSettings.value) 180f else 0f,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "arrow_rotate"
        )

        val shadowElevation = animateFloatAsState(
            targetValue = if (module.isEnabled) 12f else 4f,
            animationSpec = tween(300),
            label = "shadow_elevation"
        )

        ElevatedCard(
            modifier = Modifier
                .width(160.dp)
                .padding(4.dp)
                .shadow(
                    elevation = shadowElevation.value.dp,
                    shape = MaterialTheme.shapes.medium,
                    ambientColor = if (module.isEnabled) NovaColors.Primary.copy(alpha = 0.4f) else Color.Transparent,
                    spotColor = if (module.isEnabled) NovaColors.Primary.copy(alpha = 0.4f) else Color.Transparent
                )
                .graphicsLayer {
    scaleX = animatedScale.value
    scaleY = animatedScale.value
}
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    isPressed.value = true
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        color = backgroundColor.value,
                        shape = MaterialTheme.shapes.medium
                    )
                    .padding(12.dp)
            ) {
                // ✅ Quy trình 3: Module Header - Hiển thị tên + Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = module.name.translatedSelf,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (module.isEnabled) NovaColors.Primary else Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )

                    // ✅ Quy trình 3: Toggle ON/OFF
                    Switch(
                        checked = module.isEnabled,
                        onCheckedChange = { 
                            module.isEnabled = it
                            isPressed.value = false
                        },
                        modifier = Modifier.size(32.dp),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NovaColors.Primary,
                            checkedTrackColor = NovaColors.Primary.copy(alpha = 0.3f),
                            uncheckedThumbColor = Color.White.copy(alpha = 0.5f),
                            uncheckedTrackColor = Color.White.copy(alpha = 0.1f)
                        )
                    )
                }

                // ✅ Quy trình 4: Settings Button - Click để expand settings
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Settings Icon
                    IconButton(
                        onClick = {
                            // ✅ Quy trình 4: Mở module settings
                            if (module.values.isNotEmpty()) {
                                try {
                                    NovaOverlayManager.showModuleSettings(module)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = if (module.values.isNotEmpty())
                                NovaColors.Secondary else Color.White.copy(alpha = 0.4f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Expand Arrow
                    IconButton(
                        onClick = { expandSettings.value = !expandSettings.value },
                        modifier = Modifier
                            .size(28.dp)
                            .rotate(rotateArrow.value)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = "Expand",
                            tint = NovaColors.Primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // ✅ Quy trình 4: Settings Panel - Hiển thị khi expand
                if (expandSettings.value && module.values.isNotEmpty()) {
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.1f),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Hiển thị settings info
                        Text(
                            text = "Settings (${module.values.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = NovaColors.Primary,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )

                        // Button "Open Settings"
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = NovaColors.Primary.copy(alpha = 0.2f),
                                    shape = MaterialTheme.shapes.small
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    try {
                                        NovaOverlayManager.showModuleSettings(module)
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                }
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Configure",
                                style = MaterialTheme.typography.labelSmall,
                                color = NovaColors.Primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}