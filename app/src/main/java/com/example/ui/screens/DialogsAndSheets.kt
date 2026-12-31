package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import com.example.ui.i18n.tr
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.example.data.db.FolderEntity
import com.example.data.db.HomeItemEntity
import com.example.data.db.ItemType
import com.example.data.db.LauncherPageEntity
import com.example.data.db.PageOrientation
import com.example.service.SystemWidgetCatalogItem
import com.example.ui.components.AppIconImage
import com.example.ui.state.ResolvedApp
import com.example.ui.state.SeedbedUiState
import com.example.ui.theme.IconShapeType
import com.example.ui.theme.NotionTagColors
import com.example.ui.theme.SeedbedThemeDefaults
import com.example.ui.theme.toComposeShape

// 1. Widget Picker Sheet (Seedbed Modular Widgets + real Android System Widgets)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetPickerSheet(
    availableSystemWidgets: List<SystemWidgetCatalogItem>,
    onAddMusicWidget: (widgetType: String) -> Unit,
    onPickSystemWidget: (SystemWidgetCatalogItem) -> Unit,
    onRefreshWidgets: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    var search by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val filtered = remember(availableSystemWidgets, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) availableSystemWidgets else {
            availableSystemWidgets.filter {
                it.appLabel.lowercase().contains(q) || it.widgetLabel.lowercase().contains(q)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 640.dp,
        scrimColor = Color.Transparent,
        containerColor = ext.elevatedSurface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 18.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Widgets", style = MaterialTheme.typography.headlineMedium)
                TextButton(onClick = onRefreshWidgets) { Text(tr("Actualizar", "Refresh")) }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(tr("Buscar widgets de apps...", "Search app widgets...")) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("widget_picker_search_input")
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("widget_picker_scroll_list"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (search.isBlank()) {
                    item(key = "seedbed_header_dedicated") {
                        Text(
                            text = tr("Reloj y dispositivos · Herbarium", "Clock & devices · Herbarium"),
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.mutedText
                        )
                    }
                    item(key = "seedbed_row_dedicated") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MusicWidgetOptionCard(
                                title = tr("Hora profunda", "Depth clock"),
                                subtitle = tr("4×2 · Detrás del fondo", "4×2 · Depth effect"),
                                previewRatio = "clock_depth",
                                testTag = "pick_widget_clock_depth",
                                modifier = Modifier.weight(1f)
                            ) {
                                onAddMusicWidget(ItemType.WIDGET_CLOCK_DEPTH)
                                onDismiss()
                            }
                            MusicWidgetOptionCard(
                                title = tr("Bluetooth y batería", "Bluetooth & battery"),
                                subtitle = tr("2×1 · Auriculares, PC...", "2×1 · Headphones, PC..."),
                                previewRatio = "bluetooth",
                                testTag = "pick_widget_bluetooth",
                                modifier = Modifier.weight(1f)
                            ) {
                                onAddMusicWidget(ItemType.WIDGET_BLUETOOTH)
                                onDismiss()
                            }
                        }
                    }

                    item(key = "seedbed_header_music") {
                        Text(
                            text = tr("Música · Herbarium", "Music · Herbarium"),
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.mutedText,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    item(key = "seedbed_row_music_1") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MusicWidgetOptionCard(
                                title = tr("Horizontal", "Wide"),
                                subtitle = tr("4×2 · Editorial", "4×2 · Editorial"),
                                previewRatio = "wide",
                                testTag = "pick_music_widget_wide",
                                modifier = Modifier.weight(1f)
                            ) {
                                onAddMusicWidget(ItemType.WIDGET_MUSIC_WIDE)
                                onDismiss()
                            }
                            MusicWidgetOptionCard(
                                title = tr("Barra", "Slim bar"),
                                subtitle = tr("4×1 · Compacta", "4×1 · Compact"),
                                previewRatio = "slim",
                                testTag = "pick_music_widget_slim",
                                modifier = Modifier.weight(1f)
                            ) {
                                onAddMusicWidget(ItemType.WIDGET_MUSIC_SLIM)
                                onDismiss()
                            }
                        }
                    }
                    item(key = "seedbed_row_music_2") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MusicWidgetOptionCard(
                                title = tr("Estante musical", "Music shelf"),
                                subtitle = tr("4×2 · Cola y progreso", "4×2 · Queue & progress"),
                                previewRatio = "shelf",
                                testTag = "pick_music_widget_shelf",
                                modifier = Modifier.weight(1f)
                            ) {
                                onAddMusicWidget(ItemType.WIDGET_MUSIC_SHELF)
                                onDismiss()
                            }
                            MusicWidgetOptionCard(
                                title = tr("Solo controles", "Controls only"),
                                subtitle = tr("3×1 · Solo botones", "3×1 · Buttons only"),
                                previewRatio = "controls",
                                testTag = "pick_music_widget_controls",
                                modifier = Modifier.weight(1f)
                            ) {
                                onAddMusicWidget(ItemType.WIDGET_MUSIC_CONTROLS)
                                onDismiss()
                            }
                        }
                    }
                    item(key = "seedbed_row_music_3") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MusicWidgetOptionCard(
                                title = tr("Carátula e info", "Cover & info"),
                                subtitle = tr("3×1 · Portada y artista", "3×1 · Cover & artist"),
                                previewRatio = "info",
                                testTag = "pick_music_widget_info",
                                modifier = Modifier.weight(1f)
                            ) {
                                onAddMusicWidget(ItemType.WIDGET_MUSIC_INFO)
                                onDismiss()
                            }
                            MusicWidgetOptionCard(
                                title = tr("Cuadrado", "Square"),
                                subtitle = tr("2×2 · Carátula y control", "2×2 · Cover & control"),
                                previewRatio = "square",
                                testTag = "pick_music_widget_square",
                                modifier = Modifier.weight(1f)
                            ) {
                                onAddMusicWidget(ItemType.WIDGET_MUSIC_SQUARE)
                                onDismiss()
                            }
                        }
                    }
                    item(key = "seedbed_row_music_4") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MusicWidgetOptionCard(
                                title = tr("Solo carátula", "Cover only"),
                                subtitle = tr("2×2 · Puro arte", "2×2 · Pure art"),
                                previewRatio = "cover",
                                testTag = "pick_music_widget_cover",
                                modifier = Modifier.weight(1f)
                            ) {
                                onAddMusicWidget(ItemType.WIDGET_MUSIC_COVER)
                                onDismiss()
                            }
                            MusicWidgetOptionCard(
                                title = tr("Transparente", "Transparent"),
                                subtitle = tr("3×1 · Minimalista", "3×1 · Minimal"),
                                previewRatio = "transparent",
                                testTag = "pick_music_widget_transparent",
                                modifier = Modifier.weight(1f)
                            ) {
                                onAddMusicWidget(ItemType.WIDGET_MUSIC_TRANSPARENT)
                                onDismiss()
                            }
                        }
                    }
                    item(key = "seedbed_divider") {
                        HorizontalDivider(color = ext.border, modifier = Modifier.padding(vertical = 4.dp))
                    }
                }

                item(key = "system_widgets_header") {
                    Text(
                        text = tr(
                            "Widgets del sistema Android (${filtered.size})",
                            "Android system widgets (${filtered.size})"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.mutedText
                    )
                }

                if (filtered.isEmpty()) {
                    item(key = "system_widgets_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tr(
                                    "No hay widgets del sistema disponibles",
                                    "No system widgets available"
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.mutedText
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.providerKey }) { widget ->
                        val previewBmp = remember(widget.providerKey) {
                            runCatching {
                                (widget.previewDrawable ?: widget.appIcon)?.toBitmap(96, 96)?.asImageBitmap()
                            }.getOrNull()
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.75.dp, ext.border, RoundedCornerShape(14.dp))
                                .clickable {
                                    onPickSystemWidget(widget)
                                    onDismiss()
                                }
                                .testTag("pick_system_widget_${widget.providerKey}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ext.elevatedSurface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (previewBmp != null) {
                                        Image(
                                            bitmap = previewBmp,
                                            contentDescription = widget.widgetLabel,
                                            modifier = Modifier.size(44.dp)
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Widgets, contentDescription = null, tint = ext.mutedText)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = widget.widgetLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = widget.appLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.mutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${widget.spanX}×${widget.spanY}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.mutedText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MusicWidgetOptionCard(
    title: String,
    subtitle: String,
    previewRatio: String,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
        modifier = modifier
            .border(0.75.dp, ext.border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Minimalist geometric layout preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                when (previewRatio) {
                    "wide" -> Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ext.elevatedSurface)
                            .border(0.75.dp, ext.border, RoundedCornerShape(8.dp))
                            .padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                            Box(Modifier.fillMaxWidth(0.7f).height(3.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)))
                            Box(Modifier.fillMaxWidth(0.95f).height(2.dp).clip(CircleShape).background(ext.mutedText.copy(alpha = 0.35f)))
                        }
                    }
                    "slim" -> Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(20.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(ext.elevatedSurface)
                            .border(0.75.dp, ext.border, RoundedCornerShape(7.dp))
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                        )
                        Box(Modifier.weight(1f).height(2.5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)))
                        Box(Modifier.size(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)))
                    }
                    "square" -> Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                            .border(0.75.dp, ext.border, RoundedCornerShape(8.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(11.dp)
                                .background(Color.Black.copy(alpha = 0.45f))
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Box(Modifier.fillMaxWidth(0.7f).height(2.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.85f)))
                        }
                    }
                    "shelf" -> Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ext.elevatedSurface)
                            .border(0.75.dp, ext.border, RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                            )
                            Box(Modifier.weight(1f).height(2.5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)))
                            Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface))
                        }
                        Box(Modifier.fillMaxWidth().height(1.5.dp).clip(CircleShape).background(ext.border))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            repeat(4) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(9.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                                )
                            }
                        }
                    }
                    "controls" -> Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ext.elevatedSurface)
                            .border(0.75.dp, ext.border, RoundedCornerShape(8.dp)),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.20f))
                        )
                        Box(
                            modifier = Modifier
                                .size(15.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface)
                        )
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.20f))
                        )
                    }
                    "info" -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                            .border(0.75.dp, ext.border, RoundedCornerShape(8.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        0.0f to Color.Transparent,
                                        1.0f to Color.Black.copy(alpha = 0.65f)
                                    )
                                )
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Box(
                                    Modifier
                                        .fillMaxWidth(0.68f)
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.92f))
                                )
                                Box(
                                    Modifier
                                        .fillMaxWidth(0.42f)
                                        .height(2.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.65f))
                                )
                            }
                        }
                    }
                    "clock_depth" -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    0.0f to Color(0xFF8C9EA3),
                                    0.58f to Color(0xFF5D7274),
                                    1.0f to Color(0xFF394D3E)
                                )
                            )
                            .border(0.75.dp, ext.border, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "18:42",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.94f)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(11.dp)
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        0.0f to Color.Transparent,
                                        0.5f to Color(0xFF2E3F33).copy(alpha = 0.65f),
                                        1.0f to Color(0xFF26352B).copy(alpha = 0.95f)
                                    )
                                )
                        )
                    }
                    "bluetooth" -> Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ext.elevatedSurface)
                            .border(0.75.dp, ext.border, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(Modifier.fillMaxWidth(0.72f).height(3.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)))
                            Box(Modifier.fillMaxWidth(0.95f).height(3.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)))
                        }
                        Text(
                            text = "85%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    "transparent" -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "Song title",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                        )
                    }
                    else -> Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                            .border(0.75.dp, ext.border, RoundedCornerShape(8.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.5f))
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ext.mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// 3. Widget Resize Sheet (+ style switcher for Seedbed music widgets)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetResizeSheet(
    item: HomeItemEntity,
    isLandscape: Boolean,
    maxCols: Int,
    maxRows: Int,
    widgetHostManager: com.example.service.SeedbedWidgetHostManager? = null,
    initialTransparentConfig: com.example.data.preferences.TransparentMusicConfig = com.example.data.preferences.TransparentMusicConfig(),
    onSaveSize: (Int, Int) -> Unit,
    onChangeMusicType: ((newType: String, spanX: Int, spanY: Int, transparentConfig: com.example.data.preferences.TransparentMusicConfig?) -> Unit)? = null,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    val spanX = if (isLandscape) item.landscapeSpanX else item.portraitSpanX
    val spanY = if (isLandscape) item.landscapeSpanY else item.portraitSpanY
    var transparentConfig by remember(item.id, initialTransparentConfig) { mutableStateOf(initialTransparentConfig) }
    val isTransparentMusic = item.type == ItemType.WIDGET_MUSIC_TRANSPARENT

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        scrimColor = Color.Transparent,
        containerColor = ext.elevatedSurface.copy(alpha = 0.98f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                if (isTransparentMusic) tr("Estilo y diseño", "Style & layout") else tr("Tamaño del widget", "Widget size"),
                style = MaterialTheme.typography.headlineMedium
            )
            if (isTransparentMusic) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, ext.border, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = tr("Opciones del widget transparente", "Transparent widget options"),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        // Mini live preview showing breathing bars on the right when "Now playing..." is off
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ext.elevatedSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.75.dp, ext.border, RoundedCornerShape(12.dp))
                        ) {
                            val previewHAlign = when (transparentConfig.align) {
                                "CENTER" -> Alignment.CenterHorizontally
                                "RIGHT" -> Alignment.End
                                else -> Alignment.Start
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (transparentConfig.showNowPlaying) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = previewHAlign
                                    ) {
                                        Text(
                                            text = "Now playing...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.mutedText
                                        )
                                        Text(
                                            text = tr("Artista · Canción", "Artist · Song title"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = previewHAlign
                                        ) {
                                            Text(
                                                text = tr("Artista", "Artist"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ext.mutedText
                                            )
                                            Text(
                                                text = tr("Canción", "Song title"),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier.height(16.dp)
                                        ) {
                                            listOf(8.dp, 15.dp, 10.dp).forEach { h ->
                                                Box(
                                                    modifier = Modifier
                                                        .width(3.dp)
                                                        .height(h)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(MaterialTheme.colorScheme.primary)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = tr("Mostrar \"Now playing...\"", "Show \"Now playing...\""),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = tr(
                                        "Si se desactiva, muestra las líneas animadas a la derecha",
                                        "When off, shows breathing lines on the right"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.mutedText
                                )
                            }
                            Switch(
                                checked = transparentConfig.showNowPlaying,
                                onCheckedChange = { enabled ->
                                    transparentConfig = transparentConfig.copy(showNowPlaying = enabled)
                                },
                                colors = SeedbedThemeDefaults.switchColors(),
                                modifier = Modifier.testTag("widget_transparent_now_playing_switch")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("Alineación", "Alignment"),
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                                modifier = Modifier.weight(1f)
                            )
                            listOf(
                                "LEFT" to tr("Izq", "Left"),
                                "CENTER" to tr("Centro", "Center"),
                                "RIGHT" to tr("Der", "Right")
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = transparentConfig.align == key,
                                    onClick = { transparentConfig = transparentConfig.copy(align = key) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("widget_transparent_align_${key.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
            Button(
                onClick = {
                    if (isTransparentMusic && onChangeMusicType != null) {
                        onChangeMusicType(item.type, spanX, spanY, transparentConfig)
                    } else {
                        onSaveSize(spanX, spanY)
                    }
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("widget_style_apply_button")
            ) {
                Text(tr("Aplicar", "Apply"))
            }
        }
    }
}

// 4. Icon Editor Sheet (Shape + Label + Hidden Toggle + Icon Pack shortcut)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconEditorSheet(
    app: ResolvedApp,
    uiState: SeedbedUiState,
    loadIcon: suspend (String, String?) -> ImageBitmap?,
    onSave: (customLabel: String?, customShape: IconShapeType?, isHidden: Boolean) -> Unit,
    onOpenAppInfo: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    var labelText by remember(app.packageName) { mutableStateOf(app.label) }
    var selectedShape by remember(app.packageName) { mutableStateOf(app.customShape) }
    var isHidden by remember(app.packageName) { mutableStateOf(app.isHidden) }

    val previewShape = selectedShape ?: uiState.settings.iconShape

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        scrimColor = Color.Transparent,
        containerColor = ext.elevatedSurface.copy(alpha = 0.98f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Editor de icono", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onOpenAppInfo) {
                    Icon(Icons.Rounded.Info, contentDescription = "Información del sistema")
                }
            }

            // Live Preview
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .border(0.75.dp, ext.border, RoundedCornerShape(16.dp))
                    .padding(vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppIconImage(
                    packageName = app.packageName,
                    className = app.className,
                    label = labelText,
                    shapeType = previewShape,
                    iconPackKey = uiState.settings.iconPackPackage,
                    size = 72.dp,
                    loadIcon = loadIcon
                )
                Text(
                    text = labelText.ifBlank { app.originalLabel },
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = app.originalLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.mutedText
                )
            }

            OutlinedTextField(
                value = labelText,
                onValueChange = { labelText = it },
                label = { Text("Etiqueta personalizada") },
                placeholder = { Text(app.originalLabel) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("icon_editor_label_input")
            )

            // Shape selector row
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Forma del icono", style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedShape == null,
                        onClick = { selectedShape = null },
                        label = { Text("Global") }
                    )
                    IconShapeType.entries.forEach { shape ->
                        FilterChip(
                            selected = selectedShape == shape,
                            onClick = { selectedShape = shape },
                            label = { Text(shape.label) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(shape.toComposeShape())
                                        .background(
                                            if (selectedShape == shape) MaterialTheme.colorScheme.primary
                                            else ext.mutedText.copy(alpha = 0.45f)
                                        )
                                )
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Ocultar en el cajón", style = MaterialTheme.typography.bodyLarge)
                    Text("Visible solo en el filtro Ocultas", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                }
                Switch(
                    checked = isHidden,
                    onCheckedChange = { isHidden = it },
                    colors = SeedbedThemeDefaults.switchColors()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onSave(null, null, false)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Restaurar") }
                Button(
                    onClick = {
                        val customLabel = labelText.trim().takeIf { it.isNotEmpty() && it != app.originalLabel }
                        onSave(customLabel, selectedShape, isHidden)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("icon_editor_save_button")
                ) { Text("Guardar") }
            }
        }
    }
}
