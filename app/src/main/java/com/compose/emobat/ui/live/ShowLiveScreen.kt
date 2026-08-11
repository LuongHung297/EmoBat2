package com.compose.emobat.ui.live

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.R
import com.compose.emobat.data.ChargingShowConfig
import com.compose.emobat.data.OverlayPreferences
import com.compose.emobat.data.rememberBatteryStatus
import com.compose.emobat.ui.charging.CenterArt
import com.compose.emobat.ui.charging.ChargingEffect
import com.compose.emobat.ui.charging.ChargingShowActivity
import com.compose.emobat.ui.charging.ShowBackground
import com.compose.emobat.ui.charging.captionText
import com.compose.emobat.ui.components.BackIcon
import com.compose.emobat.ui.components.ChevronIcon
import com.compose.emobat.ui.components.PhonePreview
import com.compose.emobat.ui.components.dashedBorder
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.diy.HorizontalLine
import com.compose.emobat.ui.home.toBackgroundBrush
import com.compose.emobat.ui.theme.AccentGreen
import com.compose.emobat.ui.theme.EmoBatTheme
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.ScreenCream

private val ScreenPadding = 20.dp

/** Bề ngang khung máy xem trước — vừa 1 màn không cần cuộn trên máy phổ thông. */
private val PreviewWidth = 168.dp

/**
 * Màn xác nhận sau khi bật show: nói rõ show nào đang chạy và chạy lúc nào,
 * vì show chỉ hiện lúc cắm sạc — không có màn này thì bấm Continue xong chẳng thấy gì đổi.
 */
@Composable
fun ShowLiveRoute(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onCustomize: () -> Unit = {},
    onAddEmojiBattery: () -> Unit = {},
) {
    val context = LocalContext.current
    val config = remember(context) { OverlayPreferences.get(context).activeShow }

    // Không có show (dữ liệu bị xoá giữa chừng) thì không có gì để khoe.
    if (config == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    ShowLiveScreen(
        config = config,
        modifier = modifier,
        onBack = onBack,
        onPreview = { ChargingShowActivity.launchTest(context) },
        onCustomize = onCustomize,
        onAddEmojiBattery = onAddEmojiBattery,
    )
}

@Composable
fun ShowLiveScreen(
    config: ChargingShowConfig,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onPreview: () -> Unit = {},
    onCustomize: () -> Unit = {},
    onAddEmojiBattery: () -> Unit = {},
) {
    val context = LocalContext.current
    val status = rememberBatteryStatus()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenCream)
            .statusBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = ScreenPadding, vertical = 12.dp)
                .size(36.dp)
                .neoBox(backgroundColor = Color.White, cornerRadius = 10.dp, shadowOffsetY = 3.dp)
                .noRippleClick(onBack),
            contentAlignment = Alignment.Center,
        ) {
            BackIcon(size = 15.dp)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_per_bag),
                contentDescription = null,
                modifier = Modifier.size(96.dp),
                contentScale = ContentScale.Fit,
            )

            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.live_title, config.name),
                color = Ink,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.live_body),
                color = Color(0xff5E5F6E),
                fontSize = 12.sp,
                lineHeight = 17.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(16.dp))
            // Cùng dữ liệu với màn sạc thật: pin, chữ, nền, hiệu ứng đều lấy từ config.
            PhonePreview(
                background = config.colors.toBackgroundBrush(),
                width = PreviewWidth,
                clock = null,
                percent = "${status.percent}%"
                    .takeIf { config.shows(ChargingShowConfig.TEXT_PERCENT) },
                caption = remember(status) { status.captionText(context) }
                    .takeIf { config.shows(ChargingShowConfig.TEXT_TIME_TO_FULL) },
                customLine = config.customLine.takeIf {
                    config.shows(ChargingShowConfig.TEXT_CUSTOM_LINE) &&
                        config.customLine.isNotBlank()
                },
                backgroundContent = {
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
                },
            ) {
                CenterArt(config = config, size = 72.dp)
            }

            Spacer(Modifier.height(18.dp))
            WideButton(
                icon = R.drawable.ic_preivew,
                label = stringResource(R.string.live_preview),
                background = AccentGreen,
                onClick = onPreview,
            )
            Spacer(Modifier.height(12.dp))
            WideButton(
                icon = R.drawable.ic_edit_pen,
                label = stringResource(R.string.live_customize),
                background = Color.White,
                onClick = onCustomize,
            )

            Spacer(Modifier.height(18.dp))
            HorizontalLine()
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.live_while_here),
                color = Ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.align(Alignment.Start),
            )

            Spacer(Modifier.height(10.dp))
            EmojiBatteryTeaser(onClick = onAddEmojiBattery)

            Spacer(Modifier.height(18.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

// ---- Thành phần ----

@Composable
private fun WideButton(
    @DrawableRes icon: Int,
    label: String,
    background: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .neoBox(backgroundColor = background, cornerRadius = 12.dp, shadowOffsetY = 5.dp)
            .noRippleClick(onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            contentScale = ContentScale.Fit,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            color = Ink,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** Gợi ý bán kèm icon nổi — viền đứt để tách hẳn khỏi 2 nút hành động chính ở trên. */
@Composable
private fun EmojiBatteryTeaser(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(12.dp))
            .neoBox(cornerRadius = 12.dp)
            .noRippleClick(onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_done_live),
            contentDescription = null,
            modifier = Modifier,
            contentScale = ContentScale.Fit,
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.live_emoji_title),
                color = Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.live_emoji_desc),
                color = Ink.copy(alpha = 0.55f),
                fontSize = 11.sp,
            )
        }
        Spacer(Modifier.width(8.dp))
        ChevronIcon()
    }
}

@Preview(showBackground = true, heightDp = 820)
@Composable
private fun ShowLiveScreenPreview() {
    EmoBatTheme {
        ShowLiveScreen(config = ChargingShowConfig.Sample)
    }
}
