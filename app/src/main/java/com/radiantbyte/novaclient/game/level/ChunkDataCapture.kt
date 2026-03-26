package com.radiantbyte.novaclient.game.level

import com.radiantbyte.novaclient.game.InterceptablePacket
import org.cloudburstmc.protocol.bedrock.packet.LevelChunkPacket

class ChunkDataCapture {
    private val chunks: MutableMap<String, ByteArray> = HashMap()

    fun captureChunk(packet: LevelChunkPacket) {
        val key = "${packet.chunkX}:${packet.chunkZ}"
        chunks[key] = packet.data.array()
    }

    fun getChunkData(chunkX: Int, chunkZ: Int): ByteArray? {
        val key = "$chunkX:$chunkZ"
        return chunks[key]
    }

    fun clearOldChunks(centerX: Int, centerZ: Int, radius: Int = 10) {
        val keysToRemove = mutableListOf<String>()
        chunks.keys.forEach { key ->
            val (x, z) = key.split(":").let { it[0].toInt() to it[1].toInt() }
            if (kotlin.math.abs(x - centerX) > radius || kotlin.math.abs(z - centerZ) > radius) {
                keysToRemove.add(key)
            }
        }
        keysToRemove.forEach { chunks.remove(it) }
    }

    fun getCacheSize(): Int = chunks.size
}