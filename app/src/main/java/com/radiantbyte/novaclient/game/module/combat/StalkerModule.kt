// File: app/src/main/java/com/radiantbyte/novaclient/game/module/combat/StalkerModule.kt

package com.radiantbyte.novaclient.game.module.combat

import com.radiantbyte.novaclient.game.InterceptablePacket
import com.radiantbyte.novaclient.game.Module
import com.radiantbyte.novaclient.game.ModuleCategory
import com.radiantbyte.novaclient.game.entity.Entity
import com.radiantbyte.novaclient.game.entity.EntityUnknown
import com.radiantbyte.novaclient.game.entity.LocalPlayer
import com.radiantbyte.novaclient.game.entity.MobList
import com.radiantbyte.novaclient.game.entity.Player
import org.cloudburstmc.math.vector.Vector3f
import org.cloudburstmc.protocol.bedrock.packet.MovePlayerPacket
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket
import kotlin.math.sqrt

class StalkerModule : Module("stalker", ModuleCategory.Combat) {

    // Settings
    private val playersOnly by boolValue("Players Only", true)
    private val detectionRange by floatValue("Detection Range", 15f, 5f..50f)
    private val followDistance by floatValue("Follow Distance", 2.0f, 0.5f..2f)
    private val followSpeed by floatValue("Follow Speed", 2.0f, 0.5f..500f)
    private val verticalOffset by floatValue("Vertical Offset", 0.0f, -2f..20f)
    private val autoAttack by boolValue("Auto Attack", true)
    private val attackRange by floatValue("Attack Range", 3.7f, 2f..8f)
    private val cpsValue by intValue("CPS", 10, 1..20)
    
    // Anti-escape options
    private val teleportOnEscape by boolValue("TP On Escape", true)
    private val maxEscapeDistance by floatValue("Max Escape Dist", 20f, 10f..50f)
    
    // State management
    private var targetEntity: Entity? = null
    private var targetLockedAt = 0L
    private var lastAttackTime = 0L
    private var lastTeleportTime = 0L
    private val teleportCooldown = 500L
    private var hasEnemy = false

    override fun beforePacketBound(interceptablePacket: InterceptablePacket) {
        if (!isEnabled) {
            targetEntity = null
            hasEnemy = false
            return
        }

        val packet = interceptablePacket.packet
        if (packet is PlayerAuthInputPacket) {
            val currentTime = System.currentTimeMillis()

            // Tìm target gần nhất để ghim
            updateTarget(currentTime)

            // Nếu có target, dí theo
            if (targetEntity != null) {
                val target = targetEntity ?: return
                
                hasEnemy = true
                targetLockedAt = currentTime

                // Follow target
                followTarget(target, currentTime)

                // Auto attack
                if (autoAttack) {
                    attackTarget(target, currentTime)
                }
            } else {
                // Nếu mất target lâu hơn 10 giây, reset
                if (currentTime - targetLockedAt > 10000) {
                    hasEnemy = false
                }
            }
        }
    }

    private fun updateTarget(currentTime: Long) {
        try {
            val playerPos = session.localPlayer.vec3Position ?: return

            // Tìm tất cả targets hợp lệ
            val validTargets = session.level.entityMap.values
                .filter { entity ->
                    entity !is LocalPlayer && // Không phải bản thân
                    entity.distance(session.localPlayer) < detectionRange && // Trong range
                    isValidTarget(entity) // Là target hợp lệ
                }
                .sortedBy { it.distance(session.localPlayer) }

            // Nếu đã có target và nó còn trong range, giữ lại
            val currentTarget = targetEntity
            if (currentTarget != null && validTargets.contains(currentTarget)) {
                return // Giữ lại target hiện tại
            }

            // Nếu không, chuyển sang target gần nhất
            targetEntity = validTargets.firstOrNull()
        } catch (e: Exception) {
            targetEntity = null
        }
    }

    private fun followTarget(target: Entity, currentTime: Long) {
        try {
            val targetPos = target.vec3Position ?: return
            val playerPos = session.localPlayer.vec3Position ?: return

            // Tính vector hướng từ player đến target
            val direction = Vector3f.from(
                targetPos.x - playerPos.x,
                0f,
                targetPos.z - playerPos.z
            )

            val distance = direction.length()

            // Nếu target chạy quá xa, dùng teleport
            if (teleportOnEscape && distance > maxEscapeDistance) {
                if (currentTime - lastTeleportTime >= teleportCooldown) {
                    teleportToTarget(target)
                    lastTeleportTime = currentTime
                    return
                }
            }

            // Nếu quá gần target, không cần move
            if (distance < followDistance) {
                return
            }

            // Normalize direction
            val normalizedDirection = if (distance != 0f) {
                Vector3f.from(
                    direction.x / distance,
                    0f,
                    direction.z / distance
                )
            } else {
                return
            }

            // Calculate new position (slightly behind target based on follow distance)
            val moveDistance = (distance - followDistance) * (followSpeed / 10f).coerceAtMost(1f)
            
            val newPosition = Vector3f.from(
                playerPos.x + normalizedDirection.x * moveDistance,
                playerPos.y + verticalOffset,
                playerPos.z + normalizedDirection.z * moveDistance
            )

            // Send move packet
            val movePacket = MovePlayerPacket().apply {
                runtimeEntityId = session.localPlayer.runtimeEntityId
                position = newPosition
                rotation = target.vec3Rotation
                mode = MovePlayerPacket.Mode.NORMAL
                isOnGround = false
                ridingRuntimeEntityId = 0
                tick = session.localPlayer.tickExists
            }

            session.clientBound(movePacket)
        } catch (e: Exception) {
            // Ignore errors
        }
    }

    private fun teleportToTarget(target: Entity) {
        try {
            val targetPos = target.vec3Position ?: return
            val playerPos = session.localPlayer.vec3Position ?: return

            // Tính vector từ player đến target
            val direction = Vector3f.from(
                targetPos.x - playerPos.x,
                0f,
                targetPos.z - playerPos.z
            )

            val length = direction.length()
            val normalizedDirection = if (length != 0f) {
                Vector3f.from(
                    direction.x / length,
                    0f,
                    direction.z / length
                )
            } else {
                return
            }

            // Teleport gần target (keep distance)
            val newPosition = Vector3f.from(
                targetPos.x - normalizedDirection.x * followDistance,
                playerPos.y,
                targetPos.z - normalizedDirection.z * followDistance
            )

            val teleportPacket = MovePlayerPacket().apply {
                runtimeEntityId = session.localPlayer.runtimeEntityId
                position = newPosition
                rotation = target.vec3Rotation
                mode = MovePlayerPacket.Mode.NORMAL
                isOnGround = false
                ridingRuntimeEntityId = 0
                tick = session.localPlayer.tickExists
            }

            session.clientBound(teleportPacket)
        } catch (e: Exception) {
            // Ignore errors
        }
    }

    private fun attackTarget(target: Entity, currentTime: Long) {
        try {
            val distance = target.distance(session.localPlayer)
            
            // Chỉ attack khi trong range
            if (distance > attackRange) {
                return
            }

            val minAttackDelay = 1000L / cpsValue

            if (currentTime - lastAttackTime >= minAttackDelay) {
                session.localPlayer.attack(target)
                lastAttackTime = currentTime
            }
        } catch (e: Exception) {
            // Ignore errors
        }
    }

    private fun isValidTarget(entity: Entity): Boolean {
        return try {
            when (entity) {
                is Player -> {
                    if (playersOnly) {
                        !isBot(entity)
                    } else {
                        !isBot(entity)
                    }
                }
                is EntityUnknown -> {
                    if (playersOnly) {
                        false
                    } else {
                        entity.isMob()
                    }
                }
                else -> false
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun isBot(player: Player): Boolean {
        return try {
            if (player is LocalPlayer) return false
            val playerList = session.level.playerMap[player.uuid]
            playerList?.name?.isBlank() ?: false
        } catch (e: Exception) {
            false
        }
    }

    private fun EntityUnknown.isMob(): Boolean {
        return try {
            this.identifier in MobList.mobTypes
        } catch (e: Exception) {
            false
        }
    }

    override fun onDisabled() {
        super.onDisabled()
        targetEntity = null
        hasEnemy = false
    }

    override fun onEnabled() {
        super.onEnabled()
        targetEntity = null
        hasEnemy = false
        lastAttackTime = 0L
        lastTeleportTime = 0L
    }
}