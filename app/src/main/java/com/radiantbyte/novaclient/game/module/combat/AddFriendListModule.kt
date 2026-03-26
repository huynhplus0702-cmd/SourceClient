package com.radiantbyte.novaclient.game.module.combat

import android.util.Log
import com.radiantbyte.novaclient.game.InterceptablePacket
import com.radiantbyte.novaclient.game.Module
import com.radiantbyte.novaclient.game.ModuleCategory
import com.radiantbyte.novaclient.game.entity.Entity
import com.radiantbyte.novaclient.game.entity.LocalPlayer
import com.radiantbyte.novaclient.game.entity.Player
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket
import java.util.UUID

class AddFriendListModule : Module("friend_list", ModuleCategory.Combat) {

    companion object {
        private const val TAG = "FriendList"
        private const val MAX_NEARBY_PLAYERS = 20
    }

    // ===== SETTINGS =====
    private val detectionRangeValue by floatValue("detection_range", 20.0f, 5.0f..100.0f)
    private val showInChatValue by boolValue("show_in_chat", false)

    // ===== DYNAMIC PLAYER LIST =====
    private val teamMembers = mutableSetOf<UUID>()
    private val nearbyPlayersMap = mutableMapOf<UUID, String>() // UUID -> Name
    private val playerToggleStates = mutableMapOf<UUID, Boolean>() // UUID -> isInTeam

    private var lastDetectionTime = 0L
    private var lastUpdateTime = 0L

    init {
        Log.d(TAG, "🟢 FriendList module initialized")
    }

    override fun beforePacketBound(interceptablePacket: InterceptablePacket) {
        if (!isEnabled) return

        val packet = interceptablePacket.packet

        if (packet is PlayerAuthInputPacket) {
            val currentTime = System.currentTimeMillis()

            // Detect nearby players every 300ms
            if (currentTime - lastDetectionTime >= 300) {
                detectNearbyPlayers()
                lastDetectionTime = currentTime
            }

            // Update display every 500ms
            if (currentTime - lastUpdateTime >= 500) {
                updateDynamicPlayerList()
                lastUpdateTime = currentTime
            }
        }
    }

    /**
     * 🔍 Phát hiện player gần
     */
    private fun detectNearbyPlayers() {
        try {
            val player = session.localPlayer
            val newNearbyPlayers = mutableMapOf<UUID, String>()

            session.level.entityMap.values.forEach { entity ->
                if (entity is Player && entity !is LocalPlayer) {
                    val distance = entity.distance(player)

                    if (distance <= detectionRangeValue) {
                        val playerUUID = entity.uuid
                        val playerName = entity.username

                        newNearbyPlayers[playerUUID] = playerName

                        if (playerUUID !in playerToggleStates) {
                            playerToggleStates[playerUUID] = playerUUID in teamMembers
                        }
                    }
                }
            }

            nearbyPlayersMap.clear()
            nearbyPlayersMap.putAll(newNearbyPlayers)

            // Xóa các player không còn gần
            playerToggleStates.keys.retainAll { uuid ->
                uuid in nearbyPlayersMap || uuid in teamMembers
            }

        } catch (e: Exception) {
            Log.e(TAG, "❌ Error detecting nearby players: ${e.message}")
        }
    }

    /**
     * 📋 Cập nhật danh sách player động
     */
    private fun updateDynamicPlayerList() {
        try {
            if (nearbyPlayersMap.isEmpty()) {
                if (showInChatValue) {
                    Log.d(TAG, "No nearby players detected")
                }
                return
            }

            // Log danh sách player gần
            if (showInChatValue) {
                nearbyPlayersMap.forEach { (uuid, name) ->
                    val isTeam = uuid in teamMembers
                    val status = if (isTeam) "✓ Friend" else "○ Add"
                    Log.d(TAG, "[$status] $name")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error updating players list: ${e.message}")
        }
    }

    /**
     * ➕ Thêm/Xóa player từ team (Toggle)
     */
    fun togglePlayerTeam(uuid: UUID): Boolean {
        return if (uuid in teamMembers) {
            removePlayerFromTeam(uuid)
        } else {
            addPlayerToTeam(uuid)
        }
    }

    /**
     * ➕ Thêm player vào team
     */
    fun addPlayerToTeam(uuid: UUID): Boolean {
        return if (uuid !in teamMembers) {
            teamMembers.add(uuid)
            playerToggleStates[uuid] = true
            
            val playerName = nearbyPlayersMap[uuid] ?: "Unknown"
            Log.i(TAG, "✅ Added to friend: $playerName")
            true
        } else {
            false
        }
    }

    /**
     * ➕ Thêm player vào team (by name)
     */
    fun addPlayerToTeamByName(playerName: String): Boolean {
        val uuid = nearbyPlayersMap.entries.find { it.value == playerName }?.key
        return if (uuid != null) {
            addPlayerToTeam(uuid)
        } else {
            Log.w(TAG, "⚠️ Player not found: $playerName")
            false
        }
    }

    /**
     * ❌ Xóa player khỏi team
     */
    fun removePlayerFromTeam(uuid: UUID): Boolean {
        return if (uuid in teamMembers) {
            teamMembers.remove(uuid)
            playerToggleStates[uuid] = false
            
            val playerName = nearbyPlayersMap[uuid] ?: "Unknown"
            Log.i(TAG, "❌ Removed from friend: $playerName")
            true
        } else {
            false
        }
    }

    /**
     * ❌ Xóa player khỏi team (by name)
     */
    fun removePlayerFromTeamByName(playerName: String): Boolean {
        val uuid = nearbyPlayersMap.entries.find { it.value == playerName }?.key
        return if (uuid != null) {
            removePlayerFromTeam(uuid)
        } else {
            Log.w(TAG, "⚠️ Player not found: $playerName")
            false
        }
    }

    /**
     * ✅ Kiểm tra player có trong team không
     */
    fun isInTeam(uuid: UUID): Boolean {
        return uuid in teamMembers
    }

    /**
     * ✅ Kiểm tra player có trong team không (by name)
     */
    fun isInTeamByName(playerName: String): Boolean {
        val uuid = nearbyPlayersMap.entries.find { it.value == playerName }?.key
        return if (uuid != null) {
            isInTeam(uuid)
        } else {
            false
        }
    }

    /**
     * 📊 Lấy danh sách player gần
     */
    fun getNearbyPlayers(): Map<UUID, String> {
        return nearbyPlayersMap.toMap()
    }

    /**
     * 📊 Lấy danh sách team members
     */
    fun getTeamMembers(): Set<UUID> {
        return teamMembers.toSet()
    }

    /**
     * 📊 Lấy trạng thái toggle của player
     */
    fun getPlayerToggleState(uuid: UUID): Boolean {
        return playerToggleStates[uuid] ?: false
    }

    /**
     * 📊 Lấy số lượng bạn bè
     */
    fun getFriendCount(): Int {
        return teamMembers.size
    }

    /**
     * 📊 Lấy danh sách bạn bè (name)
     */
    fun getFriendNames(): List<String> {
        return teamMembers.mapNotNull { uuid ->
            nearbyPlayersMap[uuid]
        }
    }

    /**
     * 🗑️ Xóa tất cả team members
     */
    fun clearTeam() {
        teamMembers.clear()
        playerToggleStates.forEach { (uuid, _) ->
            playerToggleStates[uuid] = false
        }
        Log.d(TAG, "🗑️ Team cleared")
    }

    /**
     * 🎯 Export bạn bè (debug)
     */
    fun exportFriends(): String {
        val friendList = getFriendNames().joinToString(", ")
        return "Friends: $friendList (Total: ${getFriendCount()})"
    }

    /**
     * 📱 Lấy thông tin chi tiết bạn bè
     */
    fun getFriendsInfo(): String {
        val sb = StringBuilder()
        sb.append("=== Friend List ===\n")
        sb.append("Total Friends: ${getFriendCount()}\n")
        sb.append("---\n")
        
        if (teamMembers.isEmpty()) {
            sb.append("No friends added\n")
        } else {
            teamMembers.forEachIndexed { index, uuid ->
                val name = nearbyPlayersMap[uuid] ?: "Unknown"
                sb.append("${index + 1}. $name\n")
            }
        }
        
        return sb.toString()
    }

    override fun onEnabled() {
        super.onEnabled()
        Log.d(TAG, "🟢 Friend List Module Enabled")
    }

    override fun onDisabled() {
        super.onDisabled()
        Log.d(TAG, "🔴 Friend List Module Disabled")
    }
}