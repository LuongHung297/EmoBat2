package com.compose.emobat.ui.statusbar

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.Helper.rememberSampledPainter
import com.compose.emobat.R
import com.compose.emobat.data.TrollFrame
import com.compose.emobat.data.TrollPack
import com.compose.emobat.data.StatusBarBackground
import com.compose.emobat.ui.components.dashedBorder
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.premium.ProLockBadge
import com.compose.emobat.ui.theme.BadgePink
import com.compose.emobat.ui.theme.ChipYellow
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.SurfaceCream

/** Ô lưới dùng chung giữa màn Status Bar và 3 màn picker mở từ "See More". */

internal val CellHeight = 44.dp

/** Bề ngang xấp xỉ của 1 ô trong lưới 4 cột — đủ để chọn cỡ decode. */
internal val CellWidthHint = 96.dp

@Composable
internal fun BackgroundCell(
    background: StatusBarBackground,
    selected: Boolean,
    onClick: () -> Unit,
    locked: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        // Ô thumbnail chỉ rộng ~1/4 màn; decode to hơn là ném RAM đi.
        val art = rememberBackgroundBitmap(background, CellWidthHint)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(CellHeight)
                .neoBox(
                    backgroundColor = Color.Transparent,
                    borderWidth = if (selected) 3.dp else 2.dp,
                    cornerRadius = 10.dp,
                    shadowOffsetY = if (selected) 5.dp else 3.dp,
                )
                .noRippleClick(onClick),
        ) {
            if (art == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(background.composeColors)),
                )
            } else {
                Image(
                    bitmap = art,
                    contentDescription = background.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }

        if (locked) {
            ProLockBadge(modifier = Modifier.align(Alignment.TopEnd))
        }
    }
}

@Composable
internal fun CustomCell(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: String? = null,
) {
    val painter = rememberSampledPainter(uri = preview?.toUri(), maxSize = CellHeight)
    Box(
        modifier = modifier
            .padding(bottom = 3.dp)
            .height(CellHeight)
            .dashedBorder(cornerRadius = 10.dp, width = if (selected) 3.dp else 2.dp)
            .noRippleClick(onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (painter != null) {
            Image(
                painter = painter,
                contentDescription = label,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop,
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(R.drawable.ic_more),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    colorFilter = ColorFilter.tint(Ink),
                )
                Text(
                    text = label,
                    color = Ink.copy(alpha = 0.7f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/**
 * Ô chọn pack nhân vật, dùng cho cả khối EMOJI lẫn khối PIN — chỉ khác [kind].
 *
 * [pack] null = ô "không dùng".
 */
@Composable
internal fun TrollCell(
    pack: TrollPack?,
    kind: TrollFrame,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    locked: Boolean = false,
) {
    val art = rememberTrollImage(pack?.thumbnailOf(kind), CellHeight)

    // Box ngoài không cắt nội dung: ổ khoá nhô ra khỏi góc ô nên phải nằm ở lớp này.
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(CellHeight)
                .neoBox(
                    backgroundColor = if (selected) ChipYellow else SurfaceCream,
                    cornerRadius = 10.dp,
                    shadowOffsetY = if (selected) 5.dp else 3.dp,
                    contentPadding = PaddingValues(4.dp),
                )
                .noRippleClick(onClick),
            contentAlignment = Alignment.Center,
        ) {
            when {
                pack == null -> Text(
                    text = "✕",
                    color = Ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )

                art != null -> Image(
                    bitmap = art,
                    contentDescription = pack.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )

                // Ảnh chưa decode xong: để trống, đừng nhảy layout.
                else -> Unit
            }
        }

        if (locked) {
            ProLockBadge(modifier = Modifier.align(Alignment.TopEnd))
        }
    }
}

// ---- Điều khiển dùng lại ----
