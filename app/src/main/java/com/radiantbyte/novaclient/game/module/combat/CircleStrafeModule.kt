package com.radiantbyte.novaclient.game.module.combat

import android.util.Log
import com.radiantbyte.novaclient.game.InterceptablePacket
import com.radiantbyte.novaclient.game.Module
import com.radiantbyte.novaclient.game.ModuleCategory
import com.radiantbyte.novaclient.game.entity.Entity
import com.radiantbyte.novaclient.game.entity.LocalPlayer
import com.radiantbyte.novaclient.game.entity.Player
import org.cloudburstmc.math.vector.Vector3f
import org.cloudburstmc.protocol.bedrock.packet.MovePlayerPacket
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket
import kotlin.math.cos
import kotlin.math.sin

enum class StrafeModeType {
    HORIZONTAL,
    FULL_CIRCLE,
    BEHIND
}

class CircleStrafeModule : Module("circle_strafe", ModuleCategory.Combat) {

    companion object {
        private const val TAG = "CircleStrafe"
    }

    // ===== MODE SELECTION =====
    private val strafeMode by enumValue("Mode", StrafeModeType.HORIZONTAL, StrafeModeType::class.java)

    // ===== STRAFE SETTINGS =====
    private val strafeRange by floatValue("Range", 3.0f, 0.10f..8.0f)
    private val strafeSpeed by floatValue("Speed", 200.0f, 0.1f..900.0f)
    private val playersOnly by boolValue("Players Only", true)

    // ===== STATE TRACKING =====
    private var currentAngle = 0f
    private var lastUpdateTime = 0L

    override fun beforePacketBound(interceptablePacket: InterceptablePacket) {
        if (!isEnabled) return

        val packet = interceptablePacket.packet
        if (packet is PlayerAuthInputPacket) {
            val currentTime = System.currentTimeMillis()
            
            if (currentTime - lastUpdateTime >= 50) {
                val closestEntity = searchForClosestEntity()
                
                if (closestEntity != null) {
                    executeStrafe(closestEntity, packet)
                    lastUpdateTime = currentTime
                }
            }
        }
    }

    private fun searchForClosestEntity(): Entity? {
        return try {
            val player = session.localPlayer
            
            session.level.entityMap.values
                .filter { entity ->
                    entity != player &&
                    entity.distance(player) <= strafeRange &&
                    (if (playersOnly) entity is Player else true)
                }
                .minByOrNull { it.distance(player) }
        } catch (e: Exception) {
            Log.e(TAG, "Error finding target: ${e.message}")
            null
        }
    }

    private fun executeStrafe(target: Entity, packet: PlayerAuthInputPacket) {
        try {
            when (strafeMode) {
                StrafeModeType.HORIZONTAL -> strafeHorizontal(target)
                StrafeModeType.FULL_CIRCLE -> strafeFullCircle(target)
                StrafeModeType.BEHIND -> strafeBehind(target)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Strafe error: ${e.message}")
        }
    }

    /**
     * 🔄 CHẾ ĐỘ 1: Xoay vòng ngang (Horizontal Circle)
     */
    private fun strafeHorizontal(target: Entity) {
        val targetPos = target.vec3Position
        val player = session.localPlayer
        val playerPos = player.vec3Position

        currentAngle += strafeSpeed
        if (currentAngle >= 360f) currentAngle -= 360f

        val angleRad = Math.toRadians(currentAngle.toDouble())

        val newX = targetPos.x + (strafeRange * cos(angleRad)).toFloat()
        val newY = playerPos.y
        val newZ = targetPos.z + (strafeRange * sin(angleRad)).toFloat()

        teleportPlayer(player, Vector3f.from(newX, newY, newZ))
    }

    /**
     * 🌐 CHẾ ĐỘ 2: Xoay 360 độ (Full Circle)
     */
    private fun strafeFullCircle(target: Entity) {
        val targetPos = target.vec3Position
        val player = session.localPlayer

        currentAngle += strafeSpeed
        if (currentAngle >= 360f) currentAngle -= 360f

        val angleRad = Math.toRadians(currentAngle.toDouble())
        val verticalAngle = Math.toRadians((currentAngle * 0.5).toDouble())

        val cosVertical = cos(verticalAngle)
        val sinVertical = sin(verticalAngle)
        val cosHorizontal = cos(angleRad)
        val sinHorizontal = sin(angleRad)

        val newX = targetPos.x + (strafeRange * cosHorizontal * cosVertical).toFloat()
        val newY = targetPos.y + (strafeRange * sinVertical).toFloat()
        val newZ = targetPos.z + (strafeRange * sinHorizontal * cosVertical).toFloat()

        teleportPlayer(player, Vector3f.from(newX, newY, newZ))
    }

    /**
     * 🔪 CHẾ ĐỘ 3: Đứng sau lưng (Behind)
     */
    private fun strafeBehind(target: Entity) {
        val targetPos = target.vec3Position
        val player = session.localPlayer
        val playerPos = player.vec3Position

        val targetYaw = Math.toRadians((target.rotationYaw).toDouble())
        val angleRad = targetYaw + Math.PI

        val newX = targetPos.x + (strafeRange * cos(angleRad)).toFloat()
        val newY = playerPos.y
        val newZ = targetPos.z + (strafeRange * sin(angleRad)).toFloat()

        teleportPlayer(player, Vector3f.from(newX, newY, newZ))
    }

    /**
     * Teleport player to position (như KillauraModule)
     */
    private fun teleportPlayer(player: LocalPlayer, newPosition: Vector3f) {
        try {
            val movePlayerPacket = MovePlayerPacket().apply {
                runtimeEntityId = player.runtimeEntityId
                position = newPosition
                rotation = player.vec3Rotation
                mode = MovePlayerPacket.Mode.NORMAL
                onGround = true
            }

            session.serverBound(movePlayerPacket)
            session.clientBound(movePlayerPacket)
        } catch (e: Exception) {
            Log.e(TAG, "Error teleporting: ${e.message}")
        }
    }

    override fun onDisabled() {
        super.onDisabled()
        currentAngle = 0f
    }
}