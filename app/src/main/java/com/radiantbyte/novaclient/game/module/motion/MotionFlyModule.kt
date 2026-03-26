package com.radiantbyte.novaclient.game.module.motion

import com.radiantbyte.novaclient.game.InterceptablePacket
import com.radiantbyte.novaclient.game.Module
import com.radiantbyte.novaclient.game.ModuleCategory
import org.cloudburstmc.math.vector.Vector3f
import org.cloudburstmc.protocol.bedrock.data.Ability
import org.cloudburstmc.protocol.bedrock.data.AbilityLayer
import org.cloudburstmc.protocol.bedrock.data.PlayerAuthInputData
import org.cloudburstmc.protocol.bedrock.data.PlayerPermission
import org.cloudburstmc.protocol.bedrock.data.command.CommandPermission
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket
import org.cloudburstmc.protocol.bedrock.packet.SetEntityMotionPacket
import org.cloudburstmc.protocol.bedrock.packet.UpdateAbilitiesPacket
import kotlin.math.cos
import kotlin.math.sin

class MotionFlyModule : Module("motion_fly", ModuleCategory.Motion) {

    // ✅ Settings cơ bản
    private val horizontalSpeed = floatValue("horizontalSpeed", 0.15f, 0.1f..5f)
    private val verticalSpeedUp = floatValue("verticalUpSpeed", 5.55f, 1.0f..20.0f)
    private val verticalSpeedDown = floatValue("verticalDownSpeed", 5.55f, 1.0f..20.0f)
    private val motionInterval = floatValue("delay", 50.0f, 10.0f..200.0f)  // ✅ GIẢM DELAY TỪ 472 XUỐNG 50
    
    // ✅ ANTI-LAGBACK SETTINGS - SPAM PACKET LIÊN TỤC
    private val antiLagback = boolValue("Anti-Lagback", true)
    private val spamPacketsPerTick = intValue("Spam Packets", 3, 1..10)  // ✅ GỬI 3 PACKET MỖI LẦN
    
    // ✅ Hover Mode
    private val hoverMode = boolValue("Hover Mode", false)
    private val hoverStability = floatValue("Hover Stability", 0.0f, -0.5f..0.5f)
    
    // ✅ Internal state
    private var lastMotionTime = 0L
    private var jitterState = false
    private var canFly = false
    private var previousY = 0f

    private val flyAbilitiesPacket = UpdateAbilitiesPacket().apply {
        playerPermission = PlayerPermission.OPERATOR
        commandPermission = CommandPermission.OWNER
        abilityLayers.add(AbilityLayer().apply {
            layerType = AbilityLayer.Type.BASE
            abilitiesSet.addAll(Ability.entries.toTypedArray())
            abilityValues.addAll(arrayOf(
                Ability.BUILD,
                Ability.MINE,
                Ability.DOORS_AND_SWITCHES,
                Ability.OPEN_CONTAINERS,
                Ability.ATTACK_PLAYERS,
                Ability.ATTACK_MOBS,
                Ability.MAY_FLY,
                Ability.FLY_SPEED,
                Ability.WALK_SPEED,
                Ability.OPERATOR_COMMANDS
            ))
            walkSpeed = 0.1f
            flySpeed = 2.19f
        })
    }

    private val resetAbilitiesPacket = UpdateAbilitiesPacket().apply {
        playerPermission = PlayerPermission.OPERATOR
        commandPermission = CommandPermission.OWNER
        abilityLayers.add(AbilityLayer().apply {
            layerType = AbilityLayer.Type.BASE
            abilitiesSet.addAll(Ability.entries.toTypedArray())
            abilityValues.addAll(arrayOf(
                Ability.BUILD,
                Ability.MINE,
                Ability.DOORS_AND_SWITCHES,
                Ability.OPEN_CONTAINERS,
                Ability.ATTACK_PLAYERS,
                Ability.ATTACK_MOBS,
                Ability.OPERATOR_COMMANDS
            ))
            walkSpeed = 0.1f
            flySpeed = 0f
        })
    }

    private fun handleFlyAbilities(isEnabled: Boolean) {
        if (canFly != isEnabled) {
            flyAbilitiesPacket.uniqueEntityId = session.localPlayer.uniqueEntityId
            resetAbilitiesPacket.uniqueEntityId = session.localPlayer.uniqueEntityId
            if (isEnabled) {
                session.clientBound(flyAbilitiesPacket)
            } else {
                session.clientBound(resetAbilitiesPacket)
            }
            canFly = isEnabled
        }
    }
    
    // ✅ GỬI MOTION PACKET - CÓ SPAM MODE
    private fun sendMotionPacket(motionX: Float, motionY: Float, motionZ: Float) {
        val motionPacket = SetEntityMotionPacket().apply {
            runtimeEntityId = session.localPlayer.runtimeEntityId
            motion = Vector3f.from(motionX, motionY, motionZ)
        }
        session.clientBound(motionPacket)
    }

    override fun beforePacketBound(interceptablePacket: InterceptablePacket) {
        val packet = interceptablePacket.packet

        if (packet is PlayerAuthInputPacket) {
            handleFlyAbilities(isEnabled)
            
            if (isEnabled && System.currentTimeMillis() - lastMotionTime >= motionInterval.value) {
                
                var motionX = 0f
                var motionZ = 0f
                
                // ✅ Tính motion dọc (Y axis)
                val vertical = if (hoverMode.value) {
                    hoverStability.value
                } else {
                    when {
                        packet.inputData.contains(PlayerAuthInputData.WANT_UP) -> verticalSpeedUp.value
                        packet.inputData.contains(PlayerAuthInputData.WANT_DOWN) -> -verticalSpeedDown.value
                        else -> 0f
                    }
                }
                
                // ✅ Lấy input từ player
                val inputX = packet.motion.x
                val inputZ = packet.motion.y
                
                // ✅ Tính motion ngang (X, Z)
                if (inputX != 0f || inputZ != 0f) {
                    val yaw = Math.toRadians(packet.rotation.y.toDouble())
                    val sinYaw = sin(yaw).toFloat()
                    val cosYaw = cos(yaw).toFloat()
                    
                    motionX = (inputX * horizontalSpeed.value * cosYaw - inputZ * horizontalSpeed.value * sinYaw)
                    motionZ = (inputZ * horizontalSpeed.value * cosYaw + inputX * horizontalSpeed.value * sinYaw)
                }
                
                // ✅ JITTER BYPASS
                val jitterAmount = if (jitterState) 0.05f else -0.05f
                val finalMotionY = vertical + jitterAmount
                
                // ✅ SPAM PACKET LIÊN TỤC ĐỂ CHỐNG LAGBACK
                if (antiLagback.value) {
                    repeat(spamPacketsPerTick.value) {
                        sendMotionPacket(motionX, finalMotionY, motionZ)
                    }
                } else {
                    sendMotionPacket(motionX, finalMotionY, motionZ)
                }
                
                jitterState = !jitterState
                lastMotionTime = System.currentTimeMillis()
            }
        }
    }
}