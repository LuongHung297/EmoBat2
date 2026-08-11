package com.compose.emobat.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.SurfaceCream
import com.compose.emobat.ui.theme.ToggleGreen
import com.compose.emobat.ui.theme.TrackGrey

/** Click không ripple — style neo-brutalism không cần hiệu ứng material. */
@Composable
fun Modifier.noRippleClick(onClick: () -> Unit): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick,
    )
}

/** Viền đứt nét cho các ô "thêm mới". */
fun Modifier.dashedBorder(
    color: Color = Ink,
    width: Dp = 2.dp,
    cornerRadius: Dp = 8.dp,
    dash: Dp = 7.dp,
    gap: Dp = 6.dp,
): Modifier = drawBehind {
    val strokePx = width.toPx()
    val radiusPx = cornerRadius.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(strokePx / 2f, strokePx / 2f),
        size = Size(size.width - strokePx, size.height - strokePx),
        cornerRadius = CornerRadius(radiusPx, radiusPx),
        style = Stroke(
            width = strokePx,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash.toPx(), gap.toPx())),
        ),
    )
}

/** Nhãn section chữ in hoa. */
@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = Ink,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = modifier,
    )
}

/** Switch viền đen, knob trắng. */
@Composable
fun NeoSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 48.dp,
    height: Dp = 28.dp,
    checkedColor: Color = ToggleGreen,
    uncheckedColor: Color = TrackGrey,
) {
    val trackPadding = 4.dp
    val thumbSize = height - trackPadding * 2 - 2.dp
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) width - trackPadding * 2 - thumbSize else 0.dp,
        label = "neoSwitchThumb",
    )

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .neoBox(
                backgroundColor = if (checked) checkedColor else uncheckedColor,
                borderWidth = 2.dp,
                shape = RoundedCornerShape(percent = 50),
                shadowOffsetY = 2.dp,
                contentPadding = PaddingValues(trackPadding),
            )
            .noRippleClick { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .background(Color.White, CircleShape)
                .border(BorderStroke(1.5.dp, Ink), CircleShape),
        )
    }
}

/**
 * Slider viền đen, track có thể là màu đơn hoặc gradient.
 * Kéo hoặc chạm đều đổi giá trị; [value] trong [0f, 1f].
 */
@Composable
fun NeoSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    trackBrush: Brush = SolidColor(ToggleGreen),
    trackBackground: Color = Color.White,
    trackHeight: Dp = 18.dp,
    thumbSize: Dp = 22.dp,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(thumbSize + 6.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        val trackWidth = maxWidth
        val widthPx = constraints.maxWidth.toFloat()
        val fraction = value.coerceIn(0f, 1f)

        fun updateFromX(x: Float) {
            if (widthPx <= 0f) return
            onValueChange((x / widthPx).coerceIn(0f, 1f))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .neoBox(
                    backgroundColor = trackBackground,
                    borderWidth = 2.dp,
                    shape = RoundedCornerShape(percent = 50),
                    shadowOffsetY = 2.dp,
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(trackBrush),
            )
        }

        Box(
            modifier = Modifier
                .offset(x = (trackWidth - thumbSize) * fraction)
                .size(thumbSize)
                .neoBox(
                    backgroundColor = Color.White,
                    borderWidth = 2.dp,
                    shape = CircleShape,
                    shadowOffsetY = 2.dp,
                ),
        )

        // Lớp bắt cử chỉ phủ toàn slider.
        Box(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(widthPx) {
                    detectTapGestures { offset -> updateFromX(offset.x) }
                }
                .pointerInput(widthPx) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        updateFromX(change.position.x)
                    }
                },
        )
    }
}

/** Segmented control: các lựa chọn nằm trong 1 khung viền đen. */
@Composable
fun <T> NeoSegmented(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    selectedColor: Color = ToggleGreen,
    containerColor: Color = SurfaceCream,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .neoBox(
                backgroundColor = containerColor,
                borderWidth = 2.dp,
                cornerRadius = 10.dp,
                shadowOffsetY = 4.dp,
                contentPadding = PaddingValues(4.dp),
            ),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .then(
                        if (isSelected) {
                            Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(selectedColor)
                                .border(BorderStroke(2.dp, Ink), RoundedCornerShape(7.dp))
                        } else {
                            Modifier
                        },
                    )
                    .noRippleClick { onSelect(option) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(option),
                    color = Ink,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }
}
