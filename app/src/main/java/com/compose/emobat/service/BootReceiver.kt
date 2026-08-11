package com.compose.emobat.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Sau khi khởi động lại máy, service không tự sống lại — mà không có service thì
 * không ai bắt được lúc cắm sạc. Bật lại nếu người dùng đang để tính năng nào đó on.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        EmoBatteryService.startIfWanted(context.applicationContext)
    }
}
