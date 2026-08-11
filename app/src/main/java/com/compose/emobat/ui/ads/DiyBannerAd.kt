package com.compose.emobat.ui.ads

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.compose.photoeditor.firebase.RemoteConfigs
import com.gsx.googleadcompose.GoogleAds.AdmBanner

/** Ô quảng cáo số 0 trong `banner_ad_unit_id`. */
private const val AdIndex = 0

/**
 * Banner dưới đáy màn DIY.
 *
 * Tắt cùng công tắc chung `banner_ads_enabled` — kill switch đó cũng đã dọn sạch danh sách
 * ad unit nên có gọi cũng không nạp được gì, chặn ở đây chỉ để khỏi chừa chỗ trống.
 */
@Composable
fun DiyBannerAd(modifier: Modifier = Modifier) {
    if (!RemoteConfigs.bannerAds) return

    AdmBanner(
        modifier = modifier.fillMaxWidth(),
        index = AdIndex,
    )
}
