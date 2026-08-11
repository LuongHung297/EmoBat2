package com.compose.emobat.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import org.json.JSONObject
import java.io.File

/**
 * Kho ảnh nền cho status bar, khai báo bằng `status_bg/catalog.json`.
 *
 * Nguồn đọc, theo đúng thứ tự:
 * 1. `filesDir/status_bg/` — chỗ thật của bộ ảnh sau này (tải về / giải nén vào đây).
 * 2. `assets/status_bg/` — bản đóng gói kèm APK, dùng khi thư mục trên còn trống.
 * 3. `res/drawable-*` — chỉ để bộ mẫu `bg_status_*` hiện tại chạy được ngay.
 *
 * Nghĩa là code đã đọc từ thư mục từ bây giờ: thả file + sửa JSON là xong, không đụng res.
 */
object StatusBarCatalog {

    const val DIR = "status_bg"
    private const val CATALOG = "catalog.json"

    @Volatile
    private var cached: List<StatusBarBackground>? = null

    /** Thư mục ảnh nền trong bộ nhớ riêng của app. */
    fun dir(context: Context): File = LocalAssets.dir(context, DIR)

    /** Đọc + cache. Gọi ngoài main thread lần đầu (đụng đĩa/assets). */
    fun load(context: Context): List<StatusBarBackground> = cached ?: synchronized(this) {
        cached ?: parse(LocalAssets.readText(context, DIR, CATALOG)).also { cached = it }
    }

    /** Gọi sau khi thay file trong [dir] để lần đọc sau lấy bản mới. */
    fun invalidate() {
        cached = null
        LocalAssets.clear()
    }

    fun find(context: Context, id: String?): StatusBarBackground? {
        if (id == null) return null
        return load(context).firstOrNull { it.id == id }
    }

    /** Decode ảnh nền về cỡ cần vẽ. null nếu không tìm thấy. */
    fun decodeImage(context: Context, image: String, targetPx: Int): Bitmap? =
        LocalAssets.decode(context, DIR, image, targetPx)

    // ---- JSON ----

    private fun parse(raw: String?): List<StatusBarBackground> {
        val json = raw?.let { runCatching { JSONObject(it) }.getOrNull() }
        val array = json?.optJSONArray("backgrounds") ?: return Fallback
        val items = (0 until array.length()).mapNotNull { index ->
            runCatching {
                val item = array.getJSONObject(index)
                StatusBarBackground(
                    id = item.getString("id"),
                    name = item.getString("name"),
                    image = item.image(),
                    colors = item.colors(),
                    isPro = item.optBoolean("pro", false),
                )
            }.getOrNull()
        }
        return items.ifEmpty { Fallback }
    }

    /** Nhận cả `"parts": [...]` của format cũ — lấy phần tử đầu, phần còn lại bỏ qua. */
    private fun JSONObject.image(): String? {
        optString("image").takeIf { it.isNotBlank() }?.let { return it }
        val parts = optJSONArray("parts") ?: return null
        return (0 until parts.length()).firstNotNullOfOrNull {
            parts.optString(it).takeIf(String::isNotBlank)
        }
    }

    /** Luôn trả ≥2 màu: gradient 1 chặng là lỗi runtime của Brush, không phải config hợp lệ. */
    private fun JSONObject.colors(): List<Int> {
        val array = optJSONArray("colors") ?: return DefaultColors
        val parsed = (0 until array.length()).mapNotNull { index ->
            runCatching { AndroidColor.parseColor(array.getString(index)) }.getOrNull()
        }
        return when (parsed.size) {
            0 -> DefaultColors
            1 -> parsed + parsed
            else -> parsed
        }
    }

    private val DefaultColors = listOf(0xFF2B1E7E.toInt(), 0xFF7B5BE0.toInt())

    /** Dùng khi thiếu/hỏng catalog: gradient thuần, không cần file nào. */
    val Fallback = listOf(
        StatusBarBackground("aurora", "Aurora", null, listOf(0xFF7B61FF.toInt(), 0xFF3EC8E0.toInt())),
        StatusBarBackground("sunset", "Sunset", null, listOf(0xFFFF9A5A.toInt(), 0xFFFF4E8B.toInt())),
        StatusBarBackground("mint", "Mint", null, listOf(0xFF00E5A0.toInt(), 0xFF16C79A.toInt())),
    )
}

/**
 * 1 nền trong catalog.
 *
 * @param image tên file ảnh, phủ hết bề ngang thanh (center-crop). null = nền chỉ là
 *   gradient [colors].
 * @param colors gradient dự phòng, cũng là màu vẽ ô thumbnail trước khi ảnh decode xong.
 */
data class StatusBarBackground(
    val id: String,
    val name: String,
    val image: String?,
    val colors: List<Int>,
    val isPro: Boolean = false,
) {
    val composeColors: List<Color> get() = colors.map { Color(it) }
    val hasArt: Boolean get() = image != null
}
