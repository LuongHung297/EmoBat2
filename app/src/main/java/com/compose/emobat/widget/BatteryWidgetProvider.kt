package com.compose.emobat.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.compose.emobat.MainActivity
import com.compose.emobat.R
import com.compose.emobat.data.BatteryStatus
import com.compose.emobat.data.OverlayPreferences
import com.compose.emobat.data.readBatteryStatus
import com.compose.emobat.ui.widgets.WidgetSize

/**
 * Widget pin trên màn hình chính.
 *
 * Hệ thống chỉ tự đánh thức widget khoảng 30 phút/lần — quá thưa cho một widget pin.
 * Nên khi [com.compose.emobat.service.EmoBatteryService] đang chạy, nó gọi [updateAll]
 * mỗi lần pin đổi để widget cập nhật ngay. Không có service thì rơi về nhịp hệ thống.
 *
 * Ba lớp con chỉ khác nhau ở cỡ; phần vẽ dùng chung [BatteryWidgetRenderer].
 */
abstract class BatteryWidgetProvider(private val size: WidgetSize) : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val views = buildViews(context, size, context.readBatteryStatus())
        appWidgetIds.forEach { id -> appWidgetManager.updateAppWidget(id, views) }
    }

    companion object {
        /**
         * Vẽ lại mọi widget đang đặt trên màn hình chính.
         * Gọi từ service mỗi lần nhận ACTION_BATTERY_CHANGED.
         */
        fun updateAll(context: Context, status: BatteryStatus) {
            val manager = AppWidgetManager.getInstance(context) ?: return

            sizes.forEach { (klass, size) ->
                val ids = runCatching {
                    manager.getAppWidgetIds(ComponentName(context, klass))
                }.getOrNull() ?: return@forEach
                if (ids.isEmpty()) return@forEach

                runCatching { manager.updateAppWidget(ids, buildViews(context, size, status)) }
            }
        }

        private fun buildViews(
            context: Context,
            size: WidgetSize,
            status: BatteryStatus,
        ): RemoteViews {
            val style = OverlayPreferences.get(context).widgetStyle
            val (widthPx, heightPx) = size.bitmapSize()
            return RemoteViews(context.packageName, R.layout.widget_battery).apply {
                setImageViewBitmap(
                    R.id.widget_image,
                    BatteryWidgetRenderer.render(context, style, size, status, widthPx, heightPx),
                )
                setOnClickPendingIntent(R.id.widget_image, openDashboard(context))
            }
        }

        /** Bấm widget -> mở thẳng màn Battery, không đổ về Home rồi bắt tự tìm. */
        private fun openDashboard(context: Context) = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.EXTRA_START_ROUTE, MainActivity.ROUTE_BATTERY)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        /** Cỡ bitmap từng loại. Giữ nhỏ: RemoteViews đi qua Binder, ảnh to bị chặn. */
        private fun WidgetSize.bitmapSize(): Pair<Int, Int> = when (this) {
            WidgetSize.Small -> 240 to 120
            WidgetSize.Medium -> 480 to 120
            WidgetSize.Pair -> 480 to 240
        }

        private val sizes = listOf(
            BatteryWidgetSmall::class.java to WidgetSize.Small,
            BatteryWidgetMedium::class.java to WidgetSize.Medium,
            BatteryWidgetPair::class.java to WidgetSize.Pair,
        )
    }
}

class BatteryWidgetSmall : BatteryWidgetProvider(WidgetSize.Small)

class BatteryWidgetMedium : BatteryWidgetProvider(WidgetSize.Medium)

class BatteryWidgetPair : BatteryWidgetProvider(WidgetSize.Pair)
