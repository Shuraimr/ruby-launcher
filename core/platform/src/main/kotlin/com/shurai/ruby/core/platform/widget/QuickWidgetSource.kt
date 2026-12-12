// Quick controls source (4x1): Flashlight, Wi-Fi status/panel, Bluetooth status/settings, Do Not Disturb.
// Registers torch, network and system callbacks ONLY while subscribed (WhileSubscribed(5000)).
//
// Hızlı denetim kaynağı (4x1): Fener, Wi-Fi durum/panel, Bluetooth durum/ayar, Rahatsız etme.
// Fener, ağ ve sistem geri çağrılarını YALNIZ abonesi varken (WhileSubscribed(5000)) kaydeder.
package com.shurai.ruby.core.platform.widget

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class QuickSnapshot(
    val torchAvailable: Boolean = false,
    val torchOn: Boolean = false,
    val wifiEnabled: Boolean = false,
    val wifiConnected: Boolean = false,
    val wifiSsid: String? = null,
    val bluetoothEnabled: Boolean = false,
    val bluetoothDeviceName: String? = null,
    val dndPolicyGranted: Boolean = false,
    val dndOn: Boolean = false,
)

class QuickWidgetSource(private val context: Context) {
    private val cameraManager = context.getSystemService(CameraManager::class.java)
    private val wifiManager = context.applicationContext.getSystemService(WifiManager::class.java)
    private val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
    private val bluetoothManager = context.getSystemService(BluetoothManager::class.java)
    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshTriggers = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    @Volatile
    private var torchCameraId: String? = null

    @Volatile
    private var lastTorchOn: Boolean = false

    val state: StateFlow<QuickSnapshot> = callbackFlow {
        val mainHandler = Handler(Looper.getMainLooper())
        val camId = findFlashCameraId()
        torchCameraId = camId
        var torchOn = lastTorchOn
        var activeWifiSsid: String? = null
        var wifiConnected = isWifiTransportActive()

        fun emitSnapshot() {
            trySend(
                readSnapshot(
                    torchAvailable = camId != null,
                    torchOn = torchOn,
                    wifiConnected = wifiConnected,
                    wifiSsid = activeWifiSsid,
                ),
            )
        }

        val torchCallback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId == camId) {
                    torchOn = enabled
                    lastTorchOn = enabled
                    emitSnapshot()
                }
            }

            override fun onTorchModeUnavailable(cameraId: String) {
                if (cameraId == camId) {
                    torchOn = false
                    lastTorchOn = false
                    emitSnapshot()
                }
            }
        }
        if (camId != null) {
            runCatching { cameraManager?.registerTorchCallback(torchCallback, mainHandler) }
        }

        val networkCallback = object : ConnectivityManager.NetworkCallback(FLAG_INCLUDE_LOCATION_INFO) {
            override fun onAvailable(network: Network) {
                wifiConnected = true
                emitSnapshot()
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                wifiConnected = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                val info = caps.transportInfo as? WifiInfo
                activeWifiSsid = cleanSsid(info?.ssid)
                emitSnapshot()
            }

            override fun onLost(network: Network) {
                wifiConnected = isWifiTransportActive()
                if (!wifiConnected) activeWifiSsid = null
                emitSnapshot()
            }
        }
        val wifiRequest = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()
        val networkRegistered = runCatching {
            connectivityManager?.registerNetworkCallback(wifiRequest, networkCallback)
            true
        }.getOrDefault(false)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                wifiConnected = isWifiTransportActive()
                if (!wifiConnected) activeWifiSsid = null
                emitSnapshot()
            }
        }
        val filter = IntentFilter().apply {
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction(NotificationManager.ACTION_NOTIFICATION_POLICY_ACCESS_GRANTED_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        emitSnapshot()

        val refreshJob = launch {
            refreshTriggers.collect {
                wifiConnected = isWifiTransportActive()
                emitSnapshot()
            }
        }

        awaitClose {
            refreshJob.cancel()
            if (camId != null) {
                runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
            }
            if (networkRegistered) {
                runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
            }
            runCatching { context.unregisterReceiver(receiver) }
        }
    }.distinctUntilChanged()
        .flowOn(Dispatchers.IO)
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000L), QuickSnapshot())

    fun refresh() {
        refreshTriggers.tryEmit(Unit)
    }

    suspend fun toggleTorch() = withContext(Dispatchers.IO) {
        val id = torchCameraId ?: findFlashCameraId()?.also { torchCameraId = it } ?: return@withContext
        val target = !lastTorchOn
        runCatching {
            cameraManager?.setTorchMode(id, target)
            lastTorchOn = target
        }
        Unit
    }

    @Suppress("DEPRECATION")
    suspend fun openWifiPanel() = withContext(Dispatchers.IO) {
        val opened = runCatching {
            context.startActivity(Intent(Settings.Panel.ACTION_WIFI).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
        if (!opened) {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
        Unit
    }

    suspend fun openBluetoothSettings() = withContext(Dispatchers.IO) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
        Unit
    }

    suspend fun toggleDnd() = withContext(Dispatchers.IO) {
        val nm = notificationManager ?: return@withContext
        if (!nm.isNotificationPolicyAccessGranted) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            return@withContext
        }
        runCatching {
            val currentlyOn = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
            val nextFilter = if (currentlyOn) {
                NotificationManager.INTERRUPTION_FILTER_ALL
            } else {
                NotificationManager.INTERRUPTION_FILTER_PRIORITY
            }
            nm.setInterruptionFilter(nextFilter)
        }
        refresh()
    }

    private fun readSnapshot(
        torchAvailable: Boolean,
        torchOn: Boolean,
        wifiConnected: Boolean,
        wifiSsid: String?,
    ): QuickSnapshot {
        val wifiEnabled = runCatching { wifiManager?.isWifiEnabled == true }.getOrDefault(false)
        val btAdapter = runCatching { bluetoothManager?.adapter }.getOrNull()
        val btEnabled = runCatching { btAdapter?.isEnabled == true }.getOrDefault(false)
        val btDevice = if (btEnabled) readConnectedBtName(btAdapter) else null
        val dndGranted = runCatching { notificationManager?.isNotificationPolicyAccessGranted == true }
            .getOrDefault(false)
        val dndOn = if (dndGranted) {
            runCatching {
                notificationManager?.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
            }.getOrDefault(false)
        } else {
            false
        }
        return QuickSnapshot(
            torchAvailable = torchAvailable,
            torchOn = torchOn,
            wifiEnabled = wifiEnabled,
            wifiConnected = wifiConnected,
            wifiSsid = wifiSsid,
            bluetoothEnabled = btEnabled,
            bluetoothDeviceName = btDevice,
            dndPolicyGranted = dndGranted,
            dndOn = dndOn,
        )
    }

    private fun findFlashCameraId(): String? = runCatching {
        val manager = cameraManager ?: return@runCatching null
        var fallback: String? = null
        for (id in manager.cameraIdList) {
            val chars = manager.getCameraCharacteristics(id)
            val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            if (!hasFlash) continue
            val facing = chars.get(CameraCharacteristics.LENS_FACING)
            if (facing == CameraCharacteristics.LENS_FACING_BACK) return@runCatching id
            if (fallback == null) fallback = id
        }
        fallback
    }.getOrNull()

    private fun isWifiTransportActive(): Boolean = runCatching {
        val cm = connectivityManager ?: return@runCatching false
        val active = cm.activeNetwork ?: return@runCatching false
        val caps = cm.getNetworkCapabilities(active) ?: return@runCatching false
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }.getOrDefault(false)

    private fun cleanSsid(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim().removeSurrounding("\"")
        if (trimmed.isEmpty() || trimmed.equals("<unknown ssid>", ignoreCase = true)) return null
        return trimmed
    }

    @SuppressLint("MissingPermission")
    private fun readConnectedBtName(adapter: BluetoothAdapter?): String? {
        if (adapter == null) return null
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }
        val bonded = runCatching { adapter.bondedDevices }.getOrNull() ?: return null
        for (device in bonded) {
            val connected = runCatching {
                BluetoothDevice::class.java.getMethod("isConnected").invoke(device) as? Boolean == true
            }.getOrDefault(false)
            if (connected) {
                val name = runCatching { device.name }.getOrNull()?.trim().orEmpty()
                if (name.isNotEmpty()) return name
            }
        }
        return null
    }
}
