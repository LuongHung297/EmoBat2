package com.compose.emobat.ui.preview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.data.ChargingSound
import com.compose.emobat.data.rememberBatteryStatus
import com.compose.emobat.ui.charging.ChargingShowStage
import com.compose.emobat.ui.charging.toChargingShowConfig
import com.compose.emobat.ui.components.BackIcon
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.home.StyleUi
import com.compose.emobat.ui.theme.Ink

/**
 * Xem charging show toàn màn hình (nút "Preview with sound" ở màn chi tiết).
 * Dùng đúng renderer của màn sạc thật nên xem thử = chạy thật, chỉ khác là đọc pin
 * hiện tại thay vì đợi cắm sạc.
 */
@Composable
fun StylePreviewScreen(
    style: StyleUi,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    val context = LocalContext.current
    val config = remember(style.id) { style.toChargingShowConfig(context) }
    val status = rememberBatteryStatus()

    // Tiếng phát 1 lần khi mở màn. Chưa có file trong res/raw thì lặng, không lỗi.
    DisposableEffect(config.soundId, config.soundUri) {
        val player = ChargingSound.playOnce(context, config)
        onDispose { runCatching { player?.release() } }
    }

    Box(modifier = modifier.fillMaxSize()) {
        ChargingShowStage(config = config, status = status)

        // Nút back chuẩn của app (ô neo trắng), không phải nút tròn mờ riêng của màn này.
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .padding(12.dp)
                .size(38.dp)
                .neoBox(backgroundColor = Color.White, cornerRadius = 10.dp, shadowOffsetY = 3.dp)
                .noRippleClick(onBack),
            contentAlignment = Alignment.Center,
        ) {
            BackIcon(tint = Ink)
        }
    }
}

