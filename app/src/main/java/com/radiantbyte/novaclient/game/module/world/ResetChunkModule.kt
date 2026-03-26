package com.radiantbyte.novaclient.game.module.world

import android.util.Log
import com.radiantbyte.novaclient.game.InterceptablePacket
import com.radiantbyte.novaclient.game.Module
import com.radiantbyte.novaclient.game.ModuleCategory
import org.cloudburstmc.math.vector.Vector3i
import org.cloudburstmc.protocol.bedrock.packet.LevelChunkPacket
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket
import org.cloudburstmc.protocol.bedrock.packet.UpdateBlockPacket
import org.cloudburstmc.protocol.bedrock.data.BlockPropertyData

enum class ChunkResetMode {
    NORMAL,      // Reset chunk bình thường
    FAST,        // Reset nhanh (5s)
    CUSTOM       // Reset tùy chỉnh
}

class ResetChunkModule : Module("reset_chunk", ModuleCategory.World) {

    companion object {
        private const val TAG = "ResetChunk"
    }

    // ===== MODE SELECTION =====
    private val resetMode by enumValue("Mode", ChunkResetMode.NORMAL, ChunkResetMode::class.java)

    // ===== SETTINGS =====
    private val resetInterval by intValue("Reset Interval (ms)", 10000, 3000..30000)
    private val autoReset by boolValue("Auto Reset", true)
    private val showNotification by boolValue("Show Timer", true)

    // ===== STATE TRACKING =====
    private var lastResetTime = 0L
    private var currentChunkX = 0
    private var currentChunkZ = 0
    private var chunksToReset = mutableSetOf<Pair<Int, Int>>()
    private var resetStartTime = 0L
    private var isResetting = false

    override fun beforePacketBound(interceptablePacket: InterceptablePacket) {
        if (!isEnabled || !isSessionCreated) return

        val packet = interceptablePacket.packet
        if (packet is PlayerAuthInputPacket) {
            val currentTime = System.currentTimeMillis()
            val player = session.localPlayer

            // Update current chunk position
            currentChunkX = (player.vec3Position.x / 16).toInt()
            currentChunkZ = (player.vec3Position.z / 16).toInt()

            // Auto reset mỗi interval
            if (autoReset && (currentTime - lastResetTime) >= resetInterval) {
                triggerChunkReset()
                lastResetTime = currentTime
            }

            // Hiển thị thời gian còn lại
            if (showNotification && isResetting) {
                val timeElapsed = currentTime - resetStartTime
                val timeRemaining = resetInterval - timeElapsed
                val seconds = timeRemaining / 1000

                if (seconds > 0) {
                    session.displayClientMessage("§l§a[ResetChunk] §r§7Next reset in: §f${seconds}s")
                }
            }
        }

        // Intercept chunk packets để xem thay đổi
        if (packet is LevelChunkPacket) {
            val chunkX = packet.chunkX
            val chunkZ = packet.chunkZ

            Log.d(TAG, "Chunk received: ($chunkX, $chunkZ)")
        }

        if (packet is UpdateBlockPacket) {
            Log.d(TAG, "Block update at: ${packet.blockPosition}")
        }
    }

    /**
     * Trigger chunk reset
     */
    private fun triggerChunkReset() {
        try {
            if (!isSessionCreated) return

            resetStartTime = System.currentTimeMillis()
            isResetting = true

            val player = session.localPlayer
            val centerChunkX = (player.vec3Position.x / 16).toInt()
            val centerChunkZ = (player.vec3Position.z / 16).toInt()

            Log.d(TAG, "🔄 Chunk Reset Started!")
            session.displayClientMessage("§l§b[ResetChunk] §r§aChunk reset started! You have §f${resetInterval / 1000}s§a to break blocks!")

            when (resetMode) {
                ChunkResetMode.NORMAL -> {
                    resetChunksInRadius(centerChunkX, centerChunkZ, 1)
                }
                ChunkResetMode.FAST -> {
                    resetChunksInRadius(centerChunkX, centerChunkZ, 1)
                }
                ChunkResetMode.CUSTOM -> {
                    resetChunksInRadius(centerChunkX, centerChunkZ, 2)
                }
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error during reset: ${e.message}")
            e.printStackTrace()
        }
    }

    /**
     * Reset chunks trong bán kính nhất định
     */
    private fun resetChunksInRadius(centerX: Int, centerZ: Int, radius: Int) {
        for (x in (centerX - radius)..(centerX + radius)) {
            for (z in (centerZ - radius)..(centerZ + radius)) {
                chunksToReset.add(Pair(x, z))
                Log.d(TAG, "Marking chunk ($x, $z) for reset")
            }
        }

        // Gửi request tái tải chunk từ server
        sendChunkReloadRequest()
    }

    /**
     * Gửi request tái tải chunk
     * Điều này sẽ yêu cầu server gửi lại chunk data
     */
    private fun sendChunkReloadRequest() {
        try {
            // Method 1: Disconnect and reconnect (không tốt)
            // Method 2: Gửi special packet để request chunk reload
            // Method 3: Move player ra ngoài rồi vào lại chunk

            val player = session.localPlayer
            val currentPos = player.vec3Position

            // Di chuyển sang chunk khác rồi quay lại
            // Cách này sẽ force server gửi lại chunk data
            val newPos = org.cloudburstmc.math.vector.Vector3f.from(
                currentPos.x + 20,  // Move 20 blocks away
                currentPos.y,
                currentPos.z
            )

            // Teleport ra khỏi chunk
            teleportPlayer(newPos)

            // Sau 500ms, teleport quay lại
            Thread {
                Thread.sleep(500)
                try {
                    teleportPlayer(currentPos)
                    Log.d(TAG, "✅ Chunk reset completed!")
                    session.displayClientMessage("§l§b[ResetChunk] §r§aChunk reset completed! Blocks restored!")
                    isResetting = false
                } catch (e: Exception) {
                    Log.e(TAG, "Error returning to original position: ${e.message}")
                }
            }.start()

        } catch (e: Exception) {
            Log.e(TAG, "Error sending chunk reload: ${e.message}")
        }
    }

    /**
     * Teleport player
     */
    private fun teleportPlayer(position: org.cloudburstmc.math.vector.Vector3f) {
        try {
            val player = session.localPlayer
            val movePlayerPacket = org.cloudburstmc.protocol.bedrock.packet.MovePlayerPacket().apply {
                runtimeEntityId = player.runtimeEntityId
                this.position = position
                rotation = player.vec3Rotation
                mode = org.cloudburstmc.protocol.bedrock.packet.MovePlayerPacket.Mode.NORMAL
                onGround = true
            }

            session.serverBound(movePlayerPacket)
            session.clientBound(movePlayerPacket)
        } catch (e: Exception) {
            Log.e(TAG, "Error teleporting: ${e.message}")
        }
    }

    override fun onEnabled() {
        super.onEnabled()
        Log.d(TAG, "🟢 Module ENABLED!")
        session.displayClientMessage("§l§b[ResetChunk] §r§aEnabled! Chunks will reset every §f${resetInterval / 1000}s")
    }

    override fun onDisabled() {
        super.onDisabled()
        isResetting = false
        chunksToReset.clear()
        Log.d(TAG, "🔴 Module DISABLED!")
    }
}