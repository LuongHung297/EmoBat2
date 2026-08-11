package com.compose.emobat.ui.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.Helper.rememberSampledPainter
import com.compose.emobat.R
import com.compose.emobat.data.ChargingShowConfig
import com.compose.emobat.data.EmojiCatalog
import com.compose.emobat.data.SavedShow
import com.compose.emobat.ui.components.UserMedia
import com.compose.emobat.ui.components.rememberAssetImage
import com.compose.emobat.ui.components.dashedBorder
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.home.StyleCard
import com.compose.emobat.ui.home.StyleUi
import com.compose.emobat.ui.theme.ChipYellow
import com.compose.emobat.ui.theme.Ink

/** Dùng chung giữa màn Profile và màn Library. */

internal val ShowCellPadding = 16.dp
internal const val ShowGridColumns = 2
internal val ThumbnailSize = 44.dp

/** Nhóm của thư viện — chip ở Profile và ở màn Library dùng chung. */
enum class LibraryTab(val label: Int) {
    MyDiy(R.string.profile_tab_my_diy),
    Favorites(R.string.profile_tab_favorites),
}

@Composable
internal fun LibraryTabs(
    selected: LibraryTab,
    onSelect: (LibraryTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LibraryTab.entries.forEach { item ->
            val isSelected = item == selected
            Box(
                modifier = Modifier
                    .neoBox(
                        backgroundColor = if (isSelected) ChipYellow else Color.White,
                        borderWidth = if (isSelected) 2.dp else 1.5.dp,
                        cornerRadius = 10.dp,
                        shadowOffsetY = if (isSelected) 4.dp else 2.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                    )
                    .noRippleClick { onSelect(item) },
            ) {
                Text(
                    text = stringResource(item.label),
                    color = Ink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/**
 * 1 hàng lưới trong LazyColumn — rẻ hơn lồng LazyVerticalGrid vào cột đang cuộn.
 *
 * [IntrinsicSize.Max] để mọi ô cao bằng ô cao nhất: [StyleCard] cao theo nội dung
 * (ảnh 1:1 + tên + pill), còn ô "New DIY" không có nội dung đó nên tự nó sẽ thấp hơn.
 */
@Composable
internal fun GridRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ShowCellPadding, vertical = 6.dp)
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

/** Ảnh đại diện show: ảnh người dùng chọn > icon trong folder > drawable của style > emoji. */
@Composable
internal fun ShowThumbnail(config: ChargingShowConfig?, size: Dp = ThumbnailSize - 8.dp) {
    if (config == null) {
        Text(text = "✨", fontSize = 20.sp)
        return
    }
    val context = LocalContext.current
    val centerRes = remember(config.centerResName) { config.centerResId(context) }
    val icon = rememberAssetImage(EmojiCatalog.DIR, config.centerAsset, size)
    val emojiUri = config.emojiUri

    when {
        emojiUri != null -> UserMedia(
            uri = emojiUri.toUri(),
            maxSize = size,
            modifier = Modifier.size(size),
            contentScale = ContentScale.Crop,
        )

        config.centerAsset != null -> icon?.let {
            Image(
                bitmap = it,
                contentDescription = config.name,
                modifier = Modifier.size(size),
                contentScale = ContentScale.Fit,
            )
        }

        centerRes != 0 -> Image(
            painter = rememberSampledPainter(centerRes, maxSize = size),
            contentDescription = config.name,
            modifier = Modifier.size(size),
            contentScale = ContentScale.Crop,
        )

        else -> Text(text = config.emojiChar.ifBlank { "⚡" }, fontSize = (size.value * 0.5f).sp)
    }
}

/**
 * Ô show đã lưu — dùng lại [StyleCard] của Home để lưới ở Profile/Library trông y hệt
 * lưới TRENDING NOW, khỏi trôi lệch mỗi khi sửa card.
 *
 * Show tự tạo không có drawable nên đưa ảnh qua slot `art`; pill dưới tên đổi từ
 * lượt tải sang tên hiệu ứng — số lượt tải vô nghĩa với đồ người dùng tự làm.
 */
@Composable
internal fun SavedShowCell(
    saved: SavedShow,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val config = saved.config
    val style = remember(saved.id, config) {
        StyleUi(
            id = saved.id,
            preview = 0, // Không dùng: đã truyền art riêng.
            name = config.name,
            installs = "",
            previewBackground = config.colors.ifEmpty { listOf(Color.Gray) },
            effectId = config.effectId,
            effectAsset = config.effectAsset,
        )
    }

    StyleCard(
        style = style,
        liked = false,
        onClick = onClick,
        onLikeToggle = {},
        modifier = modifier,
        art = { ShowThumbnail(config = config, size = 72.dp) },
        badge = {
            Text(
                text = "",
                color = Ink,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
            )
        },
    )
}

/**
 * Cao bằng ô cao nhất trong hàng nhờ [GridRow].
 *
 * Bên trong vẫn có 1 khối vuông: khi hàng chỉ có mỗi ô này (thư viện rỗng) thì
 * `IntrinsicSize.Max` lấy đúng chiều cao của nó — không có khối vuông là ra ô dẹt.
 */
@Composable
internal fun NewDiyCell(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .dashedBorder(color = Ink.copy(alpha = 0.45f), cornerRadius = 8.dp)
            .noRippleClick(onClick),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = "+", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
        Text(
            text = stringResource(R.string.profile_new_diy),
            color = Ink.copy(alpha = 0.7f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
internal fun EmptyNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = Ink.copy(alpha = 0.5f),
        fontSize = 12.sp,
        lineHeight = 18.sp,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ShowCellPadding, vertical = 24.dp),
    )
}
