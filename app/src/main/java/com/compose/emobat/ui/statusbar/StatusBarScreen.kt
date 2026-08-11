package com.compose.emobat.ui.statusbar

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.Helper.rememberSampledPainter
import com.compose.emobat.R
import com.compose.emobat.data.StatusBarBackground
import com.compose.emobat.data.StatusBarConfig
import com.compose.emobat.data.TrollFrame
import com.compose.emobat.data.TrollPack
import com.compose.emobat.ui.components.BackIcon
import com.compose.emobat.ui.components.BehaviorCard
import com.compose.emobat.ui.components.BehaviorUi
import com.compose.emobat.ui.components.BottomNavBar
import com.compose.emobat.ui.components.NavItemUi
import com.compose.emobat.ui.components.NeoSegmented
import com.compose.emobat.ui.components.NeoSlider
import com.compose.emobat.ui.components.NeoSwitch
import com.compose.emobat.ui.components.SectionLabel
import com.compose.emobat.ui.components.appNavItems
import com.compose.emobat.ui.components.dashedBorder
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.premium.ProLockDialog
import com.compose.emobat.ui.premium.ProLockState
import com.compose.emobat.ui.premium.rememberProLock
import com.compose.emobat.ui.theme.AccentGreen
import com.compose.emobat.ui.theme.BadgePink
import com.compose.emobat.ui.theme.ChipYellow
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.NavPurple
import com.compose.emobat.ui.theme.ScreenCream
import com.compose.emobat.ui.theme.SliderBlue
import com.compose.emobat.ui.theme.SliderPurple
import com.compose.emobat.ui.theme.SurfaceCream
import com.compose.emobat.ui.theme.TrackGrey
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

private val ScreenPadding = 16.dp
private val GridGap = 10.dp
private const val GridColumns = 4

/**
 * Status Bar: người dùng dựng thanh trạng thái của riêng mình, app vẽ đè lên thanh của hệ thống.
 *
 * Màn này không giữ config — [config] đi vào, mọi thay đổi bắn ra [onConfigChange] để route
 * ghi xuống prefs; service nghe pref đổi và vẽ lại ngay.
 *
 * @param hasAccessibility chưa bật service trợ năng -> master switch không bật được, CTA
 *   chuyển sang mở trang Cài đặt
 * @param percent mức pin thật, để ô preview khớp với thanh đang chạy
 */
@Composable
fun StatusBarScreen(
    config: StatusBarConfig,
    onConfigChange: (StatusBarConfig) -> Unit,
    modifier: Modifier = Modifier,
    hasAccessibility: Boolean = true,
    hasNotificationAccess: Boolean = true,
    enabled: Boolean = false,
    percent: Int = 82,
    backgrounds: List<StatusBarBackground> = emptyList(),
    behaviors: List<BehaviorUi> = statusBarBehaviors,
    navItems: List<NavItemUi> = appNavItems,
    onGrantPermission: () -> Unit = {},
    onToggleOverlay: (Boolean) -> Unit = {},
    /** Ghi config đang chỉnh xuống thật — nút lớn dưới cùng. */
    onApply: () -> Unit = {},
    /** Có nút back = màn con mở từ Home; không có = tab, hiện bottom nav. */
    onBack: (() -> Unit)? = null,
    onPickBackgroundImage: () -> Unit = {},
    onOpenEmojiPicker: () -> Unit = {},
    onOpenBackgroundPicker: () -> Unit = {},
    onOpenPinPicker: () -> Unit = {},
    onGrantNotificationAccess: () -> Unit = {},
    /** Mở màn bán gói Pro, từ hộp thoại mở khoá. */
    onOpenPro: () -> Unit = {},
    selectedTab: String = "statusbar",
    onTabSelected: (String) -> Unit = {},
) {
    var tab by rememberSaveable { mutableStateOf(StatusBarTab.Background) }

    val lock = rememberProLock()
    val packs = rememberTrollPacks()
    val active = enabled && hasAccessibility
    val clock = rememberClock(config.use24hClock)

    fun setOverlay(on: Boolean) {
        if (!hasAccessibility) {
            onGrantPermission()
            return
        }
        onToggleOverlay(on)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenCream)
            .statusBarsPadding(),
    ) {
        // Màn con mở từ Home: ghim đầu (back + ô preview) và cuối (nút Apply), phần chọn
        // ở giữa mới cuộn — chỉnh xong nhìn thấy kết quả ngay, không phải kéo lên kéo xuống.
        val pinned = onBack != null

        @Composable
        fun Head() {
            StatusBarHeader(
                overlayOn = active,
                onOverlayChange = { setOverlay(it) },
                onBack = onBack,
            )
            if (!hasAccessibility) {
                PermissionBanner(
                    onGrant = onGrantPermission,
                    modifier = Modifier.padding(
                        start = ScreenPadding,
                        end = ScreenPadding,
                        bottom = 12.dp,
                    ),
                )
            }
            PreviewCard(
                config = config,
                percent = percent,
                clock = clock,
                onConfigChange = onConfigChange,
                modifier = Modifier.padding(horizontal = ScreenPadding),
            )
        }

        if (pinned) {
            Column(modifier = Modifier.background(ScreenCream)) { Head() }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 20.dp),
        ) {
            if (!pinned) {
                item { Head() }
            }

            item { Label(R.string.status_section_interface) }

            item {
                InterfaceCard(
                    lock = lock.state,
                    config = config,
                    tab = tab,
                    backgrounds = backgrounds,
                    onTabChange = { tab = it },
                    onSeeMore = onOpenBackgroundPicker,
                    onConfigChange = onConfigChange,
                    onPickImage = onPickBackgroundImage,
                    modifier = Modifier.padding(horizontal = ScreenPadding),
                )
            }

            item { Label(R.string.status_section_emoji) }

            item {
                EmojiCard(
                    lock = lock.state,
                    config = config,
                    packs = packs,
                    onSeeMore = onOpenEmojiPicker,
                    onConfigChange = onConfigChange,
                    modifier = Modifier.padding(horizontal = ScreenPadding),
                )
            }

            item { Label(R.string.status_section_pin) }

            item {
                PinCard(
                    lock = lock.state,
                    config = config,
                    packs = packs,
                    onSeeMore = onOpenPinPicker,
                    onConfigChange = onConfigChange,
                    modifier = Modifier.padding(horizontal = ScreenPadding),
                )
            }

            item { Label(R.string.status_section_behavior) }

            item {
                BehaviorCard(
                    behaviors = behaviors,
                    blockedOf = { it.needsNotificationAccess && !hasNotificationAccess },
                    checkedOf = { behavior ->
                        when (behavior.id) {
                            BehaviorNotificationIcons ->
                                config.showNotificationIcons && hasNotificationAccess
                            BehaviorShowPercent -> config.showPercent
                            BehaviorClock24h -> config.use24hClock
                            BehaviorHideShade -> config.hideOnShade
                            else -> config.hideOnLandscape
                        }
                    },
                    onCheckedChange = { behavior, checked ->
                        // Chưa cấp quyền đọc thông báo -> đẩy sang trang Cài đặt thay vì bật.
                        if (behavior.needsNotificationAccess && !hasNotificationAccess) {
                            onGrantNotificationAccess()
                            return@BehaviorCard
                        }
                        onConfigChange(
                            when (behavior.id) {
                                BehaviorNotificationIcons ->
                                    config.copy(showNotificationIcons = checked)
                                BehaviorShowPercent -> config.copy(showPercent = checked)
                                BehaviorClock24h -> config.copy(use24hClock = checked)
                                BehaviorHideShade -> config.copy(hideOnShade = checked)
                                else -> config.copy(hideOnLandscape = checked)
                            },
                        )
                    },
                    modifier = Modifier.padding(horizontal = ScreenPadding),
                )
            }

            // Màn con ghim nút ở dưới; tab thì thả vào cuối danh sách vì đã có bottom nav.
            if (!pinned) {
                item {
                    ApplyButton(
                        hasAccessibility = hasAccessibility,
                        onApply = onApply,
                        modifier = Modifier.padding(
                            horizontal = ScreenPadding,
                            vertical = 20.dp,
                        ),
                    )
                }
            }
        }

        if (!pinned) {
            BottomNavBar(
                items = navItems,
                selectedId = selectedTab,
                onSelect = onTabSelected,
                modifier = Modifier
                    .background(NavPurple)
                    .padding(16.dp, 12.dp)
                    .navigationBarsPadding(),
            )
        } else {
            // Ghim dưới cùng: vào từ Home là để bấm Apply, không bắt cuộn hết màn mới thấy nút.
            ApplyButton(
                hasAccessibility = hasAccessibility,
                onApply = onApply,
                modifier = Modifier
                    .background(ScreenCream)
                    .padding(horizontal = ScreenPadding, vertical = 12.dp)
                    .navigationBarsPadding(),
            )
        }
    }

    // Bấm ô nền hay pack đang khoá đều rơi vào hộp thoại này.
    ProLockDialog(holder = lock, onOpenPremium = onOpenPro)
}

@Composable
private fun ApplyButton(
    hasAccessibility: Boolean,
    onApply: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .neoBox(
                backgroundColor = if (hasAccessibility) AccentGreen else ChipYellow,
                cornerRadius = 12.dp,
                shadowOffsetY = 5.dp,
            )
            .noRippleClick(onApply),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(
                if (hasAccessibility) R.string.status_apply else R.string.status_open_a11y,
            ),
            color = Ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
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
            top = 20.dp,
            bottom = 10.dp,
        ),
    )
}

@Composable
private fun StatusBarHeader(
    overlayOn: Boolean,
    onOverlayChange: (Boolean) -> Unit,
    onBack: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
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
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.status_title),
                color = Ink,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.status_subtitle),
                color = Ink.copy(alpha = 0.55f),
                fontSize = 12.sp,
            )
        }
        // Master switch: tắt là thanh biến mất ngay.
        NeoSwitch(checked = overlayOn, onCheckedChange = onOverlayChange)
    }
}

@Composable
private fun PermissionBanner(
    onGrant: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .neoBox(
                backgroundColor = ChipYellow,
                cornerRadius = 12.dp,
                shadowOffsetY = 5.dp,
                contentPadding = PaddingValues(12.dp),
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "⚠️", fontSize = 20.sp)
        Spacer(Modifier.size(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.status_a11y_needed),
                color = Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.status_permission_desc),
                color = Ink.copy(alpha = 0.7f),
                fontSize = 11.sp,
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .neoBox(
                        backgroundColor = SurfaceCream,
                        borderWidth = 1.5.dp,
                        cornerRadius = 8.dp,
                        shadowOffsetY = 3.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    )
                    .noRippleClick(onGrant),
            ) {
                Text(
                    text = stringResource(R.string.status_open_a11y),
                    color = Ink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/** Ô preview + 3 thước đo hình học của thanh (cao, lề trái, lề phải). */
@Composable
private fun PreviewCard(
    config: StatusBarConfig,
    percent: Int,
    clock: String,
    onConfigChange: (StatusBarConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .neoBox(
                backgroundColor = Color.White,
                cornerRadius = 12.dp,
                shadowOffsetY = 5.dp,
                contentPadding = PaddingValues(12.dp),
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .border(2.dp, Ink, RoundedCornerShape(10.dp)),
        ) {
            StatusBarBar(config = config, percent = percent, clock = clock)
        }

        Spacer(Modifier.height(12.dp))
        DpSlider(
            label = stringResource(R.string.status_margin_start),
            value = config.marginStartDp,
            range = StatusBarConfig.MARGIN_RANGE,
            color = SliderPurple,
            onValueChange = { onConfigChange(config.copy(marginStartDp = it)) },
        )

        Spacer(Modifier.height(10.dp))
        DpSlider(
            label = stringResource(R.string.status_margin_end),
            value = config.marginEndDp,
            range = StatusBarConfig.MARGIN_RANGE,
            color = SliderPurple,
            onValueChange = { onConfigChange(config.copy(marginEndDp = it)) },
        )
    }
}

/**
 * Khối INTERFACE.
 *
 * Tab [StatusBarTab.Icon] -> dải màu đổi màu đồng hồ/wifi/số %.
 * Tab [StatusBarTab.Background] -> ảnh được ưu tiên; bấm màu là bỏ ảnh và quay về nền màu,
 * vì màu chỉ có tác dụng khi không có ảnh nào.
 */
@Composable
private fun InterfaceCard(
    lock: ProLockState,
    config: StatusBarConfig,
    tab: StatusBarTab,
    backgrounds: List<StatusBarBackground>,
    onTabChange: (StatusBarTab) -> Unit,
    onSeeMore: () -> Unit,
    onConfigChange: (StatusBarConfig) -> Unit,
    onPickImage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .neoBox(
                backgroundColor = Color.White,
                cornerRadius = 12.dp,
                shadowOffsetY = 5.dp,
                contentPadding = PaddingValues(16.dp),
            ),
    ) {
        NeoSegmented(
            options = StatusBarTab.entries,
            selected = tab,
            onSelect = onTabChange,
            label = { stringResource(it.label) },
            selectedColor = AccentGreen,
        )

        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(
                if (tab == StatusBarTab.Icon) {
                    R.string.status_icon_color
                } else {
                    R.string.status_background_theme
                },
            ),
            color = Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )

        Spacer(Modifier.height(10.dp))
        val activeColor = if (tab == StatusBarTab.Icon) {
            Color(config.iconColor)
        } else {
            Color(config.backgroundColor).takeIf { !config.hasImage }
        }
        ColorRow(
            selected = activeColor,
            onSelect = { picked ->
                onConfigChange(
                    if (tab == StatusBarTab.Icon) {
                        config.copy(iconColor = picked.toArgb())
                    } else {
                        // Chọn màu = bỏ ảnh: có ảnh thì màu không bao giờ hiện ra.
                        config.copy(
                            backgroundColor = picked.toArgb(),
                            backgroundId = null,
                            backgroundUri = null,
                        )
                    },
                )
            },
        )

        if (tab == StatusBarTab.Background) {
            Spacer(Modifier.height(14.dp))
            val visible = backgrounds.take(GridColumns - 1)
            val cells: List<StatusBarBackground?> = visible + listOf(null)
            cells.chunked(GridColumns).forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = GridGap / 2),
                    horizontalArrangement = Arrangement.spacedBy(GridGap),
                ) {
                    row.forEach { background ->
                        if (background == null) {
                            CustomCell(
                                label = stringResource(R.string.battery_custom),
                                selected = config.backgroundUri != null,
                                onClick = onPickImage,
                                modifier = Modifier.weight(1f),
                                preview = config.backgroundUri,
                            )
                        } else {
                            val bgLockId = "statusbg:" + background.id
                            BackgroundCell(
                                background = background,
                                selected = background.id == config.backgroundId &&
                                    config.backgroundUri == null,
                                locked = lock.locked(bgLockId, background.isPro),
                                onClick = {
                                    if (lock.locked(bgLockId, background.isPro)) {
                                        lock.request(bgLockId)
                                        return@BackgroundCell
                                    }
                                    onConfigChange(
                                        config.copy(
                                            backgroundId = background.id,
                                            backgroundUri = null,
                                        ),
                                    )
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    repeat(GridColumns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            if (backgrounds.size > GridColumns - 1) {
                Spacer(Modifier.height(6.dp))
                SeeMoreButton(onClick = onSeeMore)
            }
        }
    }
}

/** Khối EMOJI: mặt nhân vật đè lên icon pin + thước chỉnh cỡ. */
@Composable
private fun EmojiCard(
    lock: ProLockState,
    config: StatusBarConfig,
    packs: List<TrollPack>,
    onSeeMore: () -> Unit,
    onConfigChange: (StatusBarConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    PackCard(
        lock = lock,
        packs = packs,
        kind = TrollFrame.Emoji,
        selectedId = config.emojiPackId,
        onSelect = { onConfigChange(config.copy(emojiPackId = it)) },
        onSeeMore = onSeeMore,
        sliderLabel = stringResource(R.string.status_emoji_size),
        sliderValue = config.emojiSizeDp,
        sliderRange = StatusBarConfig.EMOJI_RANGE,
        sliderColor = SliderBlue,
        onSliderChange = { onConfigChange(config.copy(emojiSizeDp = it)) },
        modifier = modifier,
    )
}

/** Khối PIN: bộ icon pin đứng thay chỗ icon pin của hệ thống. */
@Composable
private fun PinCard(
    lock: ProLockState,
    config: StatusBarConfig,
    packs: List<TrollPack>,
    onSeeMore: () -> Unit,
    onConfigChange: (StatusBarConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    PackCard(
        lock = lock,
        packs = packs,
        kind = TrollFrame.Battery,
        selectedId = config.pinPackId,
        onSelect = { onConfigChange(config.copy(pinPackId = it)) },
        onSeeMore = onSeeMore,
        sliderLabel = stringResource(R.string.status_pin_size),
        sliderValue = config.pinSizeDp,
        sliderRange = StatusBarConfig.PIN_RANGE,
        sliderColor = SliderPurple,
        onSliderChange = { onConfigChange(config.copy(pinSizeDp = it)) },
        modifier = modifier,
    )
}

/**
 * Khối chọn pack nhân vật. EMOJI và PIN cùng một bộ pack, chỉ khác bộ ảnh xem trước
 * ([kind]) và thước cỡ, nên dùng chung.
 */
@Composable
private fun PackCard(
    lock: ProLockState,
    packs: List<TrollPack>,
    kind: TrollFrame,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    onSeeMore: () -> Unit,
    sliderLabel: String,
    sliderValue: Int,
    sliderRange: IntRange,
    sliderColor: Color,
    onSliderChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .neoBox(
                backgroundColor = Color.White,
                cornerRadius = 12.dp,
                shadowOffsetY = 5.dp,
                contentPadding = PaddingValues(16.dp),
            ),
    ) {
        // Ô cuối = không dùng, luôn đứng cuối lưới.
        val cells: List<TrollPack?> = packs.take(PACK_PREVIEW_COUNT - 1) + listOf(null)
        cells.chunked(GridColumns).forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = GridGap / 2),
                horizontalArrangement = Arrangement.spacedBy(GridGap),
            ) {
                row.forEach { pack ->
                    // Ô "tắt" (pack null) không khoá gì.
                    val packLockId = "pack:" + pack?.id.orEmpty()
                    val packLocked = lock.locked(packLockId, pack?.isPro == true)
                    TrollCell(
                        pack = pack,
                        kind = kind,
                        selected = pack?.id == selectedId,
                        locked = packLocked,
                        onClick = {
                            if (packLocked) lock.request(packLockId) else onSelect(pack?.id)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(GridColumns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }

        if (packs.size > PACK_PREVIEW_COUNT - 1) {
            Spacer(Modifier.height(6.dp))
            SeeMoreButton(onClick = onSeeMore)
        }

        Spacer(Modifier.height(12.dp))
        DpSlider(
            label = sliderLabel,
            value = sliderValue,
            range = sliderRange,
            color = sliderColor,
            onValueChange = onSliderChange,
        )
    }
}

@Composable
private fun ColorRow(
    selected: Color?,
    onSelect: (Color) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        statusBarPalette.forEach { color ->
            val isSelected = selected != null && color.toArgb() == selected.toArgb()
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .neoBox(
                        backgroundColor = color,
                        borderWidth = if (isSelected) 3.dp else 2.dp,
                        shape = CircleShape,
                        shadowOffsetY = if (isSelected) 3.dp else 2.dp,
                    )
                    .noRippleClick { onSelect(color) },
            )
        }
    }
}

/** "See More" — chữ gạch chân, không phải nút có khung. Bấm là mở màn chọn đầy đủ. */
@Composable
private fun SeeMoreButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.profile_see_more),
            color = Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            textDecoration = TextDecoration.Underline,
            modifier = Modifier
                .noRippleClick(onClick)
                .padding(vertical = 6.dp),
        )
    }
}

/** Thước đo theo dp: nhãn trái, giá trị phải, NeoSlider chạy trong [range]. */
@Composable
private fun DpSlider(
    label: String,
    value: Int,
    range: IntRange,
    color: Color,
    onValueChange: (Int) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            color = Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(R.string.status_dp_value, value),
            color = color,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    NeoSlider(
        value = range.fractionOf(value),
        onValueChange = { onValueChange(range.valueAt(it)) },
        trackBrush = SolidColor(color),
    )
}

/** Đồng hồ của ô preview; nhích mỗi 20 giây là đủ khớp phút. */
@Composable
private fun rememberClock(use24h: Boolean): String {
    val format = remember(use24h) {
        SimpleDateFormat(if (use24h) "H:mm" else "h:mm a", Locale.getDefault())
    }
    var now by remember(format) { mutableStateOf(format.format(Date())) }
    LaunchedEffect(format) {
        while (true) {
            delay(20_000.milliseconds)
            now = format.format(Date())
        }
    }
    return now
}

private fun IntRange.fractionOf(value: Int): Float =
    ((value - first).toFloat() / (last - first)).coerceIn(0f, 1f)

private fun IntRange.valueAt(fraction: Float): Int =
    (first + fraction * (last - first)).roundToInt().coerceIn(first, last)

