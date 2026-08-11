package com.compose.emobat.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import com.compose.emobat.Helper.decodeSampledBitmap
import com.compose.emobat.Helper.systemStatusBarHeightPx
import com.compose.emobat.data.OverlayPreferences
import com.compose.emobat.data.StatusBarCatalog
import com.compose.emobat.data.StatusBarConfig
import com.compose.emobat.data.TrollCatalog
import com.compose.emobat.data.TrollFrame
import com.compose.emobat.data.readBatteryStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Chủ sở hữu thanh status bar tự chế.
 *
 * Phải là AccessibilityService vì chỉ nó mới thêm được cửa sổ
 * [WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY] — loại duy nhất nằm **trên** lớp
 * status bar của hệ thống. `TYPE_APPLICATION_OVERLAY` (quyền "vẽ đè lên app khác") nằm dưới
 * nó, chỉ hiện được phần nền còn đồng hồ/wifi/pin của máy vẫn vẽ chồng lên trên.
 *
 * Service này người dùng phải tự bật trong Cài đặt > Trợ năng; app không tự bật được.
 */
class StatusBarAccessibilityService : AccessibilityService() {

    private lateinit var prefs: OverlayPreferences
    private var windowManager: WindowManager? = null
    private var bar: StatusBarOverlay? = null
    private var percent = 0

    /** SystemUI đang chiếm mặt trước (shade, quick settings, khoá màn, menu nguồn...). */
    private var systemUiOnTop = false

    /** Ảnh nền đang nạp; khoá lại để đổi mức pin không kéo theo decode lại ảnh. */
    private var loadedBackgroundKey: String? = null

    /** Bộ khung nhân vật đang nạp, khoá theo (pack mặt, pack pin, cỡ). */
    private var loadedPackKey: String? = null
    private var receiverRegistered = false

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            percent = applicationContext.readBatteryStatus(intent).percent
            render()
        }
    }

    /** Đồng hồ trên thanh phải nhích theo phút, không đợi tới lúc pin đổi. */
    private val timeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            bar?.invalidate()
        }
    }

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        sync()
    }

    /** Listener thông báo là service riêng, không bind được — gặp nhau qua object tĩnh. */
    private val notificationsListener: () -> Unit = { refreshNotificationIcons() }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.i(TAG, "accessibility service connected")
        prefs = OverlayPreferences.get(this)
        prefs.registerListener(prefsListener)
        windowManager = getSystemService<WindowManager>()

        if (!receiverRegistered) {
            ContextCompat.registerReceiver(
                this,
                batteryReceiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            // ACTION_TIME_TICK chỉ nhận được khi đăng ký lúc chạy, không khai trong manifest được.
            ContextCompat.registerReceiver(
                this,
                timeReceiver,
                IntentFilter(Intent.ACTION_TIME_TICK).apply {
                    addAction(Intent.ACTION_TIMEZONE_CHANGED)
                    addAction(Intent.ACTION_TIME_CHANGED)
                },
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            receiverRegistered = true
        }
        StatusBarNotifications.addListener(notificationsListener)
        sync()
        refreshNotificationIcons()
    }

    /**
     * Chỉ đọc **tên package** của cửa sổ vừa lên trước, không đọc nội dung màn hình
     * (`canRetrieveWindowContent=false`).
     *
     * Trung tâm thông báo là cửa sổ của SystemUI và nằm **dưới** lớp overlay này, nên vuốt
     * xuống là bị thanh đè lên. Thấy SystemUI lên trước thì ẩn thanh, app khác lên thì hiện
     * lại. Bắt ở mức package chứ không dò tên class: mỗi ROM đặt tên class shade một kiểu.
     */
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (!::prefs.isInitialized) return

        val fromSystemUi = event.packageName?.toString() == SYSTEM_UI_PACKAGE
        if (fromSystemUi == systemUiOnTop) return
        systemUiOnTop = fromSystemUi
        applyVisibility()
    }

    override fun onInterrupt() = Unit

    /** Xoay máy: gắn lại hoặc gỡ thanh theo "Hide in landscape". */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Có thể bắn trước onServiceConnected — lúc đó chưa có prefs để mà đọc.
        if (::prefs.isInitialized) sync()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        detach()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        detach()
        StatusBarNotifications.removeListener(notificationsListener)
        if (receiverRegistered) {
            runCatching { unregisterReceiver(batteryReceiver) }
            runCatching { unregisterReceiver(timeReceiver) }
            receiverRegistered = false
        }
        if (::prefs.isInitialized) prefs.unregisterListener(prefsListener)
        scope.cancel()
        super.onDestroy()
    }

    // ---- Overlay ----

    /** Đưa thanh về đúng trạng thái mà pref đang mô tả. */
    private fun sync() {
        val wanted = prefs.enabled &&
            !(prefs.statusBar.hideOnLandscape && isLandscape())
        Log.i(TAG, "sync: wanted=$wanted enabled=${prefs.enabled} landscape=${isLandscape()}")
        if (!wanted) {
            detach()
            return
        }
        attach()
        applyLayoutParams()
        render()
        refreshNotificationIcons()
        applyVisibility()
    }

    /**
     * Ẩn/hiện bằng visibility chứ không gỡ hẳn cửa sổ: vuốt shade là thao tác lặp liên tục,
     * addView/removeView mỗi lần vừa chậm vừa chớp.
     */
    private fun applyVisibility() {
        val hidden = prefs.statusBar.hideOnShade && systemUiOnTop
        bar?.visibility = if (hidden) View.INVISIBLE else View.VISIBLE
    }

    private fun attach() {
        if (bar != null) return
        val view = StatusBarOverlay(this)
        bar = view
        runCatching { windowManager?.addView(view, buildLayoutParams()) }
            .onSuccess { Log.i(TAG, "overlay attached") }
            .onFailure {
                // Nuốt im lặng ở đây là lý do trước giờ không biết vì sao thanh không hiện.
                Log.e(TAG, "addView failed", it)
                bar = null
            }
        loadedBackgroundKey = null
        loadedPackKey = null
    }

    private fun applyLayoutParams() {
        val view = bar ?: return
        runCatching { windowManager?.updateViewLayout(view, buildLayoutParams()) }
    }

    private fun detach() {
        val view = bar ?: return
        runCatching { windowManager?.removeView(view) }
        bar = null
        loadedBackgroundKey = null
        loadedPackKey = null
    }

    private fun isLandscape(): Boolean =
        resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    /**
     * Thanh chiếm trọn bề ngang và **không** nhận touch: có NOT_TOUCHABLE thì thao tác kéo
     * shade thông báo vẫn xuống tới hệ thống bên dưới.
     *
     * Cửa sổ cao hơn status bar khi emoji cỡ lớn cần chỗ thò xuống; phần thừa trong suốt.
     */
    private fun buildLayoutParams(): WindowManager.LayoutParams =
        WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            prefs.statusBar.overlayHeightPx(
                statusBarPx = systemStatusBarHeightPx(),
                density = resources.displayMetrics.density,
            ),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
            // Máy có tai thỏ: không xin vẽ vào vùng khuyết thì thanh bị đẩy xuống dưới nó.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

    private fun render() {
        val view = bar ?: return
        val config = prefs.statusBar
        view.bind(config, percent)
        loadBackground(config)
        loadPackFrames(config)
    }

    /**
     * Nạp 5 khung mặt + 5 khung icon pin, chỉ khi pack hoặc cỡ vẽ đổi.
     *
     * Mức pin nhảy liên tục nên không được decode theo từng lần vẽ — lấy sẵn cả bộ rồi
     * view chỉ đổi chỉ số.
     */
    private fun loadPackFrames(config: StatusBarConfig) {
        val density = resources.displayMetrics.density
        val emojiPx = (config.emojiSizeDp * density).toInt()
        val pinPx = (config.pinSizeDp * density).toInt()
        val key = "${config.emojiPackId}/$emojiPx|${config.pinPackId}/$pinPx"
        if (key == loadedPackKey) return
        loadedPackKey = key

        scope.launch {
            val emoji = TrollCatalog.frames(
                applicationContext,
                config.emojiPackId,
                TrollFrame.Emoji,
                emojiPx,
            )
            val pin = TrollCatalog.frames(
                applicationContext,
                config.pinPackId,
                TrollFrame.Battery,
                pinPx,
            )
            withContext(Dispatchers.Main) {
                if (loadedPackKey == key) bar?.setPackFrames(emoji, pin)
            }
        }
    }

    /**
     * Icon thông báo: [Icon] -> Drawable ngoài main thread (loadDrawable đi qua IPC sang
     * app khác), rồi đẩy vào view.
     */
    private fun refreshNotificationIcons() {
        if (bar == null) return
        if (!prefs.statusBar.showNotificationIcons) {
            bar?.setNotificationIcons(emptyList(), truncated = false)
            return
        }
        val icons = StatusBarNotifications.icons
        val truncated = StatusBarNotifications.truncated
        scope.launch {
            val drawables = icons.mapNotNull {
                runCatching { it.loadDrawable(applicationContext)?.mutate() }.getOrNull()
            }
            withContext(Dispatchers.Main) {
                bar?.setNotificationIcons(drawables, truncated || drawables.size < icons.size)
            }
        }
    }

    /**
     * Nạp ảnh nền ngoài main thread, chỉ khi ảnh thật sự đổi.
     *
     * Art nền là ảnh vài nghìn px; decode nguyên bản cho 1 dải cao vài chục dp là ném đi
     * hàng chục MB, nên target đúng bằng bề ngang màn hình.
     */
    private fun loadBackground(config: StatusBarConfig) {
        val key = config.backgroundUri ?: config.backgroundId ?: KEY_NO_BACKGROUND
        if (key == loadedBackgroundKey) return
        loadedBackgroundKey = key

        scope.launch {
            val screenWidth = resources.displayMetrics.widthPixels.coerceAtLeast(1)
            val bitmap = when {
                config.backgroundUri != null ->
                    decodeSampledBitmap(applicationContext, config.backgroundUri.toUri(), screenWidth)

                config.backgroundId != null ->
                    StatusBarCatalog.find(applicationContext, config.backgroundId)
                        ?.image
                        ?.let { StatusBarCatalog.decodeImage(applicationContext, it, screenWidth) }

                else -> null
            }
            withContext(Dispatchers.Main) {
                // Config có thể đã đổi lần nữa trong lúc decode; chỉ nhận nếu vẫn là ảnh này.
                if (loadedBackgroundKey == key) bar?.setBackgroundImage(bitmap)
            }
        }
    }

    companion object {
        /** `adb logcat -s EmoBatStatusBar` để xem thanh gắn/gỡ vì lý do gì. */
        private const val TAG = "EmoBatStatusBar"

        /** Chủ của shade, quick settings và màn khoá trên mọi bản Android gốc. */
        private const val SYSTEM_UI_PACKAGE = "com.android.systemui"

        /** Khoá của "nền màu" trong loadedBackgroundKey — id/uri đều null. */
        private const val KEY_NO_BACKGROUND = "color"

        /** Người dùng đã bật service trong Cài đặt > Trợ năng chưa. */
        fun isEnabled(context: Context): Boolean {
            val manager = context.getSystemService<android.view.accessibility.AccessibilityManager>()
                ?: return false
            val name = StatusBarAccessibilityService::class.java.name
            return manager
                .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                .any {
                    val info = it.resolveInfo.serviceInfo
                    info.packageName == context.packageName && info.name == name
                }
        }
    }
}
