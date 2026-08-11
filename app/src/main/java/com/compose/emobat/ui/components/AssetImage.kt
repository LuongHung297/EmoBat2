package com.compose.emobat.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.compose.emobat.data.LocalAssets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 1 ảnh trong thư mục nội dung ([LocalAssets]), decode ngoài main thread về đúng cỡ cần vẽ.
 *
 * null = chưa nạp xong hoặc không có file — chỗ gọi tự quyết vẽ gì trong lúc đó.
 */
@Composable
fun rememberAssetImage(dir: String, name: String?, maxSize: Dp): ImageBitmap? {
    val context = LocalContext.current
    val targetPx = with(LocalDensity.current) { maxSize.roundToPx() }
    return produceState<ImageBitmap?>(initialValue = null, dir, name, targetPx) {
        value = name?.let {
            withContext(Dispatchers.IO) {
                LocalAssets.decode(context, dir, it, targetPx)?.asImageBitmap()
            }
        }
    }.value
}
