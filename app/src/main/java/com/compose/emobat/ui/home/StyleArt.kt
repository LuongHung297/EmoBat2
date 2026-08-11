package com.compose.emobat.ui.home

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import com.compose.emobat.Helper.rememberSampledPainter
import com.compose.emobat.data.EmojiCatalog
import com.compose.emobat.ui.components.rememberAssetImage

/**
 * Ảnh đại diện của 1 style, theo thứ tự: ảnh nền toàn màn > icon trong `emoji/` > drawable res.
 *
 * Ảnh nền đứng trước vì nó chính là thứ người dùng sẽ thấy khi cắm sạc; vẽ gradient suông
 * rồi dán icon lên thì thẻ trên Home không nói lên style đó trông ra sao.
 */
@Composable
fun StyleArt(
    style: StyleUi,
    maxSize: Dp,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
) {
    val icon = rememberAssetImage(EmojiCatalog.DIR, style.iconAsset, maxSize)
    // Đường dẫn dạng "backgrounds/x.webp"; LocalAssets nhận thư mục và tên tách rời.
    val background = rememberAssetImage(
        dir = style.backgroundAsset?.substringBeforeLast('/').orEmpty(),
        name = style.backgroundAsset?.substringAfterLast('/'),
        maxSize = maxSize,
    )

    when {
        style.backgroundAsset != null -> background?.let {
            Image(
                bitmap = it,
                contentDescription = style.name,
                modifier = modifier,
                // Ảnh nền cao gấp đôi bề ngang; Fit sẽ để 2 dải trống 2 bên ô vuông.
                contentScale = ContentScale.Crop,
            )
        }

        style.iconAsset != null -> icon?.let {
            Image(
                bitmap = it,
                contentDescription = style.name,
                modifier = modifier,
                contentScale = contentScale,
            )
        }

        style.preview != 0 -> Image(
            painter = rememberSampledPainter(style.preview, maxSize = maxSize),
            contentDescription = style.name,
            modifier = modifier,
            contentScale = contentScale,
        )
    }
}
