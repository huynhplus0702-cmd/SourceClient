package com.radiantbyte.novaclient.game.level

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint

class ChunkDataManager {
    private val chunkCache: MutableMap<String, ChunkData> = HashMap()
    private val blockColorMap = mapOf(
        "grass_block" to 0xFF7CBA4B.toInt(),
        "dirt" to 0xFF8B5C3C.toInt(),
        "stone" to 0xFF8B8B8B.toInt(),
        "sand" to 0xFFF4D89F.toInt(),
        "gravel" to 0xFF9B8B8B.toInt(),
        "water" to 0xFF3E7CB8.toInt(),
        "lava" to 0xFFFF6B1B.toInt(),
        "oak_log" to 0xFF6B4423.toInt(),
        "oak_leaves" to 0xFF4A7C3B.toInt(),
        "birch_log" to 0xFFD4D0C8.toInt(),
        "birch_leaves" to 0xFF8BC34A.toInt(),
        "snow_block" to 0xFFF0F8FF.toInt(),
        "ice" to 0xFF8FD4FF.toInt(),
        "packed_ice" to 0xFF6FA8DC.toInt(),
        "coal_ore" to 0xFF4A4A4A.toInt(),
        "iron_ore" to 0xFF9B7653.toInt(),
        "gold_ore" to 0xFFD4A574.toInt(),
        "diamond_ore" to 0xFF4A90E2.toInt(),
        "emerald_ore" to 0xFF1DE9B6.toInt(),
        "default" to 0xFF7F7F7F.toInt()
    )

    data class ChunkData(
        val x: Int,
        val z: Int,
        val blocks: Array<Array<String>> = Array(16) { Array(16) { "stone" } }
    )

    fun getChunkBitmap(chunkX: Int, chunkZ: Int): Bitmap {
        val key = "$chunkX:$chunkZ"
        
        var chunkData = chunkCache[key]
        if (chunkData == null) {
            chunkData = ChunkData(chunkX, chunkZ)
            chunkCache[key] = chunkData
        }

        return createBitmapFromChunk(chunkData)
    }

    private fun createBitmapFromChunk(chunk: ChunkData): Bitmap {
        val bitmap = Bitmap.createBitmap(256, 256, Bitmap.Config.RGB_565)
        val canvas = Canvas(bitmap)
        val paint = Paint()

        for (x in 0 until 16) {
            for (z in 0 until 16) {
                val blockType = chunk.blocks[x][z]
                val color = blockColorMap[blockType.substringAfterLast(":")] 
                    ?: blockColorMap["default"]!!
                
                paint.color = color
                
                val pixelX = x * 16
                val pixelY = z * 16
                canvas.drawRect(
                    pixelX.toFloat(),
                    pixelY.toFloat(),
                    (pixelX + 16).toFloat(),
                    (pixelY + 16).toFloat(),
                    paint
                )
            }
        }

        return bitmap
    }

    fun updateChunkBlock(chunkX: Int, chunkZ: Int, blockX: Int, blockZ: Int, blockType: String) {
        val key = "$chunkX:$chunkZ"
        val chunk = chunkCache[key] ?: ChunkData(chunkX, chunkZ)
        
        if (blockX in 0..15 && blockZ in 0..15) {
            chunk.blocks[blockX][blockZ] = blockType
            chunkCache[key] = chunk
        }
    }

    fun clearCache() {
        chunkCache.clear()
    }

    fun getCacheSize(): Int = chunkCache.size
}