package com.radiantbyte.novaclient.game.module.visual

import com.radiantbyte.novaclient.game.InterceptablePacket
import com.radiantbyte.novaclient.game.Module
import com.radiantbyte.novaclient.game.ModuleCategory
import com.radiantbyte.novaclient.game.entity.Entity
import com.radiantbyte.novaclient.game.entity.EntityUnknown
import com.radiantbyte.novaclient.game.entity.LocalPlayer
import com.radiantbyte.novaclient.game.entity.MobList
import com.radiantbyte.novaclient.game.entity.Player
import com.radiantbyte.novaclient.overlay.hud.TargetHudOverlay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

class TargetHudModule : Module("targethud", ModuleCategory.Visual) {

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    
    private val targetMode by enumValue("Target Mode", TargetMode.ALL, TargetMode::class.java)
    private val rangeValue by floatValue("Range", 20f, 1f..50f)
    private val maxDistance by floatValue("Max Distance", 100f, 10f..200f)
    private val positionX by intValue("Position X", 0, -1000..1000)
    private val positionY by intValue("Position Y", -200, -1000..1000)
    private val scale by floatValue("Scale", 1.0f, 0.5f..2.0f)
    private val showDistance by boolValue("Show Distance", true)
    private val showStatus by boolValue("Show Status", true)
    private val showHealth by boolValue("Show Health", true)
    private val backgroundOpacity by floatValue("Background Opacity", 0.6f, 0.0f..1.0f)
    private val autoSwitch by boolValue("Auto Switch Target", true)
    private val switchCooldown by intValue("Switch Cooldown (ms)", 500, 100..2000)

    private var lastTargetEntity: Entity? = null
    private var updateJob: kotlinx.coroutines.Job? = null
    private var lastSwitchTime = 0L

    enum class TargetMode {
        ALL, PLAYERS_ONLY, MOBS_ONLY
    }

    override fun onEnabled() {
        super.onEnabled()
        scope.launch {
            updateOverlaySettings()
            startHealthUpdateLoop()
        }
    }

    private fun updateOverlaySettings() {
        try {
            TargetHudOverlay.setPosition(positionX, positionY)
            TargetHudOverlay.setScale(scale)
            TargetHudOverlay.setShowDistance(showDistance)
            TargetHudOverlay.setShowStatus(showStatus)
            TargetHudOverlay.setBackgroundOpacity(backgroundOpacity)
        } catch (_: Exception) {
        }
    }

    private fun startHealthUpdateLoop() {
        updateJob?.cancel()
        updateJob = scope.launch {
            while (isEnabled && isSessionCreated) {
                try {
                    val closestEntities = searchForClosestEntities()
                    val closestEntity = closestEntities.firstOrNull()

                    if (closestEntity != null && closestEntity != lastTargetEntity && autoSwitch) {
                        val currentTime = System.currentTimeMillis()
                        if (currentTime - lastSwitchTime >= switchCooldown) {
                            lastTargetEntity = closestEntity
                            lastSwitchTime = currentTime
                        }
                    } else if (closestEntity != null) {
                        lastTargetEntity = closestEntity
                    }

                    if (lastTargetEntity != null) {
                        displayTargetInfo(lastTargetEntity!!)
                    } else {
                        try {
                            TargetHudOverlay.dismissTargetHud()
                        } catch (_: Exception) {
                        }
                    }
                } catch (_: Exception) {
                }
                
                delay(50) // Update mỗi 50ms
            }
        }
    }

    private fun displayTargetInfo(entity: Entity) {
        try {
            val username = getEntityName(entity)
            val distance = entity.distance(session.localPlayer)
            
            val health = try {
                entity.attributes["minecraft:health"]?.value?.toFloat() ?: 20f
            } catch (e: Exception) {
                20f
            }
            
            val maxHealth = try {
                entity.attributes["minecraft:max_health"]?.value?.toFloat() ?: 20f
            } catch (e: Exception) {
                20f
            }

            // ✅ FIX: Chỉ pass 5 parameters
            TargetHudOverlay.showTargetHud(
                username,
                distance,
                maxDistance,
                health,
                maxHealth
            )
        } catch (_: Exception) {
        }
    }

    override fun onDisabled() {
        super.onDisabled()
        updateJob?.cancel()
        if (isSessionCreated) {
            scope.launch {
                try {
                    TargetHudOverlay.dismissTargetHud()
                } catch (_: Exception) {
                }
            }
        }
    }

    override fun beforePacketBound(interceptablePacket: InterceptablePacket) {
        if (!isEnabled || !isSessionCreated) {
            return
        }
    }

    private fun Entity.isValidTarget(): Boolean {
        return when (this) {
            is LocalPlayer -> false
            
            is Player -> {
                when (targetMode) {
                    TargetMode.ALL -> true
                    TargetMode.PLAYERS_ONLY -> true
                    TargetMode.MOBS_ONLY -> false
                }
            }
            
            is EntityUnknown -> {
                val isMob = this.identifier in MobList.mobTypes
                when (targetMode) {
                    TargetMode.ALL -> isMob
                    TargetMode.PLAYERS_ONLY -> false
                    TargetMode.MOBS_ONLY -> isMob
                }
            }
            
            else -> false
        }
    }

    private fun searchForClosestEntities(): List<Entity> {
        val allEntities = session.level.entityMap.values
        val validEntities = allEntities.filter { entity ->
            val isTarget = entity.isValidTarget()
            val distance = entity.distance(session.localPlayer)
            val inRange = distance <= rangeValue
            isTarget && inRange
        }.sortedBy { it.distance(session.localPlayer) }

        return validEntities
    }

    private fun getEntityName(entity: Entity): String {
        return when (entity) {
            is Player -> {
                val prefix = when (entity.isBot()) {
                    true -> "[BOT] "
                    false -> ""
                }
                prefix + entity.username
            }
            
            is EntityUnknown -> {
                val mobName = entity.identifier.substringAfterLast(":")
                mobName.replaceFirstChar { it.uppercase(Locale.US) }
            }
            
            else -> "Unknown"
        }
    }

    private fun Player.isBot(): Boolean {
        if (this is LocalPlayer) return false
        
        val playerListEntry = session.level.playerMap[this.uuid] ?: return true
        
        val name = playerListEntry.name?.toString() ?: ""
        if (name.isBlank()) return true
        
        val xuid = playerListEntry.xuid ?: ""
        if (xuid.isEmpty() || xuid == "0") return true
        
        return false
    }
}