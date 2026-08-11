package com.compose.emobat.ui.statusbar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.compose.emobat.data.TrollCatalog
import com.compose.emobat.data.TrollFrame
import com.compose.emobat.data.TrollPack
import com.compose.emobat.ui.components.rememberAssetImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Danh sách pack, đọc ngoài main thread; chưa xong thì rỗng. */
@Composable
fun rememberTrollPacks(): List<TrollPack> {
    val context = LocalContext.current
    return produceState(initialValue = emptyList<TrollPack>(), context) {
        value = withContext(Dispatchers.IO) { TrollCatalog.load(context) }
    }.value
}

/** 1 ảnh trong pack (ô lưới, thumbnail). */
@Composable
fun rememberTrollImage(asset: String?, maxSize: Dp): ImageBitmap? =
    rememberAssetImage(TrollCatalog.DIR, asset, maxSize)

/**
 * Cả 5 khung của 1 bộ, nạp 1 lần.
 *
 * Mức pin nhảy liên tục; decode từng khung lúc đang vẽ là giật, nên lấy sẵn cả bộ rồi chỉ
 * đổi chỉ số.
 */
@Composable
fun rememberTrollFrames(packId: String?, kind: TrollFrame, maxSize: Dp): List<ImageBitmap> {
    val context = LocalContext.current
    val targetPx = with(LocalDensity.current) { maxSize.roundToPx() }
    return produceState(initialValue = emptyList<ImageBitmap>(), packId, kind, targetPx) {
        value = withContext(Dispatchers.IO) {
            TrollCatalog.frames(context, packId, kind, targetPx).map { it.asImageBitmap() }
        }
    }.value
}

/** Khung ứng với mức pin, null nếu bộ chưa nạp xong. */
fun List<ImageBitmap>.frameFor(percent: Int): ImageBitmap? =
    getOrNull(TrollPack.frameIndex(percent))
