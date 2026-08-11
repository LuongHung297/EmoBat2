package com.compose.emobat.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.compose.emobat.Helper.neoBox

/**
 * Khung điện thoại giả để xem charging show: dùng ở màn chi tiết và DIY Studio.
 * [center] là phần nội dung chính giữa (ảnh style hoặc emoji).
 */
@Composable
fun PhonePreview(
    background: Brush,
    modifier: Modifier = Modifier,
    width: Dp = 200.dp,
    /** Mỗi dòng chữ null = ẩn khỏi màn (bỏ chọn ở tab Text). */
    clock: String? = "9:41",
    percent: String? = null,
    caption: String? = null,
    customLine: String? = null,
    /** Ảnh/GIF người dùng chọn — vẽ đè lên nền gradient. */
    backgroundContent: (@Composable () -> Unit)? = null,
    center: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .width(width)
            .aspectRatio(0.5f)
            .neoBox(
                backgroundBrush = background,
                borderWidth = 5.dp,
                cornerRadius = 30.dp,
                shadowOffsetY = 6.dp,
            ),
    ) {
        backgroundContent?.invoke()
        PhoneContent(
            width = width,
            clock = clock,
            percent = percent,
            caption = caption,
            customLine = customLine,
            center = center,
        )
    }
}

@Composable
private fun PhoneContent(
    width: Dp,
    clock: String?,
    percent: String?,
    caption: String?,
    customLine: String?,
    center: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Loa thoại.
        Box(
            modifier = Modifier
                .width(width * 0.23f)
                .height(5.dp)
                .background(Color.White.copy(alpha = 0.45f), RoundedCornerShape(3.dp)),
        )
        if (clock != null) {
            Spacer(Modifier.height(16.dp))
            Text(text = clock, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.weight(1f))
        center()
        if (percent != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = percent,
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
            )
        }
        if (caption != null) {
            Text(
                text = caption,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 11.sp,
            )
        }
        if (customLine != null) {
            Text(
                text = customLine,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.weight(1f))
    }
}
