package com.compose.emobat.ui.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.compose.emobat.data.OverlayPreferences
import com.compose.emobat.ui.home.StyleUi

/**
 * Bản có hành vi thật của màn Search: đọc/ghi lịch sử tìm kiếm và danh sách tim ở prefs.
 */
@Composable
fun SearchRoute(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onStyleClick: (StyleUi) -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = remember(context) { OverlayPreferences.get(context) }

    var recent by remember { mutableStateOf(prefs.recentSearches) }
    var liked by remember { mutableStateOf(prefs.favoriteStyleIds) }

    SearchScreen(
        modifier = modifier,
        recentSearches = recent,
        likedStyles = liked,
        onBack = onBack,
        onSubmitQuery = { query ->
            prefs.addRecentSearch(query)
            recent = prefs.recentSearches
        },
        onRemoveRecent = { term ->
            prefs.removeRecentSearch(term)
            recent = prefs.recentSearches
        },
        onStyleClick = onStyleClick,
        onLikeToggle = { style ->
            prefs.toggleFavorite(style.id)
            liked = prefs.favoriteStyleIds
        },
    )
}
