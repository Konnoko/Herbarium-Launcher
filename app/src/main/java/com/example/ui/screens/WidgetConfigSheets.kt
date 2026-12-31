package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.AutoFixOff
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BluetoothConnected
import androidx.compose.material.icons.outlined.BluetoothDisabled
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.BluetoothDeviceOverrideEntity
import com.example.data.preferences.SeedbedSettings
import com.example.data.preferences.WallpaperMode
import com.example.service.BluetoothDeviceInfo
import com.example.service.BluetoothDeviceKind
import com.example.service.BluetoothHubState
import com.example.service.WallpaperHelper
import com.example.service.estimateBatteryTimeLabel
import com.example.ui.components.iconVector
import com.example.ui.components.localizedLabel
import com.example.ui.i18n.tr
import com.example.ui.state.ResolvedApp
import com.example.ui.theme.SeedbedThemeDefaults
import kotlinx.coroutines.launch

private enum class ClockTapTarget {
    TIME,
    DATE
}

private enum class ClockConfigTab(val labelEs: String, val labelEn: String) {
    DEPTH("Fondo", "Background"),
    STYLE("Estilo", "Style"),
    TAPS("Toques", "Taps")
}

@Composable
fun DepthClockConfigSheet(
    settings: SeedbedSettings,
    isLandscape: Boolean,
    installedApps: List<ResolvedApp> = emptyList(),
    onUpdateSettings: ((SeedbedSettings) -> SeedbedSettings) -> Unit,
    onOpenMaskEditor: (() -> Unit)? = null,
    onOpenAutoPreview: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ext = SeedbedThemeDefaults.colors

    var draft by remember { mutableStateOf(settings) }
    var isDragging by remember { mutableStateOf(false) }
    var pickingTapTarget by remember { mutableStateOf<ClockTapTarget?>(null) }
    var activeTab by remember { mutableStateOf(ClockConfigTab.DEPTH) }
    var expandedPanel by remember { mutableStateOf(false) }

    LaunchedEffect(settings) {
        if (!isDragging) draft = settings
    }

    val usesLandscapeClock = draft.usesLandscapeClock(isLandscape)
    val clockCfg = remember(draft, isLandscape) {
        draft.effectiveClockConfig(isLandscape)
    }

    fun commit(transform: (SeedbedSettings) -> SeedbedSettings) {
        val next = transform(draft)
        draft = next
        onUpdateSettings(transform)
    }

    fun commitClock(transform: (com.example.data.preferences.ClockWidgetConfig) -> com.example.data.preferences.ClockWidgetConfig) {
        commit { s -> s.withClockConfig(isLandscape, transform) }
    }

    var isSavingPhoto by remember { mutableStateOf(false) }
    val photoUpdatedMsg = tr("Foto del reloj actualizada", "Clock photo updated")
    val photoErrorMsg = tr("No se pudo cargar la foto", "Couldn't load photo")
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isSavingPhoto = true
            scope.launch {
                val savedPath = WallpaperHelper.savePickedClockPhoto(
                    context = context,
                    uri = uri,
                    isLandscapeClock = usesLandscapeClock
                )
                isSavingPhoto = false
                if (savedPath != null) {
                    val version = System.currentTimeMillis()
                    commitClock {
                        it.copy(
                            cutoutPhotoPath = savedPath,
                            cutoutPhotoVersion = version,
                            depthEnabled = true
                        )
                    }
                    Toast.makeText(context, photoUpdatedMsg, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, photoErrorMsg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    BackHandler(enabled = pickingTapTarget == null) {
        onDismiss()
    }

    val panelShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)

    // Scrim-free translucent floating panel: leaves the REAL clock widget unobstructed above
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (pickingTapTarget == null) onDismiss() }
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        val maxPanelHeight = if (expandedPanel) {
            (maxHeight * 0.78f).coerceAtLeast(320.dp)
        } else {
            (maxHeight * 0.50f).coerceAtLeast(280.dp)
        }
        Surface(
            shape = panelShape,
            color = ext.elevatedSurface.copy(alpha = 0.96f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 12.dp,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .heightIn(max = maxPanelHeight)
                .border(0.75.dp, ext.border, panelShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("clock_config_panel")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp)
                    .padding(top = 10.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("Hora profunda", "Depth clock"), style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = when {
                                draft.independentHomeLayouts && isLandscape ->
                                    tr("Escritorio horizontal independiente · En vivo", "Independent landscape home · Live")
                                draft.independentHomeLayouts ->
                                    tr("Escritorio vertical independiente · En vivo", "Independent portrait home · Live")
                                else -> tr("Ajusta en vivo sobre el reloj real", "Adjust live on the real clock")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (draft.independentHomeLayouts) MaterialTheme.colorScheme.primary else ext.mutedText
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { expandedPanel = !expandedPanel },
                            modifier = Modifier.testTag("clock_config_expand_toggle")
                        ) {
                            Icon(
                                imageVector = if (expandedPanel) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                                contentDescription = if (expandedPanel) tr("Vista compacta", "Compact view") else tr("Ampliar panel", "Expand panel")
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Outlined.Close, contentDescription = tr("Cerrar", "Close"))
                        }
                    }
                }

                PrimaryTabRow(
                    selectedTabIndex = activeTab.ordinal,
                    containerColor = Color.Transparent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ClockConfigTab.entries.forEach { tab ->
                        Tab(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            text = { Text(tr(tab.labelEs, tab.labelEn), maxLines = 1) },
                            modifier = Modifier.testTag("clock_config_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTab) {
                        ClockConfigTab.DEPTH -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = !isSavingPhoto,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("clock_pick_photo_button")
                                ) {
                                    Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isSavingPhoto) tr("Cargando…", "Loading…") else tr("Elegir foto", "Choose photo"))
                                }
                                if (!clockCfg.cutoutPhotoPath.isNullOrBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            commitClock {
                                                it.copy(
                                                    cutoutPhotoPath = null,
                                                    cutoutPhotoVersion = System.currentTimeMillis()
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("clock_clear_photo_button")
                                    ) {
                                        Text(tr("Usar escritorio", "Use wallpaper"))
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(tr("Efecto de profundidad", "Depth effect"), style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        tr("Esconde partes de la hora detrás del fondo", "Hide parts of the clock behind the background"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.mutedText
                                    )
                                }
                                Switch(
                                    checked = clockCfg.depthEnabled,
                                    onCheckedChange = { enabled -> commitClock { it.copy(depthEnabled = enabled) } },
                                    colors = SeedbedThemeDefaults.switchColors(),
                                    modifier = Modifier.testTag("clock_depth_toggle")
                                )
                            }

                            AnimatedVisibility(visible = clockCfg.depthEnabled) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (onOpenAutoPreview != null) {
                                        Button(
                                            onClick = {
                                                onDismiss()
                                                onOpenAutoPreview()
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("clock_auto_depth_preview_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.AutoFixHigh,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(tr("Vista previa con escritorio · Aplicar automático", "Desktop preview · Auto-apply"))
                                        }
                                    }

                                    if (onOpenMaskEditor != null) {
                                        OutlinedButton(
                                            onClick = {
                                                onDismiss()
                                                onOpenMaskEditor()
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("clock_open_mask_editor_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.AutoFixOff,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(tr("Editar zona oculta con goma", "Edit hidden area with eraser"))
                                        }
                                    }

                                    Text(
                                        text = tr(
                                            "Usa la vista previa para aplicar el recorte automáticamente sobre tu fondo de escritorio, o ajústalo manualmente con la goma.",
                                            "Use the preview window to automatically apply depth over your desktop wallpaper, or refine manually with the eraser."
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.mutedText
                                    )
                                }
                            }
                        }

                        ClockConfigTab.STYLE -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(tr("Tipografía", "Font"), style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        "OSWALD" to tr("Condensada", "Condensed"),
                                        "EDITORIAL" to "Editorial",
                                        "MODERN" to tr("Moderna", "Modern")
                                    ).forEach { (key, label) ->
                                        FilterChip(
                                            selected = clockCfg.fontStyle == key,
                                            onClick = { commitClock { it.copy(fontStyle = key) } },
                                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(tr("Color de los dígitos", "Digit color"), style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        "WHITE" to tr("Blanco", "White"),
                                        "ADAPTIVE" to tr("Adaptativo", "Adaptive"),
                                        "ACCENT" to tr("Acento", "Accent")
                                    ).forEach { (key, label) ->
                                        FilterChip(
                                            selected = clockCfg.colorPreset == key,
                                            onClick = { commitClock { it.copy(colorPreset = key) } },
                                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(tr("Opacidad de la hora", "Clock opacity"), style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
                                    Text("${(clockCfg.opacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                }
                                Slider(
                                    value = clockCfg.opacity,
                                    onValueChange = { v ->
                                        isDragging = true
                                        draft = draft.withClockConfig(isLandscape) { it.copy(opacity = v) }
                                        onUpdateSettings { s -> s.withClockConfig(isLandscape) { it.copy(opacity = v) } }
                                    },
                                    onValueChangeFinished = { isDragging = false },
                                    valueRange = 0.15f..1f,
                                    modifier = Modifier.testTag("clock_opacity_slider")
                                )
                            }

                            HorizontalDivider(color = ext.border.copy(alpha = 0.65f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(tr("Mostrar fecha", "Show date"), style = MaterialTheme.typography.bodyLarge)
                                Switch(
                                    checked = clockCfg.showDate,
                                    onCheckedChange = { show -> commitClock { it.copy(showDate = show) } },
                                    colors = SeedbedThemeDefaults.switchColors(),
                                    modifier = Modifier.testTag("clock_show_date_switch")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(tr("Formato 24 horas", "24-hour format"), style = MaterialTheme.typography.bodyLarge)
                                Switch(
                                    checked = clockCfg.use24Hour,
                                    onCheckedChange = { use24 -> commitClock { it.copy(use24Hour = use24) } },
                                    colors = SeedbedThemeDefaults.switchColors(),
                                    modifier = Modifier.testTag("clock_use_24h_switch")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(tr("Mostrar dos puntos (:)", "Show colon (:)"), style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        tr("Oculta los ':' entre horas y minutos", "Hide ':' between hours and minutes"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.mutedText
                                    )
                                }
                                Switch(
                                    checked = clockCfg.showColon,
                                    onCheckedChange = { showColon -> commitClock { it.copy(showColon = showColon) } },
                                    colors = SeedbedThemeDefaults.switchColors(),
                                    modifier = Modifier.testTag("clock_show_colon_switch")
                                )
                            }
                        }

                        ClockConfigTab.TAPS -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(tr("Acciones al tocar el widget", "Tap actions"), style = MaterialTheme.typography.labelLarge, color = ext.mutedText)
                                val timeAppLabel = clockCfg.tapAppPackage?.let { pkg ->
                                    installedApps.firstOrNull { it.packageName == pkg }?.label ?: pkg
                                } ?: tr("Reloj del sistema (automático)", "System clock (auto)")
                                val dateAppLabel = clockCfg.dateTapAppPackage?.let { pkg ->
                                    installedApps.firstOrNull { it.packageName == pkg }?.label ?: pkg
                                } ?: tr("Calendario del sistema (automático)", "System calendar (auto)")

                                ClockTapTargetRow(
                                    icon = Icons.Outlined.Schedule,
                                    title = tr("Al tocar la hora", "On time tap"),
                                    subtitle = timeAppLabel,
                                    onClick = { pickingTapTarget = ClockTapTarget.TIME },
                                    modifier = Modifier.testTag("clock_tap_time_row")
                                )
                                ClockTapTargetRow(
                                    icon = Icons.Outlined.CalendarToday,
                                    title = tr("Al tocar la fecha", "On date tap"),
                                    subtitle = dateAppLabel,
                                    onClick = { pickingTapTarget = ClockTapTarget.DATE },
                                    modifier = Modifier.testTag("clock_tap_date_row")
                                )
                            }

                            if (clockCfg.cutoutPhotoPath.isNullOrBlank()) {
                                Text(
                                    text = tr(
                                        "Consejo: mantén presionado el reloj en el escritorio para abrir todas sus acciones rápidas.",
                                        "Tip: long-press the clock on the home screen to open all quick actions."
                                    ),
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

    pickingTapTarget?.let { target ->
        val isTime = target == ClockTapTarget.TIME
        val selectedPkg = if (isTime) clockCfg.tapAppPackage else clockCfg.dateTapAppPackage
        ClockTapAppPickerDialog(
            title = if (isTime) tr("App al tocar la hora", "App for time tap") else tr("App al tocar la fecha", "App for date tap"),
            defaultLabel = if (isTime) tr("Reloj del sistema (automático)", "System clock (auto)") else tr("Calendario del sistema (automático)", "System calendar (auto)"),
            apps = installedApps,
            selectedPackage = selectedPkg,
            onSelect = { pkg ->
                commitClock { cur ->
                    if (isTime) cur.copy(tapAppPackage = pkg)
                    else cur.copy(dateTapAppPackage = pkg)
                }
                pickingTapTarget = null
            },
            onDismiss = { pickingTapTarget = null }
        )
    }
}

@Composable
private fun ClockTapTargetRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SeedbedThemeDefaults.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = modifier
            .fillMaxWidth()
            .border(0.75.dp, ext.border, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = ext.mutedText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ClockTapAppPickerDialog(
    title: String,
    defaultLabel: String,
    apps: List<ResolvedApp>,
    selectedPackage: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    var query by remember { mutableStateOf("") }
    val filteredApps = remember(apps, query) {
        val q = query.trim().lowercase()
        val sorted = apps.sortedBy { it.label.lowercase() }
        if (q.isEmpty()) sorted
        else sorted.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ext.elevatedSurface,
        title = {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(tr("Buscar aplicación…", "Search app…")) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clock_app_picker_search")
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item(key = "__auto__") {
                        val isSelected = selectedPackage.isNullOrBlank()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                    else Color.Transparent
                                )
                                .clickable { onSelect(null) }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = defaultLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    items(filteredApps, key = { it.packageName }) { app ->
                        val isSelected = selectedPackage == app.packageName
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                    else Color.Transparent
                                )
                                .clickable { onSelect(app.packageName) }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cerrar", "Close"))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BluetoothDevicesSheet(
    bluetoothState: BluetoothHubState,
    overrides: Map<String, BluetoothDeviceOverrideEntity>,
    pinnedAddress: String?,
    showBackground: Boolean = true,
    onToggleBackground: (Boolean) -> Unit = {},
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSystemBluetooth: () -> Unit,
    onPinDevice: (String?) -> Unit,
    onSaveOverride: (address: String, customName: String?, customType: BluetoothDeviceKind?) -> Unit,
    onResetOverride: (address: String) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editingDeviceAddress by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 640.dp,
        scrimColor = Color.Transparent,
        containerColor = ext.elevatedSurface.copy(alpha = 0.98f),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(tr("Dispositivos Bluetooth", "Bluetooth devices"), style = MaterialTheme.typography.headlineMedium)
                    Text(
                        tr("Batería, nombre e icono personalizado", "Battery, custom name & icon"),
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText
                    )
                }
                Row {
                    IconButton(onClick = onRefresh, modifier = Modifier.testTag("bt_refresh_button")) {
                        Icon(Icons.Outlined.Refresh, contentDescription = tr("Actualizar dispositivos", "Refresh devices"))
                    }
                    IconButton(onClick = onOpenSystemBluetooth, modifier = Modifier.testTag("bt_system_settings_button")) {
                        Icon(Icons.Outlined.Settings, contentDescription = tr("Ajustes Bluetooth del sistema", "System Bluetooth settings"))
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.75.dp, ext.border, RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = tr("Fondo del widget", "Widget background"),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                        )
                        Text(
                            text = tr("Desactívalo para mostrar solo el icono y %", "Turn off to show only the icon and %"),
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.mutedText
                        )
                    }
                    Switch(
                        checked = showBackground,
                        onCheckedChange = onToggleBackground,
                        colors = SeedbedThemeDefaults.switchColors(),
                        modifier = Modifier.testTag("bt_widget_background_switch")
                    )
                }
            }

            when {
                !bluetoothState.hasPermission -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Outlined.Bluetooth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(tr("Permiso de dispositivos cercanos", "Nearby devices permission"), style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                tr(
                                    "Necesario para detectar qué dispositivo está conectado y leer su nivel de batería.",
                                    "Required to detect connected devices and read their battery level."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText
                            )
                            Button(
                                onClick = onRequestPermission,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("bt_grant_permission_button")
                            ) {
                                Text(tr("Conceder permiso", "Grant permission"))
                            }
                        }
                    }
                }

                !bluetoothState.isBluetoothEnabled -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.75.dp, ext.border, RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Outlined.BluetoothDisabled, contentDescription = null, tint = ext.mutedText)
                                Text(tr("Bluetooth desactivado", "Bluetooth is off"), style = MaterialTheme.typography.titleMedium)
                            }
                            OutlinedButton(
                                onClick = onOpenSystemBluetooth,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(tr("Activar en Ajustes", "Turn on in Settings"))
                            }
                        }
                    }
                }

                bluetoothState.devices.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Outlined.BluetoothConnected,
                                contentDescription = null,
                                tint = ext.mutedText.copy(alpha = 0.6f),
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                tr("No hay dispositivos Bluetooth emparejados", "No paired Bluetooth devices"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.mutedText
                            )
                            OutlinedButton(onClick = onOpenSystemBluetooth) {
                                Text(tr("Emparejar dispositivo", "Pair device"))
                            }
                        }
                    }
                }

                else -> {
                    val connectedCount = bluetoothState.devices.count { it.isConnected }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = when {
                                pinnedAddress != null && connectedCount >= 2 ->
                                    tr("Principal fijado · 2 conectados en widget", "Primary pinned · 2 connected on widget")
                                pinnedAddress != null ->
                                    tr("Dispositivo fijado manualmente", "Manually pinned device")
                                connectedCount >= 2 ->
                                    tr("Mostrando 2 dispositivos conectados", "Showing 2 connected devices")
                                else ->
                                    tr("Mostrando dispositivo activo", "Showing active device")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.mutedText
                        )
                        if (pinnedAddress != null) {
                            TextButton(onClick = { onPinDevice(null) }) {
                                Text(tr("Usar automático", "Use auto"))
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((bluetoothState.devices.size * 116).coerceIn(140, 400).dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(bluetoothState.devices, key = { it.address }) { device ->
                            BluetoothDeviceRowCard(
                                device = device,
                                override = overrides[device.address],
                                isPinned = pinnedAddress == device.address,
                                isEditing = editingDeviceAddress == device.address,
                                onToggleEdit = {
                                    editingDeviceAddress = if (editingDeviceAddress == device.address) null else device.address
                                },
                                onTogglePin = {
                                    onPinDevice(if (pinnedAddress == device.address) null else device.address)
                                },
                                onSaveOverride = { customName, customKind ->
                                    onSaveOverride(device.address, customName, customKind)
                                    editingDeviceAddress = null
                                },
                                onResetOverride = {
                                    onResetOverride(device.address)
                                    editingDeviceAddress = null
                                }
                            )
                        }
                    }

                    Text(
                        text = tr(
                            "El tiempo restante es una estimación aproximada según el % de batería reportado y el tipo de dispositivo.",
                            "Remaining time is a rough estimate based on the reported battery % and device type."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText
                    )
                }
            }
        }
    }
}

@Composable
private fun BluetoothDeviceRowCard(
    device: BluetoothDeviceInfo,
    override: BluetoothDeviceOverrideEntity?,
    isPinned: Boolean,
    isEditing: Boolean,
    onToggleEdit: () -> Unit,
    onTogglePin: () -> Unit,
    onSaveOverride: (customName: String?, customKind: BluetoothDeviceKind?) -> Unit,
    onResetOverride: () -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    val effectiveKind = BluetoothDeviceKind.fromName(override?.customType) ?: device.detectedKind
    val displayName = override?.customName?.takeIf { it.isNotBlank() } ?: device.systemName
    val timeEst = if (device.isConnected) estimateBatteryTimeLabel(effectiveKind, device.batteryPercent) else null

    var nameInput by remember(device.address, override?.customName, isEditing) {
        mutableStateOf(override?.customName ?: device.systemName)
    }
    var selectedKind by remember(device.address, override?.customType, isEditing) {
        mutableStateOf(effectiveKind)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isPinned) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
        },
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isPinned) 1.dp else 0.75.dp,
                color = if (isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else ext.border,
                shape = RoundedCornerShape(18.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            if (device.isConnected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            else ext.elevatedSurface
                        )
                        .border(
                            0.75.dp,
                            if (device.isConnected) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else ext.border,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = effectiveKind.iconVector(),
                        contentDescription = effectiveKind.localizedLabel(),
                        tint = if (device.isConnected) MaterialTheme.colorScheme.primary else ext.mutedText,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val kindText = effectiveKind.localizedLabel()
                    val statusText = if (device.isConnected) tr("Conectado", "Connected") else tr("Sin conexión", "Disconnected")
                    val subtitle = buildString {
                        append(kindText)
                        append(" · ")
                        append(statusText)
                        if (device.isConnected && device.batteryPercent != null) {
                            append(" · ${device.batteryPercent}%")
                            if (timeEst != null) append(" ($timeEst)")
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (device.isConnected) MaterialTheme.colorScheme.primary else ext.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onTogglePin) {
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = if (isPinned) tr("Desfijar del widget", "Unpin from widget") else tr("Fijar en el widget", "Pin to widget"),
                        tint = if (isPinned) MaterialTheme.colorScheme.primary else ext.mutedText,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onToggleEdit) {
                    Icon(
                        imageVector = if (isEditing) Icons.Outlined.Close else Icons.Outlined.Edit,
                        contentDescription = tr("Editar nombre e icono", "Edit name & icon"),
                        tint = if (isEditing) MaterialTheme.colorScheme.primary else ext.mutedText,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = isEditing,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = ext.border.copy(alpha = 0.6f))
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text(tr("Nombre personalizado", "Custom name")) },
                        placeholder = { Text(device.systemName) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bt_device_name_input")
                    )

                    Text(
                        text = tr("Tipo de dispositivo", "Device type"),
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.mutedText
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BluetoothDeviceKind.entries.forEach { kind ->
                            FilterChip(
                                selected = selectedKind == kind,
                                onClick = { selectedKind = kind },
                                label = { Text(kind.localizedLabel()) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = kind.iconVector(),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("bt_kind_${kind.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (override != null) {
                            OutlinedButton(
                                onClick = onResetOverride,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(tr("Restaurar", "Reset"))
                            }
                        }
                        Button(
                            onClick = {
                                val customName = nameInput.trim().takeIf { it.isNotEmpty() && it != device.systemName }
                                val customKind = selectedKind.takeIf { it != device.detectedKind }
                                onSaveOverride(customName, customKind)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bt_save_override_button")
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(tr("Guardar", "Save"))
                        }
                    }
                }
            }
        }
    }
}
