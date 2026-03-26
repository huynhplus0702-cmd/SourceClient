// File: app/src/main/java/com/radiantbyte/novaclient/game/module/misc/AutoArmorModule.kt

package com.radiantbyte.novaclient.game.module.misc

import com.radiantbyte.novaclient.game.InterceptablePacket
import com.radiantbyte.novaclient.game.Module
import com.radiantbyte.novaclient.game.ModuleCategory
import org.cloudburstmc.protocol.bedrock.data.inventory.ItemData
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket

class AutoArmorModule : Module("auto_armor", ModuleCategory.Misc) {

    // Settings
    private val autoEquip by boolValue("Auto Equip", true)
    private val autoTotem by boolValue("Auto Totem", true)
    private val checkInterval by intValue("Check Interval (ms)", 50, 10..200) // Giảm từ 100 xuống 50
    private val prioritizeDiamond by boolValue("Prioritize Diamond", true)
    private val prioritizeNetherite by boolValue("Prioritize Netherite", true)
    private val minHealthPercent by intValue("Min Health %", 50, 10..100)

    // State
    private var lastCheckTime = 0L
    private var lastTotemPlace = 0L
    private val totemPlaceCooldown = 150L // Giảm từ 200 xuống 150

    companion object {
        const val SLOT_HELMET = 36
        const val SLOT_CHESTPLATE = 37
        const val SLOT_LEGGINGS = 38
        const val SLOT_BOOTS = 39
        const val SLOT_OFFHAND = 40
    }

    override fun beforePacketBound(interceptablePacket: InterceptablePacket) {
        if (!isEnabled) return

        val packet = interceptablePacket.packet
        if (packet is PlayerAuthInputPacket) {
            val currentTime = System.currentTimeMillis()

            if (currentTime - lastCheckTime >= checkInterval) {
                lastCheckTime = currentTime
                
                try {
                    val inventory = session.localPlayer.inventory

                    // Auto Armor - check & equip nhanh
                    if (autoEquip) {
                        fastEquipArmor(inventory)
                    }

                    // Auto Totem - chỉ check khi cần
                    if (autoTotem && currentTime - lastTotemPlace >= totemPlaceCooldown) {
                        fastPlaceTotem(inventory)
                    }
                } catch (e: Exception) {
                    // Ignore
                }
            }
        }
    }

    private fun fastEquipArmor(inventory: com.radiantbyte.novaclient.game.inventory.PlayerInventory) {
        // Kiểm tra từng slot armor
        checkArmorSlot(inventory, SLOT_HELMET, "helmet")
        checkArmorSlot(inventory, SLOT_CHESTPLATE, "chestplate")
        checkArmorSlot(inventory, SLOT_LEGGINGS, "leggings")
        checkArmorSlot(inventory, SLOT_BOOTS, "boots")
    }

    private fun checkArmorSlot(
        inventory: com.radiantbyte.novaclient.game.inventory.PlayerInventory,
        slotIndex: Int,
        armorType: String
    ) {
        val currentArmor = inventory.content[slotIndex]
        var bestSlot = -1
        var bestScore = getArmorScore(currentArmor.definition?.identifier ?: "")

        // Scan nhanh chỉ hotbar trước (0-8) rồi inventory
        for (i in 0 until 36) {
            val item = inventory.content[i]
            
            if (!item.isValid || item == ItemData.AIR) continue

            val identifier = item.definition?.identifier ?: continue
            
            // Skip nếu không phải armor type cần
            if (!identifier.contains(armorType)) continue

            val score = getArmorScore(identifier)
            if (score > bestScore) {
                bestScore = score
                bestSlot = i
            }
        }

        // Nếu tìm được armor tốt hơn, move ngay
        if (bestSlot != -1) {
            try {
                inventory.moveItem(bestSlot, slotIndex, inventory, session)
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    private fun fastPlaceTotem(inventory: com.radiantbyte.novaclient.game.inventory.PlayerInventory) {
        // Kiểm tra offhand trước
        val offhandItem = inventory.content[SLOT_OFFHAND]
        if (offhandItem.definition?.identifier == "minecraft:totem_of_undying") {
            return // Đã có totem
        }

        // Tìm totem nhanh
        var totemSlot = -1
        
        // Check hotbar trước (nhanh hơn)
        for (i in 0 until 9) {
            if (inventory.content[i].definition?.identifier == "minecraft:totem_of_undying") {
                totemSlot = i
                break
            }
        }

        // Nếu không có, check inventory
        if (totemSlot == -1) {
            for (i in 9 until 36) {
                if (inventory.content[i].definition?.identifier == "minecraft:totem_of_undying") {
                    totemSlot = i
                    break
                }
            }
        }

        // Move totem to offhand
        if (totemSlot != -1) {
            try {
                inventory.moveItem(totemSlot, SLOT_OFFHAND, inventory, session)
                lastTotemPlace = System.currentTimeMillis()
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    private fun getArmorScore(identifier: String): Int {
        return when {
            identifier.contains("netherite") && prioritizeNetherite -> 100
            identifier.contains("diamond") && prioritizeDiamond -> 80
            identifier.contains("iron") -> 50
            identifier.contains("golden") -> 30
            identifier.contains("leather") -> 10
            else -> 0
        }
    }

    override fun onEnabled() {
        super.onEnabled()
        lastCheckTime = 0L
        lastTotemPlace = 0L
    }
}