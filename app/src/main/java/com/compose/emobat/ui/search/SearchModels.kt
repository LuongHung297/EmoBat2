package com.compose.emobat.ui.search

import androidx.compose.ui.graphics.Color
import com.compose.emobat.ui.home.StyleUi
import com.compose.emobat.ui.home.homeStyles
import com.compose.emobat.ui.theme.AccentGreen
import com.compose.emobat.ui.theme.BadgePink
import com.compose.emobat.ui.theme.ChipYellow
import com.compose.emobat.ui.theme.NavPurple
import com.compose.emobat.ui.theme.SliderBlue

/**
 * 1 dòng trong TRENDING SEARCHES.
 *
 * @param keyword thứ đổ vào ô tìm kiếm khi bấm
 * @param count số lượt cài của style, hiện ở mép phải
 */
data class TrendingSearch(
    val keyword: String,
    val count: String,
    val badgeColor: Color,
)

/** Màu huy hiệu theo hạng; hết màu thì quay vòng. */
private val rankColors = listOf(NavPurple, BadgePink, ChipYellow, SliderBlue, AccentGreen)

/**
 * Trending = mấy style đứng đầu danh sách, không phải bảng từ khoá riêng.
 *
 * Tên style có phần đuôi kiểu "Neon Pulse • Editor's Pick"; từ khoá chỉ lấy phần trước dấu
 * "•" cho gọn và để [matchesQuery] khớp rộng hơn.
 */
fun trendingSearches(
    styles: List<StyleUi> = homeStyles,
    limit: Int = 5,
): List<TrendingSearch> = styles.take(limit).mapIndexed { index, style ->
    TrendingSearch(
        keyword = style.searchKeyword,
        count = style.installs,
        badgeColor = rankColors[index % rankColors.size],
    )
}

val StyleUi.searchKeyword: String get() = name.substringBefore("•").trim()

/**
 * Khớp khi **mọi** từ trong [query] xuất hiện ở tên hoặc category.
 *
 * Dùng AND chứ không phải OR: gõ "cat cute" là muốn mèo dễ thương, không phải mọi thứ
 * mèo cộng mọi thứ dễ thương.
 */
fun StyleUi.matchesQuery(query: String): Boolean {
    val words = query.trim().split(WHITESPACE).filter { it.isNotBlank() }
    if (words.isEmpty()) return true
    val haystack = "$name ${category.name}".lowercase()
    return words.all { haystack.contains(it.lowercase()) }
}

fun searchStyles(query: String, styles: List<StyleUi> = homeStyles): List<StyleUi> =
    styles.filter { it.matchesQuery(query) }

private val WHITESPACE = "\\s+".toRegex()
