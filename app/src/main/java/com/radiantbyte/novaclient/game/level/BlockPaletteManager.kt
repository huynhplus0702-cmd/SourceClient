package com.radiantbyte.novaclient.game.level

class BlockPaletteManager {
    private val blockPalette: MutableList<BlockInfo> = mutableListOf()

    data class BlockInfo(
        val name: String,
        val color: Int
    )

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
        "oak_planks" to 0xFFB8860B.toInt(),
        "spruce_log" to 0xFF654321.toInt(),
        "jungle_log" to 0xFF8B4513.toInt(),
        "acacia_log" to 0xFFD2691E.toInt(),
        "dark_oak_log" to 0xFF3E2723.toInt(),
        "grass" to 0xFF7FBF3F.toInt(),
        "tall_grass" to 0xFF7FBF3F.toInt(),
        "snow" to 0xFFFAFAFA.toInt(),
        "bookshelf" to 0xFF8B7355.toInt(),
        "mossy_cobblestone" to 0xFF5A7A5A.toInt(),
        "obsidian" to 0xFF0B0B1B.toInt(),
        "spawner" to 0xFF1C1C2E.toInt(),
        "sticky_piston" to 0xFF6B8E23.toInt(),
        "air" to 0x00000000.toInt(),
        "default" to 0xFF7F7F7F.toInt()
    )

    fun updatePalette(blocks: List<String>) {
        blockPalette.clear()
        blocks.forEachIndexed { index, blockName ->
            val cleanName = blockName.substringAfterLast(":")
            val color = blockColorMap[cleanName] ?: blockColorMap["default"]!!
            blockPalette.add(BlockInfo(blockName, color))
        }
    }

    fun getBlockColor(paletteIndex: Int): Int {
        return if (paletteIndex < blockPalette.size) {
            blockPalette[paletteIndex].color
        } else {
            blockColorMap["default"]!!
        }
    }

    fun getBlockName(paletteIndex: Int): String {
        return if (paletteIndex < blockPalette.size) {
            blockPalette[paletteIndex].name
        } else {
            "unknown"
        }
    }

    fun getPaletteSize(): Int = blockPalette.size
}