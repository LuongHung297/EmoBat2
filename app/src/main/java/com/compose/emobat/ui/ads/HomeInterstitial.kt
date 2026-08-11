package com.compose.emobat.ui.ads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.compose.photoeditor.firebase.RemoteConfigs
import com.gsx.googleadcompose.GoogleAds.AdmInterstitial
import com.gsx.googleadcompose.utils.PreferencesManager

/**
 * Đã chiếu inter chưa, tính theo tiến trình.
 *
 * Biến top-level chứ không `remember`: Home nằm trong NavHost, đổi tab rồi quay lại là
 * composable dựng lại từ đầu — nhớ bằng `remember` thì lần nào về Home cũng chiếu.
 */
private var shown = false

/**
 * Inter chiếu lần đầu vào Home trong mỗi lần mở app.
 *
 * Không chiếu khi: đã mua Pro, hoặc console tắt inter. `show()` tự lo phần nạp (SDK có
 * dialog chờ và timeout riêng), nạp hỏng thì im lặng bỏ qua.
 */
@Composable
fun HomeEntryInterstitial() {
    if (shown) return
    if (!RemoteConfigs.interAds) return

    val pro = PreferencesManager.getInstance().let { it.isSUB() || it.isLifetime() }
    if (pro) return

    val interstitial = AdmInterstitial()
    LaunchedEffect(Unit) {
        if (shown) return@LaunchedEffect
        shown = true
        interstitial.show(0)
    }
}
