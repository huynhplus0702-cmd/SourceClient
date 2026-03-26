package com.radiantbyte.novaclient.overlay.gui.nova

import android.view.WindowManager
import com.radiantbyte.novaclient.overlay.OverlayWindow
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radiantbyte.novaclient.game.*
import com.radiantbyte.novaclient.ui.theme.NovaColors
import com.radiantbyte.novaclient.util.translatedSelf

class NovaModuleSettingsOverlay(
    private val module: Module
) : OverlayWindow() {

    override val layoutParams: WindowManager.LayoutParams by lazy {
        WindowManager.LayoutParams().apply {
            type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
            width = WindowManager.LayoutParams.MATCH_PARENT
            height = WindowManager.LayoutParams.MATCH_PARENT
            format = android.graphics.PixelFormat.TRANSLUCENT
        }
    }

    @Composable
    override fun Content() {
        var isVisible by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            isVisible = true
        }

        // Transparent background
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .pointerInput(Unit) {
                    detectTapGestures {
                        try {
                            NovaOverlayManager.dismissOverlayWindow(this@NovaModuleSettingsOverlay)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
        ) {
            // Main settings container
            AnimatedVisibility(
                visible = isVisible,
                enter = fadeIn(animationSpec = tween(400)) + scaleIn(
                    initialScale = 0.9f,
                    animationSpec = tween(400)
                ),
                exit = fadeOut(animationSpec = tween(300)) + scaleOut(
                    targetScale = 0.9f,
                    animationSpec = tween(300)
                ),
                modifier = Modifier.align(Alignment.Center)
            ) {
                NovaSettingsPanel(
                    module = module,
                    onDismiss = {
                        try {
                            NovaOverlayManager.dismissOverlayWindow(this@NovaModuleSettingsOverlay)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun NovaSettingsPanel(
    module: Module,
    onDismiss: () -> Unit
) {
    val shadowElevation = animateFloatAsState(
        targetValue = 16f,
        animationSpec = tween(400),
        label = "shadow_elevation"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth(0.9f)
            .heightIn(max = 600.dp)
            .shadow(
                elevation = shadowElevation.value.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = NovaColors.Primary.copy(alpha = 0.3f),
                spotColor = NovaColors.Primary.copy(alpha = 0.3f)
            )
            .background(
                color = Color(0xFF1a1a2e),
                shape = RoundedCornerShape(20.dp)
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        NovaColors.Primary.copy(alpha = 0.5f),
                        NovaColors.Secondary.copy(alpha = 0.3f),
                        NovaColors.Accent.copy(alpha = 0.2f)
                    )
                ),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { /* Prevent click through */ }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            NovaSettingsHeader(
                module = module,
                onDismiss = onDismiss
            )

            // Divider with glow
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                NovaColors.Primary.copy(alpha = 0.5f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Settings content
            if (module.values.isEmpty()) {
                NovaEmptyState()
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(4.dp)
                ) {
                    items(module.values) { value ->
                        NovaConfigurationItem(value = value)
                    }
                }
            }
        }
    }
}

@Composable
private fun NovaSettingsHeader(
    module: Module,
    onDismiss: () -> Unit
) {
    var isShortcutEnabled by remember { mutableStateOf(module.isShortcutDisplayed) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = module.name.translatedSelf,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = module.category.displayName,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.7f)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Shortcut toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Shortcut",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isShortcutEnabled) NovaColors.Primary else Color.White.copy(alpha = 0.6f),
                    fontWeight = FontWeight.SemiBold
                )

                Switch(
                    checked = isShortcutEnabled,
                    onCheckedChange = { enabled ->
                        isShortcutEnabled = enabled
                        module.isShortcutDisplayed = enabled
                        try {
                            NovaOverlayManager.updateShortcuts()
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    },
                    modifier = Modifier.size(width = 36.dp, height = 20.dp),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NovaColors.Primary,
                        checkedTrackColor = NovaColors.Primary.copy(alpha = 0.4f),
                        uncheckedThumbColor = Color.White.copy(alpha = 0.5f),
                        uncheckedTrackColor = Color.White.copy(alpha = 0.1f)
                    )
                )
            }

            // Close button
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Close",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun NovaEmptyState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "No Configuration Options",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = "This module doesn't have settings",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.6f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun NovaConfigurationItem(value: Value<*>) {
    var isPressed = remember { mutableStateOf(false) }

    val animatedScale = animateFloatAsState(
        targetValue = if (isPressed.value) 0.95f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "item_scale"
    )

    val backgroundColor = animateColorAsState(
        targetValue = Color.White.copy(alpha = 0.05f),
        animationSpec = tween(300),
        label = "item_bg"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 100.dp)
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = NovaColors.Primary.copy(alpha = 0.2f)
            )
            .background(
                color = backgroundColor.value,
                shape = RoundedCornerShape(16.dp)
            )
            .border(
                width = 1.dp,
                color = NovaColors.Primary.copy(alpha = 0.2f),
                shape = RoundedCornerShape(16.dp)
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Value name
            Text(
                text = value.name.translatedSelf,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = NovaColors.Primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Configuration control
            when (value) {
                is BoolValue -> {
                    NovaBooleanConfiguration(value) { isPressed.value = false }
                }
                is FloatValue -> {
                    NovaFloatConfiguration(value) { isPressed.value = false }
                }
                is IntValue -> {
                    NovaIntConfiguration(value) { isPressed.value = false }
                }
                is ListValue -> {
                    NovaListConfiguration(value) { isPressed.value = false }
                }
                else -> {
                    Text(
                        text = "Unsupported",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
private fun NovaBooleanConfiguration(value: BoolValue, onInteract: () -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (value.value) "ENABLED" else "DISABLED",
            style = MaterialTheme.typography.bodyMedium,
            color = if (value.value) NovaColors.Primary else Color.White.copy(alpha = 0.6f),
            fontWeight = FontWeight.SemiBold
        )

        Switch(
            checked = value.value,
            onCheckedChange = {
                value.value = it
                onInteract()
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = NovaColors.Primary,
                checkedTrackColor = NovaColors.Primary.copy(alpha = 0.3f),
                uncheckedThumbColor = Color.White.copy(alpha = 0.5f),
                uncheckedTrackColor = Color.White.copy(alpha = 0.1f)
            )
        )
    }
}

@Composable
private fun NovaFloatConfiguration(value: FloatValue, onInteract: () -> Unit = {}) {
    var sliderValue by remember(value.value) { mutableFloatStateOf(value.value) }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "%.2f".format(sliderValue),
                style = MaterialTheme.typography.bodyMedium,
                color = NovaColors.Primary,
                fontWeight = FontWeight.SemiBold
            )
        }

        Slider(
            value = sliderValue,
            onValueChange = { 
                sliderValue = it
                onInteract()
            },
            onValueChangeFinished = { value.value = sliderValue },
            valueRange = value.range,
            colors = SliderDefaults.colors(
                thumbColor = NovaColors.Primary,
                activeTrackColor = NovaColors.Primary.copy(alpha = 0.7f),
                inactiveTrackColor = Color.White.copy(alpha = 0.1f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
        )
    }
}

@Composable
private fun NovaIntConfiguration(value: IntValue, onInteract: () -> Unit = {}) {
    var sliderValue by remember(value.value) { mutableIntStateOf(value.value) }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = sliderValue.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = NovaColors.Primary,
                fontWeight = FontWeight.SemiBold
            )
        }

        Slider(
            value = sliderValue.toFloat(),
            onValueChange = { 
                sliderValue = it.toInt()
                onInteract()
            },
            onValueChangeFinished = { value.value = sliderValue },
            valueRange = value.range.start.toFloat()..value.range.endInclusive.toFloat(),
            steps = if (value.range.endInclusive - value.range.start > 1) 
                value.range.endInclusive - value.range.start - 1 else 0,
            colors = SliderDefaults.colors(
                thumbColor = NovaColors.Primary,
                activeTrackColor = NovaColors.Primary.copy(alpha = 0.7f),
                inactiveTrackColor = Color.White.copy(alpha = 0.1f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NovaListConfiguration(value: ListValue, onInteract: () -> Unit = {}) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { 
            expanded = !expanded
            onInteract()
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = value.value.name,
            onValueChange = { },
            readOnly = true,
            placeholder = {
                Text(
                    "Select...",
                    color = Color.White.copy(alpha = 0.5f),
                    style = MaterialTheme.typography.bodySmall
                )
            },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NovaColors.Primary,
                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                cursorColor = NovaColors.Primary,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White.copy(alpha = 0.8f)
            ),
            shape = RoundedCornerShape(8.dp),
            textStyle = MaterialTheme.typography.bodySmall,
            singleLine = true,
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(
                color = Color(0xFF1a1a2e)
            )
        ) {
            value.listItems.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option.name,
                            color = if (option == value.value) NovaColors.Primary else Color.White.copy(alpha = 0.8f),
                            fontWeight = if (option == value.value) FontWeight.Bold else FontWeight.Normal,
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    onClick = {
                        expanded = false
                        if (option != value.value) {
                            value.value = option
                            onInteract()
                        }
                    }
                )
            }
        }
    }
}