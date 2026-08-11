package com.compose.emobat.data

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.compose.emobat.Helper.decodeSampledBitmap
import java.io.File

/**
 * Đọc tài nguyên do thiết kế thả vào, theo đúng thứ tự:
 *
 * 1. `filesDir/<dir>/` — chỗ thật của bộ nội dung sau này (tải về / giải nén vào đây).
 * 2. `assets/<dir>/` — bản đóng gói kèm APK, dùng khi thư mục trên còn trống.
 * 3. `res/drawable-*` — chỉ để mấy bộ mẫu cũ nằm trong res chạy được ngay.
 *
 * Nghĩa là mọi catalog đã đọc từ thư mục từ bây giờ: thả file + sửa JSON là xong.
 */
object LocalAssets {

    /** Đuôi thử thêm khi JSON khai tên trần ("bg_status_1_part1"). */
    private val EXTENSIONS = listOf("", ".webp", ".png", ".jpg", ".jpeg")

    /** ~1/16 heap của app, đủ chứa cả lưới chọn mà không đẩy app tới OOM. */
    private val CACHE_BYTES =
        (Runtime.getRuntime().maxMemory() / 16).toInt().coerceAtLeast(4 shl 20)

    /** Ảnh nguồn to hơn mức này là phí sạch — không chỗ nào vẽ rộng hơn màn hình. */
    private const val MAX_TARGET_PX = 2048

    /**
     * Cache bitmap theo (thư mục, tên file, cỡ đích).
     *
     * Không có nó thì cuộn qua lưới chọn là decode lại từ đầu mỗi lần ô hiện ra — đắt nhất
     * trong cả màn. Giới hạn theo byte thật của bitmap, không theo số lượng.
     */
    private val bitmaps = object : LruCache<String, Bitmap>(CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun clear() = bitmaps.evictAll()

    /** Thư mục nội dung trong bộ nhớ riêng của app. */
    fun dir(context: Context, dir: String): File =
        File(context.applicationContext.filesDir, dir).apply { mkdirs() }

    /** Nội dung file text (catalog JSON). null nếu không có ở cả 2 nguồn. */
    fun readText(context: Context, dir: String, name: String): String? {
        val app = context.applicationContext
        val local = File(File(app.filesDir, dir), name)
        if (local.isFile) return runCatching { local.readText() }.getOrNull()
        return runCatching {
            app.assets.open("$dir/$name").use { it.readBytes().decodeToString() }
        }.getOrNull()
    }

    /**
     * Decode 1 ảnh về cỡ cần vẽ, có cache. null nếu không tìm thấy ở cả 3 nguồn.
     *
     * Art nguồn có thể vài nghìn px; decode nguyên bản cho 1 ô bé là ném đi hàng chục MB,
     * nên luôn sampling trước.
     */
    fun decode(context: Context, dir: String, name: String, targetPx: Int): Bitmap? {
        if (targetPx <= 0 || name.isBlank()) return null
        val app = context.applicationContext

        // Gộp cỡ đích về bậc 2 trước khi làm khoá: mấy chỗ gọi lệch nhau vài px vẫn dùng
        // chung 1 bitmap thay vì mỗi chỗ giữ 1 bản.
        val bucket = sizeBucket(targetPx)
        val key = "$dir/$name@$bucket"
        bitmaps.get(key)?.let { return it }

        val decoded = decodeSource(app, dir, name, bucket) ?: return null
        bitmaps.put(key, decoded)
        return decoded
    }

    private fun decodeSource(app: Context, dir: String, name: String, targetPx: Int): Bitmap? {
        localFile(app, dir, name)?.let { file ->
            return decode(targetPx) { BitmapFactory.decodeFile(file.path, it) }
        }
        assetPath(app, dir, name)?.let { path ->
            return decode(targetPx) { options ->
                app.assets.open(path).use { BitmapFactory.decodeStream(it, null, options) }
            }
        }
        val resId = resId(app, name)
        if (resId != 0) return decodeSampledBitmap(app.resources, resId, targetPx)
        return null
    }

    /** Làm tròn lên bậc 2 gần nhất, chặn trong [64, MAX_TARGET_PX]. */
    private fun sizeBucket(targetPx: Int): Int {
        var bucket = 64
        while (bucket < targetPx && bucket < MAX_TARGET_PX) bucket *= 2
        return bucket
    }

    private fun localFile(context: Context, dir: String, name: String): File? {
        val root = File(context.filesDir, dir)
        if (!root.isDirectory) return null
        return EXTENSIONS.asSequence()
            .map { File(root, name + it) }
            .firstOrNull { it.isFile }
    }

    private fun assetPath(context: Context, dir: String, name: String): String? {
        // name có thể là "troll_0001/battery1.png" -> tách thư mục con ra rồi mới list.
        val subDir = name.substringBeforeLast('/', "")
        val file = name.substringAfterLast('/')
        val listed = if (subDir.isEmpty()) dir else "$dir/$subDir"
        val names = runCatching { context.assets.list(listed)?.toSet() }.getOrNull() ?: return null
        return EXTENSIONS.asSequence()
            .map { file + it }
            .firstOrNull { it in names }
            ?.let { "$listed/$it" }
    }

    /** Bộ mẫu cũ nằm trong res; tên có đuôi thì cắt đi trước khi tra id. */
    @SuppressLint("DiscouragedApi")
    private fun resId(context: Context, name: String): Int {
        if ('/' in name) return 0
        return runCatching {
            context.resources.getIdentifier(
                name.substringBeforeLast('.'),
                "drawable",
                context.packageName,
            )
        }.getOrDefault(0)
    }

    private inline fun decode(targetPx: Int, decoder: (BitmapFactory.Options) -> Bitmap?): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { decoder(bounds) }
        val longestEdge = maxOf(bounds.outWidth, bounds.outHeight)
        if (longestEdge <= 0) return null

        var sampleSize = 1
        while (longestEdge / (sampleSize * 2) >= targetPx) sampleSize *= 2

        return runCatching {
            decoder(BitmapFactory.Options().apply { inSampleSize = sampleSize })
        }.getOrNull()
    }
}
