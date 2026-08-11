package com.compose.emobat.ui.splash

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.compose.emobat.firebase.firebaseRequest
import com.gsx.googleadcompose.utils.PreferencesManager

/**
 * Splash quyết định đi đâu: onboard hay thẳng vào app.
 *
 * Cờ `isShowOnBoard` nằm trong SharedPreferences của SDK quảng cáo (khoá `APP_SHOW_ONBOARD`,
 * mặc định `true`) — dùng luôn của SDK chứ không tự lưu một cờ song song, vì SDK cũng đọc nó.
 * Prefs được ContentProvider của SDK khởi tạo trước `Application.onCreate` nên đọc ở đây an toàn.
 */
@Composable
fun SplashRoute(
    modifier: Modifier = Modifier,
    onOnboard: () -> Unit = {},
    onMain: () -> Unit = {},
) {
    // Kéo Remote Config ngay lúc splash chạy thanh loading. Không chặn điều hướng: mạng
    // chậm thì màn sau vẫn mở đúng giờ, cờ rơi về [RemoteConfigs.defaults].
    LaunchedEffect(Unit) { firebaseRequest.request {} }

    SplashScreen(
        modifier = modifier,
        onFinished = {
            if (PreferencesManager.getInstance().isShowOnBoard()) onOnboard() else onMain()
        },
    )
}
