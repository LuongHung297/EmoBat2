package com.compose.emobat.ui.statusbar

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.compose.emobat.R
import com.compose.emobat.ui.components.BehaviorUi

/**
 * Bảng màu đang chỉnh: [Icon] = đồng hồ/wifi/icon pin, [Background] = nền thanh.
 * Cùng 1 dải màu, chỉ khác chỗ nhận giá trị khi bấm.
 */
enum class StatusBarTab(@StringRes val label: Int) {
    Icon(R.string.status_tab_icon),
    Background(R.string.status_tab_background),
}

/** Dải màu bấm nhanh, dùng chung cho cả 2 tab. */
val statusBarPalette = listOf(
    Color(0xFF111111),
    Color(0xFFFFFFFF),
    Color(0xFFFF3B30),
    Color(0xFF34C759),
    Color(0xFF2F6BFF),
    Color(0xFFFFD60A),
    Color(0xFFFF2D95),
    Color(0xFF00D1C1),
)

/** Số ô mỗi khối hiện trước khi phải bấm "See More". */
const val PACK_PREVIEW_COUNT = 4

const val BehaviorNotificationIcons = "notification_icons"
const val BehaviorShowPercent = "show_percent"
const val BehaviorClock24h = "clock_24h"
const val BehaviorHideShade = "hide_shade"
const val BehaviorHideLandscape = "hide_landscape"

val statusBarBehaviors = listOf(
    BehaviorUi(
        id = BehaviorNotificationIcons,
        emoji = "🔔",
        title = R.string.status_notif_icons,
        description = R.string.status_notif_icons_desc,
        iconBackground = Color(0xFFFFE0CC),
        needsNotificationAccess = true,
    ),
    BehaviorUi(
        id = BehaviorShowPercent,
        emoji = "🔢",
        title = R.string.status_show_percent,
        description = R.string.status_show_percent_desc,
        iconBackground = Color(0xFFE0D7FF),
    ),
    BehaviorUi(
        id = BehaviorClock24h,
        emoji = "🕘",
        title = R.string.status_clock_24h,
        description = R.string.status_clock_24h_desc,
        iconBackground = Color(0xFFCFE6FF),
    ),
    BehaviorUi(
        id = BehaviorHideShade,
        emoji = "🔽",
        title = R.string.status_hide_shade,
        description = R.string.status_hide_shade_desc,
        iconBackground = Color(0xFFFFE9B8),
    ),
    BehaviorUi(
        id = BehaviorHideLandscape,
        emoji = "📱",
        title = R.string.status_hide_landscape,
        description = R.string.status_hide_landscape_desc,
        iconBackground = Color(0xFFD3F5DD),
    ),
)
