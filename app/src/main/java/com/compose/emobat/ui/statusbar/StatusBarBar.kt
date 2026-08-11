package com.compose.emobat.ui.statusbar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.core.net.toUri
import com.compose.emobat.Helper.rememberSampledPainter
import com.compose.emobat.Helper.systemStatusBarHeightPx
import com.compose.emobat.data.TrollFrame
import com.compose.emobat.data.StatusBarBackground
import com.compose.emobat.data.StatusBarCatalog
import com.compose.emobat.data.StatusBarConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Thanh status bar như lúc chạy thật — dùng cho ô preview trong app.
 *
 * Bản vẽ khi thanh chạy nằm ở `service/StatusBarOverlay`: WindowManager không nhận
 * ComposeView khi chưa có lifecycle owner nên chỗ đó phải vẽ bằng Canvas thuần. Hai bên
 * cùng đọc [StatusBarConfig] và phải giữ bố cục giống nhau.
 */
@Composable
fun StatusBarBar(
    config: StatusBarConfig,
    percent: Int,
    clock: String,
    modifier: Modifier = Modifier,
) {
    val iconColor = Color(config.iconColor)
    val context = LocalContext.current
    val density = LocalDensity.current

    // Nền + cụm icon cao đúng bằng status bar gốc; hộp ngoài cao thêm cho emoji thò xuống.
    val statusBarPx = remember(context) { context.systemStatusBarHeightPx() }
    val barHeight = with(density) { statusBarPx.toDp() }
    val boxHeight = with(density) {
        config.overlayHeightPx(statusBarPx, density.density).toDp()
    }
    val emojiFrames =
        rememberTrollFrames(config.emojiPackId, TrollFrame.Emoji, config.emojiSizeDp.dp)
    val pinFrames =
        rememberTrollFrames(config.pinPackId, TrollFrame.Battery, config.pinSizeDp.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(boxHeight),
    ) {
        StatusBarBackdrop(
            config = config,
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .padding(start = config.marginStartDp.dp, end = config.marginEndDp.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = clock,
                color = iconColor,
                fontSize = ClockSize,
                fontWeight = FontWeight.Bold,
            )

            Box(modifier = Modifier.weight(1f))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                WifiIcon(color = iconColor, size = SignalSize)

                // Mặt nhân vật canh tâm vào mép trái icon pin -> đè lên nửa trái của pin
                // và tràn ra ngoài. Vẽ sau nên nằm trên.
                Box(
                    modifier = Modifier.padding(
                        start = if (emojiFrames.isEmpty()) 0.dp else (config.emojiSizeDp / 2).dp,
                    ),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    pinFrames.frameFor(percent)?.let { pin ->
                        Image(
                            bitmap = pin,
                            contentDescription = null,
                            modifier = Modifier.size(config.pinSizeDp.dp),
                            contentScale = ContentScale.Fit,
                        )
                    }
                    emojiFrames.frameFor(percent)?.let { face ->
                        Image(
                            bitmap = face,
                            contentDescription = null,
                            modifier = Modifier
                                .offset(x = -(config.emojiSizeDp / 2).dp)
                                .size(config.emojiSizeDp.dp),
                            contentScale = ContentScale.Fit,
                        )
                    }
                }

                if (config.showPercent) {
                    Text(
                        text = "$percent%",
                        color = iconColor,
                        fontSize = PercentSize,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

/**
 * Nền thanh. Ảnh thắng màu: có [StatusBarConfig.backgroundUri] hoặc ảnh trong catalog thì
 * vẽ ảnh, không thì mới rơi về gradient nhẹ dựng từ màu đơn sắc.
 */
@Composable
private fun StatusBarBackdrop(
    config: StatusBarConfig,
    modifier: Modifier = Modifier,
) {
    val catalog = rememberStatusBarCatalog()
    val background = remember(catalog, config.backgroundId, config.backgroundUri) {
        if (config.backgroundUri != null) null else catalog.firstOrNull { it.id == config.backgroundId }
    }

    val userPainter = rememberSampledPainter(
        uri = config.backgroundUri?.toUri(),
        maxSize = LocalConfiguration.current.screenWidthDp.dp,
    )
    if (userPainter != null) {
        Image(
            painter = userPainter,
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Crop,
        )
        return
    }

    // Nền phủ hết bề ngang màn -> decode đúng cỡ đó, không hơn.
    val art = rememberBackgroundBitmap(background, LocalConfiguration.current.screenWidthDp.dp)
    if (art != null) {
        Image(
            bitmap = art,
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Crop,
        )
        return
    }

    val colors = background?.composeColors?.takeIf { it.size >= 2 }
        ?: config.gradientComposeColors
    Box(modifier = modifier.background(Brush.horizontalGradient(colors)))
}

/** Catalog nằm trên đĩa/assets nên đọc ngoài main thread; chưa xong thì danh sách rỗng. */
@Composable
fun rememberStatusBarCatalog(): List<StatusBarBackground> {
    val context = LocalContext.current
    return produceState(initialValue = emptyList<StatusBarBackground>(), context) {
        value = withContext(Dispatchers.IO) { StatusBarCatalog.load(context) }
    }.value
}

/** Decode ngoài main thread; chưa xong thì null và nền tạm là gradient. */
@Composable
fun rememberBackgroundBitmap(
    background: StatusBarBackground?,
    /** Bề ngang chỗ sẽ vẽ. Ô thumbnail bé thì đừng đòi bitmap cỡ màn hình. */
    maxWidth: Dp,
): ImageBitmap? {
    val context = LocalContext.current
    val image = background?.image
    val targetPx = with(LocalDensity.current) { maxWidth.roundToPx().coerceAtLeast(1) }
    val state = produceState<ImageBitmap?>(initialValue = null, image, targetPx) {
        value = image?.let {
            withContext(Dispatchers.IO) {
                StatusBarCatalog.decodeImage(context, it, targetPx)?.asImageBitmap()
            }
        }
    }
    return state.value
}

/** Sóng wifi: 3 cung + chấm, vẽ tay để đổi màu theo [color] mà không cần bộ asset riêng. */
@Composable
fun WifiIcon(
    color: Color,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = this.size.width * 0.12f
        val cx = this.size.width / 2f
        val bottom = this.size.height * 0.86f

        repeat(3) { index ->
            val radius = this.size.width * (0.22f + index * 0.19f)
            drawArc(
                color = color,
                startAngle = 215f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(cx - radius, bottom - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        drawCircle(color = color, radius = stroke * 0.7f, center = Offset(cx, bottom))
    }
}

private val ClockSize = 13.sp
private val PercentSize = 12.sp
private val SignalSize = 15.dp

