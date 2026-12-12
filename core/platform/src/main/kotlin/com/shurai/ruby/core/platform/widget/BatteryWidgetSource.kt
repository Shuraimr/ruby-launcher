// Battery source: sticky ACTION_BATTERY_CHANGED + charge time estimate + optional Bluetooth battery via reflection.
// Listens ONLY while subscribed (WhileSubscribed(5000)).
//
// Pil kaynağı: yapışkan ACTION_BATTERY_CHANGED + şarj süresi tahmini + isteğe bağlı Bluetooth pili (yansımayla).
// Yalnız abonesi varken (WhileSubscribed(5000)) dinler.
package com.shurai.ruby.core.platform.widget

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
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
import kotlin.math.ceil

data class BluetoothDeviceBattery(
    val name: String,
    val level: Int,
)

data class BatterySnapshot(
    val phoneLevel: Int = 100,
    val isCharging: Boolean = false,
    val chargeRemainingMinutes: Int? = null,
    val bluetoothDevice: BluetoothDeviceBattery? = null,
)

class BatteryWidgetSource(private val context: Context) {
    private val batteryManager = context.getSystemService(BatteryManager::class.java)
    private val bluetoothManager = context.getSystemService(BluetoothManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshTriggers = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val state: StateFlow<BatterySnapshot> = callbackFlow {
        var lastBatteryIntent: Intent? = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        fun emitSnapshot() {
            trySend(readSnapshot(lastBatteryIntent))
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                    lastBatteryIntent = intent
                }
                emitSnapshot()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(ACTION_BT_BATTERY_LEVEL_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        emitSnapshot()

        val refreshJob = launch {
            refreshTriggers.collect { emitSnapshot() }
        }

        awaitClose {
            refreshJob.cancel()
            runCatching { context.unregisterReceiver(receiver) }
        }
    }.distinctUntilChanged()
        .flowOn(Dispatchers.IO)
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000L), BatterySnapshot())

    fun refresh() {
        refreshTriggers.tryEmit(Unit)
    }

    suspend fun openBatterySettings() = withContext(Dispatchers.IO) {
        val opened = runCatching {
            context.startActivity(
                Intent(Intent.ACTION_POWER_USAGE_SUMMARY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            true
        }.getOrDefault(false)
        if (!opened) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
        Unit
    }

    private fun readSnapshot(batteryIntent: Intent?): BatterySnapshot {
        val rawLevel = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val rawScale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val level = if (rawLevel >= 0 && rawScale > 0) {
            ((rawLevel * 100) / rawScale).coerceIn(0, 100)
        } else {
            runCatching { batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) }
                .getOrNull()?.takeIf { it in 0..100 } ?: 100
        }

        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val remainingMinutes = if (isCharging && level < 100) {
            val remainingMs = runCatching { batteryManager?.computeChargeTimeRemaining() ?: -1L }
                .getOrDefault(-1L)
            if (remainingMs > 0L) {
                ceil(remainingMs / 60_000.0).toInt().coerceAtLeast(1)
            } else {
                null
            }
        } else {
            null
        }

        val btBattery = readConnectedBluetoothBattery()
        return BatterySnapshot(
            phoneLevel = level,
            isCharging = isCharging,
            chargeRemainingMinutes = remainingMinutes,
            bluetoothDevice = btBattery,
        )
    }

    @SuppressLint("MissingPermission")
    private fun readConnectedBluetoothBattery(): BluetoothDeviceBattery? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }
        val adapter = runCatching { bluetoothManager?.adapter }.getOrNull() ?: return null
        if (!adapter.isEnabled) return null
        val bonded = runCatching { adapter.bondedDevices }.getOrNull() ?: return null

        // Hidden BluetoothDevice.isConnected() & getBatteryLevel() are tried via reflection;
        // if blocked on a device/ROM, we cleanly fall back to phone-only ring.
        // Gizli BluetoothDevice.isConnected() ve getBatteryLevel() yansımayla denenir;
        // cihaz/ROM engellerse sorunsuzca yalnız telefon halkasına düşeriz.
        for (device in bonded) {
            val connected = runCatching {
                BluetoothDevice::class.java.getMethod("isConnected").invoke(device) as? Boolean == true
            }.getOrDefault(false)
            if (!connected) continue
            val level = runCatching {
                BluetoothDevice::class.java.getMethod("getBatteryLevel").invoke(device) as? Int ?: -1
            }.getOrDefault(-1)
            if (level in 0..100) {
                val name = runCatching { device.name }.getOrNull()?.trim().orEmpty()
                return BluetoothDeviceBattery(
                    name = name.ifEmpty { "Bluetooth" },
                    level = level,
                )
            }
        }
        return null
    }

    private companion object {
        const val ACTION_BT_BATTERY_LEVEL_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
    }
}
