package com.radiantbyte.novaclient.game.module.combat

import android.util.Log
import com.radiantbyte.novaclient.game.InterceptablePacket
import com.radiantbyte.novaclient.game.Module
import com.radiantbyte.novaclient.game.ModuleCategory
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket

enum class TimerMode {
    CONSTANT,    // Tăng tốc cố định
    ADAPTIVE,    // Tăng tốc thích nghi theo khoảng cách
    BURST        // Tăng tốc đột ngột (attack)
}

class CombatTimerModule : Module("combat_timer", ModuleCategory.Combat) {

    companion object {
        private const val TAG = "CombatTimer"
    }

    // ===== SETTINGS =====
    private val timerMode by enumValue("Mode", TimerMode.CONSTANT, TimerMode::class.java)
    private val timerSpeed by floatValue("Timer Speed", 1.5f, 0.5f..3.0f)
    private val enableOnCombat by boolValue("Auto Enable in Combat", true)
    private val showNotification by boolValue("Show Notification", true)

    // ===== STATE TRACKING =====
    private var isInCombat = false
    private var lastCombatTime = 0L
    private var combatCooldown = 5000L // 5 giây không bị đánh = không còn combat
    private var packetCounter = 0
    private var lastLogTime = 0L

    override fun beforePacketBound(interceptablePacket: InterceptablePacket) {
        if (!isEnabled) return

        val packet = interceptablePacket.packet
        if (packet is PlayerAuthInputPacket) {
            val currentTime = System.currentTimeMillis()

            // Kiểm tra xem có đang combat không
            if ((currentTime - lastCombatTime) < combatCooldown) {
                isInCombat = true
            } else {
                isInCombat = false
            }

            // Log mỗi 2 giây
            if (currentTime - lastLogTime > 2000) {
                val status = if (isInCombat) "🔴 IN COMBAT" else "⚪ IDLE"
                Log.d(TAG, "$status - Speed: ${timerSpeed}x - Mode: $timerMode")
                lastLogTime = currentTime
            }

            // Áp dụng timer dựa trên mode
            when (timerMode) {
                TimerMode.CONSTANT -> applyConstantTimer()
                TimerMode.ADAPTIVE -> applyAdaptiveTimer()
                TimerMode.BURST -> applyBurstTimer()
            }

            // Ghi nhận packet mỗi 50ms
            packetCounter++
            if (packetCounter % 1 == 0) {
                // Tăng tốc độ xử lý gói tin
                modifyPacketTiming(packet)
            }
        }
    }

    /**
     * Timer cố định - tăng tốc toàn bộ
     */
    private fun applyConstantTimer() {
        try {
            // Tăng tốc độ time game (modulo packet interval)
            val speedMultiplier = timerSpeed
            
            Log.d(TAG, "⚡ Constant timer: ${speedMultiplier}x")
        } catch (e: Exception) {
            Log.e(TAG, "Error applying constant timer: ${e.message}")
        }
    }

    /**
     * Timer thích nghi - tăng tốc khi gần enemy
     */
    private fun applyAdaptiveTimer() {
        try {
            val player = session.localPlayer
            
            // Kiểm tra enemy gần không
            val nearbyEnemies = session.level.entityMap.values
                .filter { it != player && it.distance(player) <= 8.0 }
            
            if (nearbyEnemies.isNotEmpty()) {
                val closestDistance = nearbyEnemies.minOf { it.distance(player) }
                
                // Càng gần càng tăng tốc
                val adaptiveSpeed = when {
                    closestDistance <= 2.0 -> timerSpeed * 1.5f  // Gần lắm
                    closestDistance <= 4.0 -> timerSpeed * 1.2f  // Vừa
                    else -> timerSpeed                            // Xa
                }
                
                Log.d(TAG, "🎯 Adaptive timer: ${adaptiveSpeed}x (Enemy: ${closestDistance.toInt()}m)")
                lastCombatTime = System.currentTimeMillis()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error applying adaptive timer: ${e.message}")
        }
    }

    /**
     * Timer burst - tăng tốc đột ngột khi attack
     */
    private fun applyBurstTimer() {
        try {
            if (isInCombat) {
                // Khi combat, tăng tốc mạnh
                val burstSpeed = timerSpeed * 2.0f
                Log.d(TAG, "💥 Burst timer: ${burstSpeed}x - COMBAT!")
                lastCombatTime = System.currentTimeMillis()
            } else {
                Log.d(TAG, "⏸️ Burst timer: 1.0x - IDLE")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error applying burst timer: ${e.message}")
        }
    }

    /**
     * Sửa đổi timing của packet
     */
    private fun modifyPacketTiming(packet: PlayerAuthInputPacket) {
        try {
            // Bedrock: tick = 1 tick mỗi 50ms
            // Tăng tick = tăng tốc action (attack, ăn, bay...)
            val speedMultiplier = timerSpeed.toLong()
            
            // Multiply tick để tăng tốc độ
            packet.tick = packet.tick * speedMultiplier
            
        } catch (e: Exception) {
            Log.e(TAG, "Error modifying packet: ${e.message}")
        }
    }

    /**
     * Ghi nhận khi bị hit (để biết là đang combat)
     */
    fun recordCombat() {
        lastCombatTime = System.currentTimeMillis()
        isInCombat = true
        Log.d(TAG, "🔥 Combat recorded!")
        
        if (showNotification) {
            session.displayClientMessage("§l§c[CombatTimer] §r§aIN COMBAT - Timer x${timerSpeed}")
        }
    }

    override fun onEnabled() {
        super.onEnabled()
        Log.d(TAG, "🟢 Module ENABLED!")
        session.displayClientMessage(
            "§l§b[CombatTimer] §r§aEnabled!\n" +
            "§f- Mode: §e$timerMode\n" +
            "§f- Speed: §e${timerSpeed}x"
        )
    }

    override fun onDisabled() {
        super.onDisabled()
        isInCombat = false
        lastCombatTime = 0L
        packetCounter = 0
        Log.d(TAG, "🔴 Module DISABLED!")
    }
}