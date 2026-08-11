package com.compose.emobat.ui.legal

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.R
import com.compose.emobat.ui.components.BackIcon
import com.compose.emobat.ui.components.ChevronIcon
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.ScreenCream

private val ScreenPadding = 16.dp

/**
 * 2 trang pháp lý.
 *
 * Địa chỉ nằm ở `app_config.xml` cùng chỗ với id quảng cáo và id sản phẩm — đổi domain hay
 * dựng bản cho app khác chỉ phải sửa file đó.
 */
enum class LegalPage(@StringRes val title: Int, @StringRes val url: Int) {
    Terms(R.string.legal_terms, R.string.term_of_use_url),
    Privacy(R.string.legal_privacy, R.string.privacy_policy_url);

    companion object {
        /** Đọc lại từ tham số route; tên lạ thì về trang đầu thay vì crash. */
        fun of(name: String?): LegalPage = entries.firstOrNull { it.name == name } ?: Terms
    }
}

/**
 * Danh sách 2 mục pháp lý, bấm là mở trình duyệt.
 *
 * Không nhúng WebView: văn bản pháp lý là trang web thật, đọc bằng trình duyệt thì có sẵn
 * zoom, chọn chữ, dịch — app không cần dựng lại mấy thứ đó.
 */
@Composable
fun LegalScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onOpen: (LegalPage) -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenCream)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenPadding, vertical = 12.dp),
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
                text = stringResource(R.string.legal_title),
                color = Ink,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenPadding)
                .neoBox(
                    backgroundColor = Color.White,
                    cornerRadius = 14.dp,
                    shadowOffsetY = 5.dp,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                ),
        ) {
            LegalPage.entries.forEachIndexed { index, page ->
                LegalRow(title = stringResource(page.title), onClick = { onOpen(page) })
                if (index != LegalPage.entries.lastIndex) {
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .height(1.dp)
                            .background(Ink.copy(alpha = 0.12f)),
                    )
                }
            }
        }
    }
}

/** Hàng bấm được: tên bên trái, mũi ">" bên phải — giống các hàng bên Settings. */
@Composable
private fun LegalRow(title: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .noRippleClick(onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = Ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        ChevronIcon()
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun LegalScreenPreview() {
    LegalScreen()
}
