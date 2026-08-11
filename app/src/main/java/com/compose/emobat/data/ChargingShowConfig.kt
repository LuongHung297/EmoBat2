package com.compose.emobat.data

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

/**
 * Charging show đang được áp dụng — thứ vẽ ra khi cắm sạc.
 *
 * Lưu xuống SharedPreferences dưới dạng JSON nên phải là dữ liệu thuần:
 * màu là ARGB int, ảnh là chuỗi Uri, và ảnh trong app lưu **tên** resource chứ không
 * lưu id (id đổi sau mỗi lần build lại, config cũ sẽ trỏ nhầm ảnh).
 */
data class ChargingShowConfig(
    val name: String,
    /** 1 màu = nền phẳng, nhiều màu = gradient chéo. */
    val backgroundColors: List<Int>,
    val backgroundUri: String? = null,
    /** Nền dựng sẵn trong assets, vd "backgrounds/aurora.webm". Đè lên gradient. */
    val backgroundAsset: String? = null,
    val effectId: String = EFFECT_NONE,
    /** File Lottie/WebP trong assets/; null = dùng lớp hạt theo [effectId]. */
    val effectAsset: String? = null,
    /** Vùng vẽ của [effectAsset] — lưu theo show để đổi catalog không làm lệch show cũ. */
    val effectPlacement: EffectPlacement = EffectPlacement.Full,
    val emojiChar: String = "",
    val emojiUri: String? = null,
    /** Icon trong `emoji/` (id của [EmojiCatalog]). Ảnh giữa màn của style dựng sẵn + DIY. */
    val centerAsset: String? = null,
    /** Tên drawable trong app. Chỉ còn cho show cũ đã lưu trước khi chuyển sang [centerAsset]. */
    val centerResName: String? = null,
    val textPresetIds: List<String> = listOf(TEXT_PERCENT, TEXT_TIME_TO_FULL),
    val customLine: String = "",
    val soundId: String = SOUND_NONE,
    /** File tiếng dựng sẵn trong assets, vd "sound/coin.mp3". */
    val soundAsset: String? = null,
    /** File nhạc người dùng chọn; chỉ có khi [soundId] = [SOUND_MY_AUDIO]. */
    val soundUri: String? = null,
) {
    val colors: List<Color> get() = backgroundColors.map { Color(it) }

    fun shows(presetId: String): Boolean = presetId in textPresetIds

    /** Id drawable của ảnh giữa màn, 0 nếu không có / resource đã bị xoá. */
    @SuppressLint("DiscouragedApi")
    fun centerResId(context: Context): Int {
        val name = centerResName ?: return 0
        return runCatching {
            context.resources.getIdentifier(name, "drawable", context.packageName)
        }.getOrDefault(0)
    }

    fun toJson(): String = JSONObject().apply {
        put(KEY_NAME, name)
        put(KEY_COLORS, JSONArray(backgroundColors))
        put(KEY_BACKGROUND_URI, backgroundUri)
        put(KEY_BACKGROUND_ASSET, backgroundAsset)
        put(KEY_EFFECT, effectId)
        put(KEY_EFFECT_ASSET, effectAsset)
        put(KEY_EFFECT_PLACEMENT, effectPlacement.id)
        put(KEY_EMOJI_CHAR, emojiChar)
        put(KEY_EMOJI_URI, emojiUri)
        put(KEY_CENTER_ASSET, centerAsset)
        put(KEY_CENTER_RES, centerResName)
        put(KEY_TEXTS, JSONArray(textPresetIds))
        put(KEY_CUSTOM_LINE, customLine)
        put(KEY_SOUND, soundId)
        put(KEY_SOUND_ASSET, soundAsset)
        put(KEY_SOUND_URI, soundUri)
    }.toString()

    companion object {
        const val EFFECT_NONE = "none"

        const val SOUND_NONE = "none"
        const val SOUND_MY_AUDIO = "my_audio"

        // Id preset chữ, khớp assets/diy_catalog.json.
        const val TEXT_PERCENT = "show_percent"
        const val TEXT_TIME_TO_FULL = "time_to_full"
        const val TEXT_CUSTOM_LINE = "custom_line"
        const val TEXT_CLOCK = "clock"

        private const val KEY_NAME = "name"
        private const val KEY_COLORS = "colors"
        private const val KEY_BACKGROUND_URI = "backgroundUri"
        private const val KEY_BACKGROUND_ASSET = "backgroundAsset"
        private const val KEY_EFFECT = "effect"
        private const val KEY_EFFECT_ASSET = "effectAsset"
        private const val KEY_EFFECT_PLACEMENT = "effectPlacement"
        private const val KEY_EMOJI_CHAR = "emojiChar"
        private const val KEY_EMOJI_URI = "emojiUri"
        private const val KEY_CENTER_ASSET = "centerAsset"
        private const val KEY_CENTER_RES = "centerRes"
        private const val KEY_TEXTS = "texts"
        private const val KEY_CUSTOM_LINE = "customLine"
        private const val KEY_SOUND = "sound"
        private const val KEY_SOUND_ASSET = "soundAsset"
        private const val KEY_SOUND_URI = "soundUri"

        /** null nếu chưa lưu gì hoặc JSON hỏng (đổi format giữa các bản app). */
        fun fromJson(raw: String?): ChargingShowConfig? {
            if (raw.isNullOrBlank()) return null
            return runCatching {
                val json = JSONObject(raw)
                ChargingShowConfig(
                    name = json.optString(KEY_NAME),
                    backgroundColors = json.optJSONArray(KEY_COLORS).toIntList(),
                    backgroundUri = json.optStringOrNull(KEY_BACKGROUND_URI),
                    backgroundAsset = json.optStringOrNull(KEY_BACKGROUND_ASSET),
                    effectId = json.optString(KEY_EFFECT, EFFECT_NONE),
                    effectAsset = json.optStringOrNull(KEY_EFFECT_ASSET),
                    effectPlacement = EffectPlacement.of(json.optString(KEY_EFFECT_PLACEMENT)),
                    emojiChar = json.optString(KEY_EMOJI_CHAR),
                    emojiUri = json.optStringOrNull(KEY_EMOJI_URI),
                    centerAsset = json.optStringOrNull(KEY_CENTER_ASSET),
                    centerResName = json.optStringOrNull(KEY_CENTER_RES),
                    textPresetIds = json.optJSONArray(KEY_TEXTS).toStringList(),
                    customLine = json.optString(KEY_CUSTOM_LINE),
                    soundId = json.optString(KEY_SOUND, SOUND_NONE),
                    soundAsset = json.optStringOrNull(KEY_SOUND_ASSET),
                    soundUri = json.optStringOrNull(KEY_SOUND_URI),
                )
            }.getOrNull()
        }

        /** Data mẫu cho @Preview và cho lần chạy đầu khi chưa apply gì. */
        val Sample = ChargingShowConfig(
            name = "Neon Pulse",
            backgroundColors = listOf(0xFF7B61FF.toInt(), 0xFF3EC8E0.toInt()),
            effectId = "sparkle",
            emojiChar = "⚡",
        )

        private fun JSONObject.optStringOrNull(key: String): String? =
            if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() }

        private fun JSONArray?.toIntList(): List<Int> {
            if (this == null) return emptyList()
            return (0 until length()).map { optInt(it) }
        }

        private fun JSONArray?.toStringList(): List<String> {
            if (this == null) return emptyList()
            return (0 until length()).mapNotNull { optString(it).takeIf(String::isNotBlank) }
        }
    }
}
