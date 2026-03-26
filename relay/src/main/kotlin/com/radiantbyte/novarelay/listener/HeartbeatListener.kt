package com.radiantbyte.novarelay.listener

import com.radiantbyte.novarelay.NovaRelaySession
import org.cloudburstmc.protocol.bedrock.packet.BedrockPacket
import org.cloudburstmc.protocol.bedrock.packet.NetworkStackLatencyPacket

/**
 * HeartbeatListener - Keep-alive mechanism
 * 
 * Gửi heartbeat packets để giữ kết nối sống
 * Tránh bị timeout kick từ server
 */
@Suppress("MemberVisibilityCanBePrivate")
class HeartbeatListener(
    val novaRelaySession: NovaRelaySession
) : NovaRelayPacketListener {

    private var lastHeartbeat: Long = System.currentTimeMillis()
    private var heartbeatCount: Long = 0

    companion object {
        private const val HEARTBEAT_TIMEOUT_MS = 30000L  // 30 giây
    }

    /**
     * Xử lý packets từ server đến client
     * - Nhận heartbeat request
     * - Gửi heartbeat response
     */
    override fun beforeServerBound(packet: BedrockPacket): Boolean {
        // ✅ Send heartbeat response
        if (packet is NetworkStackLatencyPacket) {
            heartbeatCount++
            lastHeartbeat = System.currentTimeMillis()
            
            // Echo back the heartbeat
            val response = NetworkStackLatencyPacket()
            response.timestamp = packet.timestamp
            // ✅ FIX: Xóa unknownFlag (không tồn tại)
            
            novaRelaySession.serverBoundImmediately(response)
            println("💓 Heartbeat #$heartbeatCount sent (latency: ${System.currentTimeMillis() - packet.timestamp}ms)")
            
            return false // Allow original packet through
        }

        return false
    }

    /**
     * Kiểm tra connection còn sống không
     * @return true nếu còn sống, false nếu timeout
     */
    fun isAlive(): Boolean {
        val timeSinceLastHeartbeat = System.currentTimeMillis() - lastHeartbeat
        return timeSinceLastHeartbeat < HEARTBEAT_TIMEOUT_MS
    }

    /**
     * Lấy thời gian kể từ heartbeat cuối cùng
     */
    fun getTimeSinceLastHeartbeat(): Long {
        return System.currentTimeMillis() - lastHeartbeat
    }

    /**
     * Lấy số lượng heartbeats đã gửi
     */
    fun getHeartbeatCount(): Long {
        return heartbeatCount
    }

    /**
     * Reset heartbeat counter (khi disconnect)
     */
    fun reset() {
        heartbeatCount = 0
        lastHeartbeat = System.currentTimeMillis()
    }

    /**
     * Khi disconnect xảy ra
     */
    override fun onDisconnect(reason: String) {
        println("❌ Heartbeat stopped: $reason")
        reset()
    }
}