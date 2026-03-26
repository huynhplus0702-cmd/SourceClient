package com.radiantbyte.novaclient.game.module.motion

import android.util.Log
import com.radiantbyte.novaclient.game.InterceptablePacket
import com.radiantbyte.novaclient.game.Module
import com.radiantbyte.novaclient.game.ModuleCategory
import org.cloudburstmc.math.vector.Vector3f
import org.cloudburstmc.protocol.bedrock.data.PlayerAuthInputData
import org.cloudburstmc.protocol.bedrock.packet.MovePlayerPacket
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket
import org.cloudburstmc.protocol.bedrock.packet.SetEntityMotionPacket
import kotlin.math.cos
import kotlin.math.sin

enum class Anti2B2TFlyMode {
    FAKE_WALK,      // Gửi packet chạy bình thường, nhưng thực tế bay
    GLIDE,          // Bay từ từ (slow fall)
    TELEPORT,       // Dịch chuyển tức thì với delay
    PHASE           // Xuyên qua khối (phase)
}

class Anti2B2TFlyModule : Module("anti_2b2t_fly", ModuleCategory.Motion) {

    companion object {
        private const val TAG = "Anti2B2TFly"
    }

    // ===== SETTINGS =====
    private val flyMode by enumValue("Mode", Anti2B2TFlyMode.FAKE_WALK, Anti2B2TFlyMode::class.java)
    private val flySpeed by floatValue("Fly Speed", 0.1f, 0.05f..0.5f)
    private val speedMultiplier by floatValue("Speed Multiplier", 1.5f, 0.5f..5.0f)
    private val glideSpeed by floatValue("Glide Speed", 0.05f, 0.01f..0.2f)
    private val fakeWalkDelay by intValue("Fake Walk Delay (ms)", 100, 50..500)
    private val antiKickHeight by floatValue("Anti-Kick Height", 0.001f, 0.0f..0.1f)
    private val showNotification by boolValue("Show Notification", true)

    // ===== STATE TRACKING =====
    private var lastFlyTime = 0L
    private var lastFakeWalkTime = 0L
    private var isFlying = false
    private var verticalPhase = 0f

    override fun beforePacketBound(interceptablePacket: InterceptablePacket) {
        if (!isEnabled) return

        val packet = interceptablePacket.packet

        // Intercept khối dịch chuyển từ server (anti-kick)
        if (packet is MovePlayerPacket && packet.runtimeEntityId == session.localPlayer.runtimeEntityId) {
            Log.d(TAG, "📍 Server pushed player back, counter-acting...")
            interceptablePacket.intercept()
            return
        }

        if (packet is PlayerAuthInputPacket) {
            val currentTime = System.currentTimeMillis()
            val player = session.localPlayer

            // Check nếu player muốn bay (WANT_UP hoặc WANT_DOWN)
            val wantUp = packet.inputData.contains(PlayerAuthInputData.WANT_UP)
            val wantDown = packet.inputData.contains(PlayerAuthInputData.WANT_DOWN)

            if (wantUp || wantDown) {
                isFlying = true

                when (flyMode) {
                    Anti2B2TFlyMode.FAKE_WALK -> {
                        handleFakeWalkFly(packet, currentTime, wantUp, wantDown)
                    }
                    Anti2B2TFlyMode.GLIDE -> {
                        handleGlideFly(packet, wantUp, wantDown)
                    }
                    Anti2B2TFlyMode.TELEPORT -> {
                        handleTeleportFly(packet, wantUp, wantDown)
                    }
                    Anti2B2TFlyMode.PHASE -> {
                        handlePhaseFly(packet, wantUp, wantDown)
                    }
                }
            } else {
                isFlying = false
            }
        }
    }

    /**
     * Fake Walk: Gửi packet chạy bình thường, nhưng thực tế bay
     * Server nghĩ player chạy, thực tế player bay
     */
    private fun handleFakeWalkFly(packet: PlayerAuthInputPacket, currentTime: Long, wantUp: Boolean, wantDown: Boolean) {
        val currentTime2 = System.currentTimeMillis()

        if (currentTime2 - lastFakeWalkTime >= fakeWalkDelay) {
            val player = session.localPlayer
            val yaw = Math.toRadians(packet.rotation.y.toDouble())

            // Tạo motion bay thực tế với tăng tốc
            val baseSpeed = flySpeed * speedMultiplier
            val flyMotionX = -sin(yaw) * baseSpeed
            val flyMotionY = when {
                wantUp -> baseSpeed
                wantDown -> -baseSpeed
                else -> antiKickHeight
            }
            val flyMotionZ = cos(yaw) * baseSpeed

            // Gửi motion packet để bay
            val motionPacket = SetEntityMotionPacket().apply {
                runtimeEntityId = player.runtimeEntityId
                motion = Vector3f.from(
                    flyMotionX.toFloat(),
                    flyMotionY.toFloat(),
                    flyMotionZ.toFloat()
                )
            }
            session.clientBound(motionPacket)

            Log.d(TAG, "🚶 Fake walk + Flying (Speed: ${baseSpeed}x, Y: ${flyMotionY})")
            lastFakeWalkTime = currentTime2
        }
    }

    /**
     * Glide: Bay từ từ (slow fall effect) với tăng tốc
     */
    private fun handleGlideFly(packet: PlayerAuthInputPacket, wantUp: Boolean, wantDown: Boolean) {
        val player = session.localPlayer
        val yaw = Math.toRadians(packet.rotation.y.toDouble())

        // Tăng tốc glide
        val baseGlideSpeed = glideSpeed * speedMultiplier
        val glideMotionX = -sin(yaw) * baseGlideSpeed
        val glideMotionY = when {
            wantUp -> baseGlideSpeed * 2
            wantDown -> -baseGlideSpeed * 0.5f
            else -> -baseGlideSpeed // Slow fall
        }
        val glideMotionZ = cos(yaw) * baseGlideSpeed

        val motionPacket = SetEntityMotionPacket().apply {
            runtimeEntityId = player.runtimeEntityId
            motion = Vector3f.from(
                glideMotionX.toFloat(),
                glideMotionY.toFloat(),
                glideMotionZ.toFloat()
            )
        }
        session.clientBound(motionPacket)

        Log.d(TAG, "🪂 Gliding (Speed: ${baseGlideSpeed}x)...")
    }

    /**
     * Teleport: Dịch chuyển từng phần nhỏ với tăng tốc
     */
    private fun handleTeleportFly(packet: PlayerAuthInputPacket, wantUp: Boolean, wantDown: Boolean) {
        val player = session.localPlayer
        val currentPos = player.vec3Position
        val yaw = Math.toRadians(packet.rotation.y.toDouble())

        // Tăng tốc teleport
        val baseTeleportSpeed = flySpeed * speedMultiplier
        val teleportX = -sin(yaw) * baseTeleportSpeed
        val teleportY = when {
            wantUp -> baseTeleportSpeed
            wantDown -> -baseTeleportSpeed
            else -> 0f
        }
        val teleportZ = cos(yaw) * baseTeleportSpeed

        val newPos = Vector3f.from(
            currentPos.x + teleportX.toFloat(),
            currentPos.y + teleportY.toFloat(),
            currentPos.z + teleportZ.toFloat()
        )

        val teleportPacket = MovePlayerPacket().apply {
            runtimeEntityId = player.runtimeEntityId
            position = newPos
            rotation = player.vec3Rotation
            onGround = true
            mode = MovePlayerPacket.Mode.NORMAL
        }
        session.clientBound(teleportPacket)
        session.serverBound(teleportPacket)

        Log.d(TAG, "📡 Teleport fly (Speed: ${baseTeleportSpeed}x)...")
    }

    /**
     * Phase: Xuyên qua khối với tăng tốc
     */
    private fun handlePhaseFly(packet: PlayerAuthInputPacket, wantUp: Boolean, wantDown: Boolean) {
        val player = session.localPlayer
        val yaw = Math.toRadians(packet.rotation.y.toDouble())

        // Tăng tốc phase
        val basePhaseSpeed = flySpeed * speedMultiplier * 1.5f
        
        // Tăng height nhỏ để tránh collision
        verticalPhase += 0.05f
        if (verticalPhase > 1f) verticalPhase = 0f

        val phaseMotionX = -sin(yaw) * basePhaseSpeed
        val phaseMotionY = when {
            wantUp -> basePhaseSpeed + verticalPhase
            wantDown -> -basePhaseSpeed - verticalPhase
            else -> verticalPhase // Jitter để tránh collision
        }
        val phaseMotionZ = cos(yaw) * basePhaseSpeed

        val motionPacket = SetEntityMotionPacket().apply {
            runtimeEntityId = player.runtimeEntityId
            motion = Vector3f.from(
                phaseMotionX.toFloat(),
                phaseMotionY.toFloat(),
                phaseMotionZ.toFloat()
            )
        }
        session.clientBound(motionPacket)

        Log.d(TAG, "👻 Phase fly (Speed: ${basePhaseSpeed}x)...")
    }

    override fun onEnabled() {
        super.onEnabled()
        Log.d(TAG, "🟢 Module ENABLED!")
        if (showNotification) {
            session.displayClientMessage(
                "§l§b[Anti2B2TFly] §r§aEnabled!\n" +
                "§f- Mode: §e$flyMode\n" +
                "§f- Speed: §e${flySpeed}x\n" +
                "§f- Multiplier: §e${speedMultiplier}x"
            )
        }
    }

    override fun onDisabled() {
        super.onDisabled()
        isFlying = false
        lastFlyTime = 0L
        Log.d(TAG, "🔴 Module DISABLED!")
    }
}