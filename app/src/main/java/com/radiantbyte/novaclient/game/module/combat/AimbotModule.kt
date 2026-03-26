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
import kotlin.math.atan2
import kotlin.math.sqrt

enum class AimbotMode {
    HEAD,        // Hướng vào đầu
    BODY,        // Hướng vào body
    PREDICT      // Dự đoán vị trí di chuyển
}

class AimbotModule : Module("aimbot", ModuleCategory.Combat) {

    companion object {
        private const val TAG = "Aimbot"
    }

    // ===== SETTINGS =====
    private val aimbotMode by enumValue("Mode", AimbotMode.HEAD, AimbotMode::class.java)
    private val trackRange by floatValue("Track Range", 5.0f, 3.0f..15.0f)
    private val rotationSpeed by floatValue("Rotation Speed", 1.0f, 0.1f..3.0f)
    private val predictDistance by floatValue("Predict Distance", 0.5f, 0.0f..2.0f)
    private val smoothAim by boolValue("Smooth Aim", true)
    private val lockTarget by boolValue("Lock Target", true)
    private val showNotification by boolValue("Show Notification", true)

    // ===== STATE TRACKING =====
    private var targetPlayer: Player? = null
    private var lastTargetDistance = 0f
    private var prevTargetX = 0f
    private var prevTargetY = 0f
    private var prevTargetZ = 0f
    private var lastUpdateTime = 0L

    override fun beforePacketBound(interceptablePacket: InterceptablePacket) {
        if (!isEnabled) return

        val packet = interceptablePacket.packet
        if (packet is PlayerAuthInputPacket) {
            val currentTime = System.currentTimeMillis()
            val player = session.localPlayer

            // Tìm mục tiêu
            if (currentTime - lastUpdateTime >= 50) { // Update mỗi 50ms
                findTarget(player)
                lastUpdateTime = currentTime
            }

            // Nếu có target, track và aim
            if (targetPlayer != null) {
                val target = targetPlayer!!

                // Cập nhật vị trí dự đoán
                updatePredictedPosition(target)

                // Aim vào target
                aimToTarget(target, player, packet)

                // Kiểm tra xem có còn trong range không
                if (player.distance(target) > trackRange) {
                    targetPlayer = null
                    Log.d(TAG, "❌ Target out of range!")
                }
            } else {
                // Nếu không có target, tìm target mới
                findTarget(player)
            }
        }
    }

    /**
     * Tìm mục tiêu gần nhất
     */
    private fun findTarget(player: LocalPlayer) {
        try {
            val newTarget = session.level.entityMap.values
                .filterIsInstance<Player>()
                .filter {
                    it != player &&
                    it.distance(player) <= trackRange &&
                    !it.isSneaking
                }
                .minByOrNull { it.distance(player) }

            if (newTarget != null && newTarget != targetPlayer) {
                targetPlayer = newTarget
                lastTargetDistance = player.distance(newTarget).toFloat()
                
                Log.d(TAG, "🎯 New Target: ${newTarget.username} | Distance: ${lastTargetDistance.toInt()}m")
                
                if (showNotification) {
                    session.displayClientMessage("§l§b[Aimbot] §r§aTracking: §e${newTarget.username}")
                }
            } else if (newTarget == null) {
                targetPlayer = null
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error finding target: ${e.message}")
        }
    }

    /**
     * Cập nhật vị trí dự đoán dựa vào vận tốc của target
     */
    private fun updatePredictedPosition(target: Player) {
        try {
            // Tính vận tốc
            val velocityX = target.posX - prevTargetX
            val velocityY = target.posY - prevTargetY
            val velocityZ = target.posZ - prevTargetZ

            // Lưu vị trí cũ
            prevTargetX = target.posX
            prevTargetY = target.posY
            prevTargetZ = target.posZ

            // Tính vận tốc độ lớn
            val velocityMagnitude = sqrt((velocityX * velocityX + velocityY * velocityY + velocityZ * velocityZ).toDouble())

            Log.d(TAG, "📊 Target velocity: ${String.format("%.2f", velocityMagnitude)}")

        } catch (e: Exception) {
            Log.e(TAG, "Error updating predicted position: ${e.message}")
        }
    }

    /**
     * Aim vào target với dự đoán vị trí di chuyển
     */
    private fun aimToTarget(target: Player, player: LocalPlayer, packet: PlayerAuthInputPacket) {
        try {
            val playerPos = player.vec3Position

            // Chọn điểm aim
            val aimPos = when (aimbotMode) {
                AimbotMode.HEAD -> {
                    // Hướng vào đầu (y + 1.62)
                    Vector3f.from(
                        (target.posX + target.motionX * predictDistance).toFloat(),
                        (target.posY + 1.62f + target.motionY * predictDistance).toFloat(),
                        (target.posZ + target.motionZ * predictDistance).toFloat()
                    )
                }
                AimbotMode.BODY -> {
                    // Hướng vào body (trung tâm)
                    Vector3f.from(
                        (target.posX + target.motionX * predictDistance).toFloat(),
                        (target.posY + 0.8f + target.motionY * predictDistance).toFloat(),
                        (target.posZ + target.motionZ * predictDistance).toFloat()
                    )
                }
                AimbotMode.PREDICT -> {
                    // Dự đoán vị trí tương lai
                    Vector3f.from(
                        (target.posX + target.motionX * predictDistance * 2).toFloat(),
                        (target.posY + 1.62f + target.motionY * predictDistance * 2).toFloat(),
                        (target.posZ + target.motionZ * predictDistance * 2).toFloat()
                    )
                }
            }

            // Tính toán yaw và pitch
            val dx = aimPos.x - playerPos.x
            val dy = aimPos.y - playerPos.y
            val dz = aimPos.z - playerPos.z

            val distance = sqrt((dx * dx + dz * dz).toDouble())

            // Tính yaw (ngang)
            var yaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
            // Normalize yaw
            while (yaw > 180) yaw -= 360
            while (yaw < -180) yaw += 360

            // Tính pitch (dọc)
            val pitch = -Math.toDegrees(atan2(dy.toDouble(), distance)).toFloat()

            // Áp dụng rotation
            val currentYaw = packet.rotation.y
            val currentPitch = packet.rotation.x

            val finalYaw = if (smoothAim) {
                lerp(currentYaw, yaw, rotationSpeed)
            } else {
                yaw
            }

            val finalPitch = if (smoothAim) {
                lerp(currentPitch, pitch, rotationSpeed).coerceIn(-90f, 90f)
            } else {
                pitch.coerceIn(-90f, 90f)
            }

            packet.rotation = Vector3f.from(finalPitch, finalYaw, player.rotationYawHead)

            // Dí sát theo target (nếu lock target)
            if (lockTarget) {
                followTarget(target, player)
            }

            Log.d(TAG, "🔫 Aiming: Mode=$aimbotMode | Yaw=$finalYaw | Pitch=$finalPitch")

        } catch (e: Exception) {
            Log.e(TAG, "Error aiming to target: ${e.message}")
        }
    }

    /**
     * Dí sát theo target - tự động di chuyển gần target
     */
    private fun followTarget(target: Player, player: LocalPlayer) {
        try {
            val playerPos = player.vec3Position
            val targetPos = target.vec3Position

            // Khoảng cách hiện tại
            val distance = player.distance(target)

            // Nếu quá xa, di chuyển gần hơn
            if (distance > 3.0f) {
                val dx = (targetPos.x - playerPos.x).toDouble()
                val dz = (targetPos.z - playerPos.z).toDouble()

                val length = sqrt(dx * dx + dz * dz)

                if (length > 0.1) {
                    // Tính hướng di chuyển
                    val moveX = (dx / length) * 0.2f // Di chuyển với tốc độ 0.2
                    val moveZ = (dz / length) * 0.2f

                    // Tính yaw để di chuyển theo hướng target
                    var moveYaw = Math.toDegrees(atan2(dx, dz)).toFloat()
                    while (moveYaw > 180) moveYaw -= 360
                    while (moveYaw < -180) moveYaw += 360

                    Log.d(TAG, "🏃 Following target... Distance: ${distance.toInt()}m")
                }
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error following target: ${e.message}")
        }
    }

    /**
     * Lerp function
     */
    private fun lerp(current: Float, target: Float, speed: Float): Float {
        return current + (target - current) * speed
    }

    override fun onEnabled() {
        super.onEnabled()
        Log.d(TAG, "🟢 Module ENABLED!")
        if (showNotification) {
            session.displayClientMessage(
                "§l§b[Aimbot] §r§aEnabled!\n" +
                "§f- Mode: §e$aimbotMode\n" +
                "§f- Range: §e${trackRange}m\n" +
                "§f- Speed: §e${rotationSpeed}x"
            )
        }
    }

    override fun onDisabled() {
        super.onDisabled()
        targetPlayer = null
        lastTargetDistance = 0f
        Log.d(TAG, "🔴 Module DISABLED!")
    }
}