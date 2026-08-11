package com.compose.emobat.data

import android.content.Context
import org.json.JSONObject

/**
 * Bộ icon nhân vật vẽ giữa màn sạc — dùng cho cả style dựng sẵn lẫn DIY.
 *
 * Đọc qua [LocalAssets] nên thứ tự nguồn là `filesDir/emoji` -> `assets/emoji`: bản đóng
 * kèm APK chỉ là mẫu, sau này thả nguyên bộ vào thư mục là dùng được ngay, không build lại.
 */
object EmojiCatalog {

    const val DIR = "emoji"
    private const val CATALOG = "catalog.json"

    @Volatile
    private var cached: List<EmojiIcon>? = null

    /** Đọc + cache. Gọi ngoài main thread (đụng assets/ổ đĩa). */
    fun load(context: Context): List<EmojiIcon> = cached ?: synchronized(this) {
        cached ?: parse(LocalAssets.readText(context, DIR, CATALOG)).also { cached = it }
    }

    /** Gọi sau khi thả bộ icon mới vào [LocalAssets.dir]. */
    fun invalidate() {
        cached = null
    }

    fun find(context: Context, id: String?): EmojiIcon? =
        id?.let { key -> load(context).firstOrNull { it.id == key } }

    private fun parse(raw: String?): List<EmojiIcon> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONObject(raw).optJSONArray("emojis") ?: return emptyList()
            (0 until array.length()).mapNotNull { index ->
                runCatching {
                    val item = array.getJSONObject(index)
                    val id = item.getString("id")
                    EmojiIcon(
                        id = id,
                        name = item.optString("name").ifBlank { id },
                        isPro = item.optBoolean("pro", false),
                    )
                }.getOrNull()
            }
        }.getOrDefault(emptyList())
    }
}

/**
 * 1 icon trong [EmojiCatalog].
 *
 * Không lưu đuôi file: [LocalAssets] tự dò `.webp/.png/...`, nên thay ảnh bằng định dạng
 * khác không phải sửa catalog.
 */
data class EmojiIcon(
    val id: String,
    val name: String,
    val isPro: Boolean = false,
) {
    /** Tên truyền cho [LocalAssets.decode] — cũng là thứ lưu xuống config. */
    val asset: String get() = id
}
