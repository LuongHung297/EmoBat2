package com.compose.emobat.ui.onboard

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.compose.emobat.R
import com.compose.emobat.ui.theme.Ink

private val ScreenPadding = 24.dp

/**
 * Xác nhận đã chọn xong ngôn ngữ — bước cuối của onboard.
 *
 * @param languageLabel tên ngôn ngữ vừa chọn, ghép vào câu mô tả. Màn này mở ra sau khi
 *   ngôn ngữ đã được áp nên chữ ở đây đã là tiếng mới.
 */
@Composable
fun GetStartScreen(
    languageLabel: String,
    modifier: Modifier = Modifier,
    /** Kiểu nút đi tiếp: màn này là ob1, xem `show_btn_continue_ob1`. */
    showContinue: Boolean = true,
    /** Native dưới nút; truyền vào để file này không chạm SDK, `@Preview` mới chạy được. */
    nativeAd: @Composable () -> Unit = {},
    onContinue: () -> Unit = {},
) {
    BackHandler(enabled = true) { /* onboard đi 1 chiều, không quay lại màn chọn */ }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        Image(
            painter = painterResource(R.drawable.ic_getstart),
            contentDescription = null,
            contentScale = ContentScale.Fit,
        )

        Spacer(Modifier.weight(1f))
        Text(
            text = stringResource(R.string.get_start_title),
            color = Ink,
            fontSize = 24.sp,
            lineHeight = 31.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = ScreenPadding),
        )

        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.get_start_body, languageLabel),
            color = Ink,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = ScreenPadding + 8.dp),
        )

        Spacer(Modifier.weight(1.2f))
        OnboardCta(
            showContinue = showContinue,
            onClick = onContinue,
            modifier = Modifier.align(
                if (showContinue) Alignment.CenterHorizontally else Alignment.End,
            ),
        )

        Spacer(Modifier.height(12.dp))
        nativeAd()

        Spacer(Modifier.height(20.dp))
        Spacer(Modifier.navigationBarsPadding())
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun GetStartScreenPreview() {
    GetStartScreen(languageLabel = "English")
}
