package com.compose.emobat.data

import android.content.Context
import android.graphics.Bitmap
import org.json.JSONObject

/**
 * Bộ nhân vật cho thanh status bar, khai báo bằng `trolls/catalog.json`.
 *
 * Mỗi pack là 1 nhân vật với 2 bộ 5 khung, đánh số theo mức pin từ cạn tới đầy:
 * `battery1..5` (icon pin) và `emoji1..5` (mặt biểu cảm). Khối EMOJI và khối PIN chọn pack
 * độc lập nhau — dùng mặt của pack này với icon pin của pack khác cũng được.
 */
object TrollCatalog {

    const val DIR = "trolls"
    private const val CATALOG = "catalog.json"

    /** Số khung mỗi bộ. Đổi con số này là phải đổi cả bộ art. */
    const val FRAMES = 5

    @Volatile
    private var cached: List<TrollPack>? = null

    /** Đọc + cache. Gọi ngoài main thread lần đầu (đụng đĩa/assets). */
    fun load(context: Context): List<TrollPack> = cached ?: synchronized(this) {
        cached ?: parse(LocalAssets.readText(context, DIR, CATALOG)).also { cached = it }
    }

    /** Gọi sau khi thay file trong thư mục để lần đọc sau lấy bản mới. */
    fun invalidate() {
        cached = null
        LocalAssets.clear()
    }

    fun find(context: Context, id: String?): TrollPack? {
        if (id == null) return null
        return load(context).firstOrNull { it.id == id }
    }

    /** Pack mặc định khi config chưa chọn gì / id không còn tồn tại. */
    fun default(context: Context): TrollPack? = load(context).firstOrNull()

    /**
     * Nạp cả 5 khung của 1 bộ. Trả rỗng nếu thiếu file — chỗ gọi tự rơi về không vẽ gì.
     *
     * Nạp cả bộ 1 lần thay vì từng khung: mức pin nhảy liên tục, decode lúc đang vẽ là giật.
     */
    fun frames(context: Context, packId: String?, kind: TrollFrame, targetPx: Int): List<Bitmap> {
        val pack = find(context, packId) ?: return emptyList()
        return (1..FRAMES).mapNotNull {
            LocalAssets.decode(context, DIR, pack.assetOf(kind, it), targetPx)
        }
    }

    private fun parse(raw: String?): List<TrollPack> {
        val json = raw?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return emptyList()
        val array = json.optJSONArray("packs") ?: return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            runCatching {
                val item = array.getJSONObject(index)
                TrollPack(
                    id = item.getString("id"),
                    name = item.optString("name").takeIf { it.isNotBlank() } ?: item.getString("id"),
                    isPro = item.optBoolean("pro", false),
                )
            }.getOrNull()
        }
    }
}

/** Bộ ảnh trong 1 pack. */
enum class TrollFrame(val prefix: String) {
    Battery("battery"),
    Emoji("emoji"),
}

/**
 * 1 nhân vật. Ảnh không khai trong JSON mà suy ra từ [id] theo quy ước
 * `<id>/battery<N>.png`, `<id>/emoji<N>.png` — bớt 10 dòng đường dẫn cho mỗi pack.
 */
data class TrollPack(
    val id: String,
    val name: String,
    val isPro: Boolean = false,
) {
    fun assetOf(kind: TrollFrame, frame: Int): String = "$id/${kind.prefix}$frame.png"

    /** Khung đại diện trong lưới chọn: pin đầy / mặt vui nhất. */
    fun thumbnailOf(kind: TrollFrame): String = assetOf(kind, TrollCatalog.FRAMES)

    companion object {
        /**
         * Khung ứng với mức pin, 0-based.
         *
         * 5 khung chia đều 5 mức 20%: dưới 20 là khung cạn nhất, từ 80 trở lên là khung đầy.
         */
        fun frameIndex(percent: Int): Int =
            (percent / 20).coerceIn(0, TrollCatalog.FRAMES - 1)
    }
}
