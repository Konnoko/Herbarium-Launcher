package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.preferences.ActionToastPosition
import com.example.ui.state.StatusToast
import com.example.ui.state.StatusToastKind
import com.example.ui.theme.SeedbedThemeDefaults

@Composable
fun StatusPillToast(
    toast: StatusToast?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    position: ActionToastPosition = ActionToastPosition.TOP,
    isLandscape: Boolean = false
) {
    val ext = SeedbedThemeDefaults.colors
    val isBottomDock = position == ActionToastPosition.BOTTOM_DOCK
    val pillMaxWidth = if (isLandscape) 280.dp else 360.dp

    val enterAnim = if (isBottomDock) {
        slideInVertically(
            initialOffsetY = { it + 24 },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + fadeIn(animationSpec = tween(durationMillis = 180))
    } else {
        slideInVertically(
            initialOffsetY = { -it - 40 },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        ) + fadeIn()
    }

    val exitAnim = if (isBottomDock) {
        slideOutVertically(
            targetOffsetY = { it + 24 },
            animationSpec = tween(durationMillis = 200)
        ) + fadeOut(animationSpec = tween(durationMillis = 160))
    } else {
        slideOutVertically(targetOffsetY = { -it - 40 }) + fadeOut()
    }

    Box(
        modifier = modifier.then(if (isBottomDock) Modifier.clipToBounds() else Modifier),
        contentAlignment = if (isBottomDock) Alignment.BottomCenter else Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = toast != null,
            enter = enterAnim,
            exit = exitAnim
        ) {
            if (toast != null) {
                val icon = when (toast.kind) {
                    StatusToastKind.SUCCESS -> Icons.Rounded.CheckCircle
                    StatusToastKind.FOLDER -> Icons.Rounded.Folder
                    StatusToastKind.DOCK -> Icons.Rounded.Apps
                    StatusToastKind.WIDGET -> Icons.Rounded.Widgets
                    StatusToastKind.WARNING -> Icons.Rounded.Warning
                    StatusToastKind.INFO -> Icons.Rounded.Info
                }
                val tint = when (toast.kind) {
                    StatusToastKind.WARNING -> MaterialTheme.colorScheme.tertiary
                    StatusToastKind.SUCCESS, StatusToastKind.DOCK, StatusToastKind.WIDGET -> MaterialTheme.colorScheme.primary
                    StatusToastKind.FOLDER, StatusToastKind.INFO -> MaterialTheme.colorScheme.onSurface
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ext.elevatedSurface.copy(alpha = 0.96f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .padding(
                            top = if (isBottomDock) 6.dp else 0.dp,
                            bottom = if (isBottomDock) 8.dp else 0.dp,
                            start = 12.dp,
                            end = 12.dp
                        )
                        .widthIn(max = pillMaxWidth)
                        .border(1.dp, ext.border, RoundedCornerShape(999.dp))
                        .clickable(onClick = onDismiss)
                        .testTag("status_toast_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = tint
                        )
                        Text(
                            text = toast.message,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = if (isLandscape) 1 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
