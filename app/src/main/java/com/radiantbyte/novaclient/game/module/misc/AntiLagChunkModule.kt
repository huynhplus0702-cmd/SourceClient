// File: app/src/main/java/com/radiantbyte/novaclient/game/module/misc/AntiLagChunkModule.kt

package com.radiantbyte.novaclient.game.module.misc

import com.radiantbyte.novaclient.game.InterceptablePacket
import com.radiantbyte.novaclient.game.Module
import com.radiantbyte.novaclient.game.ModuleCategory
import org.cloudburstmc.protocol.bedrock.packet.LevelChunkPacket
import org.cloudburstmc.protocol.bedrock.packet.SubChunkPacket
import org.cloudburstmc.protocol.bedrock.packet.SubChunkRequestPacket
import org.cloudburstmc.protocol.bedrock.packet.NetworkChunkPublisherUpdatePacket
import org.cloudburstmc.protocol.bedrock.packet.ClientCacheBlobStatusPacket
import kotlin.math.sqrt

class AntiLagChunkModule : Module("anti_lag_chunk", ModuleCategory.Misc) {

    // Chunk options
    private val maxChunksPerSecond by intValue("Max Chunks/Sec", 50, 5..200)
    private val maxChunkDistance by intValue("Max Distance", 128, 32..512)
    private val prioritizeCloseChunks by boolValue("Prioritize Close", true)
    
    // Sub chunk optimization
    private val delaySubChunkLoad by boolValue("Delay Sub Chunks", true)
    private val subChunkDelayMs by intValue("Delay (ms)", 100, 50..500)
    
    // Cache optimization
    private val enableBlobCaching by boolValue("Blob Caching", true)
    private val maxCacheSize by intValue("Max Cache Size", 500, 100..2000)
    
    // Request optimization
    private val throttleRequests by boolValue("Throttle Requests", true)
    private val requestThrottleMs by intValue("Request Throttle (ms)", 200, 50..1000)

    private var chunksLoadedThisSecond = 0
    private var lastChunkLoadTime = 0L
    private var lastRequestTime = 0L
    private var lastSecondReset = System.currentTimeMillis()
    private val recentChunks = mutableSetOf<Pair<Int, Int>>()
    private val subChunkQueue = mutableListOf<SubChunkPacket>()
    private var lastSubChunkProcessTime = 0L
    private val blobCache = mutableMapOf<Long, Long>()

    override fun beforePacketBound(interceptablePacket: InterceptablePacket) {
        if (!isEnabled) return

        val packet = interceptablePacket.packet
        val currentTime = System.currentTimeMillis()

        resetSecondlyStats(currentTime)

        when (packet) {
            is LevelChunkPacket -> {
                handleLevelChunkPacket(packet, interceptablePacket, currentTime)
            }
            is SubChunkPacket -> {
                handleSubChunkPacket(packet, interceptablePacket, currentTime)
            }
            is SubChunkRequestPacket -> {
                handleSubChunkRequest(packet, interceptablePacket, currentTime)
            }
            is NetworkChunkPublisherUpdatePacket -> {
                handleChunkPublisherUpdate(packet, interceptablePacket, currentTime)
            }
            is ClientCacheBlobStatusPacket -> {
                handleBlobStatus(packet, interceptablePacket, currentTime)
            }
        }
    }

    private fun handleLevelChunkPacket(
        packet: LevelChunkPacket,
        interceptablePacket: InterceptablePacket,
        currentTime: Long
    ) {
        val chunkCoord = Pair(packet.chunkX, packet.chunkZ)

        val playerChunkX = session.localPlayer.posX.toInt() / 16
        val playerChunkZ = session.localPlayer.posZ.toInt() / 16
        
        val distanceX = (packet.chunkX - playerChunkX).toFloat()
        val distanceZ = (packet.chunkZ - playerChunkZ).toFloat()
        val chunkDistance = sqrt(distanceX * distanceX + distanceZ * distanceZ) * 16

        if (chunkDistance > maxChunkDistance) {
            interceptablePacket.intercept()
            return
        }

        if (chunksLoadedThisSecond >= maxChunksPerSecond) {
            if (prioritizeCloseChunks && chunkDistance > maxChunkDistance / 2) {
                interceptablePacket.intercept()
                return
            }
        }

        recentChunks.add(chunkCoord)
        chunksLoadedThisSecond++
        lastChunkLoadTime = currentTime
    }

    private fun handleSubChunkPacket(
        packet: SubChunkPacket,
        interceptablePacket: InterceptablePacket,
        currentTime: Long
    ) {
        if (delaySubChunkLoad) {
            val timeSinceLastSubChunk = currentTime - lastSubChunkProcessTime

            if (timeSinceLastSubChunk < subChunkDelayMs) {
                subChunkQueue.add(packet)
                interceptablePacket.intercept()
                return
            }

            lastSubChunkProcessTime = currentTime
        }

        packet.centerPosition?.let { pos ->
            val distance = sqrt(
                (pos.x - session.localPlayer.posX).toFloat().let { it * it } +
                (pos.y - session.localPlayer.posY).toFloat().let { it * it } +
                (pos.z - session.localPlayer.posZ).toFloat().let { it * it }
            )

            if (distance > maxChunkDistance) {
                interceptablePacket.intercept()
            }
        }
    }

    private fun handleSubChunkRequest(
        packet: SubChunkRequestPacket,
        interceptablePacket: InterceptablePacket,
        currentTime: Long
    ) {
        if (throttleRequests) {
            if (currentTime - lastRequestTime < requestThrottleMs) {
                if (Math.random() < 0.5) {
                    interceptablePacket.intercept()
                    return
                }
            }
        }

        lastRequestTime = currentTime
    }

    private fun handleChunkPublisherUpdate(
        packet: NetworkChunkPublisherUpdatePacket,
        interceptablePacket: InterceptablePacket,
        currentTime: Long
    ) {
        if (Math.random() < 0.2) {
            interceptablePacket.intercept()
        }
    }

    private fun handleBlobStatus(
        packet: ClientCacheBlobStatusPacket,
        interceptablePacket: InterceptablePacket,
        currentTime: Long
    ) {
        if (enableBlobCaching && blobCache.size < maxCacheSize) {
            packet.acks.forEach { blobId ->
                blobCache[blobId] = currentTime
            }
        } else if (blobCache.size >= maxCacheSize) {
            val oldEntries = blobCache.filter { 
                currentTime - it.value > 10000
            }
            oldEntries.forEach { blobCache.remove(it.key) }
        }
    }

    private fun resetSecondlyStats(currentTime: Long) {
        if (currentTime - lastSecondReset >= 1000) {
            chunksLoadedThisSecond = 0
            lastSecondReset = currentTime
        }
    }

    override fun onEnabled() {
        super.onEnabled()
        recentChunks.clear()
        subChunkQueue.clear()
        blobCache.clear()
        chunksLoadedThisSecond = 0
        lastSecondReset = System.currentTimeMillis()
    }

    override fun onDisabled() {
        super.onDisabled()
        subChunkQueue.clear()
    }
}