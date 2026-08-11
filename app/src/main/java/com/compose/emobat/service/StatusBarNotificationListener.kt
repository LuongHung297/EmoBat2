package com.compose.emobat.service

import android.content.Context
import android.graphics.drawable.Icon
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat

/**
 * Nguồn icon thông báo cho thanh status bar tự chế.
 *
 * Thanh nằm đè lên status bar gốc nên che luôn icon thông báo của các app khác. Không có
 * cách nào cho chúng "lọt qua" — phải đọc danh sách rồi tự vẽ lại. Đó là việc của
 * NotificationListenerService; người dùng cấp riêng ở Cài đặt > Quyền truy cập thông báo.
 */
class StatusBarNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        publish()
    }

    override fun onListenerDisconnected() {
        StatusBarNotifications.update(emptyList())
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) = publish()

    override fun onNotificationRemoved(sbn: StatusBarNotification?) = publish()

    /**
     * Mỗi app 1 icon: nhóm hội thoại hay bắn nhiều notification cùng lúc, vẽ hết thì lấp
     * kín thanh. Bỏ luôn notification của chính app này — nó là badge của foreground service.
     */
    private fun publish() {
        val all = runCatching { activeNotifications }
            .getOrNull()
            .orEmpty()
            .asSequence()
            .filter { it.packageName != packageName }
            .distinctBy { it.packageName }
            .mapNotNull { it.notification?.smallIcon }
            .toList()
        StatusBarNotifications.update(all.take(MAX_ICONS), truncated = all.size > MAX_ICONS)
    }

    private companion object {
        /** Thanh chỉ rộng chừng ấy; hơn nữa là đè lên đồng hồ. */
        const val MAX_ICONS = 5
    }
}

/**
 * Chỗ để listener và [StatusBarAccessibilityService] gặp nhau — hai service riêng biệt,
 * không bind được vào nhau.
 *
 * Giữ [Icon] chứ không giữ Drawable: Icon không ôm Context nên để ở object tĩnh cũng
 * không rò bộ nhớ.
 */
object StatusBarNotifications {

    @Volatile
    var icons: List<Icon> = emptyList()
        private set

    /** Còn thông báo nữa mà [icons] đã bị cắt bớt — thanh vẽ thêm dấu tràn. */
    @Volatile
    var truncated: Boolean = false
        private set

    private val listeners = mutableSetOf<() -> Unit>()

    fun update(next: List<Icon>, truncated: Boolean = false) {
        icons = next
        this.truncated = truncated
        synchronized(listeners) { listeners.toList() }.forEach { it() }
    }

    fun addListener(listener: () -> Unit) {
        synchronized(listeners) { listeners += listener }
    }

    fun removeListener(listener: () -> Unit) {
        synchronized(listeners) { listeners -= listener }
    }

    /** Người dùng đã cấp quyền đọc thông báo chưa. */
    fun hasAccess(context: Context): Boolean =
        context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)
}
