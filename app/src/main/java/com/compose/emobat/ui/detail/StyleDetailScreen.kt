package com.compose.emobat.ui.detail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.Helper.neoChip
import com.compose.emobat.R
import com.compose.emobat.data.ChargingShowConfig
import com.compose.emobat.data.OverlayPreferences
import com.compose.emobat.ui.charging.toChargingShowConfig
import com.compose.emobat.ui.components.AssetMedia
import com.compose.emobat.ui.components.BackIcon
import com.compose.emobat.ui.components.BehaviorCard
import com.compose.emobat.ui.components.BehaviorUi
import com.compose.emobat.ui.components.PhonePreview
import com.compose.emobat.ui.components.SectionLabel
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.diy.HorizontalLine
import com.compose.emobat.ui.home.StyleCard
import com.compose.emobat.ui.home.StyleArt
import com.compose.emobat.ui.home.StyleUi
import com.compose.emobat.ui.home.relatedStyles
import com.compose.emobat.ui.home.toBackgroundBrush
import com.compose.emobat.ui.theme.AccentGreen
import com.compose.emobat.ui.theme.BadgePink
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.ScreenCream
import com.compose.emobat.ui.theme.SurfaceCream
import com.compose.emobat.ui.theme.TrackGrey

private val ScreenPadding = 16.dp
/** Bằng bề rộng 1 ô trong lưới 2 cột ở Home. */
private val RelatedCardWidth = 158.dp
private const val TweakSound = "sound"
private const val TweakPercent = "percent"

private val quickTweaks = listOf(
    BehaviorUi(
        id = TweakSound,
        icon = R.drawable.ic_full_charg,
        title = R.string.detail_sound,
        description = R.string.detail_sound_desc,
        iconBackground = Color(0xFFE0D7FF),
    ),
    BehaviorUi(
        id = TweakPercent,
        icon = R.drawable.ic_lowbat,
        title = R.string.detail_show_percent,
        description = R.string.detail_show_percent_desc,
        iconBackground = Color(0xFFCFE6FF),
    ),
)

/**
 * Chi tiết 1 charging show — mở từ ô ở "TRENDING NOW".
 * "MORE LIKE THIS" lấy style cùng [StyleUi.categoryId].
 */
@Composable
fun StyleDetailScreen(
    style: StyleUi,
    modifier: Modifier = Modifier,
    related: List<StyleUi> = relatedStyles(style),
    onBack: () -> Unit = {},
    onShare: () -> Unit = {},
    onPreviewSound: () -> Unit = {},
    onOpenDiy: () -> Unit = {},
    onApply: (ChargingShowConfig) -> Unit = {},
    onRelatedClick: (StyleUi) -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = remember(context) { OverlayPreferences.get(context) }
    // Đọc từ prefs: mở lại style đã thả tim phải thấy tim đỏ sẵn.
    var liked by rememberSaveable(style.id) { mutableStateOf(prefs.isFavorite(style.id)) }
    val tweaks = remember(style.id) {
        mutableStateMapOf(TweakSound to true, TweakPercent to true)
    }
    val categoryLabel = stringResource(style.category.label)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenCream)
            .statusBarsPadding(),
    ) {
        DetailTopBar(
            title = style.name.substringBefore(" •"),
            onBack = onBack,
            onShare = onShare,
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 20.dp),
        ) {
            item {
                PhoneMockup(
                    style = style,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier
                            .neoBox(
                                backgroundColor = AccentGreen,
                                cornerRadius = 25.dp,
                                shadowOffsetY = 4.dp,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            )
                            .noRippleClick(onPreviewSound),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(painterResource(R.drawable.ic_preivew),"")
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.detail_preview_sound),
                            color = Color.Black,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ScreenPadding),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = style.name.substringBefore(" •"),
                        color = Ink,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Box(modifier = Modifier.neoChip(backgroundColor = Color.Green)) {
                        Text(
                            text = stringResource(R.string.detail_free),
                            color = Ink,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp,
                        )
                    }
                }
                Text(
                    text = stringResource(
                        R.string.detail_meta,
                        style.installs,
                        categoryLabel,
                        style.format,
                    ),
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 2.dp),
                )
                HorizontalLine(horizontalPadding = ScreenPadding)
            }

            item {
                SectionLabel(
                    text = stringResource(R.string.detail_quick_tweak),
                    modifier = Modifier.padding(
                        start = ScreenPadding,
                        end = ScreenPadding,
                        top = 18.dp,
                        bottom = 10.dp,
                    ),
                )
            }

            item {
                BehaviorCard(
                    behaviors = quickTweaks,
                    checkedOf = { tweaks[it.id] == true },
                    onCheckedChange = { tweak, checked -> tweaks[tweak.id] = checked },
                    modifier = Modifier.padding(horizontal = ScreenPadding),
                )
            }

            item {
                DiyRow(
                    onClick = onOpenDiy,
                    modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 12.dp),
                )
            }

            if (related.isNotEmpty()) {

                item {
                    HorizontalLine(horizontalPadding = ScreenPadding)
                    SectionLabel(
                        text = stringResource(R.string.detail_more_like_this),
                        modifier = Modifier.padding(
                            start = ScreenPadding,
                            end = ScreenPadding,
                            top = 8.dp,
                            bottom = 10.dp,
                        ),
                    )
                }
                item {
                    // Giữ đúng bề rộng card như lưới ở Home để chữ/badge không bị lệch tỉ lệ.
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = ScreenPadding),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(related, key = { it.id }) { item ->
                            StyleCard(
                                style = item,
                                liked = false,
                                onClick = { onRelatedClick(item) },
                                onLikeToggle = {},
                                modifier = Modifier.width(RelatedCardWidth),
                            )
                        }
                    }
                }
            }
        }
        HorizontalLine()
        ApplyBar(
            liked = liked,
            onLikeToggle = { liked = prefs.toggleFavorite(style.id) },
            // Quick tweak đi thẳng vào config, không phải chỉ để nhìn.
            onApply = {
                onApply(
                    style.toChargingShowConfig(
                        context = context,
                        soundOn = tweaks[TweakSound] == true,
                        showPercent = tweaks[TweakPercent] == true,
                    ),
                )
            },
        )
    }

}

@Composable
private fun DetailTopBar(
    title: String,
    onBack: () -> Unit,
    onShare: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButtonBox(onClick = onBack) { BackIcon() }
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            color = Ink,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButtonBox(onClick = onShare) { ShareGlyph() }
    }
}

@Composable
private fun IconButtonBox(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .neoBox(backgroundColor = Color.White, cornerRadius = 10.dp, shadowOffsetY = 3.dp)
            .noRippleClick(onClick),
        contentAlignment = Alignment.Center,
        content = { content() },
    )
}

/** Khung điện thoại giả để xem show chạy trên màn khoá. */
@Composable
private fun PhoneMockup(
    style: StyleUi,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        PhonePreview(
            background = style.previewBackground.toBackgroundBrush(),
            clock = stringResource(R.string.detail_mock_clock),
            percent = stringResource(R.string.detail_mock_percent),
            // Nền vẽ sẵn đã nhiều chi tiết: bỏ dòng phụ cho khớp thứ chạy thật (minimalText).
            caption = stringResource(R.string.detail_mock_status)
                .takeIf { !style.minimalText },
            backgroundContent = style.backgroundAsset?.let { asset ->
                {
                    AssetMedia(
                        path = asset,
                        maxSize = 360.dp,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
            },
        ) {
            // Style dùng ảnh nền thì không có icon giữa màn — chính ảnh là nội dung.
            if (style.iconAsset != null || style.preview != 0) {
                StyleArt(style = style, maxSize = 96.dp, modifier = Modifier.size(96.dp))
            }
        }
    }
}

@Composable
private fun DiyRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .neoBox(
                backgroundColor = Color.White,
                cornerRadius = 12.dp,
                shadowOffsetY = 5.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            )
            .noRippleClick(onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .neoBox(
                    backgroundColor = Color(0xFFE7DEFF),
                    borderWidth = 1.5.dp,
                    cornerRadius = 9.dp,
                    shadowOffsetY = 2.dp,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = "✨", fontSize = 15.sp)
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.detail_diy),
                color = Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.detail_diy_desc),
                color = Ink.copy(alpha = 0.55f),
                fontSize = 10.sp,
            )
        }
        ChevronGlyph()
    }
}

@Composable
private fun ApplyBar(
    liked: Boolean,
    onLikeToggle: () -> Unit,
    onApply: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceCream)
            .padding(horizontal = ScreenPadding, vertical = 12.dp)
            .navigationBarsPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .neoBox(backgroundColor = Color.White, cornerRadius = 10.dp, shadowOffsetY = 4.dp)
                .noRippleClick(onLikeToggle),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_heart),
                contentDescription = stringResource(R.string.home_favorite),
                modifier = Modifier.size(20.dp),
                // Đã thích thì tô hồng; Modulate giữ nguyên phần trong suốt của icon.
                colorFilter = if (liked) ColorFilter.tint(BadgePink, BlendMode.Modulate) else null,
            )
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .neoBox(
                    backgroundColor = AccentGreen,
                    cornerRadius = 12.dp,
                    shadowOffsetY = 5.dp,
                )
                .noRippleClick(onApply),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(text = "⚡", fontSize = 15.sp)
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.detail_apply),
                color = Ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

// ---- Glyph vẽ tay: khỏi kéo thêm material-icons ----


@Composable
private fun ChevronGlyph(color: Color = Ink) {
    Canvas(modifier = Modifier.size(14.dp)) {
        val stroke = 2.dp.toPx()
        drawLine(
            color.copy(alpha = 0.6f),
            Offset(size.width * 0.35f, size.height * 0.15f),
            Offset(size.width * 0.7f, size.height * 0.5f),
            stroke,
            StrokeCap.Round,
        )
        drawLine(
            color.copy(alpha = 0.6f),
            Offset(size.width * 0.7f, size.height * 0.5f),
            Offset(size.width * 0.35f, size.height * 0.85f),
            stroke,
            StrokeCap.Round,
        )
    }
}

@Composable
private fun PlayGlyph(color: Color) {
    Canvas(modifier = Modifier.size(12.dp)) {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, size.height / 2f)
            lineTo(0f, size.height)
            close()
        }
        drawPath(path, color)
    }
}

@Composable
private fun ShareGlyph(color: Color = Ink) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val stroke = 1.8.dp.toPx()
        val radius = size.minDimension * 0.13f
        val top = Offset(size.width * 0.82f, size.height * 0.16f)
        val bottom = Offset(size.width * 0.82f, size.height * 0.84f)
        val left = Offset(size.width * 0.18f, size.height * 0.5f)
        drawLine(color, left, top, stroke, StrokeCap.Round)
        drawLine(color, left, bottom, stroke, StrokeCap.Round)
        listOf(top, bottom, left).forEach { center ->
            drawCircle(color, radius, center, style = Stroke(stroke))
        }
    }
}

@Composable
private fun DownloadGlyph(color: Color = Ink) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val stroke = 2.dp.toPx()
        drawLine(
            color,
            Offset(size.width / 2f, 0f),
            Offset(size.width / 2f, size.height * 0.66f),
            stroke,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * 0.25f, size.height * 0.42f),
            Offset(size.width / 2f, size.height * 0.7f),
            stroke,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * 0.75f, size.height * 0.42f),
            Offset(size.width / 2f, size.height * 0.7f),
            stroke,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * 0.15f, size.height),
            Offset(size.width * 0.85f, size.height),
            stroke,
            StrokeCap.Round,
        )
    }
}


