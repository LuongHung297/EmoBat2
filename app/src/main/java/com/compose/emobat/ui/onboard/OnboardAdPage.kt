package com.compose.emobat.ui.onboard

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.compose.photoeditor.firebase.RemoteConfigs
import com.compose.emobat.ui.theme.AccentGreen
import com.compose.emobat.ui.theme.Ink
import com.gsx.googleadcompose.GoogleAds.nativead.AdmNative
import com.gsx.googleadcompose.GoogleAds.nativead.AdmNativeAd
import com.gsx.googleadcompose.GoogleAds.nativead.NativeLayout

/**
 * Trang quảng cáo native chiếm cả màn trong onboard.
 *
 * Tách riêng file, không để chung với [OnboardPagerScreen]: SDK quảng cáo build bằng Kotlin
 * mới hơn compiler của project (xem `-Xskip-metadata-version-check` trong build.gradle.kts),
 * file nào chạm tới nó là Android Studio không render `@Preview` được nữa.
 */
@Composable
fun OnboardAdPage(modifier: Modifier = Modifier) {
    AdmNative(
        index = 0,
        modifier = modifier.fillMaxSize(),
        layout = NativeLayout.FULL,
        configure = ::applyNeoColors,
    )
}

/**
 * Tô layout dựng sẵn của SDK theo màu của app: nút CTA xanh, chữ đen như nút "Continue".
 *
 * Chỉ đổi được *màu*. Viền đen và bóng đổ của `neoBox` thì không: layout do SDK vẽ, nó
 * chỉ mở ra mấy thuộc tính màu, còn `AdmNativeAd` và `LocalNativeAd` đều `internal` nên
 * cũng không tự nạp quảng cáo để dựng layout riêng được.
 */
private fun applyNeoColors(ad: AdmNativeAd) {
    ad.backgroundColor = Color.White
    ad.ctaColor = AccentGreen
    ad.ctaTextColor = Ink
    ad.textColor = Ink
    ad.subTextColor = Ink.copy(alpha = 0.7f)
}

/**
 * Native nhỏ nằm dưới nút của 1 trang onboard.
 *
 * Bật/tắt và cỡ layout đọc thẳng từ Remote Config theo số trang
 * (`setAds_onboard_native_{n}_enabled`, `onboard_native_size_{n}`) — để [OnboardPagerScreen]
 * không phải biết gì về SDK quảng cáo, nhờ đó `@Preview` bên đó vẫn render được.
 *
 * Tắt thì không vẽ gì, trang tự thu lại đúng bằng nội dung của nó.
 */
@Composable
fun OnboardNativeAd(index: Int, modifier: Modifier = Modifier) {
    if (!RemoteConfigs.onboardNativeEnabled(index)) return
    AdmNative(
        index = index,
        modifier = modifier.fillMaxWidth(),
        layout = RemoteConfigs.onboardNativeSize(index),
        configure = ::applyNeoColors,
    )
}
