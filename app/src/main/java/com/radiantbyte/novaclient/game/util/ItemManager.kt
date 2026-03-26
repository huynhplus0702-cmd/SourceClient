package com.radiantbyte.novaclient.game.util

import com.radiantbyte.novaclient.game.entity.Player
import org.cloudburstmc.protocol.bedrock.data.inventory.ItemData

object ItemManager {

    /**
     * Lấy tên item từ ItemData
     */
    fun getItemName(itemData: ItemData?): String {
        if (itemData == null || itemData == ItemData.AIR) {
            return "None"
        }

        return try {
            val definition = itemData.definition
            val name = definition.identifier
                .replace("minecraft:", "")
                .replace("_", " ")
                .split(" ")
                .joinToString(" ") { word ->
                    word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                }
            name
        } catch (e: Exception) {
            "Unknown"
        }
    }

    /**
     * Lấy tên armor từ ItemData
     */
    fun getArmorName(itemData: ItemData?): String {
        if (itemData == null || itemData == ItemData.AIR) {
            return "None"
        }

        return try {
            val definition = itemData.definition
            val identifier = definition.identifier

            when {
                identifier.contains("diamond") -> "Diamond"
                identifier.contains("netherite") -> "Netherite"
                identifier.contains("iron") -> "Iron"
                identifier.contains("golden") || identifier.contains("gold") -> "Gold"
                identifier.contains("leather") -> "Leather"
                identifier.contains("chainmail") -> "Chainmail"
                identifier.contains("turtle") -> "Turtle"
                else -> identifier.replace("minecraft:", "").capitalize()
            }
        } catch (e: Exception) {
            "Unknown"
        }
    }

    /**
     * Check nếu item là AIR
     */
    fun isAir(itemData: ItemData?): Boolean {
        return itemData == null || itemData == ItemData.AIR || itemData.isNull()
    }

    /**
     * Lấy thông tin đầy đủ item (name + count)
     */
    fun getItemFullName(itemData: ItemData?): String {
        if (isAir(itemData)) {
            return "None"
        }

        return try {
            val name = getItemName(itemData)
            val count = itemData?.count ?: 1
            if (count > 1) {
                "$name x$count"
            } else {
                name
            }
        } catch (e: Exception) {
            "Unknown"
        }
    }

    /**
     * Ước lượng health dựa vào armor
     */
    fun estimatePlayerHealth(target: Player): Float {
        return try {
            val helmet = target.inventory.helmet
            val chest = target.inventory.chestplate
            val legs = target.inventory.leggings
            val boots = target.inventory.boots
            val hand = target.inventory.hand

            val hasFullArmor = !isAir(helmet) &&
                    !isAir(chest) &&
                    !isAir(legs) &&
                    !isAir(boots)

            when {
                hasFullArmor && !isAir(hand) -> 20f
                hasFullArmor -> 18f
                !isAir(chest) -> 16f
                !isAir(helmet) -> 14f
                !isAir(legs) -> 12f
                !isAir(boots) -> 10f
                else -> 8f
            }
        } catch (e: Exception) {
            20f
        }
    }
}