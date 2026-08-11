package com.compose.emobat.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.Animatable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.widget.ImageView
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.viewinterop.AndroidView
import com.compose.emobat.Helper.rememberSampledPainter

/**
 * Ảnh/GIF người dùng chọn từ máy.
 *
 * GIF/WebP động: dùng [ImageDecoder] (API 28+) để ra [android.graphics.drawable.AnimatedImageDrawable],
 * hiển thị qua [ImageView] vì Compose chưa vẽ được drawable động.
 * Máy cũ hơn hoặc ảnh tĩnh: decode bitmap có sampling như thường.
 */
@Composable
fun UserMedia(
    uri: Uri,
    maxSize: Dp,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    val targetPx = with(LocalDensity.current) { maxSize.roundToPx() }
    val animated = remember(uri, targetPx) {
        if (context.isAnimatedImage(uri)) {
            decodeAnimated(targetPx) { ImageDecoder.createSource(context.contentResolver, uri) }
        } else {
            null
        }
    }

    if (animated != null) {
        AnimatedDrawableView(animated, contentScale, modifier)
        return
    }
    val painter = rememberSampledPainter(uri, maxSize) ?: return
    Image(painter = painter, contentDescription = null, modifier = modifier, contentScale = contentScale)
}

/**
 * Ảnh/WebP động do thiết kế bỏ vào `assets/`, vd `"effects/sparkle.webp"`.
 *
 * Thiếu file thì không vẽ gì (không crash) — nhờ vậy catalog khai sẵn tên file trước,
 * designer thả file vào sau là chạy, không phải sửa code.
 */
@Composable
fun AssetMedia(
    path: String,
    maxSize: Dp,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
) {
    val context = LocalContext.current
    val targetPx = with(LocalDensity.current) { maxSize.roundToPx() }

    val animated = remember(path, targetPx) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            null
        } else {
            decodeAnimated(targetPx) { ImageDecoder.createSource(context.assets, path) }
        }
    }
    if (animated != null) {
        AnimatedDrawableView(animated, contentScale, modifier)
        return
    }

    // Ảnh tĩnh, hoặc máy < API 28 (WebP động không decode được ở đó).
    val painter = remember(path, targetPx) {
        decodeStaticAsset(context, path, targetPx)?.let { BitmapPainter(it.asImageBitmap()) }
    } ?: return
    Image(painter = painter, contentDescription = null, modifier = modifier, contentScale = contentScale)
}

@Composable
private fun AnimatedDrawableView(
    drawable: Drawable,
    contentScale: ContentScale,
    modifier: Modifier,
) {
    DisposableEffect(drawable) {
        (drawable as? Animatable)?.start()
        onDispose { (drawable as? Animatable)?.stop() }
    }
    AndroidView(
        factory = { ctx ->
            ImageView(ctx).apply { adjustViewBounds = false }
        },
        update = { view ->
            view.scaleType = if (contentScale == ContentScale.Fit) {
                ImageView.ScaleType.FIT_CENTER
            } else {
                ImageView.ScaleType.CENTER_CROP
            }
            view.setImageDrawable(drawable)
        },
        modifier = modifier,
    )
}

private fun Context.isAnimatedImage(uri: Uri): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
    val mime = contentResolver.getType(uri) ?: return false
    return mime == "image/gif" || mime == "image/webp"
}

/** null nếu máy < API 28, file không phải ảnh động, hoặc decode lỗi. */
private inline fun decodeAnimated(
    targetPx: Int,
    source: () -> ImageDecoder.Source,
): Drawable? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
    return runCatching {
        ImageDecoder.decodeDrawable(source()) { decoder, info, _ ->
            // Giảm cỡ ngay lúc decode: ảnh động full-res cũng ăn RAM như ảnh thường.
            val longest = maxOf(info.size.width, info.size.height)
            if (targetPx in 1 until longest) {
                val scale = targetPx.toFloat() / longest
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1),
                )
            }
        }.takeIf { it is Animatable }
    }.getOrNull()
}

private fun decodeStaticAsset(context: Context, path: String, targetPx: Int): Bitmap? {
    if (targetPx <= 0) return null

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching {
        context.assets.open(path).use { BitmapFactory.decodeStream(it, null, bounds) }
    }.getOrNull()

    val longestEdge = maxOf(bounds.outWidth, bounds.outHeight)
    if (longestEdge <= 0) return null

    var sampleSize = 1
    while (longestEdge / (sampleSize * 2) >= targetPx) sampleSize *= 2

    return runCatching {
        context.assets.open(path).use { stream ->
            BitmapFactory.decodeStream(
                stream,
                null,
                BitmapFactory.Options().apply { inSampleSize = sampleSize },
            )
        }
    }.getOrNull()
}
