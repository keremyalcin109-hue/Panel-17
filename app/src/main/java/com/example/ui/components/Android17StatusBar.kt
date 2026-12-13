package com.example.ui.components

import android.media.AudioManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PanelNotificationItem
import com.example.model.StatusBarStyle
import com.example.model.SystemStatusSnapshot
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlusJakartaFontFamily

/**
 * Authentic AOSP Android 17 horizontal rounded-rect battery with split-contrast embedded percentage
 * and flush terminal cap.
 */
@Composable
fun Android17BatteryPill(
    percent: Int,
    isCharging: Boolean,
    batterySaverOn: Boolean,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    val clamped = percent.coerceIn(0, 100)
    val fillFraction by animateFloatAsState(
        targetValue = (clamped / 100f).coerceIn(0f, 1f),
        label = "battery_fill"
    )

    val fillColor = when {
        isCharging -> Color(0xFF4ADE80)
        batterySaverOn -> Color(0xFFFBBF24)
        clamped <= 20 -> Color(0xFFFF6B6B)
        else -> contentColor
    }
    val trackColor = contentColor.copy(alpha = 0.30f)
    val textOnFillColor = if (fillColor.luminanceApprox() > 0.45f) {
        Color(0xFF0A0D14)
    } else {
        Color.White
    }

    val textMeasurer = rememberTextMeasurer()
    val labelText = "$clamped"
    val textStyle = remember {
        TextStyle(
            fontFamily = PlusJakartaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = (-0.3).sp
        )
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (isCharging) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = fillColor,
                modifier = Modifier.size(13.dp)
            )
        }

        Canvas(
            modifier = Modifier
                .width(29.dp)
                .height(14.dp)
        ) {
            val capGap = 1.dp.toPx()
            val capWidth = 1.8.dp.toPx()
            val bodyWidth = size.width - capWidth - capGap
            val bodyHeight = size.height
            val corner = 4.dp.toPx()

            val bodyPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(0f, 0f, bodyWidth, bodyHeight),
                        cornerRadius = CornerRadius(corner, corner)
                    )
                )
            }

            // Battery body background + crisp vertical-edge fill clipped inside rounded rect
            val fillWidth = (bodyWidth * fillFraction).coerceIn(0f, bodyWidth)
            clipPath(bodyPath) {
                drawRect(
                    color = trackColor,
                    topLeft = Offset.Zero,
                    size = Size(bodyWidth, bodyHeight)
                )
                if (fillWidth > 0f) {
                    drawRect(
                        color = fillColor,
                        topLeft = Offset.Zero,
                        size = Size(fillWidth, bodyHeight)
                    )
                }

                val measured = textMeasurer.measure(text = labelText, style = textStyle)
                val textTopLeft = Offset(
                    x = (bodyWidth - measured.size.width) / 2f,
                    y = (bodyHeight - measured.size.height) / 2f
                )

                // Unfilled portion text
                if (fillWidth < bodyWidth) {
                    clipRect(left = fillWidth, top = 0f, right = bodyWidth, bottom = bodyHeight) {
                        drawText(
                            textLayoutResult = measured,
                            color = contentColor,
                            topLeft = textTopLeft
                        )
                    }
                }
                // Filled portion text (dual-contrast split like Android 17 SystemUI)
                if (fillWidth > 0f) {
                    clipRect(left = 0f, top = 0f, right = fillWidth, bottom = bodyHeight) {
                        drawText(
                            textLayoutResult = measured,
                            color = textOnFillColor,
                            topLeft = textTopLeft
                        )
                    }
                }
            }

            // Right battery terminal nub
            val capHeight = 5.5.dp.toPx()
            drawRoundRect(
                color = contentColor.copy(alpha = 0.68f),
                topLeft = Offset(bodyWidth + capGap, (bodyHeight - capHeight) / 2f),
                size = Size(capWidth, capHeight),
                cornerRadius = CornerRadius(capWidth / 2f, capWidth / 2f)
            )
        }
    }
}

@Composable
fun Android17StatusBarOverlay(
    status: SystemStatusSnapshot,
    notifications: List<PanelNotificationItem>,
    style: StatusBarStyle,
    onPullDownOrTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (barBackground, contentColor, pillBackground) = when (style) {
        StatusBarStyle.DARK_GLASS -> Triple(
            Color(0xEE0B0E16),
            Color(0xFFF3F6FF),
            Color.Transparent
        )
        StatusBarStyle.THEME_ADAPTIVE -> Triple(
            MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
            MaterialTheme.colorScheme.onSurface,
            Color.Transparent
        )
        StatusBarStyle.FLOATING_PILLS -> Triple(
            Color.Transparent,
            Color(0xFFF3F6FF),
            Color(0xD9121724)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(barBackground)
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount > 14f) {
                        onPullDownOrTap()
                    }
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onPullDownOrTap
            )
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .testTag("android17_status_bar"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            StatusClusterContainer(pillBackground = pillBackground) {
                Text(
                    text = status.timeText,
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                    color = contentColor
                )

                if (status.dndActive) {
                    Icon(
                        imageVector = Icons.Rounded.DoNotDisturbOn,
                        contentDescription = null,
                        tint = contentColor.copy(alpha = 0.9f),
                        modifier = Modifier.size(13.dp)
                    )
                } else if (status.ringerMode == AudioManager.RINGER_MODE_SILENT) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = null,
                        tint = contentColor.copy(alpha = 0.9f),
                        modifier = Modifier.size(13.dp)
                    )
                } else if (status.ringerMode == AudioManager.RINGER_MODE_VIBRATE) {
                    Icon(
                        imageVector = Icons.Rounded.Vibration,
                        contentDescription = null,
                        tint = contentColor.copy(alpha = 0.9f),
                        modifier = Modifier.size(13.dp)
                    )
                }

                if (notifications.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(contentColor.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = notifications.size.coerceAtMost(99).toString(),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = contentColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            StatusClusterContainer(pillBackground = pillBackground) {
                if (status.bluetoothEnabled) {
                    Icon(
                        imageVector = Icons.Rounded.Bluetooth,
                        contentDescription = null,
                        tint = contentColor.copy(alpha = 0.92f),
                        modifier = Modifier.size(13.dp)
                    )
                }

                if (status.airplaneModeOn) {
                    Icon(
                        imageVector = Icons.Rounded.AirplanemodeActive,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(14.dp)
                    )
                } else {
                    if (status.wifiConnected) {
                        Icon(
                            imageVector = Icons.Rounded.Wifi,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(14.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = contentColor.copy(alpha = 0.55f),
                            modifier = Modifier.size(13.dp)
                        )
                    }

                    if (status.cellularConnected) {
                        Text(
                            text = "5G",
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            color = contentColor
                        )
                    }

                    Icon(
                        imageVector = Icons.Rounded.SignalCellularAlt,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Android17BatteryPill(
                    percent = status.batteryPercent,
                    isCharging = status.isCharging,
                    batterySaverOn = status.batterySaverOn,
                    contentColor = contentColor
                )
            }
        }
    }
}

@Composable
private fun StatusClusterContainer(
    pillBackground: Color,
    content: @Composable () -> Unit
) {
    if (pillBackground == Color.Transparent) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            content()
        }
    } else {
        Surface(
            shape = CircleShape,
            color = pillBackground
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                content()
            }
        }
    }
}

private fun Color.luminanceApprox(): Float {
    return 0.299f * red + 0.587f * green + 0.114f * blue
}
