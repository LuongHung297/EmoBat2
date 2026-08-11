package com.compose.emobat.Helper

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Khung "neo-brutalism": viền đen + đổ bóng cứng (hard shadow) lệch sang phải và xuống dưới.
 *
 * Thứ tự vẽ: shadow -> background -> border -> clip -> contentPadding.
 *
 * @param backgroundColor màu nền bên trong khung
 * @param borderColor màu viền
 * @param borderWidth độ dày viền
 * @param cornerRadius bo góc (bỏ qua nếu truyền [shape])
 * @param shape hình dạng khung; mặc định RoundedCornerShape(cornerRadius)
 * @param shadowColor màu bóng
 * @param shadowOffsetY độ lệch bóng xuống dưới
 * @param shadowOffsetX độ lệch bóng sang phải; mặc định bằng [shadowOffsetY] để bóng đổ chéo đều
 * @param reserveShadowSpace true = chừa chỗ cho bóng trong layout, bóng không đè lên view kế bên
 * @param clipContent true = cắt nội dung theo [shape]
 * @param contentPadding padding áp dụng bên trong khung
 */
fun Modifier.neoBox(
    backgroundColor: Color = Color.White,
    backgroundBrush: Brush? = null,
    borderColor: Color = Color.Black,
    borderWidth: Dp = 2.dp,
    cornerRadius: Dp = 16.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    shadowColor: Color = Color.Black,
    // Y đứng trước X để X lấy được Y làm mặc định: mọi chỗ đang gọi chỉ truyền Y.
    shadowOffsetY: Dp = 4.dp,
    shadowOffsetX: Dp = shadowOffsetY,
    reserveShadowSpace: Boolean = true,
    clipContent: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(0.dp),
): Modifier = this
    .then(
        if (reserveShadowSpace) {
            Modifier.padding(end = shadowOffsetX, bottom = shadowOffsetY)
        } else {
            Modifier
        }
    )
    .neoShadow(
        shape = shape,
        shadowColor = shadowColor,
        shadowOffsetX = shadowOffsetX,
        shadowOffsetY = shadowOffsetY,
    )
    .then(
        if (backgroundBrush != null) {
            Modifier.background(backgroundBrush, shape)
        } else {
            Modifier.background(backgroundColor, shape)
        }
    )
    .border(borderWidth, borderColor, shape)
    .then(if (clipContent) Modifier.clip(shape) else Modifier)
    .padding(contentPadding)

/**
 * Chỉ vẽ bóng cứng phía sau, không đụng tới nền/viền.
 * Dùng khi muốn tự quản lý background (ảnh, gradient, Brush...).
 */
fun Modifier.neoShadow(
    shape: Shape = RoundedCornerShape(16.dp),
    shadowColor: Color = Color.Black,
    shadowOffsetY: Dp = 4.dp,
    shadowOffsetX: Dp = shadowOffsetY,
): Modifier = this.drawBehind {
    if (shadowOffsetX == 0.dp && shadowOffsetY == 0.dp) return@drawBehind
    translate(left = shadowOffsetX.toPx(), top = shadowOffsetY.toPx()) {
        drawOutline(
            outline = shape.createOutline(size, layoutDirection, this),
            color = shadowColor,
        )
    }
}

/** Overload tiện dụng khi chỉ cần bo góc đều. */
fun Modifier.neoShadow(
    cornerRadius: Dp,
    shadowColor: Color = Color.Black,
    shadowOffsetY: Dp = 4.dp,
    shadowOffsetX: Dp = shadowOffsetY,
): Modifier = neoShadow(
    shape = RoundedCornerShape(cornerRadius),
    shadowColor = shadowColor,
    shadowOffsetY = shadowOffsetY,
    shadowOffsetX = shadowOffsetX,
)

/** Preset: card lớn như banner "Featured". */
fun Modifier.neoCard(
    backgroundColor: Color = Color.White,
    contentPadding: PaddingValues = PaddingValues(12.dp),
): Modifier = neoBox(
    backgroundColor = backgroundColor,
    borderWidth = 2.dp,
    cornerRadius = 18.dp,
    shadowOffsetY = 5.dp,
    contentPadding = contentPadding,
)

/** Preset: chip/badge nhỏ, bóng mỏng. */
fun Modifier.neoChip(
    backgroundColor: Color = Color.White,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
): Modifier = neoBox(
    backgroundColor = backgroundColor,
    borderWidth = 1.5.dp,
    cornerRadius = 8.dp,
    shadowOffsetY = 2.dp,
    contentPadding = contentPadding,
)
