package com.compose.emobat.ui.charging

import android.content.Context
import androidx.compose.ui.graphics.toArgb
import com.compose.emobat.data.ChargingShowConfig
import com.compose.emobat.data.DiyCatalog
import com.compose.emobat.ui.home.StyleUi

/**
 * Style trong catalog -> config chạy được.
 *
 * Ảnh lưu bằng **tên** resource: id `R.drawable.*` đổi sau mỗi lần build lại, config
 * đã lưu mà giữ id cũ sẽ trỏ nhầm sang ảnh khác.
 */
fun StyleUi.toChargingShowConfig(
    context: Context,
    soundOn: Boolean = true,
    showPercent: Boolean = true,
): ChargingShowConfig {
    val resName = preview
        .takeIf { it != 0 }
        ?.let { runCatching { context.resources.getResourceEntryName(it) }.getOrNull() }

    return ChargingShowConfig(
        name = name.substringBefore(" •"),
        backgroundColors = previewBackground.map { it.toArgb() },
        backgroundAsset = backgroundAsset,
        effectId = effectId,
        effectAsset = effectAsset,
        effectPlacement = effectPlacement,
        centerAsset = iconAsset,
        // Chỉ giữ ảnh res khi style chưa có icon trong thư mục, để không có 2 ảnh giữa màn.
        centerResName = resName.takeIf { iconAsset == null },
        textPresetIds = buildList {
            add(ChargingShowConfig.TEXT_CLOCK)
            if (showPercent) {
                add(ChargingShowConfig.TEXT_PERCENT)
                if (!minimalText) add(ChargingShowConfig.TEXT_TIME_TO_FULL)
            }
        },
        soundId = if (soundOn) soundId else ChargingShowConfig.SOUND_NONE,
        // Bắt buộc: ChargingSound phát theo `soundAsset`, `soundId` chỉ để nhận diện.
        // Thiếu dòng này là style dựng sẵn nào cũng câm.
        soundAsset = if (soundOn) soundAssetOf(context, soundId) else null,
    )
}

/** Đường dẫn file tiếng theo id, đọc từ cùng catalog mà DIY dùng — khỏi khai 2 nơi. */
private fun soundAssetOf(context: Context, soundId: String): String? {
    if (soundId == ChargingShowConfig.SOUND_NONE) return null
    return DiyCatalog.load(context).sounds.firstOrNull { it.id == soundId }?.asset
}
