package com.radiantbyte.novaclient.game.module.combat

import android.util.Log
import com.radiantbyte.novaclient.game.InterceptablePacket
import com.radiantbyte.novaclient.game.Module
import com.radiantbyte.novaclient.game.ModuleCategory
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket

class AutoEatModule : Module("auto_eat", ModuleCategory.Combat) {

    companion object {
        private const val TAG = "AutoEat"
    }

    private var healthThreshold by floatValue("Health Threshold", 6.0f, 1.0f..10.0f)
    private var showNotification by boolValue("Show Notification", true)

    private var lastEatTime = 0L
    private var isEating = false
    private var lastLogTime = 0L

    override fun beforePacketBound(interceptablePacket: InterceptablePacket) {
        if (!isEnabled) return

        val packet = interceptablePacket.packet
        if (packet is PlayerAuthInputPacket) {
            val currentTime = System.currentTimeMillis()
            val player = session.localPlayer

            // Log mỗi 2 giây
            if (currentTime - lastLogTime > 2000) {
                Log.d(TAG, "✅ AutoEat module is running...")
                lastLogTime = currentTime
            }

            // Check nếu không đang ăn
            if (!isEating) {
                Log.d(TAG, "🍎 Attempting to eat apple...")
                eatApple()
                lastEatTime = currentTime
                isEating = true

                if (showNotification) {
                    session.displayClientMessage("§l§e[AutoEat] §r§aEating apple now!")
                }
            }

            // Reset eating status sau 1.6 giây
            if (isEating && (currentTime - lastEatTime) >= 1600) {
                isEating = false
                Log.d(TAG, "✅ Eating done!")
            }
        }
    }

    /**
     * Ăn táo (tự động gọi attack để consume)
     */
    private fun eatApple() {
        try {
            val player = session.localPlayer
            
            // Attack self để consume táo vàng
            player.attack(player)

            Log.d(TAG, "✅ Eat executed!")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error eating apple: ${e.message}")
        }
    }

    override fun onEnabled() {
        super.onEnabled()
        Log.d(TAG, "🟢 Module ENABLED!")
        session.displayClientMessage("§l§e[AutoEat] §r§aEnabled!")
    }

    override fun onDisabled() {
        super.onDisabled()
        isEating = false
        Log.d(TAG, "🔴 Module DISABLED!")
    }
}