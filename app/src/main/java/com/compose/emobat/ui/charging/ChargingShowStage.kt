package com.compose.emobat.ui.charging

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.compose.emobat.Helper.rememberSampledPainter
import com.compose.emobat.R
import com.compose.emobat.data.BatteryStatus
import com.compose.emobat.data.ChargingShowConfig
import com.compose.emobat.data.ChargingState
import com.compose.emobat.data.EmojiCatalog
import com.compose.emobat.ui.components.AssetMedia
import com.compose.emobat.ui.components.UserMedia
import com.compose.emobat.ui.components.VideoBackground
import com.compose.emobat.ui.components.isVideoAsset
import com.compose.emobat.ui.components.isVideoUri
import com.compose.emobat.ui.components.rememberAssetImage
import com.compose.emobat.ui.home.toBackgroundBrush
import kotlinx.coroutines.delay
import java.util.Date

/**
 * Nơi charging show thật sự được vẽ. Dùng chung cho màn toàn màn hình lúc cắm sạc
 * và cho nút "Preview with sound" ở màn chi tiết, để cái xem thử đúng bằng cái chạy thật.
 */
@Composable
fun ChargingShowStage(
    config: ChargingShowConfig,
    status: BatteryStatus,
    modifier: Modifier = Modifier,
    centerSize: Dp = 180.dp,
    percentSize: TextUnit = 56.sp,
    captionSize: TextUnit = 14.sp,
    clockSize: TextUnit = 17.sp,
) {
    val context = LocalContext.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(config.colors.toBackgroundBrush()),
    ) {
        ShowBackground(
            uri = config.backgroundUri,
            asset = config.backgroundAsset,
            modifier = Modifier.fillMaxSize(),
        )

        ChargingEffect(
            effectId = config.effectId,
            asset = config.effectAsset,
            placement = config.effectPlacement,
            modifier = Modifier.fillMaxSize(),
        )

        // Nền + hiệu ứng ở trên tràn viền cố ý; từ đây trở xuống mới là chữ nên phải
        // né tai thỏ/thanh hệ thống. Dùng safeDrawing chứ không statusBars: activity ẩn
        // thanh hệ thống nên statusBarsPadding trả 0, còn cutout vẫn báo inset thật.
        if (config.shows(ChargingShowConfig.TEXT_CLOCK)) {
            Text(
                text = rememberClock(),
                color = Color.White,
                fontSize = clockSize,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(top = 28.dp),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CenterArt(config = config, size = centerSize)

            if (config.shows(ChargingShowConfig.TEXT_PERCENT)) {
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "${status.percent}%",
                    color = Color.White,
                    fontSize = percentSize,
                    fontWeight = FontWeight.Black,
                )
            }
            if (config.shows(ChargingShowConfig.TEXT_TIME_TO_FULL)) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = remember(status) { status.captionText(context) },
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = captionSize,
                    textAlign = TextAlign.Center,
                )
            }
            if (config.shows(ChargingShowConfig.TEXT_CUSTOM_LINE) && config.customLine.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = config.customLine,
                    color = Color.White,
                    fontSize = captionSize,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * Lớp nền vẽ đè lên gradient — video, ảnh động, hoặc ảnh tĩnh.
 *
 * Ưu tiên [uri] (người dùng chọn) rồi mới tới [asset] (nền dựng sẵn trong app).
 * Không có gì thì để lộ gradient bên dưới.
 */
@Composable
fun ShowBackground(
    uri: String?,
    asset: String?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    if (uri != null) {
        val parsed = uri.toUri()
        // content:// thường không có đuôi file nên phải hỏi ContentResolver.
        val isVideo = remember(uri) { context.isVideoUri(parsed) }
        if (isVideo) {
            VideoBackground(uri = parsed, modifier = modifier)
        } else {
            UserMedia(
                uri = parsed,
                maxSize = 720.dp,
                modifier = modifier,
                contentScale = ContentScale.Crop,
            )
        }
        return
    }

    if (asset == null) return
    // Thiếu file thì bỏ qua để lộ gradient, không để màn đen.
    val exists = remember(asset) { context.hasAsset(asset) }
    if (!exists) return

    if (isVideoAsset(asset)) {
        VideoBackground(uri = "asset:///$asset".toUri(), modifier = modifier)
    } else {
        AssetMedia(
            path = asset,
            maxSize = 720.dp,
            modifier = modifier,
            contentScale = ContentScale.Crop,
        )
    }
}

private fun Context.hasAsset(path: String): Boolean =
    runCatching { assets.open(path).close() }.isSuccess

/** Ảnh giữa màn: ảnh/GIF từ máy > icon trong folder > drawable của style > emoji. */
@Composable
fun CenterArt(config: ChargingShowConfig, size: Dp) {
    val context = LocalContext.current
    val emojiUri = config.emojiUri
    val icon = rememberAssetImage(EmojiCatalog.DIR, config.centerAsset, size)
    val centerRes = remember(config.centerResName) { config.centerResId(context) }

    when {
        emojiUri != null -> UserMedia(
            uri = emojiUri.toUri(),
            maxSize = size,
            modifier = Modifier.size(size),
            contentScale = ContentScale.Fit,
        )

        // Icon chưa decode xong thì đừng rơi xuống nhánh dưới: nhấp nháy sang emoji cũ rồi
        // mới đổi lại còn khó chịu hơn là chờ 1 nhịp.
        config.centerAsset != null -> icon?.let {
            Image(
                bitmap = it,
                contentDescription = config.name,
                modifier = Modifier.size(size),
                contentScale = ContentScale.Fit,
            )
        }

        centerRes != 0 -> Image(
            painter = rememberSampledPainter(centerRes, maxSize = size),
            contentDescription = config.name,
            modifier = Modifier.size(size),
            contentScale = ContentScale.Fit,
        )

        config.emojiChar.isNotBlank() -> Text(
            text = config.emojiChar,
            fontSize = (size.value * 0.62f).sp,
        )
    }
}

/** Giờ hệ thống, cập nhật mỗi 20 giây (đủ cho đồng hồ chỉ hiện giờ:phút). */
@Composable
private fun rememberClock(): String {
    val context = LocalContext.current
    val formatter = remember(context) { DateFormat.getTimeFormat(context) }
    val clock by produceState(formatter.format(Date()), formatter) {
        while (true) {
            value = formatter.format(Date())
            delay(20_000L)
        }
    }
    return clock
}

/** Dòng phụ dưới % — nói đúng tình trạng thật chứ không phải chữ mẫu. */
fun BatteryStatus.captionText(context: Context): String = when {
    state == ChargingState.Full || percent >= 100 -> context.getString(R.string.show_full)

    isCharging -> timeToFullMinutes
        ?.takeIf { it > 0 }
        ?.let { context.getString(R.string.show_charging_to_full, formatDuration(context, it)) }
        ?: context.getString(R.string.show_charging)

    else -> context.getString(state.label)
}

private fun formatDuration(context: Context, minutes: Int): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return if (hours > 0) {
        context.getString(R.string.show_duration_hm, hours, rest)
    } else {
        context.getString(R.string.show_duration_m, rest)
    }
}
