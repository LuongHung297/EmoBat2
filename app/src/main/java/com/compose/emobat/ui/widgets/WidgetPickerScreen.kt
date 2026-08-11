package com.compose.emobat.ui.widgets

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.Image
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.R
import android.widget.Toast
import com.compose.emobat.data.BatteryStatus
import com.compose.emobat.data.OverlayPreferences
import com.compose.emobat.widget.BatteryWidgetRenderer
import com.compose.emobat.widget.WidgetPinner
import com.compose.emobat.data.rememberBatteryStatus
import com.compose.emobat.ui.components.BackIcon
import com.compose.emobat.ui.components.NeoSegmented
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.theme.AccentGreen
import com.compose.emobat.ui.theme.ChipYellow
import com.compose.emobat.ui.theme.EmoBatTheme
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.ScreenCream
import com.compose.emobat.ui.theme.ToggleGreen

private val ScreenPadding = 16.dp

/** Cỡ widget trên màn hình chính. */
enum class WidgetSize(@StringRes val label: Int) {
    Small(R.string.widget_size_small),
    Medium(R.string.widget_size_medium),
    Pair(R.string.widget_size_pair),
}

/**
 * Kiểu vẽ của widget.
 *
 * [isPro] chỉ còn là dữ liệu: phần khoá theo Pro đã gỡ, mọi kiểu chọn được hết. Giữ cờ lại
 * để sau này bật khoá không phải khai lại từ đầu.
 */
enum class WidgetStyle(@StringRes val label: Int, val isPro: Boolean = false) {
    EmojiFace(R.string.widget_style_emoji),
    Ring(R.string.widget_style_ring),
    ClassicBar(R.string.widget_style_bar),
    Capsule(R.string.widget_style_capsule),
    HeartLevel(R.string.widget_style_heart),
    PetLevel(R.string.widget_style_pet, isPro = true),
    LiquidJar(R.string.widget_style_jar, isPro = true),
}

@Composable
fun WidgetPickerRoute(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onOpenPro: () -> Unit = {},
) {
    val context = LocalContext.current
    // % thật để xem trước đúng thứ sẽ hiện trên màn hình chính.
    val status = rememberBatteryStatus()

    WidgetPickerScreen(
        status = status,
        modifier = modifier,
        onBack = onBack,
        onOpenPro = onOpenPro,
        onAddToHomeScreen = { style, size ->
            // Provider đọc kiểu từ prefs lúc vẽ, nên phải ghi trước khi ghim.
            OverlayPreferences.get(context).widgetStyle = style
            val pinned = WidgetPinner.requestPin(context, size)
            Toast.makeText(
                context,
                context.getString(
                    if (pinned) R.string.widget_pin_sent else R.string.widget_pin_unsupported,
                ),
                Toast.LENGTH_LONG,
            ).show()
        },
    )
}

@Composable
fun WidgetPickerScreen(
    status: BatteryStatus,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onOpenPro: () -> Unit = {},
    onAddToHomeScreen: (WidgetStyle, WidgetSize) -> Unit = { _, _ -> },
) {
    var size by rememberSaveable { mutableStateOf(WidgetSize.Small) }
    var style by rememberSaveable { mutableStateOf(WidgetStyle.EmojiFace) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenCream)
            .statusBarsPadding(),
    ) {
        WidgetTopBar(percent = status.percent, onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding),
        ) {
            Spacer(Modifier.height(4.dp))
            NeoSegmented(
                options = WidgetSize.entries,
                selected = size,
                onSelect = { size = it },
                label = { stringResource(it.label) },
                containerColor = Color.White,
            )

            Spacer(Modifier.height(16.dp))
            WidgetStyle.entries.chunked(GridColumns).forEach { row ->
                Row(
                    modifier = Modifier.padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    row.forEach { item ->
                        StyleCell(
                            style = item,
                            size = size,
                            status = status,
                            selected = item == style,
                            onClick = {
                                style = item
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(GridColumns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            Spacer(Modifier.height(12.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenPadding, vertical = 12.dp)
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .neoBox(
                        backgroundColor = AccentGreen,
                        cornerRadius = 12.dp,
                        shadowOffsetY = 5.dp,
                    )
                    .noRippleClick { onAddToHomeScreen(style, size) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(text = "+", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.widget_add),
                    color = Ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

private const val GridColumns = 2

@Composable
private fun WidgetTopBar(percent: Int, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .neoBox(backgroundColor = Color.White, cornerRadius = 10.dp, shadowOffsetY = 3.dp)
                .noRippleClick(onBack),
            contentAlignment = Alignment.Center,
        ) {
            BackIcon(size = 15.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = stringResource(R.string.widget_title),
                color = Ink,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.widget_subtitle, percent),
                color = Ink.copy(alpha = 0.55f),
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun StyleCell(
    style: WidgetStyle,
    size: WidgetSize,
    status: BatteryStatus,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .neoBox(
                backgroundColor = Color.White,
                borderColor = if (selected) ToggleGreen else Ink,
                borderWidth = if (selected) 3.dp else 2.dp,
                cornerRadius = 14.dp,
                shadowOffsetY = if (selected) 5.dp else 3.dp,
                contentPadding = PaddingValues(12.dp),
            )
            .noRippleClick(onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            contentAlignment = Alignment.Center,
        ) {
            WidgetPreview(style = style, size = size, status = status)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(style.label),
            color = Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/**
 * Xem trước bằng **chính renderer của widget thật** — không vẽ lại bằng Compose.
 * Nhờ vậy thêm kiểu mới chỉ phải viết 1 chỗ, và cái xem thử luôn khớp cái chạy thật.
 */
@Composable
private fun WidgetPreview(style: WidgetStyle, size: WidgetSize, status: BatteryStatus) {
    val context = LocalContext.current
    val bitmap = remember(style, size, status.percent, status.temperatureC) {
        BatteryWidgetRenderer
            .render(context, style, size, status, PreviewWidthPx, PreviewHeightPx)
            .asImageBitmap()
    }
    Image(
        bitmap = bitmap,
        contentDescription = null,
        modifier = Modifier.fillMaxWidth(),
        contentScale = ContentScale.Fit,
    )
}

private const val PreviewWidthPx = 320
private const val PreviewHeightPx = 160

/**
 * Widget của Android chỉ được hệ thống đánh thức khoảng 15 phút/lần. Phải nói trước,
 * không thì người dùng tưởng app hỏng khi thấy % đứng yên.
 */
@Composable
private fun RefreshNote() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ChipYellow.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(12.dp),
    ) {
        Text(text = "ℹ️", fontSize = 13.sp)
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.widget_refresh_note),
            color = Ink.copy(alpha = 0.7f),
            fontSize = 11.sp,
            lineHeight = 16.sp,
        )
    }
}


/**
 * `WidgetPickerScreen` nhận [BatteryStatus] từ ngoài nên preview thẳng được.
 * Trên máy thật % lấy từ pin; ở đây là data mẫu 62%.
 */
@Preview(name = "Battery widgets", showBackground = true, heightDp = 820)
@Composable
private fun WidgetPickerPreview() {
    EmoBatTheme {
        WidgetPickerScreen(status = BatteryStatus.Sample)
    }
}
