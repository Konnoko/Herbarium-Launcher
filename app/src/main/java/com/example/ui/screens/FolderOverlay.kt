package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.db.FolderEntity
import com.example.data.db.FolderLocation
import com.example.ui.components.AppIconImage
import com.example.ui.components.AppIconTile
import com.example.ui.i18n.tr
import com.example.ui.state.IconZone
import com.example.ui.state.ResolvedApp
import com.example.ui.state.SeedbedUiState
import com.example.ui.theme.NotionTagColors
import com.example.ui.theme.SeedbedThemeDefaults

@Composable
fun FolderOverlay(
    folder: FolderEntity?,
    uiState: SeedbedUiState,
    loadIcon: suspend (String, String?) -> ImageBitmap?,
    onDismiss: () -> Unit,
    onLaunchApp: (ResolvedApp) -> Unit,
    onRemoveAppFromFolder: (Long, String) -> Unit,
    onAddAppToFolder: (Long, String, String?) -> Unit,
    onOpenFolderSettings: (FolderEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SeedbedThemeDefaults.colors
    var showAddAppsPicker by remember { mutableStateOf(false) }
    // Keep the most recent non-null folder across exit so close animations always render smoothly
    var lastNonNullFolder by remember { mutableStateOf(folder) }
    if (folder != null) {
        lastNonNullFolder = folder
    }
    androidx.compose.runtime.LaunchedEffect(folder == null) {
        if (folder == null) showAddAppsPicker = false
    }
    val renderFolder = folder ?: lastNonNullFolder

    if (folder != null) {
        BackHandler(onBack = onDismiss)
    }

    AnimatedVisibility(
        visible = folder != null && renderFolder != null,
        enter = fadeIn(animationSpec = tween(220)),
        exit = fadeOut(animationSpec = tween(220)),
        modifier = modifier
    ) {
        if (renderFolder != null) {
            // Customizable backdrop brightness: 0f = deep dark dim, 1f = bright luminous veil
            val brightness = renderFolder.backdropBrightness.coerceIn(0f, 1f)
            val backdropColor = lerp(
                start = Color.Black.copy(alpha = 0.72f),
                stop = Color(0xFFF7F6F3).copy(alpha = 0.86f),
                fraction = brightness
            )
            val apps = uiState.appsInFolder(renderFolder.id)
            val tagColor = NotionTagColors.fromKey(renderFolder.colorTag)
            val cols = renderFolder.gridColumns.coerceIn(2, 5)
            val maxVisibleHeight = (renderFolder.gridRows.coerceIn(2, 6) * 92).dp
            val zone = when (renderFolder.location) {
                FolderLocation.DRAWER -> IconZone.DRAWER
                FolderLocation.DOCK -> IconZone.DOCK
                else -> IconZone.HOME
            }
            val folderIconDp = if (zone == IconZone.DRAWER) {
                uiState.settings.effectiveIconSizeDrawer()
            } else {
                uiState.settings.effectiveIconSizeHome()
            }
            val cardColor = if (renderFolder.fillBackground) {
                lerp(ext.elevatedSurface, tagColor, 0.24f).copy(alpha = 0.96f)
            } else {
                ext.elevatedSurface.copy(alpha = 0.82f)
            }
            val cardBorderColor = if (renderFolder.fillBackground) {
                tagColor.copy(alpha = 0.78f)
            } else {
                tagColor.copy(alpha = 0.45f)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backdropColor)
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 24.dp, vertical = 48.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = cardColor,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shadowElevation = if (renderFolder.fillBackground) 12.dp else 4.dp,
                    modifier = Modifier
                        .animateEnterExit(
                            enter = scaleIn(
                                initialScale = 0.72f,
                                animationSpec = spring(
                                    dampingRatio = 0.80f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) + fadeIn(animationSpec = tween(180)),
                            exit = scaleOut(
                                targetScale = 0.74f,
                                animationSpec = tween(190)
                            ) + fadeOut(animationSpec = tween(170))
                        )
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .border(1.dp, cardBorderColor, RoundedCornerShape(28.dp))
                        .clickable(enabled = false) {}
                        .testTag("folder_overlay_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenFolderSettings(renderFolder) }
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                                    .testTag("folder_title_rename")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(tagColor)
                                )
                                Text(
                                    text = renderFolder.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = { showAddAppsPicker = true },
                                    modifier = Modifier.testTag("folder_add_app_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = tr("Añadir app a la carpeta", "Add app to folder")
                                    )
                                }
                                IconButton(
                                    onClick = { onOpenFolderSettings(renderFolder) },
                                    modifier = Modifier.testTag("folder_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = tr("Personalizar carpeta", "Customize folder")
                                    )
                                }
                            }
                        }

                        if (apps.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                OutlinedButton(onClick = { showAddAppsPicker = true }) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(tr("Añadir aplicaciones", "Add apps"))
                                }
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(cols),
                                contentPadding = PaddingValues(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 100.dp, max = maxVisibleHeight)
                            ) {
                                items(apps, key = { it.packageName }) { app ->
                                    Box(contentAlignment = Alignment.TopEnd) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    onDismiss()
                                                    onLaunchApp(app)
                                                }
                                                .padding(vertical = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            AppIconTile(
                                                app = app,
                                                shapeType = uiState.effectiveShape(app.packageName, zone),
                                                iconPackKey = uiState.settings.iconPackPackage,
                                                iconSize = (folderIconDp - 4f).coerceAtLeast(38f).dp,
                                                showLabel = true,
                                                loadIcon = loadIcon,
                                                labelMaxLines = if (uiState.settings.doubleLineLabels) 2 else 1,
                                                badgeCount = uiState.badgeCountFor(app.packageName),
                                                badgeStyle = com.example.ui.components.rememberNotificationBadgeStyle(uiState.settings)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onRemoveAppFromFolder(renderFolder.id, app.packageName) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                                    .border(0.5.dp, ext.border, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Quitar de la carpeta",
                                                    modifier = Modifier.size(11.dp),
                                                    tint = ext.mutedText
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr(
                                    "Rejilla ${renderFolder.gridColumns}×${renderFolder.gridRows} · ${apps.size} apps",
                                    "Grid ${renderFolder.gridColumns}×${renderFolder.gridRows} · ${apps.size} apps"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.mutedText
                            )
                            TextButton(onClick = onDismiss) {
                                Text(tr("Cerrar", "Close"))
                            }
                        }
                    }
                }
            }

            if (showAddAppsPicker) {
                FolderAppsPickerSheet(
                    existingPackages = apps.map { it.packageName }.toSet(),
                    uiState = uiState,
                    loadIcon = loadIcon,
                    onToggleApp = { app, isInFolder ->
                        if (isInFolder) {
                            onRemoveAppFromFolder(renderFolder.id, app.packageName)
                        } else {
                            onAddAppToFolder(renderFolder.id, app.packageName, app.className)
                        }
                    },
                    onDismiss = { showAddAppsPicker = false }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FolderAppsPickerSheet(
    existingPackages: Set<String>,
    uiState: SeedbedUiState,
    loadIcon: suspend (String, String?) -> ImageBitmap?,
    onToggleApp: (ResolvedApp, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    var query by remember { mutableStateOf("") }
    val filtered = uiState.resolvedApps
        .filter { !it.isHidden }
        .filter { query.isBlank() || it.label.contains(query, ignoreCase = true) }
        .sortedBy { it.label.lowercase() }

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
                .padding(horizontal = 20.dp)
                .padding(top = 18.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(tr("Añadir apps a la carpeta", "Add apps to folder"), style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = tr("Cerrar", "Close"))
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(tr("Filtrar apps...", "Filter apps...")) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    val included = app.packageName in existingPackages
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onToggleApp(app, included) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AppIconImage(
                                packageName = app.packageName,
                                className = app.className,
                                label = app.label,
                                shapeType = uiState.effectiveShape(app.packageName),
                                iconPackKey = uiState.settings.iconPackPackage,
                                size = 38.dp,
                                loadIcon = loadIcon
                            )
                            Text(app.label, style = MaterialTheme.typography.bodyLarge)
                        }
                        if (included) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Incluida",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderEditorSheet(
    folder: FolderEntity,
    onSave: (FolderEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    var name by remember(folder.id) { mutableStateOf(folder.name) }
    var brightness by remember(folder.id) { mutableFloatStateOf(folder.backdropBrightness) }
    var cols by remember(folder.id) { mutableIntStateOf(folder.gridColumns) }
    var rows by remember(folder.id) { mutableIntStateOf(folder.gridRows) }
    var colorTag by remember(folder.id) { mutableStateOf(folder.colorTag) }
    var fillBackground by remember(folder.id) { mutableStateOf(folder.fillBackground) }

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
                Text(tr("Personalizar carpeta", "Customize folder"), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        onDelete(folder.id)
                        onDismiss()
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = tr("Eliminar carpeta", "Delete folder"),
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = tr("Cerrar", "Close"))
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre de la carpeta") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Folder background style (transparent vs filled with chosen color)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Fondo de carpeta", style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !fillBackground,
                        onClick = { fillBackground = false },
                        label = { Text("Transparente") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("folder_bg_transparent")
                    )
                    FilterChip(
                        selected = fillBackground,
                        onClick = { fillBackground = true },
                        label = { Text("Rellenar con color") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("folder_bg_filled")
                    )
                }
            }

            // Notion color tag / fill color
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (fillBackground) "Color de relleno" else "Etiqueta de color",
                    style = MaterialTheme.typography.labelLarge,
                    color = ext.mutedText
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NotionTagColors.all.forEach { (key, color) ->
                        val selected = colorTag == key
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selected) 2.5.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { colorTag = key }
                        )
                    }
                }
            }

            // Background brightness when opening folder
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Brillo de fondo al abrir", style = MaterialTheme.typography.labelLarge)
                    Text("${(brightness * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                }
                val previewBg = lerp(
                    Color.Black.copy(alpha = 0.72f),
                    Color(0xFFF7F6F3).copy(alpha = 0.88f),
                    brightness
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(previewBg)
                        .border(0.5.dp, ext.border, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (brightness < 0.5f) "Fondo atenuado" else "Fondo luminoso",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (brightness < 0.5f) Color.White else Color(0xFF2F3437)
                    )
                }
                Slider(
                    value = brightness,
                    onValueChange = { brightness = it },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Internal Grid Steppers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StepperRow(
                    label = "Columnas",
                    value = cols,
                    onDecrement = { cols = (cols - 1).coerceAtLeast(2) },
                    onIncrement = { cols = (cols + 1).coerceAtMost(5) },
                    modifier = Modifier.weight(1f)
                )
                StepperRow(
                    label = "Filas",
                    value = rows,
                    onDecrement = { rows = (rows - 1).coerceAtLeast(2) },
                    onIncrement = { rows = (rows + 1).coerceAtMost(6) },
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = {
                    onSave(
                        folder.copy(
                            name = name.trim().ifBlank { folder.name },
                            backdropBrightness = brightness,
                            gridColumns = cols,
                            gridRows = rows,
                            colorTag = colorTag,
                            fillBackground = fillBackground
                        )
                    )
                    onDismiss()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(tr("Guardar cambios", "Save changes"))
            }
        }
    }
}

@Composable
fun StepperRow(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SeedbedThemeDefaults.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .border(0.75.dp, ext.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = onDecrement) {
                Icon(Icons.Rounded.Remove, contentDescription = "Reducir $label", modifier = Modifier.size(18.dp))
            }
            Text("$value", style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = onIncrement) {
                Icon(Icons.Rounded.Add, contentDescription = "Aumentar $label", modifier = Modifier.size(18.dp))
            }
        }
    }
}
