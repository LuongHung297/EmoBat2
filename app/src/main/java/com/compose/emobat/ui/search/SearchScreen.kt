package com.compose.emobat.ui.search

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.R
import com.compose.emobat.ui.components.SearchField
import com.compose.emobat.ui.components.SectionLabel
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.home.StyleCard
import com.compose.emobat.ui.home.StyleUi
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.ScreenCream
import com.compose.emobat.ui.theme.BadgePink
import com.compose.emobat.ui.theme.SurfaceCream

private val ScreenPadding = 16.dp
private val GridGap = 12.dp
private const val GridColumns = 2

/**
 * Màn tìm charging show, mở từ ô Search ở Home.
 *
 * Ô rỗng -> gợi ý: từ khoá vừa tìm ([recentSearches]) và bảng trending.
 * Có chữ -> lưới kết quả, lọc ngay theo từng ký tự gõ.
 *
 * Màn không giữ lịch sử: [recentSearches] đi vào, thao tác bắn ra callback để route ghi
 * xuống prefs.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    modifier: Modifier = Modifier,
    recentSearches: List<String> = emptyList(),
    trending: List<TrendingSearch> = trendingSearches(),
    likedStyles: Set<String> = emptySet(),
    onBack: () -> Unit = {},
    onSubmitQuery: (String) -> Unit = {},
    onRemoveRecent: (String) -> Unit = {},
    onStyleClick: (StyleUi) -> Unit = {},
    onLikeToggle: (StyleUi) -> Unit = {},
) {
    var query by rememberSaveable { mutableStateOf("") }
    // Từ khoá chờ xác nhận xoá; null = không có dialog.
    var pendingRemoval by rememberSaveable { mutableStateOf<String?>(null) }
    val keyboard = LocalSoftwareKeyboardController.current

    fun submit(text: String) {
        query = text
        onSubmitQuery(text)
        keyboard?.hide()
    }

    val results = remember(query) { if (query.isBlank()) emptyList() else searchStyles(query) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenCream)
            .statusBarsPadding(),
    ) {
        SearchBar(
            query = query,
            onQueryChange = { query = it },
            onSubmit = { submit(query) },
            onCancel = onBack,
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            if (query.isBlank()) {
                if (recentSearches.isNotEmpty()) {
                    item { Label(R.string.search_recent) }
                    item {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = ScreenPadding),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            recentSearches.forEach { term ->
                                RecentChip(
                                    term = term,
                                    onClick = { submit(term) },
                                    onRemove = { pendingRemoval = term },
                                )
                            }
                        }
                    }
                }

                item { Label(R.string.search_trending) }
                itemsIndexed(trending) { index, item ->
                    TrendingRow(
                        rank = index + 1,
                        item = item,
                        onClick = { submit(item.keyword) },
                        modifier = Modifier.padding(
                            horizontal = ScreenPadding,
                            vertical = 5.dp,
                        ),
                    )
                }
            } else if (results.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.search_empty, query),
                        color = Ink.copy(alpha = 0.55f),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(ScreenPadding, 24.dp),
                    )
                }
            } else {
                items(results.chunked(GridColumns)) { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ScreenPadding, vertical = GridGap / 2),
                        horizontalArrangement = Arrangement.spacedBy(GridGap),
                    ) {
                        row.forEach { style ->
                            StyleCard(
                                style = style,
                                liked = style.id in likedStyles,
                                onClick = { onStyleClick(style) },
                                onLikeToggle = { onLikeToggle(style) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        // Giữ lưới cân khi hàng cuối lẻ ô.
                        repeat(GridColumns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }

    pendingRemoval?.let { term ->
        ConfirmRemoveDialog(
            term = term,
            onDismiss = { pendingRemoval = null },
            onConfirm = {
                onRemoveRecent(term)
                pendingRemoval = null
            },
        )
    }
}

@Composable
private fun Label(resId: Int) {
    SectionLabel(
        text = stringResource(resId),
        modifier = Modifier.padding(
            start = ScreenPadding,
            end = ScreenPadding,
            top = 18.dp,
            bottom = 10.dp,
        ),
    )
}

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onCancel: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchField(
            query = query,
            onQueryChange = onQueryChange,
            onSubmit = onSubmit,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.search_cancel),
            color = Ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.noRippleClick(onCancel),
        )
    }
}

@Composable
private fun RecentChip(
    term: String,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .padding(bottom = 8.dp)
            .neoBox(
                backgroundColor = SurfaceCream,
                borderWidth = 1.5.dp,
                cornerRadius = 8.dp,
                shadowOffsetY = 3.dp,
                contentPadding = PaddingValues(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
            )
            .noRippleClick(onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = term,
            color = Ink,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(6.dp))
        Image(
            painter = painterResource(R.drawable.ic_close),
            contentDescription = stringResource(R.string.search_remove_confirm),
            modifier = Modifier
                .size(14.dp)
                // Bấm chữ X là xoá; bấm phần còn lại là tìm lại từ khoá đó.
                .noRippleClick(onRemove),
            colorFilter = ColorFilter.tint(Ink.copy(alpha = 0.55f)),
        )
    }
}

@Composable
private fun TrendingRow(
    rank: Int,
    item: TrendingSearch,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .neoBox(
                backgroundColor = Color.White,
                cornerRadius = 10.dp,
                shadowOffsetY = 4.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            )
            .noRippleClick(onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .background(item.badgeColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "$rank",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
            )
        }

        Spacer(Modifier.width(12.dp))
        Text(
            text = item.keyword,
            color = Ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        Text(
            text = stringResource(R.string.search_trend_count, item.count),
            color = Ink.copy(alpha = 0.5f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

/**
 * Xoá 1 từ khoá khỏi lịch sử phải hỏi lại: chữ X bé, nằm ngay cạnh vùng bấm để tìm lại,
 * rất dễ chạm nhầm.
 */
@Composable
private fun ConfirmRemoveDialog(
    term: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .neoBox(
                    backgroundColor = Color.White,
                    cornerRadius = 16.dp,
                    shadowOffsetY = 6.dp,
                    contentPadding = PaddingValues(18.dp),
                ),
        ) {
            Text(
                text = stringResource(R.string.search_remove_title),
                color = Ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.search_remove_body, term),
                color = Ink.copy(alpha = 0.6f),
                fontSize = 13.sp,
            )

            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DialogButton(
                    label = stringResource(R.string.search_cancel),
                    background = SurfaceCream,
                    textColor = Ink,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                DialogButton(
                    label = stringResource(R.string.search_remove_confirm),
                    background = BadgePink,
                    textColor = Color.White,
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DialogButton(
    label: String,
    background: Color,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .neoBox(
                backgroundColor = background,
                cornerRadius = 10.dp,
                shadowOffsetY = 4.dp,
            )
            .noRippleClick(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
