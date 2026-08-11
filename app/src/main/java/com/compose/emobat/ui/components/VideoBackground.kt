package com.compose.emobat.ui.components

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

/**
 * Nền video (WebM/MP4) chạy lặp, không tiếng, không nút điều khiển.
 *
 * Dùng video cho **nền** chứ không cho lớp hiệu ứng: MediaCodec của Android bỏ qua kênh
 * alpha của VP9 nên video trong suốt phải ghép mask bằng shader. Nền thì phủ kín màn,
 * không cần alpha — đổi lại được decode bằng phần cứng, mát hơn WebP động nhiều.
 *
 * @param uri `file://`, `content://` hoặc `asset:///backgrounds/x.webm`
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun VideoBackground(
    uri: Uri,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            repeatMode = Player.REPEAT_MODE_ALL
            // Tiếng của show do ChargingSound lo; video nền phải câm.
            volume = 0f
            playWhenReady = true
            prepare()
        }
    }

    DisposableEffect(player) {
        onDispose { player.release() }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                // Phủ kín, cắt phần thừa — nền không được để lộ viền đen.
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
            }
        },
        update = { view -> view.player = player },
        onRelease = { view -> view.player = null },
        modifier = modifier,
    )
}

/** Đuôi file mà [VideoBackground] phát được. */
private val VideoExtensions = setOf("webm", "mp4", "mkv", "3gp")

fun isVideoAsset(path: String): Boolean =
    path.substringAfterLast('.', "").lowercase() in VideoExtensions

/** Uri từ máy: hỏi ContentResolver, không đoán theo đuôi vì content:// thường không có đuôi. */
fun android.content.Context.isVideoUri(uri: Uri): Boolean {
    contentResolver.getType(uri)?.let { return it.startsWith("video/") }
    return isVideoAsset(uri.toString())
}
