package com.compose.emobat.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 1 show đã lưu trong thư viện.
 *
 * Cấu hình để nguyên chuỗi JSON thay vì tách thành cột: `ChargingShowConfig` có list
 * (màu nền, preset chữ) nên tách ra cũng phải TypeConverter, mà cùng chuỗi đó đang được
 * dùng cho `OverlayPreferences.activeShow` — giữ 1 chỗ serialize duy nhất thì thêm/bớt
 * field sau này không phải sửa schema.
 */
@Entity(tableName = "saved_shows")
data class SavedShowEntity(
    @PrimaryKey val id: String,
    val savedAt: Long,
    val name: String,
    val configJson: String,
)

/** 1 lần đọc pin. [timestamp] làm khoá luôn — 2 sample cùng mili giây là trùng. */
@Entity(tableName = "battery_samples")
data class BatterySampleEntity(
    @PrimaryKey val timestamp: Long,
    val percent: Int,
    val charging: Boolean,
    val temperatureC: Float,
)

/** 1 phiên sạc đã chốt. */
@Entity(tableName = "charge_events")
data class ChargeEventEntity(
    @PrimaryKey val endedAt: Long,
    val gainedPercent: Int,
    val durationMinutes: Int,
    val plug: String,
    val peakTemperatureC: Float,
)
