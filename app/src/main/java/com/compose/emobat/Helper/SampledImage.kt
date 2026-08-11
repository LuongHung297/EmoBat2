package com.compose.emobat.Helper

import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp

/**
 * Painter đọc ảnh ở đúng cỡ cần vẽ.
 *
 * `painterResource` giải nén ảnh nguyên bản: art pack đang 3658x2999 -> ~41MB bitmap cho 1 ảnh
 * vẽ ở 130dp. Sampling trước khi decode cắt phần lớn chi phí đó, đỡ giật khi mở màn/đổi tab.
 */
@Composable
fun rememberSampledPainter(@DrawableRes resId: Int, maxSize: Dp): Painter {
    val resources = LocalContext.current.resources
    val targetPx = with(LocalDensity.current) { maxSize.roundToPx() }
    val bitmap = remember(resId, targetPx) {
        decodeSampledBitmap(resources, resId, targetPx)?.asImageBitmap()
    }
    return bitmap?.let { remember(it) { BitmapPainter(it) } } ?: painterResource(resId)
}

/**
 * Painter cho ảnh người dùng chọn từ máy (content:// Uri), cũng sampling trước khi decode.
 * GIF chỉ lấy khung đầu — chưa có thư viện animation.
 */
@Composable
fun rememberSampledPainter(uri: Uri?, maxSize: Dp): Painter? {
    val context = LocalContext.current
    val targetPx = with(LocalDensity.current) { maxSize.roundToPx() }
    val bitmap = remember(uri, targetPx) {
        uri?.let { decodeSampledBitmap(context, it, targetPx)?.asImageBitmap() }
    }
    return bitmap?.let { remember(it) { BitmapPainter(it) } }
}

/** Decode Uri với inSampleSize; null nếu đọc lỗi (file bị xoá, quyền hết hạn...). */
fun decodeSampledBitmap(context: Context, uri: Uri, targetPx: Int): Bitmap? {
    if (targetPx <= 0) return null

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    }.getOrNull()

    val longestEdge = maxOf(bounds.outWidth, bounds.outHeight)
    if (longestEdge <= 0) return null

    var sampleSize = 1
    while (longestEdge / (sampleSize * 2) >= targetPx) sampleSize *= 2

    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(
                stream,
                null,
                BitmapFactory.Options().apply { inSampleSize = sampleSize },
            )
        }
    }.getOrNull()
}

/** Decode với inSampleSize lớn nhất mà vẫn >= [targetPx] theo cạnh dài. */
fun decodeSampledBitmap(
    resources: Resources,
    @DrawableRes resId: Int,
    targetPx: Int,
): Bitmap? {
    if (targetPx <= 0) return null

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeResource(resources, resId, bounds)
    val longestEdge = maxOf(bounds.outWidth, bounds.outHeight)
    if (longestEdge <= 0) return null

    var sampleSize = 1
    while (longestEdge / (sampleSize * 2) >= targetPx) sampleSize *= 2

    return runCatching {
        BitmapFactory.decodeResource(
            resources,
            resId,
            BitmapFactory.Options().apply { inSampleSize = sampleSize },
        )
    }.getOrNull()
}
