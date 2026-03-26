package com.radiantbyte.novaclient.game

import android.content.Context
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedFilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import com.radiantbyte.novaclient.R
import com.radiantbyte.novaclient.game.module.combat.AddFriendListModule
import com.radiantbyte.novaclient.overlay.OverlayManager
import com.radiantbyte.novaclient.util.translatedSelf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val moduleCache = HashMap<ModuleCategory, List<Module>>()

private fun fetchCachedModules(moduleCategory: ModuleCategory): List<Module> {
    val cachedModules = moduleCache[moduleCategory] ?: ModuleManager.modules
        .filter {
            !it.private && it.category === moduleCategory
        }
    moduleCache[moduleCategory] = cachedModules
    return cachedModules
}

@Composable
fun ModuleContent(moduleCategory: ModuleCategory) {
    val context = LocalContext.current
    val sharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    val columnCount = sharedPreferences.getInt("module_columns", 3)

    var modules by remember { mutableStateOf<List<Module>?>(null) }

    LaunchedEffect(moduleCategory) {
        withContext(Dispatchers.IO) {
            modules = fetchCachedModules(moduleCategory)
        }
    }

    Crossfade(targetState = modules) {
        if (it != null) {
            Box(Modifier.fillMaxSize()) {
                Row(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    repeat(columnCount) { column ->
                        Column(
                            Modifier
                                .fillMaxSize()
                                .weight(1f / columnCount),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            var index = column
                            while (index < it.size) {
                                ModuleItem(it[index])
                                index += columnCount
                            }
                        }
                    }
                }
            }
        } else {
            Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
    }
}

@Composable
private fun ModuleItem(module: Module) {
    val interactionSource = remember { MutableInteractionSource() }

    val containerColor by animateColorAsState(
        targetValue = if (module.isEnabled) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        label = ""
    )

    val expansion by animateFloatAsState(
        targetValue = if (module.isExpanded) 1f else 0f,
        animationSpec = spring(
            stiffness = Spring.StiffnessLow
        ),
        label = ""
    )

    Card(
        Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    stiffness = Spring.StiffnessLow
                )
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                module.isExpanded = !module.isExpanded
            },
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor
        )
    ) {
        Column(
            Modifier.fillMaxWidth()
        ) {
            Row(
                Modifier
                    .padding(12.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    module.name.translatedSelf,
                    style = MaterialTheme.typography.titleSmall,
                    color = contentColorFor(containerColor),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )

                Switch(
                    checked = module.isEnabled,
                    onCheckedChange = { module.isEnabled = it },
                    modifier = Modifier.width(40.dp),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        uncheckedThumbColor = Color.Gray
                    )
                )
            }

            if (module.isExpanded && expansion > 0f) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    module.values.fastForEach { value ->
                        when (value) {
                            is BoolValue -> BoolValueContent(value)
                            is FloatValue -> FloatValueContent(value)
                            is IntValue -> IntValueContent(value)
                            is EnumValue<*> -> EnumValueContent(value)
                            is StringValue -> StringValueContent(value)
                            is ListValue -> ListValueContent(value)
                        }
                    }

                    // ===== SPECIAL: AddFriendListModule 显示 =====
                    if (module is AddFriendListModule) {
                        AddFriendListModuleContent(module)
                    }

                    // Shortcut button
                    ShortcutContent(module)
                }
            }
        }
    }
}

/**
 * 🎯 AddFriendListModule 内容显示
 */
@Composable
private fun AddFriendListModuleContent(module: AddFriendListModule) {
    var nearbyPlayers by remember { mutableStateOf(emptyMap<java.util.UUID, String>()) }

    LaunchedEffect(Unit) {
        while (true) {
            nearbyPlayers = module.getNearbyPlayers()
            delay(500)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 6.dp)
    ) {
        // Header
        Text(
            "Nearby Players",
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFFBBBBBB),
            modifier = Modifier
                .padding(bottom = 8.dp)
                .padding(start = 4.dp)
        )

        // 显示玩家列表
        if (nearbyPlayers.isEmpty()) {
            Text(
                "No players nearby",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray,
                modifier = Modifier.padding(8.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((nearbyPlayers.size * 48).dp)
            ) {
                items(nearbyPlayers.size) { index ->
                    val (uuid, playerName) = nearbyPlayers.toList()[index]
                    PlayerTeamToggle(
                        playerName = playerName,
                        isInTeam = module.isInTeam(uuid),
                        onToggle = {
                            module.togglePlayerTeam(uuid)
                        }
                    )
                }
            }
        }
    }
}

/**
 * 👥 玩家队伍切换按钮
 */
@Composable
private fun PlayerTeamToggle(
    playerName: String,
    isInTeam: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .background(
                color = if (isInTeam) Color(0x33, 0xBB, 0x33, 0x44) else Color(0x88, 0x88, 0x88, 0x33),
                shape = RoundedCornerShape(4.dp)
            )
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Player name
        Text(
            playerName,
            color = Color.White,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            maxLines = 1
        )

        // Toggle button
        Button(
            onClick = onToggle,
            modifier = Modifier
                .width(50.dp)
                .height(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isInTeam) Color(0xFF4CAF50) else Color(0xFF666666)
            ),
            contentPadding = PaddingValues(0.dp)
        ) {
            Text(
                if (isInTeam) "✓" else "✗",
                fontSize = 12.sp,
                color = Color.White,
                modifier = Modifier.padding(0.dp)
            )
        }
    }
}

@Composable
private fun FloatValueContent(value: FloatValue) {
    Column(
        Modifier
            .padding(start = 12.dp, end = 12.dp, bottom = 6.dp)
    ) {
        Text(
            value.name.translatedSelf,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White
        )

        Row(
            Modifier
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Slider(
                value = animateFloatAsState(
                    targetValue = value.value,
                    label = "",
                    animationSpec = spring(
                        stiffness = Spring.StiffnessLow
                    )
                ).value,
                valueRange = value.range,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White
                ),
                onValueChange = {
                    value.value = it
                },
                modifier = Modifier.weight(1f)
            )

            Text(
                String.format("%.2f", value.value),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                modifier = Modifier
                    .width(50.dp)
                    .padding(start = 8.dp),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun IntValueContent(value: IntValue) {
    Column(
        Modifier
            .padding(start = 12.dp, end = 12.dp, bottom = 6.dp)
    ) {
        Text(
            value.name.translatedSelf,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White
        )

        Row(
            Modifier.padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Slider(
                value = animateFloatAsState(
                    targetValue = value.value.toFloat(),
                    label = "",
                    animationSpec = spring(
                        stiffness = Spring.StiffnessLow
                    )
                ).value,
                valueRange = value.range.toFloatRange(),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White
                ),
                onValueChange = {
                    val newValue = it.roundToInt()
                    if (value.value != newValue) {
                        value.value = newValue
                    }
                },
                modifier = Modifier.weight(1f)
            )

            Text(
                value.value.toString(),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                modifier = Modifier
                    .width(40.dp)
                    .padding(start = 8.dp),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BoolValueContent(value: BoolValue) {
    Row(
        Modifier
            .padding(start = 12.dp, end = 12.dp, bottom = 6.dp)
            .toggleable(
                value = value.value,
                interactionSource = null,
                indication = null,
                onValueChange = {
                    value.value = it
                }
            )
    ) {
        Text(
            value.name.translatedSelf,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White
        )
        Spacer(Modifier.weight(1f))
        Checkbox(
            checked = value.value,
            onCheckedChange = null,
            modifier = Modifier.padding(0.dp),
            colors = CheckboxDefaults.colors(
                uncheckedColor = Color.White,
                checkedColor = Color.White,
                checkmarkColor = Color.Black
            )
        )
    }
}

@Composable
private fun ShortcutContent(module: Module) {
    Row(
        Modifier
            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
            .toggleable(
                value = module.isShortcutDisplayed,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = {
                    module.isShortcutDisplayed = it
                    if (it) {
                        OverlayManager.showOverlayWindow(module.overlayShortcutButton)
                    } else {
                        OverlayManager.dismissOverlayWindow(module.overlayShortcutButton)
                    }
                }
            )
    ) {
        Text(
            stringResource(R.string.shortcut),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White
        )
        Spacer(Modifier.weight(1f))
        Checkbox(
            checked = module.isShortcutDisplayed,
            onCheckedChange = null,
            modifier = Modifier.padding(0.dp),
            colors = CheckboxDefaults.colors(
                uncheckedColor = Color.White,
                checkedColor = Color.White,
                checkmarkColor = Color.Black
            )
        )
    }
}

@Composable
@Suppress("UNCHECKED_CAST")
private fun <T : Enum<T>> EnumValueContent(value: EnumValue<*>) {
    val enumValue = value as EnumValue<T>
    
    Column(
        Modifier
            .padding(start = 12.dp, end = 12.dp, bottom = 6.dp)
    ) {
        Text(
            enumValue.name.translatedSelf,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White
        )
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
        ) {
            enumValue.enumClass.enumConstants?.forEach { enumConstant ->
                ElevatedFilterChip(
                    selected = enumValue.value == enumConstant,
                    onClick = {
                        if (enumValue.value != enumConstant) {
                            enumValue.value = enumConstant
                        }
                    },
                    label = {
                        Text(enumConstant.name.translatedSelf)
                    },
                    modifier = Modifier.height(30.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedContainerColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        }
    }
}

@Composable
private fun StringValueContent(value: StringValue) {
    Column(
        Modifier
            .padding(start = 12.dp, end = 12.dp, bottom = 6.dp)
    ) {
        Text(
            value.name.translatedSelf,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White
        )
        OutlinedTextField(
            value = value.value,
            onValueChange = { value.value = it },
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            textStyle = MaterialTheme.typography.bodySmall,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.Gray
            ),
            shape = RoundedCornerShape(4.dp)
        )
    }
}

@Composable
private fun ListValueContent(value: ListValue) {
    Column(
        Modifier
            .padding(start = 12.dp, end = 12.dp, bottom = 6.dp)
    ) {
        Text(
            value.name.translatedSelf,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White
        )
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
        ) {
            value.listItems.forEach { item ->
                ElevatedFilterChip(
                    selected = value.value == item,
                    onClick = {
                        if (value.value != item) {
                            value.value = item
                        }
                    },
                    label = {
                        Text(item.name.translatedSelf)
                    },
                    modifier = Modifier.height(30.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedContainerColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        }
    }
}

private fun IntRange.toFloatRange(): ClosedFloatingPointRange<Float> {
    return this.first.toFloat()..this.last.toFloat()
}