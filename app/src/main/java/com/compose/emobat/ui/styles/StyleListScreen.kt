package com.compose.emobat.ui.styles

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.R
import com.compose.emobat.ui.components.BackIcon
import com.compose.emobat.ui.components.SearchField
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.home.StyleCard
import com.compose.emobat.ui.home.StyleSection
import com.compose.emobat.ui.home.StyleUi
import com.compose.emobat.ui.home.stylesOf
import com.compose.emobat.ui.search.matchesQuery
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.ScreenCream

private val ScreenPadding = 16.dp
private val GridGap = 12.dp
private const val GridColumns = 2

/**
 * Danh sách đầy đủ của 1 khối trên Home ("See All").
 *
 * Có ô tìm kiếm riêng, nhưng chỉ lọc trong đúng khối này — khác màn Search toàn cục.
 */
@Composable
fun StyleListScreen(
    section: StyleSection,
    modifier: Modifier = Modifier,
    styles: List<StyleUi> = stylesOf(section),
    likedStyles: Set<String> = emptySet(),
    onBack: () -> Unit = {},
    onStyleClick: (StyleUi) -> Unit = {},
    onLikeToggle: (StyleUi) -> Unit = {},
) {
    var query by rememberSaveable(section) { mutableStateOf("") }
    val results = remember(styles, query) { styles.filter { it.matchesQuery(query) } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenCream)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenPadding, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .neoBox(
                        backgroundColor = Color.White,
                        borderWidth = 1.5.dp,
                        cornerRadius = 10.dp,
                        shadowOffsetY = 3.dp,
                    )
                    .noRippleClick(onBack),
                contentAlignment = Alignment.Center,
            ) {
                BackIcon(tint = Ink)
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(section.title),
                color = Ink,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
            )
        }

        SearchField(
            query = query,
            onQueryChange = { query = it },
            modifier = Modifier.padding(horizontal = ScreenPadding),
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp),
        ) {
            if (results.isEmpty()) {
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
                            // Tên style dài ngắn khác nhau; ép cả hàng theo ô cao nhất.
                            .height(IntrinsicSize.Min)
                            .padding(horizontal = ScreenPadding, vertical = GridGap / 2),
                        horizontalArrangement = Arrangement.spacedBy(GridGap),
                    ) {
                        row.forEach { style ->
                            StyleCard(
                                style = style,
                                liked = style.id in likedStyles,
                                onClick = { onStyleClick(style) },
                                onLikeToggle = { onLikeToggle(style) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                        // Giữ lưới cân khi hàng cuối lẻ ô.
                        repeat(GridColumns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        Spacer(Modifier.navigationBarsPadding())
    }
}
