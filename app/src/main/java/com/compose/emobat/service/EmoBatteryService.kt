package com.compose.emobat.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import com.compose.emobat.MainActivity
import com.compose.emobat.R
import com.compose.emobat.data.BatteryHistory
import com.compose.emobat.data.BatteryStatus
import com.compose.emobat.data.OverlayPreferences
import com.compose.emobat.data.PlugType
import com.compose.emobat.data.readBatteryStatus
import com.compose.emobat.ui.charging.ChargingShowActivity
import com.compose.emobat.widget.BatteryWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Foreground service nền của app:
 * - nghe ACTION_BATTERY_CHANGED (nguồn duy nhất cho dashboard, widget và cảnh báo)
 * - ghi lịch sử xuống đĩa để chart TODAY không phụ thuộc app còn mở hay không
 * - mở màn hình sạc khi cắm điện
 *
 * Thanh status bar **không** nằm ở đây: nó cần cửa sổ TYPE_ACCESSIBILITY_OVERLAY nên do
 * [StatusBarAccessibilityService] dựng. Service này dừng khi không còn tính năng nền nào bật.
 */
class EmoBatteryService : android.app.Service() {

    private lateinit var prefs: OverlayPreferences
    private lateinit var alerts: BatteryAlerts
    private var lastStatus: BatteryStatus = BatteryStatus()

    /**
     * Lần nhận broadcast đầu tiên chỉ để lấy mốc: ACTION_BATTERY_CHANGED là sticky nên
     * đăng ký xong là có ngay giá trị hiện tại. Không có mốc thì bật service lúc đang
     * cắm sạc sẽ bị hiểu nhầm là "vừa cắm" và mở show ngay.
     */
    private var hasBaseline = false

    /** onStartCommand chạy lại mỗi lần startForegroundService, đăng ký 2 lần là rò receiver. */
    private var receiverRegistered = false

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val status = applicationContext.readBatteryStatus(intent)
            val justPlugged = hasBaseline &&
                lastStatus.plug == PlugType.None &&
                status.plug != PlugType.None
            hasBaseline = true
            lastStatus = status

            BatteryHistory.record(status)
            updateNotification(status)
            alerts.onStatus(status, prefs)
            // Hệ thống chỉ đánh thức widget ~15 phút/lần; service đang chạy thì đẩy ngay.
            BatteryWidgetProvider.updateAll(applicationContext, status)
            if (justPlugged) launchChargingShow()
        }
    }

    // Thanh status bar do StatusBarAccessibilityService vẽ; ở đây chỉ cần biết khi nào
    // không còn tính năng nền nào bật để tự tắt.
    private val prefsListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            if (!prefs.serviceWanted) stopSelf()
        }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prefs = OverlayPreferences.get(this)
        prefs.registerListener(prefsListener)
        alerts = BatteryAlerts(this)
        createNotificationChannel()
        alerts.ensureChannel()
        // Đụng DB -> chạy ngoài main thread; record() trước khi nạp xong thì bị bỏ qua,
        // không sao vì broadcast pin bắn lại liên tục.
        serviceScope.launch { BatteryHistory.attach(applicationContext) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Nút "Tắt màn sạc" trên notification — đường tắt duy nhất sau khi đã apply.
        if (intent?.action == ACTION_DISABLE_SHOW) {
            prefs.chargingShowEnabled = false
        }

        if (!prefs.serviceWanted) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundCompat(buildNotification(lastStatus))
        if (!receiverRegistered) {
            ContextCompat.registerReceiver(
                this,
                batteryReceiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            receiverRegistered = true
        }
        return START_STICKY
    }

    override fun onDestroy() {
        if (receiverRegistered) {
            runCatching { unregisterReceiver(batteryReceiver) }
            receiverRegistered = false
        }
        prefs.unregisterListener(prefsListener)
        serviceScope.cancel()
        super.onDestroy()
    }

    // ---- Màn hình sạc ----

    /**
     * Mở [ChargingShowActivity] ngay khi cắm sạc.
     *
     * Start activity từ nền chỉ chạy được nhờ quyền vẽ đè. Một số ROM (Xiaomi, Oppo,
     * Vivo, Realme) còn có quyền riêng "hiện cửa sổ pop-up khi chạy nền" phải bật tay,
     * chưa bật thì lệnh này bị nuốt im lặng — nên không coi lỗi ở đây là nghiêm trọng.
     */
    private fun launchChargingShow() {
        if (!prefs.chargingShowEnabled) return
        if (prefs.activeShow == null) return
        if (!canDrawOverlay(this)) return
        runCatching { ChargingShowActivity.launch(this) }
    }

    // ---- Notification ----

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.service_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply { description = getString(R.string.service_channel_desc) }
        getSystemService<NotificationManager>()?.createNotificationChannel(channel)
    }

    private fun buildNotification(status: BatteryStatus): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val title = if (prefs.enabled) {
            R.string.service_notification_title
        } else {
            R.string.service_notification_title_show
        }
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_nav_bat)
            .setContentTitle(getString(title))
            .setContentText(
                getString(
                    R.string.service_notification_text,
                    status.percent,
                    getString(status.state.label),
                ),
            )
            .setContentIntent(openApp)
            .setOngoing(true)
            .setSilent(true)

        // Apply xong thì màn sạc không có nút tắt nào trong app — để ngay đây.
        if (prefs.chargingShowEnabled) {
            builder.addAction(
                0,
                getString(R.string.service_action_stop_show),
                PendingIntent.getService(
                    this,
                    REQUEST_DISABLE_SHOW,
                    Intent(this, EmoBatteryService::class.java)
                        .setAction(ACTION_DISABLE_SHOW),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
        }
        return builder.build()
    }

    private fun updateNotification(status: BatteryStatus) {
        getSystemService<NotificationManager>()
            ?.notify(NOTIFICATION_ID, buildNotification(status))
    }

    companion object {
        private const val CHANNEL_ID = "emobat_overlay"
        private const val NOTIFICATION_ID = 42
        private const val ACTION_DISABLE_SHOW = "com.compose.emobat.DISABLE_SHOW"
        private const val REQUEST_DISABLE_SHOW = 1

        fun canDrawOverlay(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)

        /**
         * Bật thanh status bar: ghi pref: [StatusBarAccessibilityService] đang bật sẽ thấy
         * và dựng thanh ngay. Trả false khi service trợ năng chưa được bật.
         */
        fun start(context: Context): Boolean {
            OverlayPreferences.get(context).enabled = true
            sync(context)
            return StatusBarAccessibilityService.isEnabled(context)
        }

        /** Tắt thanh status bar (master switch). Màn hình sạc vẫn chạy nếu đang bật. */
        fun stop(context: Context) {
            OverlayPreferences.get(context).enabled = false
            sync(context)
        }

        /** Bật/tắt màn hình sạc custom. false = thiếu quyền vẽ đè. */
        fun setChargingShowEnabled(context: Context, enabled: Boolean): Boolean {
            if (enabled && !canDrawOverlay(context)) return false
            OverlayPreferences.get(context).chargingShowEnabled = enabled
            return sync(context)
        }

        /** Khởi động lại service sau reboot / lúc mở app, nếu còn tính năng đang bật. */
        fun startIfWanted(context: Context): Boolean = sync(context)

        /** Đưa service về đúng trạng thái mà pref đang mô tả. */
        private fun sync(context: Context): Boolean {
            val intent = Intent(context, EmoBatteryService::class.java)
            val wanted = OverlayPreferences.get(context).serviceWanted
            if (wanted) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.stopService(intent)
            }
            return wanted
        }
    }
}
