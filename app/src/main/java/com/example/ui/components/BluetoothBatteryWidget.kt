package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BluetoothDisabled
import androidx.compose.material.icons.outlined.Earbuds
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Mouse
import androidx.compose.material.icons.outlined.Speaker
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.BluetoothDeviceOverrideEntity
import com.example.data.preferences.DockStylePreset
import com.example.data.preferences.SeedbedSettings
import com.example.service.BluetoothDeviceInfo
import com.example.service.BluetoothDeviceKind
import com.example.service.BluetoothHubState
import com.example.ui.i18n.tr
import com.example.ui.theme.SeedbedThemeDefaults

fun BluetoothDeviceKind.iconVector(): ImageVector = when (this) {
    BluetoothDeviceKind.EARBUDS -> Icons.Outlined.Earbuds
    BluetoothDeviceKind.HEADPHONES -> Icons.Outlined.Headphones
    BluetoothDeviceKind.SPEAKER -> Icons.Outlined.Speaker
    BluetoothDeviceKind.MOUSE -> Icons.Outlined.Mouse
    BluetoothDeviceKind.KEYBOARD -> Icons.Outlined.Keyboard
    BluetoothDeviceKind.JOYSTICK -> Icons.Outlined.SportsEsports
    BluetoothDeviceKind.WATCH -> Icons.Outlined.Watch
}

@Composable
fun BluetoothDeviceKind.localizedLabel(): String = when (this) {
    BluetoothDeviceKind.EARBUDS -> tr("Auriculares BT", "Earbuds")
    BluetoothDeviceKind.HEADPHONES -> tr("Auriculares", "Headphones")
    BluetoothDeviceKind.SPEAKER -> tr("Altavoz", "Speaker")
    BluetoothDeviceKind.MOUSE -> tr("Ratón", "Mouse")
    BluetoothDeviceKind.KEYBOARD -> tr("Teclado", "Keyboard")
    BluetoothDeviceKind.JOYSTICK -> tr("Mando", "Controller")
    BluetoothDeviceKind.WATCH -> "Smartwatch"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BluetoothBatteryWidget(
    bluetoothState: BluetoothHubState,
    overrides: Map<String, BluetoothDeviceOverrideEntity>,
    settings: SeedbedSettings,
    isLandscape: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val ext = SeedbedThemeDefaults.colors
    val showBg = settings.bluetoothWidgetBackground
    val syncWithDock = settings.applyDockStyleToWidgets
    val cornerRadius = if (syncWithDock) settings.dockCornerRadius.dp else 22.dp
    val shape = RoundedCornerShape(cornerRadius)
    val baseOpacity = if (!showBg) 0f else settings.dockOpacity.coerceIn(0f, 1f)
    val (dockBgColor, dockBorderColor) = rememberDockVisualColors(settings)
    val frostBrush = if (showBg && syncWithDock) dockFrostBrush(settings) else null

    val containerColor = when {
        !showBg -> Color.Transparent
        syncWithDock -> dockBgColor
        else -> ext.elevatedSurface.copy(alpha = 0.88f)
    }
    val borderWidth = when {
        !showBg -> 0.dp
        syncWithDock -> settings.dockBorderWidth.dp
        else -> 0.75.dp
    }
    val borderColor = when {
        !showBg -> Color.Transparent
        syncWithDock -> dockBorderColor
        else -> ext.border.copy(alpha = 0.75f)
    }
    val shadowColor = if (ext.isDark) Color.Black.copy(alpha = 0.55f) else Color(0xFF1F1E1A).copy(alpha = 0.28f)
    val shadowElevation = when {
        !showBg -> 0.dp
        !syncWithDock -> 0.dp
        settings.dockStyle == DockStylePreset.MINIMAL_OUTLINE -> 0.dp
        baseOpacity <= 0.02f -> 0.dp
        else -> settings.dockElevation.dp
    }

    val ink = rememberSurfaceInkPalette(
        settings = settings,
        surfaceColor = containerColor,
        hasFrost = frostBrush != null,
        isLandscape = isLandscape
    )

    val connectedDevices: List<BluetoothDeviceInfo> = remember(bluetoothState.devices, settings.pinnedBluetoothAddress) {
        val connected = bluetoothState.devices.filter { it.isConnected }
        val pinnedAddr = settings.pinnedBluetoothAddress
        if (pinnedAddr != null) {
            val pinned = connected.firstOrNull { it.address == pinnedAddr }
            if (pinned != null) listOf(pinned) + connected.filterNot { it.address == pinnedAddr } else connected
        } else {
            connected
        }
    }

    val bgModifier = when {
        !showBg -> Modifier
        frostBrush != null -> Modifier.background(containerColor).background(frostBrush)
        else -> Modifier.background(containerColor)
    }
    val borderModifier = if (showBg && borderWidth > 0.dp && borderColor.alpha > 0.005f) {
        Modifier.border(width = borderWidth, color = borderColor, shape = shape)
    } else {
        Modifier
    }
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    val lowBatteryColor = if (ink.isLightInk) Color(0xFFFF7B6B) else Color(0xFFB3261E)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .then(clickModifier)
            .testTag("bluetooth_battery_widget")
    ) {
        val isCompact1x1 = maxWidth < 118.dp
        val alignment = if (isCompact1x1) Alignment.Center else Alignment.CenterStart

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = alignment
        ) {
            when {
                !bluetoothState.hasPermission -> {
                    CompactBtStatusChip(
                        icon = Icons.Outlined.Bluetooth,
                        tint = ink.primary,
                        shape = shape,
                        showBg = showBg,
                        bgModifier = bgModifier,
                        borderModifier = borderModifier,
                        shadowElevation = shadowElevation,
                        cornerRadius = cornerRadius,
                        baseOpacity = baseOpacity,
                        shadowColor = shadowColor,
                        contentDescription = "Bluetooth"
                    )
                }

                !bluetoothState.isBluetoothEnabled -> {
                    CompactBtStatusChip(
                        icon = Icons.Outlined.BluetoothDisabled,
                        tint = ink.secondary,
                        shape = shape,
                        showBg = showBg,
                        bgModifier = bgModifier,
                        borderModifier = borderModifier,
                        shadowElevation = shadowElevation,
                        cornerRadius = cornerRadius,
                        baseOpacity = baseOpacity,
                        shadowColor = shadowColor,
                        contentDescription = "Bluetooth off"
                    )
                }

                connectedDevices.isEmpty() -> {
                    CompactBtStatusChip(
                        icon = Icons.Outlined.Bluetooth,
                        tint = ink.secondary,
                        shape = shape,
                        showBg = showBg,
                        bgModifier = bgModifier,
                        borderModifier = borderModifier,
                        shadowElevation = shadowElevation,
                        cornerRadius = cornerRadius,
                        baseOpacity = baseOpacity,
                        shadowColor = shadowColor,
                        contentDescription = "Bluetooth"
                    )
                }

                isCompact1x1 -> {
                    val primaryDevice = connectedDevices.first()
                    val override = overrides[primaryDevice.address]
                    val kind = BluetoothDeviceKind.fromName(override?.customType) ?: primaryDevice.detectedKind
                    val battery = primaryDevice.batteryPercent?.takeIf { it in 0..100 }
                    val isLow = battery != null && battery <= 20
                    val iconTint = if (isLow) lowBatteryColor else ink.primary
                    val textTint = if (isLow) lowBatteryColor else ink.primary

                    Box(
                        modifier = Modifier
                            .wrapContentSize()
                            .then(
                                if (showBg) {
                                    Modifier.outerDockShadow(
                                        elevation = shadowElevation,
                                        cornerRadius = cornerRadius,
                                        opacity = baseOpacity,
                                        color = shadowColor
                                    )
                                } else Modifier
                            )
                            .clip(shape)
                            .then(bgModifier)
                            .then(borderModifier)
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (battery != null) 22.dp else 26.dp)
                                    .clip(CircleShape)
                                    .background(if (showBg) ink.slotBg else ink.slotBg.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = kind.iconVector(),
                                    contentDescription = kind.localizedLabel(),
                                    tint = iconTint,
                                    modifier = Modifier.size(if (battery != null) 14.dp else 17.dp)
                                )
                            }
                            if (battery != null) {
                                Text(
                                    text = "$battery%",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        shadow = ink.textShadow
                                    ),
                                    color = textTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip
                                )
                            }
                        }
                    }
                }

                else -> {
                    FlowRow(
                        modifier = Modifier.wrapContentSize(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        connectedDevices.forEach { device ->
                            val override = overrides[device.address]
                            val kind = BluetoothDeviceKind.fromName(override?.customType) ?: device.detectedKind
                            val battery = device.batteryPercent?.takeIf { it in 0..100 }
                            val isLow = battery != null && battery <= 20
                            val iconTint = if (isLow) lowBatteryColor else ink.primary
                            val textTint = if (isLow) lowBatteryColor else ink.primary

                            Box(
                                modifier = Modifier
                                    .wrapContentSize()
                                    .then(
                                        if (showBg) {
                                            Modifier.outerDockShadow(
                                                elevation = shadowElevation,
                                                cornerRadius = cornerRadius,
                                                opacity = baseOpacity,
                                                color = shadowColor
                                            )
                                        } else Modifier
                                    )
                                    .clip(shape)
                                    .then(bgModifier)
                                    .then(borderModifier)
                                    .padding(
                                        horizontal = if (battery != null) 11.dp else 10.dp,
                                        vertical = 8.dp
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(if (showBg) ink.slotBg else ink.slotBg.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = kind.iconVector(),
                                            contentDescription = kind.localizedLabel(),
                                            tint = iconTint,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    if (battery != null) {
                                        Text(
                                            text = "$battery%",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                shadow = ink.textShadow
                                            ),
                                            color = textTint,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactBtStatusChip(
    icon: ImageVector,
    tint: Color,
    shape: RoundedCornerShape,
    showBg: Boolean,
    bgModifier: Modifier,
    borderModifier: Modifier,
    shadowElevation: androidx.compose.ui.unit.Dp,
    cornerRadius: androidx.compose.ui.unit.Dp,
    baseOpacity: Float,
    shadowColor: Color,
    contentDescription: String
) {
    Box(
        modifier = Modifier
            .wrapContentSize()
            .then(
                if (showBg) {
                    Modifier.outerDockShadow(
                        elevation = shadowElevation,
                        cornerRadius = cornerRadius,
                        opacity = baseOpacity,
                        color = shadowColor
                    )
                } else Modifier
            )
            .clip(shape)
            .then(bgModifier)
            .then(borderModifier)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}
