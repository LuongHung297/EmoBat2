package com.compose.emobat.data

import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

/**
 * Kho vật liệu cho DIY Studio, đọc từ `assets/diy_catalog.json`.
 * Thiết kế thêm background/effect/emoji/sound chỉ cần sửa file JSON, không đụng code.
 */
data class DiyCatalog(
    val backgrounds: List<DiyBackground>,
    val effects: List<DiyEffect>,
    /** Icon nhân vật, đọc từ thư mục qua [EmojiCatalog] chứ không nằm trong JSON này. */
    val emojis: List<EmojiIcon>,
    val textPresets: List<DiyTextPreset>,
    val sounds: List<DiySound>,
) {
    companion object {
        private const val ASSET = "diy_catalog.json"

        @Volatile
        private var cached: DiyCatalog? = null

        /** Gọi cùng [EmojiCatalog.invalidate] sau khi thả bộ nội dung mới vào thư mục. */
        fun invalidate() {
            cached = null
        }

        /** Đọc + cache. Gọi ngoài main thread (đụng assets). */
        fun load(context: Context): DiyCatalog = cached ?: synchronized(this) {
            // Icon nằm ở thư mục nội dung nên phải ghép vào sau khi đọc JSON — bộ icon
            // thay được mà không đụng file catalog của DIY.
            cached ?: parse(readAsset(context))
                .copy(emojis = EmojiCatalog.load(context))
                .also { cached = it }
        }

        private fun readAsset(context: Context): JSONObject? = runCatching {
            context.applicationContext.assets.open(ASSET).use { stream ->
                JSONObject(stream.readBytes().decodeToString())
            }
        }.getOrNull()

        private fun parse(json: JSONObject?): DiyCatalog {
            if (json == null) return Fallback
            return DiyCatalog(
                backgrounds = json.optJSONArray("backgrounds").map { item ->
                    DiyBackground(
                        id = item.getString("id"),
                        name = item.getString("name"),
                        colors = item.colors(),
                        isPro = item.optBoolean("pro", false),
                        asset = item.optString("asset").takeIf { it.isNotBlank() },
                    )
                },
                effects = json.optJSONArray("effects").map { item ->
                    DiyEffect(
                        id = item.getString("id"),
                        name = item.getString("name"),
                        emoji = item.optString("emoji"),
                        colors = item.colors(),
                        isPro = item.optBoolean("pro", false),
                        asset = item.optString("asset").takeIf { it.isNotBlank() },
                        placement = EffectPlacement.of(item.optString("placement")),
                    )
                },
                emojis = emptyList(),
                textPresets = json.optJSONArray("textPresets").map { item ->
                    DiyTextPreset(id = item.getString("id"), label = item.getString("label"))
                },
                sounds = json.optJSONArray("sounds").map { item ->
                    DiySound(
                        id = item.getString("id"),
                        name = item.getString("name"),
                        isPro = item.optBoolean("pro", false),
                        asset = item.optString("asset").takeIf { it.isNotBlank() },
                    )
                },
            ).takeIf { it.isUsable() } ?: Fallback
        }

        // Không xét emojis: bộ icon đọc từ thư mục, ghép vào sau khi parse xong.
        private fun DiyCatalog.isUsable() =
            backgrounds.isNotEmpty() && effects.isNotEmpty()

        private inline fun <T> JSONArray?.map(transform: (JSONObject) -> T): List<T> {
            if (this == null) return emptyList()
            return (0 until length()).mapNotNull { index ->
                runCatching { transform(getJSONObject(index)) }.getOrNull()
            }
        }

        private fun JSONObject.colors(): List<Color> {
            val array = optJSONArray("colors") ?: return listOf(Color.Gray)
            return (0 until array.length()).mapNotNull { index ->
                runCatching { Color(AndroidColor.parseColor(array.getString(index))) }.getOrNull()
            }.ifEmpty { listOf(Color.Gray) }
        }

        /** Dùng khi thiếu/hỏng file JSON, và cho @Preview. */
        val Fallback = DiyCatalog(
            backgrounds = listOf(
                DiyBackground("aurora", "Aurora", listOf(Color(0xFF7B61FF), Color(0xFF3EC8E0))),
                DiyBackground("sunset", "Sunset", listOf(Color(0xFFFF9A5A), Color(0xFFFF4E8B))),
                DiyBackground("mint", "Mint", listOf(Color(0xFF00E5A0), Color(0xFF16C79A))),
            ),
            effects = listOf(
                DiyEffect("sparkle", "Sparkle", "✨", listOf(Color(0xFF3BE7C4), Color(0xFF12D7A8))),
                DiyEffect("bubbles", "Bubbles", "🫧", listOf(Color(0xFFA8C6FF), Color(0xFF7FA6FF))),
                DiyEffect("rain", "Rain", "🌧", listOf(Color(0xFF1F2933), Color(0xFF111827))),
                DiyEffect(
                    "fire",
                    "Fire",
                    "🔥",
                    listOf(Color(0xFFFFB45A), Color(0xFFFF6B2C)),
                    isPro = true,
                ),
                DiyEffect("none", "None", "✕", listOf(Color(0xFFECECEC))),
            ),
            emojis = emptyList(),
            textPresets = listOf(
                DiyTextPreset("show_percent", "Show %"),
                DiyTextPreset("time_to_full", "Time to full"),
                DiyTextPreset("custom_line", "Custom line"),
                DiyTextPreset("clock", "Clock"),
            ),
            sounds = listOf(
                DiySound("none", "None"),
                DiySound("coin", "Coin"),
                DiySound("zap", "Zap"),
                DiySound("meow", "Meow"),
                DiySound("my_audio", "My audio"),
            ),
        )
    }
}

/**
 * @param asset file trong `assets/`, vd "backgrounds/aurora.webm". Video (webm/mp4) hoặc
 *   ảnh động đều được; bỏ trống thì chỉ dùng gradient [colors]. Thiếu file thì cũng
 *   rơi về gradient nên khai sẵn trước khi có art vẫn an toàn.
 */
data class DiyBackground(
    val id: String,
    val name: String,
    val colors: List<Color>,
    val isPro: Boolean = false,
    val asset: String? = null,
)

/**
 * @param asset file trong `assets/`, vd "effects/fire.json" (Lottie) hoặc ".webp" động.
 *   Có file thì hiệu ứng là file đó; bỏ trống thì rơi về lớp hạt vẽ bằng code theo [id].
 * @param placement vùng vẽ của [asset]; lớp hạt luôn phủ kín nên không dùng tới.
 */
data class DiyEffect(
    val id: String,
    val name: String,
    val emoji: String,
    val colors: List<Color>,
    val isPro: Boolean = false,
    val asset: String? = null,
    val placement: EffectPlacement = EffectPlacement.Full,
)

data class DiyTextPreset(
    val id: String,
    val label: String,
)

/**
 * @param asset file trong `assets/`, vd "sound/coin.mp3". Thiết kế thả file vào rồi khai
 *   ở đây là chạy, không phải đụng code. Thiếu file thì im lặng, không crash.
 */
data class DiySound(
    val id: String,
    val name: String,
    val isPro: Boolean = false,
    val asset: String? = null,
)
