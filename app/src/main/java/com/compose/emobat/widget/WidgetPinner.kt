package com.compose.emobat.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import com.compose.emobat.ui.widgets.WidgetSize

/**
 * Ghim widget từ trong app.
 *
 * Chỉ chạy được từ API 26 và chỉ khi launcher hỗ trợ; Android không có cách nào đặt
 * thẳng widget lên màn hình chính mà không qua launcher. Trả false thì caller phải
 * bảo người dùng tự thêm bằng cách nhấn giữ màn hình chính.
 */
object WidgetPinner {

    fun requestPin(context: Context, size: WidgetSize): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = AppWidgetManager.getInstance(context) ?: return false
        if (!manager.isRequestPinAppWidgetSupported) return false

        val provider = ComponentName(context, providerFor(size))
        return runCatching { manager.requestPinAppWidget(provider, null, null) }
            .getOrDefault(false)
    }

    private fun providerFor(size: WidgetSize): Class<*> = when (size) {
        WidgetSize.Small -> BatteryWidgetSmall::class.java
        WidgetSize.Medium -> BatteryWidgetMedium::class.java
        WidgetSize.Pair -> BatteryWidgetPair::class.java
    }
}
