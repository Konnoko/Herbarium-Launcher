package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.db.FolderEntity
import com.example.data.preferences.BadgePosition
import com.example.data.preferences.SeedbedSettings
import com.example.ui.state.ResolvedApp
import com.example.ui.theme.IconShapeType
import com.example.ui.theme.NotionTagColors
import com.example.ui.theme.SeedbedThemeDefaults
import com.example.ui.theme.toComposeShape

data class NotificationBadgeStyle(
    val backgroundColor: Color,
    val textColor: Color,
    val alignment: Alignment
)

fun BadgePosition.toComposeAlignment(): Alignment = when (this) {
    BadgePosition.TOP_START -> Alignment.TopStart
    BadgePosition.TOP_END -> Alignment.TopEnd
    BadgePosition.BOTTOM_START -> Alignment.BottomStart
    BadgePosition.BOTTOM_END -> Alignment.BottomEnd
}

@Composable
fun rememberNotificationBadgeStyle(settings: SeedbedSettings): NotificationBadgeStyle {
    val defaultBg = MaterialTheme.colorScheme.error
    val defaultText = MaterialTheme.colorScheme.onError
    val bg = settings.notificationBadgeBgColor?.let { Color(it.toInt()) } ?: defaultBg
    val text = settings.notificationBadgeTextColor?.let { Color(it.toInt()) } ?: defaultText
    val alignment = settings.notificationBadgePosition.toComposeAlignment()
    return remember(bg, text, alignment) {
        NotificationBadgeStyle(
            backgroundColor = bg,
            textColor = text,
            alignment = alignment
        )
    }
}

@Composable
fun AppIconImage(
    packageName: String,
    className: String?,
    label: String,
    shapeType: IconShapeType,
    iconPackKey: String?,
    size: Dp,
    loadIcon: suspend (String, String?) -> ImageBitmap?,
    modifier: Modifier = Modifier,
    getCachedIcon: (String, String?) -> ImageBitmap? = { _, _ -> null }
) {
    val cached = remember(packageName, className, iconPackKey) {
        getCachedIcon(packageName, className)
    }
    val img: ImageBitmap? = if (cached != null) {
        cached
    } else {
        val loaded by produceState<ImageBitmap?>(
            initialValue = null,
            packageName,
            className,
            iconPackKey
        ) {
            value = loadIcon(packageName, className)
        }
        loaded
    }

    val shape = shapeType.toComposeShape()
    val ext = SeedbedThemeDefaults.colors

    Box(
        modifier = modifier
            .size(size)
            .aspectRatio(1f)
            .clip(shape)
            .then(
                if (img == null) {
                    Modifier
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(width = 0.5.dp, color = ext.border.copy(alpha = 0.55f), shape = shape)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (img != null) {
            Image(
                bitmap = img,
                contentDescription = label,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            val initial = label.trim().firstOrNull()?.uppercase() ?: "•"
            Text(
                text = initial,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun NotificationBadgePill(
    count: Int,
    modifier: Modifier = Modifier,
    style: NotificationBadgeStyle? = null
) {
    if (count <= 0) return
    val text = if (count > 99) "99+" else count.toString()
    val shape = CircleShape
    val bgColor = style?.backgroundColor ?: MaterialTheme.colorScheme.error
    val contentColor = style?.textColor ?: MaterialTheme.colorScheme.onError
    Box(
        modifier = modifier
            .widthIn(min = 18.dp)
            .height(18.dp)
            .clip(shape)
            .background(bgColor)
            .border(1.25.dp, MaterialTheme.colorScheme.surface, shape)
            .padding(horizontal = if (text.length > 1) 4.dp else 0.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
fun AppIconTile(
    app: ResolvedApp,
    shapeType: IconShapeType,
    iconPackKey: String?,
    iconSize: Dp,
    showLabel: Boolean,
    loadIcon: suspend (String, String?) -> ImageBitmap?,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onBackground,
    labelShadow: Shadow? = null,
    getCachedIcon: (String, String?) -> ImageBitmap? = { _, _ -> null },
    maxLabelWidth: Dp = iconSize + 36.dp,
    labelSpacerHeight: Dp = 4.dp,
    tileVerticalPadding: Dp = 2.dp,
    labelMaxLines: Int = 1,
    badgeCount: Int = 0,
    badgeStyle: NotificationBadgeStyle? = null
) {
    Column(
        modifier = modifier.padding(horizontal = 2.dp, vertical = tileVerticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(modifier = Modifier.size(iconSize)) {
            AppIconImage(
                packageName = app.packageName,
                className = app.className,
                label = app.label,
                shapeType = shapeType,
                iconPackKey = iconPackKey,
                size = iconSize,
                loadIcon = loadIcon,
                getCachedIcon = getCachedIcon
            )
            if (badgeCount > 0) {
                NotificationBadgePill(
                    count = badgeCount,
                    style = badgeStyle,
                    modifier = Modifier.align(badgeStyle?.alignment ?: Alignment.BottomEnd)
                )
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(labelSpacerHeight))
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = if (labelShadow != null) FontWeight.Medium else FontWeight.Normal,
                    shadow = labelShadow,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = textColor,
                maxLines = labelMaxLines,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = maxLabelWidth)
            )
        }
    }
}

@Composable
fun FolderIconTile(
    folder: FolderEntity,
    apps: List<ResolvedApp>,
    iconShape: IconShapeType,
    iconPackKey: String?,
    iconSize: Dp,
    showLabel: Boolean,
    loadIcon: suspend (String, String?) -> ImageBitmap?,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onBackground,
    labelShadow: Shadow? = null,
    getCachedIcon: (String, String?) -> ImageBitmap? = { _, _ -> null },
    maxLabelWidth: Dp = iconSize + 36.dp,
    labelSpacerHeight: Dp = 4.dp,
    tileVerticalPadding: Dp = 2.dp,
    labelMaxLines: Int = 1,
    badgeCount: Int = 0,
    badgeStyle: NotificationBadgeStyle? = null
) {
    val ext = SeedbedThemeDefaults.colors
    val tagColor = NotionTagColors.fromKey(folder.colorTag)
    val outerShape = iconShape.toComposeShape()
    val folderInnerPad = (iconSize * 0.10f).coerceIn(3.dp, 5.dp)
    val folderMiniGap = (iconSize * 0.06f).coerceIn(1.5.dp, 3.dp)
    val miniSize = ((iconSize - folderInnerPad * 2 - folderMiniGap) / 2f).coerceAtLeast(8.dp)

    val tileBgColor = if (folder.fillBackground) tagColor.copy(alpha = 0.85f) else Color.Transparent
    val tileBorderColor = if (folder.fillBackground) tagColor else ext.border.copy(alpha = 0.45f)

    Column(
        modifier = modifier.padding(horizontal = 2.dp, vertical = tileVerticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(modifier = Modifier.size(iconSize)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(outerShape)
                    .background(tileBgColor)
                    .border(1.dp, tileBorderColor, outerShape)
                    .padding(folderInnerPad)
            ) {
                val preview = apps.take(4)
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(folderMiniGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        preview.getOrNull(0)?.let { app ->
                            AppIconImage(
                                packageName = app.packageName,
                                className = app.className,
                                label = app.label,
                                shapeType = IconShapeType.ROUNDED,
                                iconPackKey = iconPackKey,
                                size = miniSize,
                                loadIcon = loadIcon,
                                getCachedIcon = getCachedIcon
                            )
                        } ?: Spacer(modifier = Modifier.size(miniSize))
                        preview.getOrNull(1)?.let { app ->
                            AppIconImage(
                                packageName = app.packageName,
                                className = app.className,
                                label = app.label,
                                shapeType = IconShapeType.ROUNDED,
                                iconPackKey = iconPackKey,
                                size = miniSize,
                                loadIcon = loadIcon,
                                getCachedIcon = getCachedIcon
                            )
                        } ?: Spacer(modifier = Modifier.size(miniSize))
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(folderMiniGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        preview.getOrNull(2)?.let { app ->
                            AppIconImage(
                                packageName = app.packageName,
                                className = app.className,
                                label = app.label,
                                shapeType = IconShapeType.ROUNDED,
                                iconPackKey = iconPackKey,
                                size = miniSize,
                                loadIcon = loadIcon,
                                getCachedIcon = getCachedIcon
                            )
                        } ?: Spacer(modifier = Modifier.size(miniSize))
                        preview.getOrNull(3)?.let { app ->
                            AppIconImage(
                                packageName = app.packageName,
                                className = app.className,
                                label = app.label,
                                shapeType = IconShapeType.ROUNDED,
                                iconPackKey = iconPackKey,
                                size = miniSize,
                                loadIcon = loadIcon,
                                getCachedIcon = getCachedIcon
                            )
                        } ?: Spacer(modifier = Modifier.size(miniSize))
                    }
                }
            }
            if (badgeCount > 0) {
                NotificationBadgePill(
                    count = badgeCount,
                    style = badgeStyle,
                    modifier = Modifier.align(badgeStyle?.alignment ?: Alignment.BottomEnd)
                )
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(labelSpacerHeight))
            Text(
                text = folder.name,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = if (labelShadow != null) FontWeight.Medium else FontWeight.Normal,
                    shadow = labelShadow,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = textColor,
                maxLines = labelMaxLines,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = maxLabelWidth)
            )
        }
    }
}
