// Internal storage widget source backed by android.os.StatFs (zero permissions required).
// android.os.StatFs destekli dahili depolama widget kaynağı (hiç izin gerekmez).
package com.shurai.ruby.core.platform.widget

import android.content.Context
import android.content.Intent
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class StorageSnapshot(
    val usedBytes: Long = 0L,
    val totalBytes: Long = 0L,
) {
    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
}

class StorageWidgetSource(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshTriggers = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val state: StateFlow<StorageSnapshot> = callbackFlow {
        trySend(readSnapshot())
        val job = launch {
            refreshTriggers.collect {
                trySend(readSnapshot())
            }
        }
        awaitClose { job.cancel() }
    }.flowOn(Dispatchers.IO)
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000L), StorageSnapshot())

    fun refresh() {
        refreshTriggers.tryEmit(Unit)
    }

    suspend fun openStorageSettings() = withContext(Dispatchers.IO) {
        runCatching {
            val intent = Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
        Unit
    }

    private fun readSnapshot(): StorageSnapshot = runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes.coerceAtLeast(0L)
        val avail = stat.availableBytes.coerceIn(0L, total)
        StorageSnapshot(usedBytes = (total - avail).coerceAtLeast(0L), totalBytes = total)
    }.getOrDefault(StorageSnapshot())
}
