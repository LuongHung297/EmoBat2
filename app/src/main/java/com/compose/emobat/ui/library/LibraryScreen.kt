package com.compose.emobat.ui.library

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.R
import com.compose.emobat.data.ChargingShowConfig
import com.compose.emobat.data.OverlayPreferences
import com.compose.emobat.data.SavedShow
import com.compose.emobat.data.ShowLibrary
import com.compose.emobat.ui.components.BackIcon
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.home.StyleCard
import com.compose.emobat.ui.home.StyleUi
import com.compose.emobat.ui.home.homeStyles
import com.compose.emobat.ui.profile.EmptyNote
import com.compose.emobat.ui.profile.GridRow
import com.compose.emobat.ui.profile.LibraryTab
import com.compose.emobat.ui.profile.LibraryTabs
import com.compose.emobat.ui.profile.SavedShowCell
import com.compose.emobat.ui.profile.ShowCellPadding
import com.compose.emobat.ui.profile.ShowGridColumns
import com.compose.emobat.ui.theme.AccentGreen
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.ScreenCream
import com.compose.emobat.ui.theme.SurfaceCream

/** Toàn bộ thư viện: cả 3 nhóm đổ ra 1 màn, không cắt bớt như bên Profile. */
@Composable
fun LibraryRoute(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onNewDiy: () -> Unit = {},
    onStyleClick: (StyleUi) -> Unit = {},
    onApplySaved: (ChargingShowConfig) -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = remember(context) { OverlayPreferences.get(context) }

    val library by remember(context) { ShowLibrary.observe(context) }
        .collectAsState(initial = emptyList())
    var favorites by remember { mutableStateOf(prefs.favoriteStyleIds) }

    // Tim lưu ở prefs (không có Flow) nên phải đọc lại lúc màn quay lại foreground.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffectOnResume(lifecycleOwner) { favorites = prefs.favoriteStyleIds }

    LibraryScreen(
        library = library,
        favorites = homeStyles.filter { it.id in favorites },
        modifier = modifier,
        onBack = onBack,
        onNewDiy = onNewDiy,
        onStyleClick = onStyleClick,
        onSavedClick = { saved -> onApplySaved(saved.config) },
    )
}

@Composable
private fun DisposableEffectOnResume(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onResume: () -> Unit,
) {
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) onResume()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

@Composable
fun LibraryScreen(
    library: List<SavedShow>,
    favorites: List<StyleUi>,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onNewDiy: () -> Unit = {},
    onStyleClick: (StyleUi) -> Unit = {},
    onSavedClick: (SavedShow) -> Unit = {},
) {
    // Cùng bộ chip với Profile: đổi nhóm ngay tại chỗ, không đổ cả 3 ra một lượt.
    var tab by rememberSaveable { mutableStateOf(LibraryTab.MyDiy) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenCream)
            .statusBarsPadding(),
    ) {
        LibraryTopBar(
            count = when (tab) {
                LibraryTab.MyDiy -> library.size
                LibraryTab.Favorites -> favorites.size
            },
            onBack = onBack,
            onNewDiy = onNewDiy,
        )

        LibraryTabs(
            selected = tab,
            onSelect = { tab = it },
            modifier = Modifier.padding(horizontal = ShowCellPadding, vertical = 8.dp),
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp),
        ) {
            when (tab) {
                LibraryTab.MyDiy -> if (library.isEmpty()) {
                    item { EmptyNote(text = stringResource(R.string.library_empty)) }
                } else {
                    savedGrid(library, onSavedClick)
                }

                LibraryTab.Favorites -> if (favorites.isEmpty()) {
                    item { EmptyNote(text = stringResource(R.string.profile_favorites_empty)) }
                } else {
                    items(favorites.chunked(ShowGridColumns)) { row ->
                        GridRow {
                            row.forEach { style ->
                                StyleCard(
                                    style = style,
                                    liked = true,
                                    onClick = { onStyleClick(style) },
                                    onLikeToggle = {},
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(ShowGridColumns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }

            }
        }
    }
}

private fun LazyListScope.savedGrid(
    library: List<SavedShow>,
    onSavedClick: (SavedShow) -> Unit,
) {
    items(library.chunked(ShowGridColumns)) { row ->
        GridRow {
            row.forEach { saved ->
                SavedShowCell(
                    saved = saved,
                    onClick = { onSavedClick(saved) },
                    modifier = Modifier.weight(1f),
                )
            }
            repeat(ShowGridColumns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** Tạo mới nằm ở nút + trên thanh tiêu đề, không chen vào lưới như bên Profile. */
@Composable
private fun LibraryTopBar(count: Int, onBack: () -> Unit, onNewDiy: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ShowCellPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .neoBox(backgroundColor = Color.White, cornerRadius = 10.dp, shadowOffsetY = 3.dp)
                .noRippleClick(onBack),
            contentAlignment = Alignment.Center,
        ) {
            BackIcon(size = 15.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.library_title),
                color = Ink,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.library_count, count),
                color = Ink.copy(alpha = 0.55f),
                fontSize = 11.sp,
            )
        }
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(36.dp)
                .neoBox(backgroundColor = SurfaceCream, cornerRadius = 10.dp, shadowOffsetY = 3.dp)
                .noRippleClick(onNewDiy),
            contentAlignment = Alignment.Center,
        ) {
            PlusGlyph()
        }
    }
}

@Composable
private fun PlusGlyph(color: Color = Ink) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val stroke = 2.4.dp.toPx()
        drawLine(
            color,
            Offset(size.width / 2f, 0f),
            Offset(size.width / 2f, size.height),
            stroke,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(0f, size.height / 2f),
            Offset(size.width, size.height / 2f),
            stroke,
            StrokeCap.Round,
        )
    }
}

