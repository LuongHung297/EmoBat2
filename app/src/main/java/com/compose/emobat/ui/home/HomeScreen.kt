package com.compose.emobat.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.data.OverlayPreferences
import com.compose.emobat.Helper.neoChip
import com.compose.emobat.R
import com.compose.emobat.ui.components.BottomNavBar
import com.compose.emobat.ui.components.NavItemUi
import com.compose.emobat.ui.components.appNavItems
import com.compose.emobat.ui.components.dashedBorder
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.theme.BadgePink
import com.compose.emobat.ui.theme.BannerLavender
import com.compose.emobat.ui.theme.BannerMint
import com.compose.emobat.ui.theme.BannerPink
import com.compose.emobat.ui.theme.ChipYellow
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.NavPillCream
import com.compose.emobat.ui.theme.NavPurple
import com.compose.emobat.ui.theme.ScreenCream
import com.compose.emobat.ui.theme.SurfaceCream

private val ScreenPadding = 16.dp
private val GridGap = 12.dp
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    categories: List<StyleCategory> = homeCategories,
    navItems: List<NavItemUi> = appNavItems,
    homeSections: List<StyleSection> = StyleSection.entries,
    onStyleClick: (StyleSection, StyleUi) -> Unit = { _, _ -> },
    onMoreStylesClick: () -> Unit = {},
    onSeeAllClick: (StyleSection) -> Unit = {},
    onSearchClick: () -> Unit = {},
    selectedTab: String = "home",
    onTabSelected: (String) -> Unit = {},
) {
    // null = chưa lọc, hiện tất cả. Bấm lại đúng chip đang chọn để quay về đây.
    var selectedCategory by rememberSaveable { mutableStateOf<StyleCategory?>(null) }
    var bannerLiked by rememberSaveable { mutableStateOf(false) }
    // Tim ghi thẳng xuống prefs: tab Favorites bên Profile đọc lại từ đó.
    val context = LocalContext.current
    val prefs = remember(context) { OverlayPreferences.get(context) }
    var likedStyles by remember { mutableStateOf(prefs.favoriteStyleIds) }

    // Thả tim ở màn chi tiết rồi back về đây -> phải thấy tim đỏ, nên đọc lại khi quay lại.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) likedStyles = prefs.favoriteStyleIds
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenCream)
            .statusBarsPadding(),
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            item { HomeHeader(onSearchClick = onSearchClick) }

            item {
                CategoryRow(
                    categories = categories,
                    selected = selectedCategory,
                    onSelect = { picked ->
                        selectedCategory = picked.takeIf { it != selectedCategory }
                    },
                )
            }

            item {
                FeaturedBanner(
                    liked = bannerLiked,
                    onLikeToggle = { bannerLiked = !bannerLiked },
                    onClick = onMoreStylesClick,
                    modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 12.dp),
                )
            }

            homeSections.forEach { section ->
                val styles = stylesOf(section)
                    .filter { selectedCategory == null || it.category == selectedCategory }
                // Khối không còn ô nào thì bỏ luôn tiêu đề, đừng để tiêu đề trống lơ lửng.
                if (styles.isEmpty()) return@forEach

                item {
                    SectionHeader(
                        title = stringResource(section.title),
                        onSeeAll = { onSeeAllClick(section) },
                    )
                }

                // Lưới 2 cột: 3 style + ô "More Styles" ở cuối, vừa đúng 2 hàng.
                val cells: List<StyleUi?> = styles.take(HOME_SECTION_LIMIT - 1) + listOf(null)
                items(cells.chunked(2)) { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            // Ô "More Styles" thấp hơn ô style; ép cả hàng theo ô cao nhất
                            // rồi cho mọi ô kéo hết chiều cao cho bằng nhau.
                            .height(IntrinsicSize.Min)
                            .padding(horizontal = ScreenPadding, vertical = GridGap / 2),
                        horizontalArrangement = Arrangement.spacedBy(GridGap),
                    ) {
                        row.forEach { style ->
                            if (style == null) {
                                MoreStylesCell(
                                    onClick = onMoreStylesClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            } else {
                                StyleCard(
                                    style = style,
                                    liked = style.id in likedStyles,
                                    onClick = { onStyleClick(section, style) },
                                    onLikeToggle = {
                                        prefs.toggleFavorite(style.id)
                                        likedStyles = prefs.favoriteStyleIds
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }
                        }
                        // Giữ lưới cân khi hàng cuối lẻ ô.
                        repeat(2 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        BottomNavBar(
            items = navItems,
            selectedId = selectedTab,
            onSelect = onTabSelected,
            modifier = Modifier.background(NavPurple)
                .padding(16.dp,12.dp)
                .navigationBarsPadding(),
        )
    }
}

/** Tiêu đề khối + "See All" mở màn danh sách đầy đủ. */
@Composable
private fun SectionHeader(
    title: String,
    onSeeAll: () -> Unit,
) {
    Spacer(Modifier.height(20.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = Ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(R.string.home_see_all),
            color = Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            textDecoration = TextDecoration.Underline,
            modifier = Modifier.noRippleClick(onSeeAll),
        )
    }
    Spacer(Modifier.height(10.dp))

}

@Composable
private fun HomeHeader(onSearchClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.home_title),
                color = Ink,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
            )
            Text(
                text = stringResource(R.string.home_subtitle),
                color = Ink.copy(alpha = 0.55f),
                fontSize = 12.sp,
            )
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .neoBox(backgroundColor = Color.White, cornerRadius = 12.dp, shadowOffsetY = 4.dp)
                .noRippleClick(onSearchClick),
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(R.drawable.ic_search),"")
        }
    }
}

@Composable
private fun CategoryRow(
    categories: List<StyleCategory>,
    selected: StyleCategory?,
    onSelect: (StyleCategory) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(categories, key = { it.name }) { category ->
            val isSelected = category == selected
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(70.dp)
                    .neoBox(
                        backgroundColor = if (isSelected) ChipYellow else SurfaceCream,
                        cornerRadius = 14.dp,
                        shadowOffsetY = if (isSelected) 5.dp else 3.dp,
                        contentPadding = PaddingValues(vertical = 7.dp),
                    )
                    .noRippleClick { onSelect(category) },
            ) {
                Image(
                    painter = painterResource(category.icon),
                    contentDescription = stringResource(category.label),
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(category.label),
                    color = Ink,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun FeaturedBanner(
    liked: Boolean,
    onLikeToggle: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .neoBox(
                backgroundBrush = Brush.horizontalGradient(
                    listOf(BannerMint, BannerPink, BannerLavender),
                ),
                cornerRadius = 18.dp,
                shadowOffsetY = 5.dp,
            )
            // Nút tim nằm đè lên trên và tự bắt click, nên bấm tim không mở DIY.
            .noRippleClick(onClick),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(150.dp)
                    .padding(start = 12.dp, top = 12.dp, bottom = 14.dp),
            ) {
                Box(
                    modifier = Modifier

                        .border(BorderStroke(1.dp, Color.Black), RoundedCornerShape(4.dp))
                        .clip(
                            RoundedCornerShape(4.dp)
                        )
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFCB4D4E),
                                    Color(0xffF7162A)
                                )
                            )
                        )
                        .padding(10.dp, 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_featured),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp,
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.banner_title),
                    color = Ink,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.banner_subtitle),
                    color = Ink.copy(alpha = 0.8f), fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                )
            }
            Image(
                painter = painterResource(R.drawable.ic_home_banner),
                contentDescription = null,
                modifier = Modifier,
                contentScale = ContentScale.Fit,
            )
        }

        LikeButton(
            liked = liked,
            onToggle = onLikeToggle,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
        )
    }
}

/**
 * Ô style dùng chung: lưới TRENDING NOW ở Home, MORE LIKE THIS ở màn chi tiết,
 * và thư viện show tự tạo bên Profile.
 *
 * @param art ảnh giữa ô; mặc định là drawable của style. Show tự tạo không có drawable
 *   (chỉ có emoji hoặc ảnh từ máy) nên truyền nội dung riêng vào đây.
 * @param badge nội dung trong pill dưới tên; mặc định là icon tải + [StyleUi.installs].
 */
@Composable
fun StyleCard(
    style: StyleUi,
    liked: Boolean,
    onClick: () -> Unit,
    onLikeToggle: () -> Unit,
    modifier: Modifier = Modifier,
    art: (@Composable () -> Unit)? = null,
    badge: (@Composable RowScope.() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .neoBox(
                backgroundBrush = style.previewBackground.toBackgroundBrush(),
                cornerRadius = 8.dp,
                shadowOffsetY = 5.dp,
                contentPadding = PaddingValues(2.dp),
            )
            .clip(RoundedCornerShape(8.dp))
            .noRippleClick(onClick),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (art != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .padding(8.dp),
                    contentAlignment = Alignment.Center,
                    content = { art() },
                )
            } else {
                // Art theme pin là ảnh nền vài nghìn px; painterResource giải nén nguyên
                // bản là hàng chục MB cho 1 ô lưới.
                StyleArt(
                    style = style,
                    maxSize = CardArtSize,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        // Ảnh nền tràn viền như ảnh bìa; icon thì chừa lề cho khỏi chật.
                        .padding(if (style.backgroundAsset != null) 0.dp else 8.dp)
                        .clip(RoundedCornerShape(6.dp)),
                )
            }
//            LikeButton(
//                liked = liked,
//                onToggle = onLikeToggle,
//                size = 22.dp,
//                modifier = Modifier
//                    .align(Alignment.TopEnd)
//                    .padding(6.dp),
//            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
        ) {
            Text(
                text = style.name,
                color = Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(5.dp))
            if (badge == null) {
                Row(
                    modifier = Modifier
                        .border(
                            BorderStroke(1.dp, Color.Black),
                            RoundedCornerShape(4.dp)
                        )
                        .clip(
                            RoundedCornerShape(4.dp)
                        )
                        .background(
                            SurfaceCream
                        )
                        .padding(10.dp, 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DownloadGlyph()
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = style.installs,
                        color = Ink,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

            }

        }
    }
}

@Composable
private fun MoreStylesCell(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            // Dựng đúng bộ khung của StyleCard: chỗ chừa cho bóng -> viền -> lớp lót.
            // Khớp từng lớp chứ không đoán chiều cao, để 2 ô luôn bằng nhau kể cả khi
            // sau này ô style đổi bố cục.
            .padding(end = CardShadow, bottom = CardShadow)
            .dashedBorder(cornerRadius = 8.dp)
            .padding(CardInset),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .padding(8.dp)
                .noRippleClick(onClick),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_more),
                contentDescription = null,
                modifier = Modifier.size(34.dp),
                colorFilter = ColorFilter.tint(Ink),
            )
        }

        // Khối chữ ăn hết phần còn lại, canh giữa — chỗ này bên StyleCard là tên + badge.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 8.dp, vertical = 7.dp)
                .noRippleClick(onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.home_more_styles),
                color = Ink.copy(alpha = 0.7f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun LikeButton(
    liked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 26.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .noRippleClick(onToggle),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_heart),
            contentDescription = stringResource(R.string.home_favorite),
            modifier = Modifier.fillMaxSize(),
            // Modulate: nền xám thành hồng, viền đen giữ nguyên.
            colorFilter = if (liked) ColorFilter.tint(BadgePink, BlendMode.Modulate) else null,
        )
    }
}

/** Kính lúp vẽ tay — tránh phụ thuộc material-icons. */
@Composable
private fun SearchGlyph(color: Color = Ink) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .drawBehind {
                val stroke = 2.dp.toPx()
                val radius = size.minDimension * 0.32f
                val center = Offset(size.width * 0.42f, size.height * 0.42f)
                drawCircle(color = color, radius = radius, center = center, style = Stroke(stroke))
                val start = Offset(
                    center.x + radius * 0.72f,
                    center.y + radius * 0.72f,
                )
                drawLine(
                    color = color,
                    start = start,
                    end = Offset(size.width * 0.9f, size.height * 0.9f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            },
    )
}

/** Mũi tên download nhỏ cho badge lượt cài. */
@Composable
private fun DownloadGlyph(color: Color = Ink) {
    Box(
        modifier = Modifier
            .size(9.dp)
            .drawBehind {
                val stroke = 1.4.dp.toPx()
                drawLine(
                    color = color,
                    start = Offset(size.width / 2f, 0f),
                    end = Offset(size.width / 2f, size.height * 0.72f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = color,
                    start = Offset(size.width * 0.18f, size.height * 0.45f),
                    end = Offset(size.width / 2f, size.height * 0.75f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = color,
                    start = Offset(size.width * 0.82f, size.height * 0.45f),
                    end = Offset(size.width / 2f, size.height * 0.75f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = color,
                    start = Offset(size.width * 0.12f, size.height),
                    end = Offset(size.width * 0.88f, size.height),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            },
    )
}

/** Cỡ decode ảnh trong ô style — ô rộng khoảng nửa màn. */
private val CardArtSize = 200.dp

/** Chỗ neoBox của ô style chừa cho bóng — ô "More Styles" phải chừa y hệt. */
private val CardShadow = 5.dp

/** contentPadding của neoBox trong ô style. */
private val CardInset = 2.dp
