package com.compose.emobat.ui.charging

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.compose.emobat.data.AppLanguages
import com.compose.emobat.data.ChargingShowConfig
import com.compose.emobat.data.ChargingSound
import com.compose.emobat.data.OverlayPreferences
import com.compose.emobat.data.PlugType
import com.compose.emobat.data.readBatteryStatus
import com.compose.emobat.ui.theme.EmoBatTheme
import kotlinx.coroutines.delay

/**
 * Màn hình sạc custom: mở toàn màn hình khi cắm sạc, nằm trên cả màn khoá.
 *
 * Không "thay" được animation sạc của hệ điều hành — Android không cho.
 * Cách duy nhất là vẽ đè, nên activity này cần quyền hiển thị trên ứng dụng khác
 * (Android 10+ chặn start activity từ nền, quyền đó là ngoại lệ hợp lệ).
 */
class ChargingShowActivity : ComponentActivity() {

    /** Show chạy ngoài app, vẫn phải theo ngôn ngữ người dùng chọn. */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguages.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showAboveLockScreen()
        goFullscreen()

        val config = OverlayPreferences.get(this).activeShow
        if (config == null) {
            // Chưa apply show nào -> không có gì để vẽ.
            finish()
            return
        }
        val testMode = intent?.getBooleanExtra(EXTRA_TEST_MODE, false) == true

        setContent {
            EmoBatTheme {
                ChargingShowScreen(
                    config = config,
                    testMode = testMode,
                    onClose = { finish() },
                )
            }
        }
    }

    /** Cắm sạc lúc màn đang khoá vẫn phải thấy show. */
    private fun showAboveLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
    }

    private fun goFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // Cho nền tràn cả vào vùng tai thỏ; mặc định là letterbox đen ở landscape.
        // Chữ vẫn được safeDrawingPadding bên trong đẩy ra khỏi vùng đó.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    companion object {
        private const val EXTRA_TEST_MODE = "test_mode"

        /** Bật show thật lúc cắm sạc (gọi từ service). */
        fun launch(context: Context) {
            context.startActivity(newIntent(context, testMode = false))
        }

        /** Xem thử từ trong app: không tự đóng khi rút sạc. */
        fun launchTest(context: Context) {
            context.startActivity(newIntent(context, testMode = true))
        }

        private fun newIntent(context: Context, testMode: Boolean) =
            Intent(context, ChargingShowActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_NO_USER_ACTION,
                )
                putExtra(EXTRA_TEST_MODE, testMode)
            }
    }
}

@Composable
private fun ChargingShowScreen(
    config: ChargingShowConfig,
    testMode: Boolean,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var status by remember { mutableStateOf(context.readBatteryStatus()) }

    // Đóng đúng 1 lần: chạm/vuốt/hết giờ có thể chạy chồng nhau, gọi finish() nhiều lần
    // trong lúc activity đang đóng dở sẽ gây nháy.
    var dismissed by remember { mutableStateOf(false) }
    val dismissOnce = {
        if (!dismissed) {
            dismissed = true
            onClose()
        }
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                status = context.readBatteryStatus(intent)
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    // Tiếng phát đúng 1 lần khi mở màn.
    DisposableEffect(config.soundId, config.soundUri) {
        val player = ChargingSound.playOnce(context, config)
        onDispose { runCatching { player?.release() } }
    }

    // Mở khoá máy = người dùng muốn dùng máy chứ không xem show. Tắt được ở Settings
    // cho ai muốn show ở lại tới khi tự hết giờ. Xem thử trong app thì bỏ qua.
    DisposableEffect(testMode) {
        if (testMode || !OverlayPreferences.get(context).dismissShowOnUnlock) {
            return@DisposableEffect onDispose { }
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) = dismissOnce()
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(Intent.ACTION_USER_PRESENT),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    // Rút sạc là đóng show. Đợi thấy trạng thái "đang cắm" trước đã, tránh tự đóng
    // ngay lúc mở nếu lần đọc đầu chưa kịp có dữ liệu. Chế độ xem thử thì giữ nguyên.
    var sawPlugged by remember { mutableStateOf(false) }
    LaunchedEffect(status.plug, testMode) {
        if (status.plug != PlugType.None) {
            sawPlugged = true
        } else if (sawPlugged && !testMode) {
            dismissOnce()
        }
    }

    // Show là màn chớp: chạy vài giây rồi trả máy lại cho người dùng. Không tự tắt thì
    // mỗi lần bật màn lúc đang sạc đều phải bấm thoát mới dùng được máy.
    // Chế độ xem thử trong app thì ở lại tới khi tự đóng.
    if (!testMode) {
        LaunchedEffect(Unit) {
            delay(AutoDismissMillis)
            dismissOnce()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { dismissOnce() } }
            .pointerInput(Unit) {
                // Vuốt hướng nào cũng thoát; lấy ngưỡng theo dp để máy nào cũng như nhau.
                val threshold = SwipeDismissDistance.toPx()
                var travelled = 0f
                detectDragGestures(
                    onDragStart = { travelled = 0f },
                    onDrag = { _, drag ->
                        travelled += drag.getDistance()
                        if (travelled >= threshold) dismissOnce()
                    },
                )
            },
    ) {
        ChargingShowStage(config = config, status = status)
    }
}

/** Bao lâu thì show tự đóng. */
private const val AutoDismissMillis = 48_000L

/** Vuốt quá quãng này là thoát. */
private val SwipeDismissDistance = 48.dp
