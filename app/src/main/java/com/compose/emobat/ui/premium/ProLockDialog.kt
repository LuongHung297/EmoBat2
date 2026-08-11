package com.compose.emobat.ui.premium

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.R
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.theme.AccentGreen
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.ScreenCream

/**
 * Hộp thoại mở khoá: xem 1 quảng cáo cho riêng món này, hoặc mua Pro để mở hết.
 *
 * Chỉ hiện khi có món đang chờ mở khoá, nên gọi vô điều kiện ở cuối màn cũng được.
 */
@Composable
fun ProLockDialog(
    holder: ProLockHolder,
    onOpenPremium: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (holder.pending == null) return

    Dialog(onDismissRequest = holder.onDismiss) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .neoBox(
                    backgroundColor = ScreenCream,
                    cornerRadius = 18.dp,
                    shadowOffsetY = 6.dp,
                    contentPadding = PaddingValues(20.dp),
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.lock_title),
                color = Ink,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.lock_body),
                color = Ink.copy(alpha = 0.75f),
                fontSize = 12.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(18.dp))
            DialogButton(
                text = stringResource(R.string.lock_watch_ad),
                background = AccentGreen,
                onClick = holder.onWatchAd,
            )
            Spacer(Modifier.height(10.dp))
            DialogButton(
                text = stringResource(R.string.lock_get_pro),
                background = Color.White,
                onClick = {
                    holder.onDismiss()
                    onOpenPremium()
                },
            )

            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.lock_not_now),
                color = Ink.copy(alpha = 0.55f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.noRippleClick(holder.onDismiss),
            )
        }
    }
}

@Composable
private fun DialogButton(text: String, background: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .neoBox(
                backgroundColor = background,
                cornerRadius = 12.dp,
                shadowOffsetY = 4.dp,
            )
            .noRippleClick(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = Ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
        )
    }
}

/**
 * Huy hiệu ổ khoá, nhô ra đúng góc phải trên của ô.
 *
 * Chỗ gọi phải đặt nó trong 1 Box **không** bị cắt (đừng để chung với `neoBox` mặc định),
 * không thì nửa nhô ra bị xén mất.
 */
@Composable
fun ProLockBadge(modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Image(
        painter = painterResource(R.drawable.ic_lock_pri),
        contentDescription = stringResource(R.string.lock_title),
        modifier = modifier
            .offset(x = size / 3, y = -size / 3)
            .size(size),
        contentScale = ContentScale.Fit,
    )
}

@Preview
@Composable
private fun DialogButtonPreview() {
    DialogButton(text = "Watch ad to unlock", background = AccentGreen, onClick = {})
}
