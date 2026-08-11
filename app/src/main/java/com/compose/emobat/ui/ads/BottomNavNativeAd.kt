package com.compose.emobat.ui.ads

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.compose.emobat.ui.theme.AccentGreen
import com.compose.emobat.ui.theme.Ink
import com.compose.photoeditor.firebase.RemoteConfigs
import com.gsx.googleadcompose.GoogleAds.nativead.AdmNative
import com.gsx.googleadcompose.GoogleAds.nativead.AdmNativeAd
import com.gsx.googleadcompose.GoogleAds.nativead.NativeLayout

/** Ô quảng cáo số 1 trong `native_ad_unit_id`; số 0 để dành cho onboard. */
private const val AdIndex = 1

/**
 * Native nằm ngay trên thanh tab, hiện ở cả 4 tab.
 *
 * Tắt cùng công tắc chung `native_ads_enabled` — kill switch đó cũng đã dọn sạch danh sách
 * ad unit nên có gọi cũng không nạp được gì, chặn ở đây chỉ để khỏi chừa chỗ trống.
 */
@Composable
fun BottomNavNativeAd(modifier: Modifier = Modifier) {
    if (!RemoteConfigs.nativeAds) return

    AdmNative(
        index = AdIndex,
        modifier = modifier.fillMaxWidth(),
        layout = NativeLayout.SMALL_2,
        configure = ::applyNavColors,
    )
}

/** Cùng bảng màu với nút của app: nền trắng, CTA xanh chữ đen. */
private fun applyNavColors(ad: AdmNativeAd) {
    ad.backgroundColor = Color.White
    ad.ctaColor = AccentGreen
    ad.ctaTextColor = Ink
    ad.textColor = Ink
    ad.subTextColor = Ink.copy(alpha = 0.7f)
}
