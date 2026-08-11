package com.compose.emobat.data

import android.content.Context
import com.compose.emobat.data.db.EmoBatDatabase
import com.compose.emobat.data.db.SavedShowEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

/** 1 show đã lưu trong thư viện. [id] sinh lúc lưu, dùng để sửa/xoá đúng bản. */
data class SavedShow(
    val id: String,
    val savedAt: Long,
    val config: ChargingShowConfig,
)

/**
 * Thư viện show của người dùng — thứ hiện ở tab "My DIY" bên Profile.
 *
 * Lưu trong Room. Mọi hàm là suspend: Room chặn truy vấn trên main thread, và đó là
 * điều tốt — trước đây phiên bản dùng file có thể đọc/ghi ngay trên main mà không ai báo.
 */
object ShowLibrary {

    /** Đổi là màn Profile tự vẽ lại, không phải đọc tay ở ON_RESUME. */
    fun observe(context: Context): Flow<List<SavedShow>> =
        dao(context).observeAll().map { rows -> rows.mapNotNull(::toSavedShow) }

    suspend fun load(context: Context): List<SavedShow> =
        dao(context).all().mapNotNull(::toSavedShow)

    /** Thêm mới, hoặc ghi đè nếu [id] đã có. */
    suspend fun save(
        context: Context,
        config: ChargingShowConfig,
        stamp: Long,
        id: String = stamp.toString(),
    ) {
        dao(context).upsert(
            SavedShowEntity(
                id = id,
                savedAt = stamp,
                name = config.name,
                configJson = config.toJson(),
            ),
        )
    }

    suspend fun remove(context: Context, id: String) = dao(context).delete(id)

    /** Mọi ảnh/GIF đang được thư viện + show đang bật tham chiếu. */
    suspend fun referencedMedia(context: Context): List<String?> {
        val active = OverlayPreferences.get(context).activeShow
        return (load(context).map { it.config } + listOfNotNull(active))
            .flatMap { listOf(it.backgroundUri, it.emojiUri, it.soundUri) }
    }

    /**
     * Nạp thư viện cũ (file JSON của bản trước) vào Room rồi xoá file.
     * Chạy 1 lần lúc khởi động; không có file thì không làm gì.
     */
    suspend fun migrateLegacyFile(context: Context) {
        val file = File(context.applicationContext.filesDir, LEGACY_FILE)
        if (!file.exists()) return
        runCatching {
            val json = org.json.JSONObject(file.readText())
            val items = json.optJSONArray("items") ?: return@runCatching
            (0 until items.length()).forEach { index ->
                val item = items.optJSONObject(index) ?: return@forEach
                val config = ChargingShowConfig.fromJson(item.optString("config"))
                    ?: return@forEach
                val savedAt = item.optLong("savedAt")
                save(context, config, savedAt, item.optString("id").ifBlank { savedAt.toString() })
            }
        }
        file.delete()
    }

    private const val LEGACY_FILE = "show_library.json"

    private fun dao(context: Context) =
        EmoBatDatabase.get(context).savedShowDao()

    private fun toSavedShow(row: SavedShowEntity): SavedShow? {
        val config = ChargingShowConfig.fromJson(row.configJson) ?: return null
        return SavedShow(id = row.id, savedAt = row.savedAt, config = config)
    }
}
