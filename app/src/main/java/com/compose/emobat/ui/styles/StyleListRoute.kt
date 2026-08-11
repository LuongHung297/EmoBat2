package com.compose.emobat.ui.styles

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.compose.emobat.data.OverlayPreferences
import com.compose.emobat.ui.home.StyleSection
import com.compose.emobat.ui.home.StyleUi

/** Bản có hành vi thật của màn "See All": đọc/ghi tim ở prefs. */
@Composable
fun StyleListRoute(
    section: StyleSection,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onStyleClick: (StyleUi) -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = remember(context) { OverlayPreferences.get(context) }
    var liked by remember { mutableStateOf(prefs.favoriteStyleIds) }

    StyleListScreen(
        section = section,
        modifier = modifier,
        likedStyles = liked,
        onBack = onBack,
        onStyleClick = onStyleClick,
        onLikeToggle = { style ->
            prefs.toggleFavorite(style.id)
            liked = prefs.favoriteStyleIds
        },
    )
}
