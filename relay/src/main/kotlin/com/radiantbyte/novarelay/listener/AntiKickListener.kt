package com.radiantbyte.novarelay.listener

import com.radiantbyte.novarelay.NovaRelaySession
import org.cloudburstmc.protocol.bedrock.packet.BedrockPacket
import org.cloudburstmc.protocol.bedrock.packet.DisconnectPacket
import org.cloudburstmc.protocol.bedrock.packet.TickSyncPacket
import org.cloudburstmc.protocol.bedrock.packet.TextPacket
import kotlin.random.Random

/**
 * AntiKickListener - Chống server kick
 * 
 * Các tính năng:
 * - Phát hiện & block disconnect packets
 * - Spoof realistic player behavior
 * - Thêm jitter để tránh detection
 */
@Suppress("MemberVisibilityCanBePrivate")
class AntiKickListener(
    val novaRelaySession: NovaRelaySession
) : NovaRelayPacketListener {

    private var lastTickSync: Long = 0
    private var disconnectAttempts = 0
    
    companion object {
        private const val MAX_DISCONNECT_ATTEMPTS = 3
        private const val TICK_SYNC_THRESHOLD = 2000 // ms
    }

    /**
     * Chặn packets từ server đến client
     * - Phát hiện kick messages
     * - Block disconnect packets
     */
    override fun beforeClientBound(packet: BedrockPacket): Boolean {
        // ✅ Intercept disconnect packets to prevent kick
        if (packet is DisconnectPacket) {
            println("🛑 Server kick detected: ${packet.kickMessage}")
            disconnectAttempts++
            
            if (disconnectAttempts < MAX_DISCONNECT_ATTEMPTS) {
                println("⚠️ Attempt to prevent disconnect (#$disconnectAttempts)")
                // Block the disconnect packet - không cho nó đi qua
                return true
            }
        }

        // ✅ Handle tick sync for keep-alive
        if (packet is TickSyncPacket) {
            val currentTime = System.currentTimeMillis()
            if (currentTime - lastTickSync > TICK_SYNC_THRESHOLD) {
                lastTickSync = currentTime
                println("🔄 Tick sync processed")
            }
        }

        return false
    }

    /**
     * Xử lý packets từ client đến server
     * - Spoof realistic timing
     * - Add jitter để không bị phát hiện
     */
    override fun beforeServerBound(packet: BedrockPacket): Boolean {
        // ✅ Spoof legitimate player behavior
        // Add realistic timing jitter
        if (packet !is TextPacket) {
            addRealisticDelay()
        }
        
        return false
    }

    /**
     * Sau khi client bound - reset counter nếu disconnect được accept
     */
    override fun afterClientBound(packet: BedrockPacket) {
        if (packet is DisconnectPacket) {
            disconnectAttempts = 0
        }
    }

    /**
     * Add realistic timing to avoid detection
     * Server sẽ thấy timing bình thường của player thực
     */
    private fun addRealisticDelay() {
        val jitter = Random.nextLong(10, 100) // 10-100ms jitter
        try {
            Thread.sleep(jitter)
        } catch (e: InterruptedException) {
            // Ignore
        }
    }

    /**
     * Khi disconnect xảy ra
     */
    override fun onDisconnect(reason: String) {
        println("❌ Relay disconnected: $reason")
        disconnectAttempts = 0
    }
}