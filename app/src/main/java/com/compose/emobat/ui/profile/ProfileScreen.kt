package com.compose.emobat.ui.profile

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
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
import com.compose.emobat.data.StatusBarConfig
import com.compose.emobat.ui.components.BottomNavBar
import com.compose.emobat.ui.components.ChevronIcon
import com.compose.emobat.ui.components.NavItemUi
import com.compose.emobat.ui.components.SectionLabel
import com.compose.emobat.ui.components.SettingsIcon
import com.compose.emobat.ui.components.appNavItems
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.home.StyleCard
import com.compose.emobat.ui.home.StyleUi
import com.compose.emobat.ui.home.homeStyles
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.NavPurple
import com.compose.emobat.ui.theme.ScreenCream

private val ScreenPadding = ShowCellPadding

/** Profile chỉ khoe đúng 1 hàng 3 cột; đủ bộ nằm ở màn Library. */
private const val ProfileColumns = 3

/** Bản có data thật: show đang bật + thư viện đã lưu + style đã thả tim. */
@Composable
fun ProfileRoute(
    navItems: List<NavItemUi>,
    selectedTab: String,
    onTabSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
    onEditShow: () -> Unit = {},
    onManageOverlay: () -> Unit = {},
    onNewDiy: () -> Unit = {},
    onStyleClick: (StyleUi) -> Unit = {},
    onApplySaved: (ChargingShowConfig) -> Unit = {},
    onSeeMore: () -> Unit = {},
    onOpenWidgets: () -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = remember(context) { OverlayPreferences.get(context) }

    // Thư viện tự cập nhật qua Flow của Room — lưu ở DIY xong quay về là thấy ngay.
    val library by remember(context) { ShowLibrary.observe(context) }
        .collectAsState(initial = emptyList())

    var activeShow by remember { mutableStateOf(prefs.activeShow) }
    var showEnabled by remember { mutableStateOf(prefs.chargingShowEnabled) }
    var overlayEnabled by remember { mutableStateOf(prefs.enabled) }
    var statusBar by remember { mutableStateOf(prefs.statusBar) }
    var favorites by remember { mutableStateOf(prefs.favoriteStyleIds) }

    // Prefs không có Flow nên phần này vẫn phải đọc lại khi màn quay lại foreground.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event != Lifecycle.Event.ON_RESUME) return@LifecycleEventObserver
            activeShow = prefs.activeShow
            showEnabled = prefs.chargingShowEnabled
            overlayEnabled = prefs.enabled
            statusBar = prefs.statusBar
            favorites = prefs.favoriteStyleIds
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    ProfileScreen(
        activeShow = activeShow,
        showEnabled = showEnabled,
        overlayEnabled = overlayEnabled,
        statusBar = statusBar,
        library = library,
        favorites = homeStyles.filter { it.id in favorites },
        navItems = navItems,
        selectedTab = selectedTab,
        onTabSelected = onTabSelected,
        modifier = modifier,
        onOpenSettings = onOpenSettings,
        onEditShow = onEditShow,
        onManageOverlay = onManageOverlay,
        onNewDiy = onNewDiy,
        onStyleClick = onStyleClick,
        onSavedClick = { saved -> onApplySaved(saved.config) },
        onSeeMore = onSeeMore,
        onOpenWidgets = onOpenWidgets,
    )
}

@Composable
fun ProfileScreen(
    activeShow: ChargingShowConfig?,
    showEnabled: Boolean,
    overlayEnabled: Boolean,
    statusBar: StatusBarConfig,
    library: List<SavedShow>,
    favorites: List<StyleUi>,
    navItems: List<NavItemUi> = appNavItems,
    selectedTab: String = "profile",
    onTabSelected: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
    onEditShow: () -> Unit = {},
    onManageOverlay: () -> Unit = {},
    onNewDiy: () -> Unit = {},
    onStyleClick: (StyleUi) -> Unit = {},
    onSavedClick: (SavedShow) -> Unit = {},
    onSeeMore: () -> Unit = {},
    onOpenWidgets: () -> Unit = {},
) {
    var tab by rememberSaveable { mutableStateOf(LibraryTab.MyDiy) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenCream)
            .statusBarsPadding(),
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 20.dp),
        ) {
            item { ProfileHeader(onOpenSettings = onOpenSettings) }

            item {
                SectionLabel(
                    text = stringResource(R.string.profile_active_now),
                    modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 10.dp),
                )
            }

            item {
                ActiveShowCard(
                    config = activeShow,
                    enabled = showEnabled,
                    onAction = onEditShow,
                    modifier = Modifier.padding(horizontal = ScreenPadding),
                )
            }

            item {
                ActiveOverlayCard(
                    config = statusBar,
                    enabled = overlayEnabled,
                    onAction = onManageOverlay,
                    modifier = Modifier.padding(
                        start = ScreenPadding,
                        end = ScreenPadding,
                        top = 10.dp,
                    ),
                )
            }

            item {
                LibraryTabs(
                    selected = tab,
                    onSelect = { tab = it },
                    modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 16.dp),
                )
            }

            // Đúng 1 hàng 3 cột; xem đủ thì bấm See More sang màn Library.
            item {
                when (tab) {
                    LibraryTab.MyDiy -> GridRow {
                        // Ô "New DIY" chiếm 1 cột nên chỉ còn chỗ cho 2 show.
                        val shown = library.take(ProfileColumns - 1)
                        shown.forEach { saved ->
                            SavedShowCell(
                                saved = saved,
                                onClick = { onSavedClick(saved) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        NewDiyCell(onClick = onNewDiy, modifier = Modifier.weight(1f))
                        repeat(ProfileColumns - 1 - shown.size) { Spacer(Modifier.weight(1f)) }
                    }

                    LibraryTab.Favorites -> if (favorites.isEmpty()) {
                        EmptyNote(text = stringResource(R.string.profile_favorites_empty))
                    } else {
                        GridRow {
                            val shown = favorites.take(ProfileColumns)
                            shown.forEach { style ->
                                StyleCard(
                                    style = style,
                                    liked = true,
                                    onClick = { onStyleClick(style) },
                                    onLikeToggle = {},
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(ProfileColumns - shown.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.profile_see_more),
                        color = Ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.noRippleClick(onSeeMore),
                    )
                }
            }

            item {
                Spacer(Modifier.height(18.dp))
                ActionRow(
                    emoji = "🧩",
                    label = stringResource(R.string.profile_widgets_row),
                    onClick = onOpenWidgets,
                    modifier = Modifier.padding(horizontal = ScreenPadding),
                )
                Spacer(Modifier.height(10.dp))
            }
        }

        BottomNavBar(
            items = navItems,
            selectedId = selectedTab,
            onSelect = onTabSelected,
            modifier = Modifier
                .background(NavPurple)
                .padding(16.dp, 12.dp)
                .navigationBarsPadding(),
        )
    }
}

// ---- Thành phần ----

@Composable
private fun ProfileHeader(onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.profile_title),
                color = Ink,
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
            )
            Text(
                text = stringResource(R.string.profile_subtitle),
                color = Ink.copy(alpha = 0.55f),
                fontSize = 12.sp,
            )
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .neoBox(backgroundColor = Color.White, cornerRadius = 10.dp, shadowOffsetY = 3.dp)
                .noRippleClick(onOpenSettings),
            contentAlignment = Alignment.Center,
        ) {
            SettingsIcon()
        }
    }
}

@Composable
private fun ActiveShowCard(
    config: ChargingShowConfig?,
    enabled: Boolean,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ActiveCard(
        title = config?.name ?: stringResource(R.string.profile_no_show),
        subtitle = when {
            config == null -> stringResource(R.string.profile_no_show_desc)
            else -> stringResource(
                R.string.profile_show_state,
                stringResource(if (enabled) R.string.profile_on else R.string.profile_off),
                stringResource(
                    if (config.soundId == ChargingShowConfig.SOUND_NONE) {
                        R.string.profile_sound_off
                    } else {
                        R.string.profile_sound_on
                    },
                ),
            )
        },
        actionLabel = stringResource(
            if (config == null) R.string.profile_create else R.string.profile_edit,
        ),
        onAction = onAction,
        modifier = modifier,
        thumbnail = { ShowThumbnail(config) },
    )
}

@Composable
private fun ActiveOverlayCard(
    config: StatusBarConfig,
    enabled: Boolean,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ActiveCard(
        title = stringResource(R.string.status_title),
        subtitle = stringResource(
            R.string.profile_overlay_state,
            config.pinPackId.orEmpty().ifBlank { stringResource(R.string.battery_custom) },
            stringResource(if (enabled) R.string.profile_on else R.string.profile_off),
        ),
        actionLabel = stringResource(R.string.profile_manage),
        onAction = onAction,
        modifier = modifier,
        // Thumbnail = lát cắt của thanh: nền đang chọn + icon pin của pack.
        thumbnail = {
            Box(
                modifier = Modifier
                    .size(ThumbnailSize)
                    .neoBox(
                        backgroundBrush = Brush.verticalGradient(config.gradientComposeColors),
                        borderWidth = 1.5.dp,
                        cornerRadius = 8.dp,
                        shadowOffsetY = 2.dp,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "🔋", fontSize = 18.sp)
            }
        },
    )
}

@Composable
private fun ActiveCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    thumbnail: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .neoBox(
                backgroundColor = Color.White,
                cornerRadius = 12.dp,
                shadowOffsetY = 4.dp,
                contentPadding = PaddingValues(12.dp),
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(ThumbnailSize)
                .neoBox(
                    backgroundColor = ScreenCream,
                    borderWidth = 1.5.dp,
                    cornerRadius = 10.dp,
                    shadowOffsetY = 2.dp,
                ),
            contentAlignment = Alignment.Center,
            content = { thumbnail() },
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = Ink.copy(alpha = 0.55f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = actionLabel,
            color = Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.noRippleClick(onAction),
        )
    }
}

/** Ảnh đại diện show: ưu tiên ảnh người dùng chọn, rồi drawable của style, cuối cùng emoji. */
@Composable
private fun ActionRow(
    emoji: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .neoBox(
                backgroundColor = Color.White,
                cornerRadius = 12.dp,
                shadowOffsetY = 4.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 13.dp),
            )
            .noRippleClick(onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = emoji, fontSize = 14.sp)
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            color = Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        ChevronIcon()
    }
}

