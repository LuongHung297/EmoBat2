package com.compose.emobat.ui.onboard

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.R
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.theme.AccentGreen
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.NavPurple

/** Độ mờ khi chưa đủ điều kiện đi tiếp. Vẫn bấm được — chỗ gọi tự quyết phản hồi gì. */
const val OnboardDisabledAlpha = 0.4f

/**
 * Nút đi tiếp của onboard, 2 kiểu do Remote Config chọn:
 * nút xanh cả bề ngang ([showContinue] = true) hoặc chữ + mũi tên ở góc phải.
 *
 * Kiểu là tham số chứ không đọc thẳng Remote Config trong này: màn nào cũng có `@Preview`,
 * mà Preview không có Firebase.
 *
 * [enabled] = false chỉ làm mờ đi, [onClick] vẫn chạy — nút chết không phản hồi thì người
 * dùng tưởng app treo, chỗ gọi cần cơ hội để nhắc (lắc danh sách chẳng hạn).
 */
@Composable
fun OnboardCta(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showContinue: Boolean = true,
    enabled: Boolean = true,
) {
    val alpha = if (enabled) 1f else OnboardDisabledAlpha

    if (showContinue) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .height(52.dp)
                .alpha(alpha)
                .neoBox(
                    backgroundColor = AccentGreen,
                    cornerRadius = 12.dp,
                    shadowOffsetY = 5.dp,
                )
                .noRippleClick(onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.onboard_continue),
                color = Ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
            )
        }
        return
    }

    Row(
        modifier = modifier
            .padding(end = 24.dp)
            .alpha(alpha)
            .noRippleClick(onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.onboard_get_started),
            color = NavPurple,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.width(8.dp))
        Image(
            painter = painterResource(R.drawable.ic_ob_next),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            contentScale = ContentScale.Fit,
        )
    }
}
