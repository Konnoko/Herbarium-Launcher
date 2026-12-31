package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixOff
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.FlipToBack
import androidx.compose.material.icons.outlined.FlipToFront
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.db.HomeItemEntity
import com.example.data.db.ItemType
import com.example.ui.i18n.tr
import com.example.ui.theme.SeedbedThemeDefaults
import kotlin.math.roundToInt

data class FloatingWidgetMenuRequest(
    val item: HomeItemEntity,
    val anchorBoundsInRoot: Rect
)

@Composable
fun FloatingWidgetContextMenu(
    request: FloatingWidgetMenuRequest?,
    isLandscape: Boolean,
    onOpenClockMaskEditor: (HomeItemEntity) -> Unit,
    onOpenClockConfig: () -> Unit,
    onOpenBluetoothConfig: () -> Unit,
    onOpenWidgetStyleSheet: (HomeItemEntity) -> Unit,
    onStartInlineResize: (HomeItemEntity) -> Unit,
    onToggleSendToBack: (Long) -> Unit,
    onRemoveWidget: (Long) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SeedbedThemeDefaults.colors
    val density = LocalDensity.current

    if (request == null) return

    BackHandler(onBack = onDismiss)

    val item = request.item
    val isClock = item.type == ItemType.WIDGET_CLOCK_DEPTH
    val isBluetooth = item.type == ItemType.WIDGET_BLUETOOTH
    val isBuiltInMusic = ItemType.isMusicWidget(item.type)
    val isTransparentMusic = item.type == ItemType.WIDGET_MUSIC_TRANSPARENT
    val spanX = if (isLandscape) item.landscapeSpanX else item.portraitSpanX
    val spanY = if (isLandscape) item.landscapeSpanY else item.portraitSpanY

    val (widgetIcon, widgetTitle) = when {
        isClock -> Icons.Outlined.Schedule to tr("Hora profunda", "Depth clock")
        isBluetooth -> Icons.Outlined.Bluetooth to tr("Bluetooth y batería", "Bluetooth & battery")
        isBuiltInMusic -> Icons.Rounded.MusicNote to tr("Música", "Music")
        else -> Icons.Rounded.Widgets to tr("Widget", "Widget")
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .zIndex(120f)
            .background(Color.Black.copy(alpha = if (ext.isDark) 0.24f else 0.12f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .testTag("floating_widget_menu_backdrop")
    ) {
        val screenWpx = with(density) { maxWidth.toPx() }
        val screenHpx = with(density) { maxHeight.toPx() }
        val menuWidthDp = 248.dp
        val menuWidthPx = with(density) { menuWidthDp.toPx() }
        val actionCount = when {
            isClock -> 5
            isBluetooth || isTransparentMusic -> 4
            else -> 3
        }
        val estimatedMenuHeightPx = with(density) { (76 + actionCount * 48).dp.toPx() }
        val marginPx = with(density) { 12.dp.toPx() }
        val gapPx = with(density) { 10.dp.toPx() }
        val anchor = request.anchorBoundsInRoot

        val canFitRight = (anchor.right + gapPx + menuWidthPx + marginPx) <= screenWpx
        val canFitLeft = (anchor.left - gapPx - menuWidthPx - marginPx) >= 0f
        val showBelow = anchor.top < (estimatedMenuHeightPx + marginPx + 40f)

        val (posX, posY) = if (canFitRight && screenWpx > screenHpx * 0.9f) {
            val x = anchor.right + gapPx
            val y = (anchor.center.y - estimatedMenuHeightPx / 2f).coerceIn(marginPx, (screenHpx - estimatedMenuHeightPx - marginPx).coerceAtLeast(marginPx))
            x to y
        } else if (canFitLeft && screenWpx > screenHpx * 0.9f) {
            val x = anchor.left - gapPx - menuWidthPx
            val y = (anchor.center.y - estimatedMenuHeightPx / 2f).coerceIn(marginPx, (screenHpx - estimatedMenuHeightPx - marginPx).coerceAtLeast(marginPx))
            x to y
        } else {
            val x = (anchor.center.x - menuWidthPx / 2f).coerceIn(marginPx, (screenWpx - menuWidthPx - marginPx).coerceAtLeast(marginPx))
            val y = if (showBelow) {
                (anchor.bottom + gapPx).coerceAtMost((screenHpx - estimatedMenuHeightPx - marginPx).coerceAtLeast(marginPx))
            } else {
                (anchor.top - estimatedMenuHeightPx - gapPx).coerceAtLeast(marginPx)
            }
            x to y
        }

        AnimatedVisibility(
            visible = true,
            enter = scaleIn(
                initialScale = 0.85f,
                transformOrigin = TransformOrigin(0.5f, if (showBelow) 0f else 1f),
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
            ) + fadeIn(),
            exit = scaleOut(targetScale = 0.88f) + fadeOut(),
            modifier = Modifier.offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ext.elevatedSurface.copy(alpha = 0.98f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                shadowElevation = 14.dp,
                modifier = Modifier
                    .width(menuWidthDp)
                    .border(1.dp, ext.border, RoundedCornerShape(18.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("floating_widget_menu_card")
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    // Header with icon, widget label & grid span badge
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = widgetIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = widgetTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = "${spanX}×${spanY}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    HorizontalDivider(
                        color = ext.border.copy(alpha = 0.7f),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    if (isClock) {
                        FloatingWidgetMenuItem(
                            icon = Icons.Outlined.AutoFixOff,
                            label = tr("Editar borrado con goma", "Edit eraser mask"),
                            testTag = "floating_widget_mask_editor",
                            onClick = {
                                onDismiss()
                                onOpenClockMaskEditor(item)
                            }
                        )
                        FloatingWidgetMenuItem(
                            icon = Icons.Outlined.Tune,
                            label = tr("Configurar reloj", "Configure clock"),
                            testTag = "floating_widget_clock_config",
                            onClick = {
                                onDismiss()
                                onOpenClockConfig()
                            }
                        )
                    } else if (isBluetooth) {
                        FloatingWidgetMenuItem(
                            icon = Icons.Outlined.Bluetooth,
                            label = tr("Configurar dispositivos", "Configure devices"),
                            testTag = "floating_widget_bt_config",
                            onClick = {
                                onDismiss()
                                onOpenBluetoothConfig()
                            }
                        )
                    } else if (isTransparentMusic) {
                        FloatingWidgetMenuItem(
                            icon = Icons.Rounded.Edit,
                            label = tr("Estilo y diseño", "Style & layout"),
                            testTag = "floating_widget_style",
                            onClick = {
                                onDismiss()
                                onOpenWidgetStyleSheet(item)
                            }
                        )
                    }

                    FloatingWidgetMenuItem(
                        icon = Icons.Rounded.OpenInFull,
                        label = tr("Cambiar tamaño", "Resize"),
                        testTag = "floating_widget_resize",
                        onClick = {
                            onDismiss()
                            onStartInlineResize(item)
                        }
                    )

                    FloatingWidgetMenuItem(
                        icon = if (item.sendToBack) Icons.Outlined.FlipToFront else Icons.Outlined.FlipToBack,
                        label = if (item.sendToBack) tr("Traer al frente", "Bring to front") else tr("Enviar al fondo", "Send to back"),
                        tint = if (item.sendToBack) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        testTag = "floating_widget_layer",
                        onClick = {
                            onDismiss()
                            onToggleSendToBack(item.id)
                        }
                    )

                    HorizontalDivider(
                        color = ext.border.copy(alpha = 0.7f),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    FloatingWidgetMenuItem(
                        icon = Icons.Rounded.DeleteOutline,
                        label = tr("Quitar widget", "Remove widget"),
                        tint = MaterialTheme.colorScheme.tertiary,
                        testTag = "floating_widget_remove",
                        onClick = {
                            onDismiss()
                            onRemoveWidget(item.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingWidgetMenuItem(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
            .clip(RoundedCornerShape(10.dp))
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
