package com.compose.emobat.data

import android.os.BatteryManager
import androidx.annotation.StringRes
import com.compose.emobat.R

/** Trạng thái sạc đọc từ EXTRA_STATUS. */
enum class ChargingState(@StringRes val label: Int) {
    Charging(R.string.dash_state_charging),
    Full(R.string.dash_state_full),
    Discharging(R.string.dash_state_discharging),
    NotCharging(R.string.dash_state_not_charging),
    Unknown(R.string.dash_state_unknown);

    companion object {
        fun of(raw: Int) = when (raw) {
            BatteryManager.BATTERY_STATUS_CHARGING -> Charging
            BatteryManager.BATTERY_STATUS_FULL -> Full
            BatteryManager.BATTERY_STATUS_DISCHARGING -> Discharging
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> NotCharging
            else -> Unknown
        }
    }
}

/** Nguồn sạc đang cắm. */
enum class PlugType(@StringRes val label: Int) {
    None(R.string.dash_plug_none),
    Ac(R.string.dash_plug_ac),
    Usb(R.string.dash_plug_usb),
    Wireless(R.string.dash_plug_wireless),
    Dock(R.string.dash_plug_dock);

    companion object {
        fun of(raw: Int) = when (raw) {
            BatteryManager.BATTERY_PLUGGED_AC -> Ac
            BatteryManager.BATTERY_PLUGGED_USB -> Usb
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> Wireless
            8 /* BATTERY_PLUGGED_DOCK, hidden trước API 34 */ -> Dock
            else -> None
        }
    }
}

/** Sức khoẻ pin từ EXTRA_HEALTH. [isOk] dùng để tô màu. */
enum class BatteryHealth(@StringRes val label: Int, val isOk: Boolean) {
    Good(R.string.dash_health_good, true),
    Overheat(R.string.dash_health_overheat, false),
    Dead(R.string.dash_health_dead, false),
    OverVoltage(R.string.dash_health_over_voltage, false),
    Cold(R.string.dash_health_cold, false),
    Failure(R.string.dash_health_failure, false),
    Unknown(R.string.dash_health_unknown, true);

    companion object {
        fun of(raw: Int) = when (raw) {
            BatteryManager.BATTERY_HEALTH_GOOD -> Good
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> Overheat
            BatteryManager.BATTERY_HEALTH_DEAD -> Dead
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> OverVoltage
            BatteryManager.BATTERY_HEALTH_COLD -> Cold
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> Failure
            else -> Unknown
        }
    }
}

/**
 * Snapshot thông số pin.
 *
 * @param percent 0..100
 * @param temperatureC °C
 * @param voltageV V
 * @param designCapacityMah dung lượng thiết kế (đọc qua PowerProfile, có thể null)
 * @param chargeCounterMah điện tích còn lại trong pin (µAh/1000)
 * @param currentNowMa dòng tức thời, dương = đang nạp
 * @param timeToFullMinutes ước tính còn bao lâu đầy, null nếu không tính được
 */
data class BatteryStatus(
    val percent: Int = 0,
    val state: ChargingState = ChargingState.Unknown,
    val plug: PlugType = PlugType.None,
    val health: BatteryHealth = BatteryHealth.Unknown,
    val temperatureC: Float = 0f,
    val voltageV: Float = 0f,
    val technology: String = "",
    val designCapacityMah: Int? = null,
    val chargeCounterMah: Int? = null,
    val currentNowMa: Int? = null,
    val timeToFullMinutes: Int? = null,
) {
    val isCharging: Boolean get() = state == ChargingState.Charging || state == ChargingState.Full

    /** Nhiệt độ vượt ngưỡng nóng. */
    val isHot: Boolean get() = temperatureC >= HOT_TEMPERATURE_C

    companion object {
        const val HOT_TEMPERATURE_C = 40f

        /** Data mẫu cho @Preview — preview không đọc được pin thật. */
        val Sample = BatteryStatus(
            percent = 62,
            state = ChargingState.Charging,
            plug = PlugType.Ac,
            health = BatteryHealth.Good,
            temperatureC = 31f,
            voltageV = 4.12f,
            technology = "Li-ion",
            designCapacityMah = 4180,
            chargeCounterMah = 2591,
            currentNowMa = 1450,
            timeToFullMinutes = 72,
        )
    }
}
