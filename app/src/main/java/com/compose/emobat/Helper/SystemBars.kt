package com.compose.emobat.Helper

import android.annotation.SuppressLint
import android.content.Context

/**
 * Chiều cao thanh trạng thái của hệ thống, tính bằng px.
 *
 * Cửa sổ overlay (TYPE_APPLICATION_OVERLAY) nằm **dưới** lớp status bar của hệ thống: nền
 * do app vẽ thì hiện ra, nhưng đồng hồ/wifi/pin của máy vẫn vẽ chồng lên trên. Không có
 * cách nào tắt chúng nếu không có quyền hệ thống, nên thứ app vẽ phải né xuống dưới dải này.
 *
 * Đọc từ dimen nội bộ `android:status_bar_height`: WindowInsets chỉ có khi đã có cửa sổ
 * gắn vào, mà giá trị này cần từ lúc dựng layout params.
 */
@SuppressLint("InternalInsetResource", "DiscouragedApi")
fun Context.systemStatusBarHeightPx(): Int {
    val id = resources.getIdentifier("status_bar_height", "dimen", "android")
    if (id > 0) return resources.getDimensionPixelSize(id)
    // Máy lạ không khai dimen đó: 24dp là chiều cao chuẩn từ trước tới nay.
    return (DEFAULT_STATUS_BAR_DP * resources.displayMetrics.density).toInt()
}

private const val DEFAULT_STATUS_BAR_DP = 24f
