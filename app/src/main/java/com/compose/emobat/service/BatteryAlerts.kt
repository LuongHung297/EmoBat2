package com.compose.emobat.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.getSystemService
import com.compose.emobat.MainActivity
import com.compose.emobat.R
import com.compose.emobat.data.BatteryStatus
import com.compose.emobat.data.OverlayPreferences

/**
 * Cảnh báo pin: sạc đầy, quá nóng, sắp hết pin.
 *
 * ACTION_BATTERY_CHANGED bắn liên tục, nên mọi cảnh báo đều là **edge-trigger**: chỉ
 * kêu đúng lúc vượt ngưỡng, và phải tụt qua ngưỡng nhả (hysteresis) mới được kêu lại.
 * Không có phần này thì máy nóng 40.1°C sẽ spam noti vài giây một lần.
 */
class BatteryAlerts(private val context: Context) {

    private var fullFired = false
    private var heatFired = false
    private var lowFired = false

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.alert_channel_name),
            // Khác channel của service (LOW, im lặng): cảnh báo phải kêu và hiện heads-up.
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.alert_channel_desc)
            enableVibration(true)
        }
        context.getSystemService<NotificationManager>()?.createNotificationChannel(channel)
    }

    fun onStatus(status: BatteryStatus, prefs: OverlayPreferences) {
        checkFullCharge(status, prefs.fullChargeAlarm)
        checkOverheat(status, prefs.overheatAlert)
        checkLowBattery(status, prefs.lowBatteryAlert)
    }

    private fun checkFullCharge(status: BatteryStatus, enabled: Boolean) {
        val atFull = status.isCharging && status.percent >= FULL_PERCENT
        if (atFull && !fullFired) {
            fullFired = true
            if (enabled) {
                notify(
                    id = ID_FULL,
                    title = context.getString(R.string.alert_full_title),
                    text = context.getString(R.string.alert_full_text),
                )
            }
        } else if (!status.isCharging || status.percent < FULL_RESET_PERCENT) {
            fullFired = false
        }
    }

    private fun checkOverheat(status: BatteryStatus, enabled: Boolean) {
        val hot = status.temperatureC >= BatteryStatus.HOT_TEMPERATURE_C
        if (hot && !heatFired) {
            heatFired = true
            if (enabled) {
                notify(
                    id = ID_HEAT,
                    title = context.getString(R.string.alert_heat_title),
                    text = context.getString(
                        R.string.alert_heat_text,
                        status.temperatureC.toInt(),
                    ),
                )
            }
        } else if (status.temperatureC <= HEAT_RESET_C) {
            heatFired = false
        }
    }

    private fun checkLowBattery(status: BatteryStatus, enabled: Boolean) {
        val low = !status.isCharging && status.percent in 1..LOW_PERCENT
        if (low && !lowFired) {
            lowFired = true
            if (enabled) {
                notify(
                    id = ID_LOW,
                    title = context.getString(R.string.alert_low_title),
                    text = context.getString(R.string.alert_low_text, status.percent),
                )
            }
        } else if (status.isCharging || status.percent > LOW_RESET_PERCENT) {
            lowFired = false
        }
    }

    @android.annotation.SuppressLint("MissingPermission")
    private fun notify(id: Int, title: String, text: String) {
        // Android 13+ chưa cấp POST_NOTIFICATIONS thì notify() bị nuốt im lặng.
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

        val openApp = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_nav_bat)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(id, notification)
        }
    }

    private companion object {
        const val CHANNEL_ID = "emobat_alerts"

        const val ID_FULL = 43
        const val ID_HEAT = 44
        const val ID_LOW = 45

        const val FULL_PERCENT = 100

        /** Ngưỡng nhả — phải tụt xuống dưới mức này mới được kêu lại. */
        const val FULL_RESET_PERCENT = 95
        const val HEAT_RESET_C = 37f
        const val LOW_PERCENT = 15
        const val LOW_RESET_PERCENT = 20
    }
}
