package com.compose.emobat.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService

/**
 * Đọc pin realtime: sticky broadcast ACTION_BATTERY_CHANGED + BatteryManager.
 * Không cần permission nào.
 *
 * @param refreshKey đổi giá trị để ép đọc lại (nút refresh trên header)
 */
@Composable
fun rememberBatteryStatus(refreshKey: Int = 0): BatteryStatus {
    val context = androidx.compose.ui.platform.LocalContext.current
    var status by remember { mutableStateOf(BatteryStatus()) }

    DisposableEffect(context, refreshKey) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                status = context.readBatteryStatus(intent).also(BatteryHistory::record)
            }
        }
        // ACTION_BATTERY_CHANGED là sticky: đăng ký xong nhận ngay giá trị hiện tại.
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose { context.unregisterReceiver(receiver) }
    }

    return status
}

/** Đọc 1 lần, không cần Compose. [intent] null thì tự lấy sticky broadcast. */
fun Context.readBatteryStatus(intent: Intent? = null): BatteryStatus {
    val batteryIntent = intent
        ?: registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        ?: return BatteryStatus()

    val level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    val percent = if (level >= 0 && scale > 0) level * 100 / scale else 0

    val manager = getSystemService<BatteryManager>()
    val chargeCounterUah = manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
    val currentNowUa = manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)

    val chargeCounterMah = chargeCounterUah
        ?.takeIf { it != Int.MIN_VALUE && it > 0 }
        ?.let { it / 1000 }

    val designCapacity = designCapacityMah()
        ?: chargeCounterMah?.takeIf { percent > 0 }?.let { it * 100 / percent }

    val timeToFull = manager
        ?.takeIf { Build.VERSION.SDK_INT >= Build.VERSION_CODES.P }
        ?.computeChargeTimeRemaining()
        ?.takeIf { it > 0 }
        ?.let { (it / 60_000L).toInt() }
        ?: BatteryHistory.estimateMinutesToFull(percent)

    return BatteryStatus(
        percent = percent,
        state = ChargingState.of(batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)),
        plug = PlugType.of(batteryIntent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)),
        health = BatteryHealth.of(batteryIntent.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)),
        temperatureC = batteryIntent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f,
        voltageV = batteryIntent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) / 1000f,
        technology = batteryIntent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY).orEmpty(),
        designCapacityMah = designCapacity,
        chargeCounterMah = chargeCounterMah,
        currentNowMa = currentNowUa
            ?.takeIf { it != Int.MIN_VALUE }
            ?.let { it / 1000 },
        timeToFullMinutes = timeToFull,
    )
}

/**
 * Dung lượng thiết kế (mAh) — framework không mở API công khai, phải soi
 * com.android.internal.os.PowerProfile. Máy nào chặn thì trả null, caller tự fallback.
 */
private fun Context.designCapacityMah(): Int? = runCatching {
    val powerProfileClass = Class.forName("com.android.internal.os.PowerProfile")
    val profile = powerProfileClass
        .getConstructor(Context::class.java)
        .newInstance(this)
    val capacity = powerProfileClass
        .getMethod("getBatteryCapacity")
        .invoke(profile) as Double
    capacity.takeIf { it > 0 }?.toInt()
}.getOrNull()
