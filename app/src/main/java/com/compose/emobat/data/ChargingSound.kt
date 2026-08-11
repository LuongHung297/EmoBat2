package com.compose.emobat.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import androidx.core.content.getSystemService
import androidx.core.net.toUri

/**
 * Tiếng phát 1 lần khi charging show mở.
 *
 * Sound preset (coin/zap/meow...) đọc từ `assets/sound/` và khai trong diy_catalog.json,
 * cùng cách với effect/background — thiết kế thả file vào là chạy, không phải sửa code.
 * Thiếu file thì lặng, không crash.
 */
object ChargingSound {

    private val stopHandler = Handler(Looper.getMainLooper())

    /**
     * Phát ngay, trả về player để caller giữ và [MediaPlayer.release] khi rời màn.
     * null = không có gì để phát (tắt tiếng, máy đang im lặng, thiếu file).
     */
    fun playOnce(context: Context, config: ChargingShowConfig): MediaPlayer? {
        if (config.soundId == ChargingShowConfig.SOUND_NONE) return null
        // Công tắc chung ở màn Settings — đè lên tiếng riêng của từng show.
        if (!OverlayPreferences.get(context).chargingSoundEnabled) return null
        // Im lặng/rung thì không phát: cắm sạc lúc nửa đêm mà kêu là mất user.
        val ringerMode = context.getSystemService<AudioManager>()?.ringerMode
        if (ringerMode != AudioManager.RINGER_MODE_NORMAL) return null

        return play(context, asset = config.soundAsset, uri = config.soundUri)
    }

    /**
     * Nghe thử lúc chọn tiếng trong DIY.
     *
     * Khác [playOnce] ở chỗ **không** kiểm tra chế độ im lặng: người dùng vừa chủ động
     * bấm vào, im ru thì tưởng hỏng. Android cũng không tắt luồng media khi để im lặng.
     */
    fun preview(context: Context, asset: String?, uri: String?): MediaPlayer? =
        play(context, asset = asset, uri = uri)

    private fun play(context: Context, asset: String?, uri: String?): MediaPlayer? =
        runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                if (!applySource(context, asset, uri)) {
                    release()
                    return null
                }
                setOnPreparedListener { player ->
                    player.start()
                    // Tiếng cắm sạc chỉ cần 1 nhịp; clip dài thì cắt ngay lúc phát.
                    stopHandler.postDelayed(
                        { runCatching { player.stop() } },
                        SOUND_PLAY_LIMIT_MS,
                    )
                }
                setOnErrorListener { _, _, _ -> true }
                prepareAsync()
            }
        }.getOrNull()

    /**
     * Hai nguồn: file người dùng chọn (đã chép vào bộ nhớ app) và file dựng sẵn trong
     * `assets/`. false = không có gì để phát.
     */
    private fun MediaPlayer.applySource(
        context: Context,
        asset: String?,
        uri: String?,
    ): Boolean {
        val parsed = uri?.takeIf { it.isNotBlank() }?.toUri()
        if (parsed != null) {
            return runCatching { setDataSource(context, parsed) }.isSuccess
        }

        val path = asset?.takeIf { it.isNotBlank() } ?: return false
        // openFd chỉ chạy với asset không bị nén — mp3/ogg/wav nằm sẵn trong danh sách
        // aapt không nén, nên không cần khai noCompress.
        return runCatching {
            context.assets.openFd(path).use { fd ->
                setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
            }
        }.isSuccess
    }
}
