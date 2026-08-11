package com.compose.emobat.ui.statusbar

import androidx.compose.ui.graphics.toArgb
import com.compose.emobat.data.StatusBarConfig
import com.compose.emobat.ui.home.StyleUi

/**
 * Áp theme lên thanh: nền + pack mặt + pack icon pin. Lề, cỡ và mấy công tắc hành vi là
 * thói quen của người dùng nên giữ nguyên.
 *
 * Ảnh trong catalog thắng; theme chưa có ảnh riêng thì rơi về màu đầu của
 * [StyleUi.previewBackground] và [StatusBarConfig] tự dựng gradient nhẹ từ đó.
 * Trường nào theme không khai thì giữ lựa chọn cũ, không xoá trắng.
 */
fun StyleUi.applyTo(base: StatusBarConfig): StatusBarConfig = base.copy(
    backgroundId = statusBarBackgroundId,
    // Ảnh người dùng tự chọn phải bỏ, không thì nó vẫn thắng theme vừa bấm.
    backgroundUri = null,
    backgroundColor = previewBackground.firstOrNull()?.toArgb() ?: base.backgroundColor,
    emojiPackId = statusBarEmojiPackId ?: base.emojiPackId,
    pinPackId = statusBarPinPackId ?: base.pinPackId,
)
