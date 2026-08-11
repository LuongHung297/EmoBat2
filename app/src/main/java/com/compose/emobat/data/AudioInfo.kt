package com.compose.emobat.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri

/**
 * Đọc thời lượng file nhạc người dùng chọn.
 *
 * Màn sạc chỉ sống vài giây nên clip dài sẽ bị cắt ngang — chặn ngay lúc chọn tốt hơn
 * là để người dùng lưu xong mới phát hiện.
 *
 * Đụng I/O: gọi ngoài main thread. null = không đọc được (file hỏng, mất quyền).
 */
fun Context.audioDurationMs(uri: Uri): Long? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(this, uri)
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
    } catch (_: Exception) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}

/** Dài hơn mức này thì từ chối hẳn — chọn cả bài hát làm tiếng cắm sạc là nhầm ý. */
const val MAX_SOUND_PICK_MS = 20_000L

/**
 * Chỉ phát bấy nhiêu, phần sau bỏ.
 *
 * Cắt thật vào file thì phải giải mã rồi mã hoá lại (MediaMuxer không ghi được mp3),
 * nặng mà chẳng được gì thêm — chặn lúc phát cho kết quả y hệt, chạy với mọi định dạng.
 */
const val SOUND_PLAY_LIMIT_MS = 1_000L
