package com.compose.emobat.data

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.net.toUri
import java.io.File

/**
 * Ảnh/GIF người dùng chọn được **chép hẳn** vào bộ nhớ riêng của app khi bấm Save.
 *
 * Uri của photo picker chỉ được cấp quyền đọc tới khi máy khởi động lại (và không
 * `takePersistableUriPermission` được), nên nếu lưu thẳng uri đó thì sau lần reboot
 * đầu tiên charging show sẽ mất nền. Chép ra file của mình là hết chuyện đó, đồng thời
 * người dùng xoá ảnh khỏi thư viện cũng không ảnh hưởng.
 */
object ShowMedia {

    private const val DIR = "show_media"

    /**
     * Thư mục riêng cho ảnh nền status bar. Tách khỏi [DIR] vì [pruneExcept] chỉ biết ảnh
     * của charging show — để chung là dọn nhầm nền của thanh.
     */
    const val STATUS_DIR = "status_media"

    /**
     * Chép [source] vào file riêng, trả về uri `file://`. null nếu đọc lỗi.
     *
     * Giữ nguyên đuôi file: `ContentResolver.getType` trên uri file:// đoán mime từ đuôi,
     * mất đuôi là mất luôn nhận diện GIF (ảnh động hoá thành ảnh tĩnh).
     */
    fun importToLocal(
        context: Context,
        source: Uri,
        prefix: String,
        stamp: Long,
        dir: String = DIR,
    ): Uri? {
        val resolver = context.contentResolver
        val extension = MimeTypeMap.getSingleton()
            .getExtensionFromMimeType(resolver.getType(source))
            ?: "img"
        val target = File(mediaDir(context, dir), "${prefix}_$stamp.$extension")

        return runCatching {
            resolver.openInputStream(source)?.use { input ->
                target.outputStream().use(input::copyTo)
            } ?: return null
            target.toUri()
        }.getOrElse {
            target.delete()
            null
        }
    }

    /**
     * Dọn file không còn show nào tham chiếu — tính cả thư viện, không chỉ show đang bật.
     * Chỉ giữ show đang bật là xoá mất ảnh của mọi show đã lưu.
     */
    suspend fun pruneOrphans(context: Context) {
        pruneExcept(context, ShowLibrary.referencedMedia(context))
    }

    /** Dọn file của những show không còn dùng, khỏi phình bộ nhớ sau nhiều lần save. */
    fun pruneExcept(context: Context, keep: Collection<String?>) {
        val kept = keep.filterNotNull().mapNotNull { it.toUri().path }.toSet()
        runCatching {
            mediaDir(context).listFiles()?.forEach { file ->
                if (file.absolutePath !in kept) file.delete()
            }
        }
    }

    private fun mediaDir(context: Context, dir: String = DIR): File =
        File(context.filesDir, dir).apply { mkdirs() }
}
