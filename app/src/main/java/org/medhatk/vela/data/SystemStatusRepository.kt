package org.medhatk.vela.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.DateFormat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SystemStatusSnapshot(
    val clockText: String = "",
    val batteryPercent: Int = -1,
    val isCharging: Boolean = false,
)

class SystemStatusRepository(
    context: Context,
) {
    private val appContext = context.applicationContext

    fun observeStatus(): Flow<SystemStatusSnapshot> = callbackFlow {
        fun emitCurrent(batteryIntent: Intent? = null) {
            val intent = batteryIntent ?: appContext.registerReceiver(
                null,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            )
            trySend(readSnapshot(intent))
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val batteryIntent = if (intent?.action == Intent.ACTION_BATTERY_CHANGED) intent else null
                emitCurrent(batteryIntent)
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        appContext.registerReceiver(receiver, filter)
        emitCurrent()

        awaitClose {
            appContext.unregisterReceiver(receiver)
        }
    }.distinctUntilChanged()

    private fun readSnapshot(batteryIntent: Intent?): SystemStatusSnapshot {
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percent = if (level >= 0 && scale > 0) ((level * 100) / scale).coerceIn(0, 100) else -1
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        return SystemStatusSnapshot(
            clockText = formatClock(),
            batteryPercent = percent,
            isCharging = charging,
        )
    }

    private fun formatClock(): String {
        val pattern = if (DateFormat.is24HourFormat(appContext)) "HH:mm" else "h:mm a"
        return SimpleDateFormat(pattern, Locale.getDefault()).format(Date())
    }
}
