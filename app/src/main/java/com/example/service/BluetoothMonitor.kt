package com.example.service

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

enum class BluetoothDeviceKind(val typicalHours: Float) {
    EARBUDS(6f),
    HEADPHONES(28f),
    SPEAKER(12f),
    MOUSE(70f),
    KEYBOARD(90f),
    JOYSTICK(18f),
    WATCH(42f);

    companion object {
        fun fromName(name: String?): BluetoothDeviceKind? =
            entries.firstOrNull { it.name == name }
    }
}

fun estimateBatteryTimeLabel(kind: BluetoothDeviceKind, batteryPercent: Int?): String? {
    if (batteryPercent == null || batteryPercent !in 0..100) return null
    val totalMinutes = (kind.typicalHours * 60f * (batteryPercent / 100f)).toInt().coerceAtLeast(0)
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        totalMinutes <= 0 -> "<5m est."
        hours >= 24 -> "~${hours}h est."
        hours >= 1 && minutes >= 10 -> "~${hours}h ${minutes}m est."
        hours >= 1 -> "~${hours}h est."
        else -> "~${minutes}m est."
    }
}

data class BluetoothDeviceInfo(
    val address: String,
    val systemName: String,
    val isConnected: Boolean,
    val batteryPercent: Int?,
    val detectedKind: BluetoothDeviceKind
)

data class BluetoothHubState(
    val hasPermission: Boolean = false,
    val isBluetoothEnabled: Boolean = false,
    val devices: List<BluetoothDeviceInfo> = emptyList()
)

class BluetoothMonitor(private val context: Context) {

    private val _state = MutableStateFlow(BluetoothHubState())
    val state: StateFlow<BluetoothHubState> = _state.asStateFlow()

    private val batteryCache = ConcurrentHashMap<String, Int>()
    private val batteryLastQueriedAt = ConcurrentHashMap<String, Long>()
    private val aclConnectedAddresses = ConcurrentHashMap.newKeySet<String>()
    private var attached = false
    private var receiverRegistered = false
    private var headsetProxy: BluetoothProfile? = null
    private var a2dpProxy: BluetoothProfile? = null
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshRunning = AtomicBoolean(false)
    private val refreshPending = AtomicBoolean(false)

    private val bluetoothManager: BluetoothManager?
        get() = runCatching { context.getSystemService(BluetoothManager::class.java) }.getOrNull()

    private val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
            when (profile) {
                BluetoothProfile.HEADSET -> headsetProxy = proxy
                BluetoothProfile.A2DP -> a2dpProxy = proxy
            }
            refresh()
        }

        override fun onServiceDisconnected(profile: Int) {
            when (profile) {
                BluetoothProfile.HEADSET -> headsetProxy = null
                BluetoothProfile.A2DP -> a2dpProxy = null
            }
            refresh()
        }
    }

    private val btReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
            }
            when (action) {
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    device?.address?.let { addr ->
                        aclConnectedAddresses.add(addr)
                        // Force fresh battery query on first connect / reconnect
                        batteryLastQueriedAt.remove(addr)
                    }
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    device?.address?.let { addr ->
                        aclConnectedAddresses.remove(addr)
                        batteryLastQueriedAt.remove(addr)
                    }
                }
                ACTION_BATTERY_LEVEL_CHANGED -> {
                    val lvl = intent.getIntExtra(EXTRA_BATTERY_LEVEL, -1)
                    val addr = device?.address
                    if (addr != null) {
                        if (lvl in 0..100) {
                            batteryCache[addr] = lvl
                        } else {
                            batteryCache.remove(addr)
                        }
                    }
                }
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val st = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    if (st == BluetoothAdapter.STATE_OFF || st == BluetoothAdapter.STATE_TURNING_OFF) {
                        aclConnectedAddresses.clear()
                    }
                }
                BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED,
                BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED,
                BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED -> {
                    val newState = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, -1)
                    if (newState == BluetoothProfile.STATE_CONNECTED) {
                        device?.address?.let { batteryLastQueriedAt.remove(it) }
                    }
                }
            }
            refresh()
        }
    }

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun attach() {
        if (!attached) {
            attached = true
            registerReceiversIfNeeded()
        }
        bindProfilesIfAllowed()
        refresh()
    }

    fun detach() {
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(btReceiver) }
            receiverRegistered = false
        }
        val adapter = bluetoothAdapter
        if (adapter != null) {
            headsetProxy?.let { runCatching { adapter.closeProfileProxy(BluetoothProfile.HEADSET, it) } }
            a2dpProxy?.let { runCatching { adapter.closeProfileProxy(BluetoothProfile.A2DP, it) } }
        }
        headsetProxy = null
        a2dpProxy = null
        attached = false
    }

    private fun registerReceiversIfNeeded() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(ACTION_BATTERY_LEVEL_CHANGED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
        }
        runCatching {
            ContextCompat.registerReceiver(
                context,
                btReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            receiverRegistered = true
        }
    }

    private fun bindProfilesIfAllowed() {
        if (!hasConnectPermission()) return
        val adapter = bluetoothAdapter ?: return
        if (headsetProxy == null) {
            runCatching { adapter.getProfileProxy(context, profileListener, BluetoothProfile.HEADSET) }
        }
        if (a2dpProxy == null) {
            runCatching { adapter.getProfileProxy(context, profileListener, BluetoothProfile.A2DP) }
        }
    }

    fun refresh(forceBatteryPoll: Boolean = false) {
        if (!refreshRunning.compareAndSet(false, true)) {
            if (forceBatteryPoll) refreshPending.set(true)
            refreshPending.set(true)
            return
        }
        ioScope.launch {
            var pollBattery = forceBatteryPoll
            try {
                while (true) {
                    refreshInternal(pollBattery)
                    if (refreshPending.compareAndSet(true, false)) {
                        pollBattery = false
                    } else {
                        break
                    }
                }
            } finally {
                refreshRunning.set(false)
                if (refreshPending.compareAndSet(true, false)) {
                    refresh(false)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun refreshInternal(forceBatteryPoll: Boolean) {
        val granted = hasConnectPermission()
        val adapter = bluetoothAdapter
        if (!granted) {
            _state.value = BluetoothHubState(
                hasPermission = false,
                isBluetoothEnabled = runCatching { adapter?.isEnabled == true }.getOrDefault(false),
                devices = emptyList()
            )
            return
        }
        bindProfilesIfAllowed()
        val btEnabled = runCatching { adapter?.isEnabled == true }.getOrDefault(false)
        if (adapter == null || !btEnabled) {
            _state.value = BluetoothHubState(
                hasPermission = true,
                isBluetoothEnabled = false,
                devices = emptyList()
            )
            return
        }

        val activeAddresses = mutableSetOf<String>()
        val discoveredDevices = LinkedHashMap<String, BluetoothDevice>()

        fun collectProfileDevices(proxy: BluetoothProfile?) {
            val devs = runCatching { proxy?.connectedDevices }.getOrNull().orEmpty()
            devs.forEach { d ->
                activeAddresses.add(d.address)
                discoveredDevices[d.address] = d
            }
        }
        collectProfileDevices(headsetProxy)
        collectProfileDevices(a2dpProxy)

        runCatching {
            val mgr = bluetoothManager
            if (mgr != null) {
                listOf(BluetoothProfile.GATT, BluetoothProfile.GATT_SERVER).forEach { p ->
                    runCatching {
                        mgr.getConnectedDevices(p).forEach { d ->
                            activeAddresses.add(d.address)
                            discoveredDevices[d.address] = d
                        }
                    }
                }
            }
        }

        val activeAudioNames = queryActiveBluetoothAudioNames()

        val bonded = runCatching { adapter.bondedDevices }.getOrNull().orEmpty()
        bonded.forEach { d ->
            discoveredDevices.putIfAbsent(d.address, d)
        }

        val list = discoveredDevices.values.map { device ->
            val addr = device.address
            val sysName = resolveSystemName(device)
            val isRefConnected = queryReflectionConnected(device)
            val audioNameMatch = activeAudioNames.any { it.equals(sysName, ignoreCase = true) }
            val connected = addr in activeAddresses ||
                addr in aclConnectedAddresses ||
                isRefConnected ||
                audioNameMatch

            val now = System.currentTimeMillis()
            val lastPoll = batteryLastQueriedAt[addr] ?: 0L
            val shouldPollBattery = connected && (
                forceBatteryPoll ||
                    lastPoll == 0L ||
                    (now - lastPoll) >= BATTERY_POLL_INTERVAL_MS
                )
            val rawBattery = if (shouldPollBattery) {
                batteryLastQueriedAt[addr] = now
                queryBatteryLevel(device) ?: batteryCache[addr]
            } else {
                batteryCache[addr]
            }
            if (rawBattery != null && rawBattery in 0..100) {
                batteryCache[addr] = rawBattery
            }
            val effectiveBattery = if (connected) rawBattery else null

            BluetoothDeviceInfo(
                address = addr,
                systemName = sysName,
                isConnected = connected,
                batteryPercent = effectiveBattery,
                detectedKind = inferDeviceKind(sysName, runCatching { device.bluetoothClass }.getOrNull())
            )
        }.sortedWith(
            compareByDescending<BluetoothDeviceInfo> { it.isConnected }
                .thenByDescending { it.batteryPercent != null }
                .thenBy { it.systemName.lowercase() }
        )

        _state.value = BluetoothHubState(
            hasPermission = true,
            isBluetoothEnabled = true,
            devices = list
        )
    }

    @SuppressLint("MissingPermission")
    fun trySetSystemAlias(address: String, alias: String): Boolean {
        if (!hasConnectPermission()) return false
        val clean = alias.trim()
        if (clean.isEmpty()) return false
        val dev = runCatching {
            bluetoothAdapter?.bondedDevices?.firstOrNull { it.address == address }
        }.getOrNull() ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                dev.setAlias(clean) == BluetoothStatusCodesSuccess
            }.getOrDefault(false)
        } else {
            false
        }
    }

    fun openBluetoothSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    @SuppressLint("MissingPermission")
    private fun resolveSystemName(device: BluetoothDevice): String {
        val alias = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { device.alias }.getOrNull()
        } else null
        val name = runCatching { device.name }.getOrNull()
        return alias?.takeIf { it.isNotBlank() }
            ?: name?.takeIf { it.isNotBlank() }
            ?: "Dispositivo Bluetooth"
    }

    private fun queryReflectionConnected(device: BluetoothDevice): Boolean {
        return runCatching {
            val m = BluetoothDevice::class.java.getMethod("isConnected")
            (m.invoke(device) as? Boolean) == true
        }.getOrDefault(false)
    }

    private fun queryBatteryLevel(device: BluetoothDevice): Int? {
        return runCatching {
            val m = BluetoothDevice::class.java.getMethod("getBatteryLevel")
            val v = (m.invoke(device) as? Int) ?: -1
            if (v in 0..100) v else null
        }.getOrNull()
    }

    private fun queryActiveBluetoothAudioNames(): Set<String> {
        val am = runCatching { context.getSystemService(AudioManager::class.java) }.getOrNull()
            ?: return emptySet()
        return runCatching {
            am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                .filter { info ->
                    info.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                        info.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                            (info.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                                info.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))
                }
                .mapNotNull { it.productName?.toString()?.trim()?.takeIf { n -> n.isNotEmpty() } }
                .toSet()
        }.getOrDefault(emptySet())
    }

    private fun inferDeviceKind(name: String, btClass: BluetoothClass?): BluetoothDeviceKind {
        val lower = name.lowercase()
        when {
            lower.contains("watch") || lower.contains("wear") || lower.contains("garmin") ||
                lower.contains("fitbit") || lower.contains("amazfit") || lower.contains("ticwatch") ||
                lower.contains("bip") || lower.contains("reloj") || lower.contains("mi band") ||
                lower.contains("smart band") ->
                return BluetoothDeviceKind.WATCH
            lower.contains("joystick") || lower.contains("gamepad") || lower.contains("controller") ||
                lower.contains("xbox") || lower.contains("dualsense") || lower.contains("dualshock") ||
                lower.contains("joy-con") || lower.contains("8bitdo") || lower.contains("mando") ||
                lower.contains("pro control") ->
                return BluetoothDeviceKind.JOYSTICK
            lower.contains("mouse") || lower.contains("mx master") || lower.contains("ratón") ->
                return BluetoothDeviceKind.MOUSE
            lower.contains("keyboard") || lower.contains("teclado") || lower.contains("keychron") || lower.contains("k380") ->
                return BluetoothDeviceKind.KEYBOARD
            lower.contains("speaker") || lower.contains("jbl") || lower.contains("soundbar") ||
                lower.contains("bose sound") || lower.contains("marshall") || lower.contains("altavoz") ||
                lower.contains("boom") ->
                return BluetoothDeviceKind.SPEAKER
            lower.contains("buds") || lower.contains("airpods") || lower.contains("ear") ||
                lower.contains("pods") || lower.contains("tws") || lower.contains("freebuds") ->
                return BluetoothDeviceKind.EARBUDS
            lower.contains("headphone") || lower.contains("wh-") || lower.contains("diadema") ||
                lower.contains("quietcomfort") || lower.contains("studio") || lower.contains("cascos") ->
                return BluetoothDeviceKind.HEADPHONES
        }

        val devClass = btClass?.deviceClass
        val majorClass = btClass?.majorDeviceClass
        return when {
            majorClass == BluetoothClass.Device.Major.WEARABLE ||
                devClass == BluetoothClass.Device.WEARABLE_WRIST_WATCH -> BluetoothDeviceKind.WATCH
            devClass == 0x0508 /* PERIPHERAL_GAMEPAD */ ||
                devClass == 0x0504 /* PERIPHERAL_JOYSTICK */ -> BluetoothDeviceKind.JOYSTICK
            devClass == BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER ||
                devClass == BluetoothClass.Device.AUDIO_VIDEO_HIFI_AUDIO -> BluetoothDeviceKind.SPEAKER
            devClass == BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES -> BluetoothDeviceKind.HEADPHONES
            devClass == BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET ||
                devClass == BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE -> BluetoothDeviceKind.EARBUDS
            devClass == 0x0580 /* PERIPHERAL_POINTING */ -> BluetoothDeviceKind.MOUSE
            devClass == 0x0540 /* PERIPHERAL_KEYBOARD */ ||
                devClass == 0x05C0 /* COMBO */ -> BluetoothDeviceKind.KEYBOARD
            majorClass == BluetoothClass.Device.Major.PERIPHERAL -> BluetoothDeviceKind.MOUSE
            else -> BluetoothDeviceKind.EARBUDS
        }
    }

    companion object {
        const val BATTERY_POLL_INTERVAL_MS = 3_600_000L // 1 hour
        private const val ACTION_BATTERY_LEVEL_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        private const val EXTRA_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"
        private const val BluetoothStatusCodesSuccess = 0
    }
}
