// File: app/src/main/java/com/radiantbyte/novaclient/game/module/misc/AntiLagModule.kt

package com.radiantbyte.novaclient.game.module.misc

import com.radiantbyte.novaclient.game.InterceptablePacket
import com.radiantbyte.novaclient.game.Module
import com.radiantbyte.novaclient.game.ModuleCategory
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket
import org.cloudburstmc.protocol.bedrock.packet.MoveEntityAbsolutePacket
import org.cloudburstmc.protocol.bedrock.packet.AnimatePacket
import org.cloudburstmc.protocol.bedrock.packet.SetEntityDataPacket
import kotlin.math.sqrt

class AntiLagModule : Module("anti_lag", ModuleCategory.Misc) {

    // Chỉ số cơ bản
    private val lagThreshold by floatValue("Lag Threshold", 1.0f, 0.1f..5.0f)
    private val packetBufferSize by intValue("Packet Buffer", 50, 10..500)
    private val autoDisable by boolValue("Auto Disable", true)
    
    // Tối ưu hóa entity
    private val filterFarEntities by boolValue("Filter Far Entities", true)
    private val entityRenderDistance by intValue("Entity Distance", 100, 10..500)
    private val skipAnimationPackets by boolValue("Skip Animations", false)
    
    // Tối ưu hóa packet
    private val delayMovePackets by boolValue("Delay Move Packets", true)
    private val movePacketInterval by intValue("Move Interval (ms)", 50, 10..200)
    
    // Giảm tải entity updates
    private val reduceEntityUpdates by boolValue("Reduce Updates", true)
    private val updateThrottleMs by intValue("Update Throttle (ms)", 100, 50..500)
    
    // Thống kê
    private var packetCount = 0
    private var lastCheckTime = System.currentTimeMillis()
    private var lastMovePacketTime = 0L
    private var lastUpdateTime = System.currentTimeMillis()
    private val entityUpdateTimes = mutableMapOf<Long, Long>()
    private var droppedPackets = 0
    private var savedBandwidth = 0L

    override fun beforePacketBound(interceptablePacket: InterceptablePacket) {
        if (!isEnabled) return

        val packet = interceptablePacket.packet
        val currentTime = System.currentTimeMillis()

        // Thống kê packet
        packetCount++

        // Kiểm tra lag và tự động tắt
        

        // Xử lý các packet cần tối ưu
        when (packet) {
            is MoveEntityAbsolutePacket -> {
                if (filterFarEntities) {
                    handleMoveEntityPacket(packet, interceptablePacket, currentTime)
                }
                if (reduceEntityUpdates) {
                    handleReduceEntityUpdates(packet, interceptablePacket, currentTime)
                }
            }
            is AnimatePacket -> {
                if (skipAnimationPackets) {
                    interceptablePacket.intercept()
                    droppedPackets++
                    savedBandwidth += 50
                }
            }
            is SetEntityDataPacket -> {
                if (reduceEntityUpdates) {
                    val lastUpdate = entityUpdateTimes[packet.runtimeEntityId] ?: 0L
                    if (currentTime - lastUpdate < updateThrottleMs) {
                        if (Math.random() < 0.3) {
                            interceptablePacket.intercept()
                            droppedPackets++
                            savedBandwidth += 50
                            return
                        }
                    }
                    entityUpdateTimes[packet.runtimeEntityId] = currentTime
                }
            }
            is PlayerAuthInputPacket -> {
                if (delayMovePackets) {
                    if (currentTime - lastMovePacketTime < movePacketInterval) {
                        // Giữ lại packet
                    }
                    lastMovePacketTime = currentTime
                }
            }
        }

        // Làm sạch entity update cache
        if (entityUpdateTimes.size > 1000) {
            val oldEntries = entityUpdateTimes.filter { 
                currentTime - it.value > 5000
            }
            oldEntries.forEach { entityUpdateTimes.remove(it.key) }
        }
    }

    private fun handleMoveEntityPacket(
        packet: MoveEntityAbsolutePacket,
        interceptablePacket: InterceptablePacket,
        currentTime: Long
    ) {
        val distance = calculateDistance(
            session.localPlayer.posX,
            session.localPlayer.posY,
            session.localPlayer.posZ,
            packet.position.x,
            packet.position.y,
            packet.position.z
        )

        if (distance > entityRenderDistance) {
            interceptablePacket.intercept()
            droppedPackets++
            savedBandwidth += 75
        }
    }

    private fun handleReduceEntityUpdates(
        packet: MoveEntityAbsolutePacket,
        interceptablePacket: InterceptablePacket,
        currentTime: Long
    ) {
        val lastUpdate = entityUpdateTimes[packet.runtimeEntityId] ?: 0L
        val timeSinceLastUpdate = currentTime - lastUpdate

        if (timeSinceLastUpdate < updateThrottleMs) {
            if (Math.random() < 0.4) {
                interceptablePacket.intercept()
                droppedPackets++
                savedBandwidth += 75
                return
            }
        }

        entityUpdateTimes[packet.runtimeEntityId] = currentTime
    }

   
    private fun calculateDistance(x1: Float, y1: Float, z1: Float,
                                 x2: Float, y2: Float, z2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        val dz = z2 - z1
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    override fun onEnabled() {
        super.onEnabled()
        droppedPackets = 0
        savedBandwidth = 0L
        lastCheckTime = System.currentTimeMillis()
    }
}