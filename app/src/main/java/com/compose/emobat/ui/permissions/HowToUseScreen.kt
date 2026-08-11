package com.compose.emobat.ui.permissions

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.R
import com.compose.emobat.ui.components.BackIcon
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.theme.AccentGreen
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.ScreenCream

private val ScreenPadding = 16.dp

/** Chiều cao khối nút nổi ở đáy, để phần cuộn chừa đúng chỗ đó. */
private val ButtonArea = 86.dp

/** 1 bước: câu mô tả + ảnh chụp màn hình minh hoạ. */
private data class HowToStep(@StringRes val text: Int, @DrawableRes val image: Int)

private val Steps = listOf(
    HowToStep(R.string.howto_step_1, R.drawable.featured_banner),
    HowToStep(R.string.howto_step_2, R.drawable.featured_banner_1),
    HowToStep(R.string.howto_step_3, R.drawable.featured_banner_2),
)

/**
 * Hướng dẫn bật dịch vụ trợ năng.
 *
 * Màn Cài đặt của Android chôn mục này khá sâu và mỗi hãng lại đặt một chỗ, nên chỉ đường
 * bằng ảnh trước khi ném người dùng sang đó.
 */
@Composable
fun HowToUseScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onContinue: () -> Unit = {},
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenCream)
            .statusBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .neoBox(
                            backgroundColor = Color.White,
                            borderWidth = 1.5.dp,
                            cornerRadius = 10.dp,
                            shadowOffsetY = 3.dp,
                        )
                        .noRippleClick(onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    BackIcon(tint = Ink)
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.howto_title),
                    color = Ink,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                )
            }

            Steps.forEachIndexed { index, step ->
                Text(
                    text = stringResource(step.text, index + 1),
                    color = Ink,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                )
                Image(
                    painter = painterResource(step.image),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .neoBox(
                            backgroundColor = Color.White,
                            cornerRadius = 14.dp,
                            shadowOffsetY = 4.dp,
                        ),
                    contentScale = ContentScale.FillWidth,
                )
            }

            // Chừa chỗ cho nút nổi, không thì ảnh cuối nằm khuất dưới nó.
            Spacer(Modifier.height(ButtonArea))
            Spacer(Modifier.navigationBarsPadding())
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                // Nền đặc: nội dung cuộn qua dưới nút.
                .background(ScreenCream)
                .padding(
                    start = ScreenPadding,
                    end = ScreenPadding,
                    top = 12.dp,
                    bottom = 16.dp,
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .neoBox(
                        backgroundColor = AccentGreen,
                        cornerRadius = 12.dp,
                        shadowOffsetY = 5.dp,
                    )
                    .noRippleClick(onContinue),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.onboard_continue),
                    color = Ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                )
            }
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun HowToUseScreenPreview() {
    HowToUseScreen()
}
