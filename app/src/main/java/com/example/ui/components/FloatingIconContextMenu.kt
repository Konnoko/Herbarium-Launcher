package com.example.ui.components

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.ui.i18n.tr
import com.example.ui.state.ResolvedApp
import com.example.ui.theme.IconShapeType
import com.example.ui.theme.SeedbedThemeDefaults
import kotlin.math.roundToInt

enum class IconMenuSource {
    HOME,
    DOCK,
    DRAWER
}

data class FloatingIconMenuRequest(
    val app: ResolvedApp,
    val anchorBoundsInRoot: Rect,
    val source: IconMenuSource,
    val itemId: Long? = null
)

@Composable
fun FloatingIconContextMenu(
    request: FloatingIconMenuRequest?,
    iconShape: IconShapeType,
    iconPackKey: String?,
    loadIcon: suspend (String, String?) -> ImageBitmap?,
    onRestart: (ResolvedApp) -> Unit,
    onEditIcon: (ResolvedApp) -> Unit,
    onToggleHidden: (ResolvedApp) -> Unit,
    onUninstall: (ResolvedApp) -> Unit,
    onAppInfo: (ResolvedApp) -> Unit,
    onRemoveFromHome: (Long) -> Unit,
    onRemoveFromDock: (Long) -> Unit,
    onAddToHome: (ResolvedApp) -> Unit,
    onAddToDock: (ResolvedApp) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SeedbedThemeDefaults.colors
    val density = LocalDensity.current

    if (request == null) return

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .zIndex(120f)
            .background(Color.Black.copy(alpha = if (ext.isDark) 0.28f else 0.14f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .testTag("floating_icon_menu_backdrop")
    ) {
        val screenWpx = with(density) { maxWidth.toPx() }
        val screenHpx = with(density) { maxHeight.toPx() }
        val menuWidthDp = 228.dp
        val menuWidthPx = with(density) { menuWidthDp.toPx() }
        val estimatedMenuHeightPx = with(density) {
            when (request.source) {
                IconMenuSource.DRAWER -> 336.dp.toPx()
                else -> 296.dp.toPx()
            }
        }
        val marginPx = with(density) { 12.dp.toPx() }
        val gapPx = with(density) { 10.dp.toPx() }
        val anchor = request.anchorBoundsInRoot

        // Try placing beside the icon horizontally first if there's enough space (great for landscape/tablets),
        // otherwise place cleanly above or below aligned with the icon!
        val canFitRight = (anchor.right + gapPx + menuWidthPx + marginPx) <= screenWpx
        val canFitLeft = (anchor.left - gapPx - menuWidthPx - marginPx) >= 0f
        val showBelow = anchor.top < (estimatedMenuHeightPx + marginPx + 40f)

        val (posX, posY) = if (request.source == IconMenuSource.DOCK) {
            val x = (anchor.center.x - menuWidthPx / 2f).coerceIn(marginPx, (screenWpx - menuWidthPx - marginPx).coerceAtLeast(marginPx))
            val y = (anchor.top - estimatedMenuHeightPx - gapPx).coerceAtLeast(marginPx)
            x to y
        } else if (canFitRight && screenWpx > screenHpx * 0.9f) {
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
                    .testTag("floating_icon_menu_card")
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    // Header with icon & app label
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppIconImage(
                            packageName = request.app.packageName,
                            className = request.app.className,
                            label = request.app.label,
                            shapeType = iconShape,
                            iconPackKey = iconPackKey,
                            size = 28.dp,
                            loadIcon = loadIcon
                        )
                        Text(
                            text = request.app.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(
                        color = ext.border.copy(alpha = 0.7f),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    FloatingMenuItem(
                        icon = Icons.Rounded.RestartAlt,
                        label = tr("Reiniciar app", "Restart app"),
                        onClick = {
                            onDismiss()
                            onRestart(request.app)
                        },
                        testTag = "floating_menu_restart"
                    )
                    FloatingMenuItem(
                        icon = Icons.Rounded.Edit,
                        label = tr("Cambiar icono / nombre", "Edit icon / name"),
                        onClick = {
                            onDismiss()
                            onEditIcon(request.app)
                        },
                        testTag = "floating_menu_edit"
                    )
                    FloatingMenuItem(
                        icon = if (request.app.isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        label = if (request.app.isHidden) tr("Mostrar en el cajón", "Show in drawer") else tr("Ocultar", "Hide"),
                        onClick = {
                            onDismiss()
                            onToggleHidden(request.app)
                        },
                        testTag = "floating_menu_hide"
                    )

                    when (request.source) {
                        IconMenuSource.HOME -> {
                            request.itemId?.let { id ->
                                FloatingMenuItem(
                                    icon = Icons.Rounded.DeleteOutline,
                                    label = tr("Quitar de inicio", "Remove from home"),
                                    onClick = {
                                        onDismiss()
                                        onRemoveFromHome(id)
                                    },
                                    testTag = "floating_menu_remove_home"
                                )
                            }
                        }
                        IconMenuSource.DOCK -> {
                            request.itemId?.let { id ->
                                FloatingMenuItem(
                                    icon = Icons.Rounded.Dock,
                                    label = tr("Quitar del dock", "Remove from dock"),
                                    onClick = {
                                        onDismiss()
                                        onRemoveFromDock(id)
                                    },
                                    testTag = "floating_menu_remove_dock"
                                )
                            }
                        }
                        IconMenuSource.DRAWER -> {
                            FloatingMenuItem(
                                icon = Icons.AutoMirrored.Rounded.AddToHomeScreen,
                                label = tr("Añadir a inicio", "Add to home"),
                                onClick = {
                                    onDismiss()
                                    onAddToHome(request.app)
                                },
                                testTag = "floating_menu_add_home"
                            )
                            FloatingMenuItem(
                                icon = Icons.Rounded.Dock,
                                label = tr("Añadir al dock", "Add to dock"),
                                onClick = {
                                    onDismiss()
                                    onAddToDock(request.app)
                                },
                                testTag = "floating_menu_add_dock"
                            )
                        }
                    }

                    HorizontalDivider(
                        color = ext.border.copy(alpha = 0.7f),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    FloatingMenuItem(
                        icon = Icons.Rounded.Info,
                        label = tr("Info de la app", "App info"),
                        onClick = {
                            onDismiss()
                            onAppInfo(request.app)
                        },
                        testTag = "floating_menu_info"
                    )
                    FloatingMenuItem(
                        icon = Icons.Rounded.DeleteOutline,
                        label = tr("Desinstalar", "Uninstall"),
                        tint = MaterialTheme.colorScheme.tertiary,
                        onClick = {
                            onDismiss()
                            onUninstall(request.app)
                        },
                        testTag = "floating_menu_uninstall"
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingMenuItem(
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
