package com.radiantbyte.novaclient.game.level

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import io.netty.buffer.Unpooled

class ChunkDataParser(private val paletteManager: BlockPaletteManager) {

    fun parseChunkData(data: ByteArray, chunkX: Int, chunkZ: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.RGB_565)
        val paint = Paint()

        try {
            // Parse chunk - get top layer blocks
            val buffer = Unpooled.wrappedBuffer(data)
            
            for (x in 0 until 16) {
                for (z in 0 until 16) {
                    // Get topmost block in this column
                    val color = getTopBlockColor(buffer, x, z)
                    paint.color = color
                    bitmap.setPixel(x, z, color)
                }
            }
        } catch (e: Exception) {
            // Fallback
            paint.color = 0xFF7F7F7F.toInt()
            val canvas = Canvas(bitmap)
            canvas.drawRect(0f, 0f, 16f, 16f, paint)
        }

        return bitmap
    }

    private fun getTopBlockColor(buffer: io.netty.buffer.ByteBuf, x: Int, z: Int): Int {
        return try {
            // Simplified - get first block
            val paletteIndex = if (buffer.readableBytes() > 0) {
                buffer.readByte().toInt() and 0xFF
            } else {
                0
            }
            paletteManager.getBlockColor(paletteIndex)
        } catch (e: Exception) {
            0xFF7F7F7F.toInt()
        }
    }
}