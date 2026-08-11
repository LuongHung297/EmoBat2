package com.compose.emobat

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.compose.emobat.data.AppLanguages
import com.compose.emobat.data.OverlayPreferences
import com.compose.emobat.data.ShowLibrary
import com.compose.emobat.service.EmoBatteryService
import com.compose.emobat.ui.navigation.EmoBatApp
import com.compose.emobat.ui.theme.EmoBatTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    /** Route mà widget vừa yêu cầu mở; null = không có yêu cầu nào đang chờ. */
    private var routeRequest by mutableStateOf<String?>(null)

    /** Ngôn ngữ chọn ở onboard phải có hiệu lực từ trước khi activity đọc resource. */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguages.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Đếm ở đây chứ không ở splash: splash bị bỏ qua khi mở app từ widget.
        val prefs = OverlayPreferences.get(this)
        prefs.launchCount += 1
        // Service có thể đã bị hệ thống giết: mở app là dịp chắc chắn để dựng lại.
        EmoBatteryService.startIfWanted(this)
        // Bản trước lưu thư viện bằng file JSON — nạp sang Room rồi xoá file.
        lifecycleScope.launch { ShowLibrary.migrateLegacyFile(applicationContext) }
        enableEdgeToEdge()
        goFullscreen()
        // Widget bấm vào thì mở thẳng màn Battery, bỏ qua splash — đã ở trong app rồi.
        val startRoute = intent?.getStringExtra(EXTRA_START_ROUTE) ?: ROUTE_SPLASH

        setContent {
            EmoBatTheme {
                EmoBatApp(
                    modifier = Modifier.fillMaxSize(),
                    startRoute = startRoute,
                    routeRequest = routeRequest,
                    onRouteHandled = { routeRequest = null },
                )
            }
        }
    }

    /**
     * Chỉ ẩn thanh điều hướng dưới, vuốt mép mới hiện tạm rồi tự ẩn lại.
     * Status bar giữ nguyên: người dùng vẫn cần thấy giờ và mức pin — app này nói về pin.
     */
    private fun goFullscreen() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.navigationBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    /** Hệ thống cho bar hiện lại sau khi rời app / gọi dialog — quay lại là ẩn tiếp. */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) goFullscreen()
    }

    /**
     * App đang mở sẵn mà bấm widget: activity là singleTop nên không dựng lại, onCreate
     * không chạy — phải chuyển tab bằng tay qua [routeRequest].
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        routeRequest = intent.getStringExtra(EXTRA_START_ROUTE)
    }

    companion object {
        /** Route mở đầu; widget dùng để nhảy thẳng vào màn Battery. */
        const val EXTRA_START_ROUTE = "start_route"
        const val ROUTE_SPLASH = "splash"
        const val ROUTE_HOME = "home"
        const val ROUTE_BATTERY = "battery"
    }
}
