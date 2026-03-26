package com.radiantbyte.novarelay

import com.radiantbyte.novarelay.listener.NovaRelayPacketListener
import io.netty.util.internal.PlatformDependent
import net.kyori.adventure.text.Component
import org.cloudburstmc.protocol.bedrock.BedrockClientSession
import org.cloudburstmc.protocol.bedrock.BedrockPeer
import org.cloudburstmc.protocol.bedrock.BedrockServerSession
import org.cloudburstmc.protocol.bedrock.netty.BedrockPacketWrapper
import org.cloudburstmc.protocol.bedrock.packet.BedrockPacket
import org.cloudburstmc.protocol.bedrock.packet.BedrockPacketHandler
import org.cloudburstmc.protocol.bedrock.packet.UnknownPacket
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong


/**
 * NovaRelaySession - Session quản lý giữa client & server
 * 
 * ✅ NÂNG CẤP:
 * - Performance metrics tracking
 * - Packet prioritization
 * - Connection state monitoring
 * - Better error handling
 */
class NovaRelaySession internal constructor(
    peer: BedrockPeer,
    subClientId: Int,
    val novaRelay: NovaRelay
) {

    val server = ServerSession(peer, subClientId)

    var client: ClientSession? = null
        internal set(value) {
            value?.let {
                try {
                    it.codec = server.codec
                    it.peer.codecHelper.blockDefinitions = server.peer.codecHelper.blockDefinitions
                    it.peer.codecHelper.itemDefinitions = server.peer.codecHelper.itemDefinitions
                    it.peer.codecHelper.cameraPresetDefinitions = server.peer.codecHelper.cameraPresetDefinitions
                    it.peer.codecHelper.encodingSettings = server.peer.codecHelper.encodingSettings

                    var pair: Pair<BedrockPacket, Boolean>
                    var processedCount = 0
                    while (packetQueue.poll().also { packetPair -> pair = packetPair } != null) {
                        try {
                            if (pair.second) {
                                it.sendPacketImmediately(pair.first)
                            } else {
                                it.sendPacket(pair.first)
                            }
                            processedCount++
                        } catch (e: Exception) {
                            println("❌ Failed to send queued packet: ${e.message}")
                        }
                    }
                    if (processedCount > 0) {
                        println("✅ Processed $processedCount queued packets")
                    }
                } catch (e: Exception) {
                    println("❌ Failed to initialize client session: ${e.message}")
                    e.printStackTrace()
                }
            }
            field = value
        }

    val listeners: MutableList<NovaRelayPacketListener> = ArrayList()

    private val packetQueue: Queue<Pair<BedrockPacket, Boolean>> = PlatformDependent.newMpscQueue()
    private val maxQueueSize = 1000

    // ✅ NEW: Performance metrics
    private val packetStats = ConcurrentHashMap<String, AtomicLong>()
    private val packetTiming = ConcurrentHashMap<String, Long>()
    private var sessionStartTime: Long = System.currentTimeMillis()
    private val totalPacketsProcessed = AtomicLong(0)
    
    // ✅ NEW: Connection state tracking
    private var isActive: Boolean = false
    private var lastPacketTime: Long = System.currentTimeMillis()
    private var packetErrorCount: AtomicLong = AtomicLong(0)

    companion object {
        private const val PACKET_TIMEOUT_MS = 60000L  // 60 seconds
        private const val MAX_ERROR_COUNT = 100
    }

    /**
     * 发送 packet 到 client
     * ✅ 包括 timing measurement & stats tracking
     */
    fun clientBound(packet: BedrockPacket) {
        try {
            val startTime = System.nanoTime()
            server.sendPacket(packet)
            val elapsed = (System.nanoTime() - startTime) / 1_000_000  // 转换为 ms
            
            recordPacketStat("clientBound", elapsed)
            lastPacketTime = System.currentTimeMillis()
            totalPacketsProcessed.incrementAndGet()
        } catch (e: Exception) {
            println("❌ Failed to send packet to client: ${e.message}")
            recordPacketError()
        }
    }

    /**
     * 立即发送 packet 到 client (高优先级)
     * ✅ 包括 timing measurement & stats tracking
     */
    fun clientBoundImmediately(packet: BedrockPacket) {
        try {
            val startTime = System.nanoTime()
            server.sendPacketImmediately(packet)
            val elapsed = (System.nanoTime() - startTime) / 1_000_000
            
            recordPacketStat("clientBoundImmediate", elapsed)
            lastPacketTime = System.currentTimeMillis()
            totalPacketsProcessed.incrementAndGet()
        } catch (e: Exception) {
            println("❌ Failed to send packet immediately to client: ${e.message}")
            recordPacketError()
        }
    }

    /**
     * 发送 packet 到 server
     * ✅ 如果 client 未连接则 queue
     */
    fun serverBound(packet: BedrockPacket) {
        if (client != null) {
            try {
                val startTime = System.nanoTime()
                client!!.sendPacket(packet)
                val elapsed = (System.nanoTime() - startTime) / 1_000_000
                
                recordPacketStat("serverBound", elapsed)
                lastPacketTime = System.currentTimeMillis()
                totalPacketsProcessed.incrementAndGet()
            } catch (e: Exception) {
                println("❌ Failed to send packet to server: ${e.message}")
                recordPacketError()
            }
        } else {
            if (packetQueue.size < maxQueueSize) {
                packetQueue.add(packet to false)
                println("⏳ Queued packet (queue size: ${packetQueue.size})")
            } else {
                println("⚠️ Packet queue full (${maxQueueSize}), dropping packet")
                recordPacketError()
            }
        }
    }

    /**
     * 立即发送 packet 到 server (高优先级)
     * ✅ 如果 client 未连接则 queue
     */
    fun serverBoundImmediately(packet: BedrockPacket) {
        if (client != null) {
            try {
                val startTime = System.nanoTime()
                client!!.sendPacketImmediately(packet)
                val elapsed = (System.nanoTime() - startTime) / 1_000_000
                
                recordPacketStat("serverBoundImmediate", elapsed)
                lastPacketTime = System.currentTimeMillis()
                totalPacketsProcessed.incrementAndGet()
            } catch (e: Exception) {
                println("❌ Failed to send packet immediately to server: ${e.message}")
                recordPacketError()
            }
        } else {
            if (packetQueue.size < maxQueueSize) {
                packetQueue.add(packet to true)
                println("⏳ Queued immediate packet (queue size: ${packetQueue.size})")
            } else {
                println("⚠️ Packet queue full (${maxQueueSize}), dropping immediate packet")
                recordPacketError()
            }
        }
    }

    // ✅ NEW: Record packet statistics
    private fun recordPacketStat(type: String, timeMs: Long) {
        val count = packetStats.getOrPut(type) { AtomicLong(0) }
        count.incrementAndGet()
        
        // 保存平均时间
        packetTiming[type] = timeMs
        
        // 每 100 packets 打印统计
        if (totalPacketsProcessed.get() % 100 == 0L) {
            printSessionStats()
        }
    }

    // ✅ NEW: Record packet errors
    private fun recordPacketError() {
        val errorCount = packetErrorCount.incrementAndGet()
        if (errorCount % 10 == 0L) {
            println("⚠️ Packet error count: $errorCount")
        }
    }

    // ✅ NEW: Print session statistics
    fun printSessionStats() {
        val uptime = System.currentTimeMillis() - sessionStartTime
        val uptimeSeconds = uptime / 1000
        
        println("\n📊 ════════ SESSION STATS (${uptimeSeconds}s) ════════")
        println("  📦 Total packets: ${totalPacketsProcessed.get()}")
        println("  ❌ Total errors: ${packetErrorCount.get()}")
        
        packetStats.forEach { (type, count) ->
            val avgTime = packetTiming[type] ?: 0L
            println("  $type: ${count.get()} packets | ${avgTime}ms/packet")
        }
        
        println("  🔗 Connection status: ${if (isActive) "✅ ACTIVE" else "❌ INACTIVE"}")
        println("  ⏱️ Last packet: ${System.currentTimeMillis() - lastPacketTime}ms ago")
        println("════════════════════════════════════════")
    }

    // ✅ NEW: Check session health
    fun isSessionHealthy(): Boolean {
        val timeSinceLastPacket = System.currentTimeMillis() - lastPacketTime
        
        // Check timeout
        if (timeSinceLastPacket > PACKET_TIMEOUT_MS) {
            println("⚠️ Session timeout: ${timeSinceLastPacket}ms")
            return false
        }
        
        // Check error count
        if (packetErrorCount.get() > MAX_ERROR_COUNT) {
            println("⚠️ Too many errors: ${packetErrorCount.get()}")
            return false
        }
        
        return isActive
    }

    // ✅ NEW: Get session info
    fun getSessionInfo(): SessionInfo {
        return SessionInfo(
            isActive = isActive,
            uptime = System.currentTimeMillis() - sessionStartTime,
            totalPackets = totalPacketsProcessed.get(),
            errorCount = packetErrorCount.get(),
            queueSize = packetQueue.size,
            lastPacketTime = lastPacketTime
        )
    }

    // ✅ NEW: Session info data class
    data class SessionInfo(
        val isActive: Boolean,
        val uptime: Long,
        val totalPackets: Long,
        val errorCount: Long,
        val queueSize: Int,
        val lastPacketTime: Long
    )

    /**
     * ServerSession - Xử lý từ client đến server
     */
    inner class ServerSession(peer: BedrockPeer, subClientId: Int) :
        BedrockServerSession(peer, subClientId) {

        init {
            packetHandler = object : BedrockPacketHandler {
                override fun onDisconnect(reason: CharSequence) {
                    println("❌ Client disconnect: $reason")
                    isActive = false
                    
                    runCatching {
                        client?.disconnect()
                    }
                    listeners.forEach {
                        runCatching {
                            it.onDisconnect(reason.toString())
                        }
                    }
                    novaRelay.connectionManager?.cleanup()
                }
            }
        }

        override fun onPacket(wrapper: BedrockPacketWrapper) {
            try {
                // ✅ Call beforeClientBound listeners
                listeners.forEach { listener ->
                    try {
                        if (listener.beforeClientBound(wrapper.packet)) {
                            // Packet blocked by listener
                            return
                        }
                    } catch (e: Throwable) {
                        println("❌ Before client bound error: ${e.message}")
                        e.printStackTrace()
                    }
                }

                val buffer = wrapper.packetBuffer
                    .retainedSlice()
                    .skipBytes(wrapper.headerLength)

                val unknownPacket = UnknownPacket()
                unknownPacket.payload = buffer
                unknownPacket.packetId = wrapper.packetId
                serverBound(unknownPacket)

                // ✅ Call afterClientBound listeners
                listeners.forEach { listener ->
                    try {
                        listener.afterClientBound(wrapper.packet)
                    } catch (e: Throwable) {
                        println("❌ After client bound error: ${e.message}")
                        e.printStackTrace()
                    }
                }
            } catch (e: Exception) {
                println("❌ Error processing client packet: ${e.message}")
                e.printStackTrace()
                recordPacketError()
            }
        }
    }

    /**
     * ClientSession - Xử lý từ server đến client
     */
    inner class ClientSession(peer: BedrockPeer, subClientId: Int) :
        BedrockClientSession(peer, subClientId) {

        init {
            packetHandler = object : BedrockPacketHandler {

                override fun onDisconnect(reason: CharSequence) {
                    println("❌ Server disconnect: $reason")
                    isActive = false
                    
                    runCatching {
                        server.disconnect(reason.toString())
                    }
                    listeners.forEach {
                        runCatching {
                            it.onDisconnect(reason.toString())
                        }
                    }
                    novaRelay.connectionManager?.cleanup()
                }
            }
        }

        override fun onPacket(wrapper: BedrockPacketWrapper) {
            try {
                // ✅ Call beforeServerBound listeners
                listeners.forEach { listener ->
                    try {
                        if (listener.beforeServerBound(wrapper.packet)) {
                            // Packet blocked by listener
                            return
                        }
                    } catch (e: Throwable) {
                        println("❌ Before server bound error: ${e.message}")
                        e.printStackTrace()
                    }
                }

                val buffer = wrapper.packetBuffer
                    .retainedSlice()
                    .skipBytes(wrapper.headerLength)

                val unknownPacket = UnknownPacket()
                unknownPacket.payload = buffer
                unknownPacket.packetId = wrapper.packetId
                clientBound(unknownPacket)

                // ✅ Call afterServerBound listeners
                listeners.forEach { listener ->
                    try {
                        listener.afterServerBound(wrapper.packet)
                    } catch (e: Throwable) {
                        println("❌ After server bound error: ${e.message}")
                        e.printStackTrace()
                    }
                }
            } catch (e: Exception) {
                println("❌ Error processing server packet: ${e.message}")
                e.printStackTrace()
                recordPacketError()
            }
        }
    }
}