package com.radiantbyte.novaclient.overlay.hud

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.view.WindowManager
import android.view.Gravity
import com.radiantbyte.novaclient.overlay.OverlayWindow
import com.radiantbyte.novaclient.overlay.OverlayManager

class TargetHudOverlay : OverlayWindow() {

    private val _layoutParams by lazy {
        super.layoutParams.apply {
            flags = flags or
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            width = 200
            height = WindowManager.LayoutParams.WRAP_CONTENT
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
            y = 100
        }
    }

    override val layoutParams: WindowManager.LayoutParams
        get() = _layoutParams

    private var targetUsername by mutableStateOf("")
    private var targetDistance by mutableStateOf(0f)
    private var targetMaxDistance by mutableStateOf(50f)
    private var targetHealth by mutableStateOf(20f)
    private var targetMaxHealth by mutableStateOf(20f)
    private var scaleValue by mutableStateOf(1.0f)
    private var showDistanceValue by mutableStateOf(true)
    private var showStatusValue by mutableStateOf(true)
    private var backgroundOpacityValue by mutableStateOf(0.6f)
    private var isVisible by mutableStateOf(false)

    companion object {
        val overlayInstance by lazy { TargetHudOverlay() }

        fun showTargetHud(
            username: String,
            distance: Float,
            maxDistance: Float = 50f,
            health: Float = 20f,
            maxHealth: Float = 20f
        ) {
            overlayInstance.targetUsername = username
            overlayInstance.targetDistance = distance.coerceIn(0f, maxDistance)
            overlayInstance.targetMaxDistance = maxDistance
            overlayInstance.targetHealth = health
            overlayInstance.targetMaxHealth = maxHealth

            if (!overlayInstance.isVisible) {
                overlayInstance.isVisible = true
                try {
                    OverlayManager.showOverlayWindow(overlayInstance)
                } catch (_: Exception) {
                }
            }
        }

        fun dismissTargetHud() {
            overlayInstance.isVisible = false
            try {
                OverlayManager.dismissOverlayWindow(overlayInstance)
            } catch (_: Exception) {
            }
        }

        fun setPosition(x: Int, y: Int) {
            overlayInstance._layoutParams.x = x
            overlayInstance._layoutParams.y = y
        }

        fun setScale(scale: Float) {
            overlayInstance.scaleValue = scale
        }

        fun setShowDistance(show: Boolean) {
            overlayInstance.showDistanceValue = show
        }

        fun setShowStatus(show: Boolean) {
            overlayInstance.showStatusValue = show
        }

        fun setBackgroundOpacity(opacity: Float) {
            overlayInstance.backgroundOpacityValue = opacity
        }

        fun setHealth(health: Float, maxHealth: Float) {
            overlayInstance.targetHealth = health
            overlayInstance.targetMaxHealth = maxHealth
        }
    }

    @Composable
    override fun Content() {
        if (!isVisible) return

        Column(
            modifier = Modifier
                .background(
                    Color.Black.copy(alpha = backgroundOpacityValue),
                    shape = RoundedCornerShape(8.dp)
                )
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = targetUsername,
                color = Color.White,
                fontSize = (14 * scaleValue).sp,
                fontWeight = FontWeight.Bold
            )

            if (showDistanceValue) {
                Text(
                    text = "Distance: %.1f m".format(targetDistance),
                    color = Color.LightGray,
                    fontSize = (10 * scaleValue).sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (showStatusValue) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "H",
                        color = Color.Red,
                        fontSize = (12 * scaleValue).sp,
                        fontWeight = FontWeight.Bold
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height((6 * scaleValue).dp)
                            .background(Color.DarkGray, shape = RoundedCornerShape(2.dp))
                            .padding(start = 4.dp)
                    ) {
                        val healthPercentage = (targetHealth / targetMaxHealth).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(healthPercentage)
                                .fillMaxHeight()
                                .background(
                                    when {
                                        healthPercentage > 0.5f -> Color(0xFF00FF00)
                                        healthPercentage > 0.25f -> Color(0xFFFFFF00)
                                        else -> Color(0xFFFF0000)
                                    },
                                    shape = RoundedCornerShape(2.dp)
                                )
                        )
                    }

                    Text(
                        text = "%.1f/%.1f".format(targetHealth, targetMaxHealth),
                        color = Color.White,
                        fontSize = (10 * scaleValue).sp,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        }
    }
}