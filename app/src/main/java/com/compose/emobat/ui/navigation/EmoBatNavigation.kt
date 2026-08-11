package com.compose.emobat.ui.navigation

import android.net.Uri
import androidx.core.net.toUri
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.compose.emobat.data.OverlayPreferences
import com.compose.emobat.data.ShowMedia
import com.compose.emobat.ui.statusbar.BackgroundPickerScreen
import com.compose.emobat.ui.statusbar.EmojiPickerScreen
import com.compose.emobat.ui.statusbar.PinPackPickerScreen
import com.compose.emobat.ui.statusbar.StatusBarPick
import com.compose.emobat.ui.statusbar.rememberStatusBarCatalog
import com.compose.emobat.ui.statusbar.StatusBarRoute
import com.compose.emobat.ui.ads.HomeEntryInterstitial
import com.compose.emobat.ui.components.NavItemUi
import com.compose.emobat.ui.components.appNavItems
import com.compose.emobat.ui.dashboard.BatteryDashboardRoute
import com.compose.emobat.ui.detail.StyleDetailScreen
import com.compose.emobat.ui.diy.DiyStudioRoute
import com.compose.emobat.ui.home.HomeScreen
import com.compose.emobat.ui.permissions.PermissionsRoute
import com.compose.emobat.ui.permissions.HowToUseScreen
import com.compose.emobat.ui.permissions.StatusBarPermissionsRoute
import com.compose.emobat.ui.premium.PremiumRoute
import com.compose.emobat.ui.preview.StylePreviewScreen
import com.compose.emobat.ui.home.findStyle
import com.compose.emobat.ui.legal.LegalPage
import com.compose.emobat.ui.legal.LegalScreen
import com.compose.emobat.ui.library.LibraryRoute
import com.compose.emobat.ui.live.ShowLiveRoute
import com.compose.emobat.ui.profile.ProfileRoute
import com.compose.emobat.ui.home.StyleSection
import com.compose.emobat.ui.home.StyleUi
import com.compose.emobat.ui.home.section
import com.compose.emobat.data.AppLanguages
import com.compose.photoeditor.firebase.RemoteConfigs
import com.compose.emobat.ui.onboard.GetStartScreen
import com.compose.emobat.ui.onboard.LanguageScreen
import com.compose.emobat.ui.onboard.OnboardNativeAd
import com.compose.emobat.ui.onboard.OnboardPagerScreen
import com.compose.emobat.ui.onboard.onboardPages
import com.compose.emobat.ui.onboard.WelcomeScreen
import com.compose.emobat.ui.search.SearchRoute
import com.gsx.googleadcompose.utils.PreferencesManager
import com.compose.emobat.ui.splash.SplashRoute
import com.compose.emobat.ui.styles.StyleListRoute
import com.compose.emobat.ui.settings.SettingsRoute
import com.compose.emobat.ui.widgets.WidgetPickerRoute

/** Route = id của tab trong [appNavItems] để bottom bar và NavHost dùng chung 1 khoá. */
object Routes {
    const val SPLASH = "splash"
    const val ONBOARD = "onboard"

    const val ONBOARD_LANGUAGE = "onboard_language"
    const val ARG_LANGUAGE = "language"

    /** Xác nhận đã chọn ngôn ngữ. */
    const val ONBOARD_GET_START = "onboard_get_start/{$ARG_LANGUAGE}"

    /** Câu hỏi cá nhân hoá, bước cuối của onboard. */
    const val ONBOARD_QUESTIONS = "onboard_questions"

    /** Màn bán gói Pro. Chào sau onboard và ở lần mở app thứ 2. */
    const val PREMIUM = "premium"
    /** Danh sách điều khoản + chính sách; bấm 1 mục là ra trình duyệt. */
    const val LEGAL = "legal"

    /** Hướng dẫn bật trợ năng, đứng trước màn Cài đặt của hệ thống. */
    const val HOW_TO_USE = "how_to_use"
    const val HOME = "home"
    const val STATUS_BAR = "statusbar"
    const val BATTERY = "battery"
    const val PROFILE = "profile"

    const val DIY = "diy"

    /** Mở DIY với show đang chạy nạp sẵn vào các ô, thay vì dựng mới từ đầu. */
    const val DIY_EDIT = "diy_edit"
    const val SEARCH = "search"
    const val ARG_SECTION = "section"
    const val ARG_THEME_ID = "themeId"
    /** Mở tab Status Bar với 1 theme áp sẵn. */
    const val STATUS_BAR_THEME = "statusbar/{$ARG_THEME_ID}"
    const val STATUS_BAR_PERMISSIONS = "statusbar_permissions"
    const val ARG_SELECTED = "selected"
    const val EMOJI_PICKER = "emoji_picker?$ARG_SELECTED={$ARG_SELECTED}"
    const val BACKGROUND_PICKER = "background_picker?$ARG_SELECTED={$ARG_SELECTED}"
    const val PIN_PICKER = "pin_picker?$ARG_SELECTED={$ARG_SELECTED}"

    /** Khoá kết quả picker trả về qua savedStateHandle của entry gọi nó. */
    const val RESULT_EMOJI = "picked_emoji"
    const val RESULT_BACKGROUND_ID = "picked_background_id"
    const val RESULT_BACKGROUND_URI = "picked_background_uri"
    const val RESULT_PIN_PACK = "picked_pin_pack"
    const val STYLE_LIST = "styles/{$ARG_SECTION}"
    const val LIBRARY = "library"
    const val WIDGETS = "widgets"
    const val PERMISSIONS = "permissions"
    const val SHOW_LIVE = "show_live"
    const val SETTINGS = "settings"
    const val ARG_STYLE_ID = "styleId"
    const val STYLE_DETAIL = "style/{$ARG_STYLE_ID}"
    const val STYLE_PREVIEW = "preview/{$ARG_STYLE_ID}"

    fun styleList(section: StyleSection) = "styles/${section.name}"

    fun statusBarTheme(styleId: String) = "statusbar/$styleId"

    fun onboardGetStart(languageLabel: String) =
        "onboard_get_start/${Uri.encode(languageLabel)}"

    fun emojiPicker(selected: String) = "emoji_picker?$ARG_SELECTED=${Uri.encode(selected)}"

    fun backgroundPicker(selected: String?) =
        "background_picker?$ARG_SELECTED=${Uri.encode(selected.orEmpty())}"

    fun pinPicker(selected: String) = "pin_picker?$ARG_SELECTED=${Uri.encode(selected)}"

    fun styleDetail(styleId: String) = "style/$styleId"

    fun stylePreview(styleId: String) = "preview/$styleId"
}

@Composable
fun EmoBatApp(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    navItems: List<NavItemUi> = appNavItems,
    startRoute: String = Routes.HOME,
    /** Widget bấm lúc app đang mở -> chuyển tab, vì startDestination không đổi được nữa. */
    routeRequest: String? = null,
    onRouteHandled: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: startRoute

    LaunchedEffect(routeRequest) {
        if (routeRequest != null) {
            navController.switchTab(routeRequest)
            onRouteHandled()
        }
    }

    NavHost(
        navController = navController,
        startDestination = startRoute,
        modifier = modifier,
        // Bottom tab: đổi tức thì, không slide/fade cho đỡ cảm giác trễ.
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None },
    ) {
        composable(Routes.SPLASH) {
            SplashRoute(
                onOnboard = { navController.replaceStart(Routes.ONBOARD) },
                onMain = { navController.replaceStart(afterSplashRoute(context)) },
            )
        }

        composable(Routes.PREMIUM) {
            PremiumRoute(onClose = { navController.replaceStart(Routes.HOME) })
        }

        composable(Routes.LEGAL) {
            LegalScreen(
                onBack = { navController.popBackStack() },
                onOpen = { page -> context.openLegalPage(page) },
            )
        }

        composable(Routes.ONBOARD) {
            WelcomeScreen(onNext = { navController.navigate(Routes.ONBOARD_LANGUAGE) })
        }

        composable(Routes.ONBOARD_LANGUAGE) {
            LanguageScreen(
                // Màn ngôn ngữ là bước 0 của onboard; các màn sau đánh số tiếp từ đó.
                showContinue = RemoteConfigs.showContinue(page = 0),
                nativeAd = { OnboardNativeAd(index = 0) },
                onNext = { language ->
                    // Rời màn trước rồi mới áp ngôn ngữ: API 33+ đổi ngôn ngữ là hệ thống
                    // dựng lại activity, back stack đã sang màn sau thì lúc dựng lại nó khôi
                    // phục đúng màn đó — làm ngược lại là kẹt ở màn chọn ngôn ngữ.
                    navController.navigate(Routes.onboardGetStart(language.label))
                    AppLanguages.apply(context, language.tag)
                },
            )
        }

        composable(
            route = Routes.ONBOARD_GET_START,
            arguments = listOf(navArgument(Routes.ARG_LANGUAGE) { type = NavType.StringType }),
        ) { entry ->
            GetStartScreen(
                languageLabel = entry.arguments?.getString(Routes.ARG_LANGUAGE).orEmpty(),
                // Bước 1: ngôn ngữ là 0, màn xác nhận này đứng ngay sau.
                showContinue = RemoteConfigs.showContinue(page = 1),
                nativeAd = { OnboardNativeAd(index = 1) },
                onContinue = { navController.navigate(Routes.ONBOARD_QUESTIONS) },
            )
        }

        composable(Routes.ONBOARD_QUESTIONS) {
            OnboardPagerScreen(
                // Đánh số chung của onboard: 0 ngôn ngữ, 1 xác nhận, pager bắt đầu từ 2.
                // Trang quảng cáo toàn màn là trang thứ 3 của pager -> khoá số 4.
                pages = onboardPages(withAd = RemoteConfigs.onboardNativeEnabled(page = 4)),
                nativeAd = { page -> OnboardNativeAd(index = page + 2) },
                showContinue = { page -> RemoteConfigs.showContinue(page = page + 2) },
                onFinished = { answers ->
                    OverlayPreferences.get(context).onboardAnswers =
                        answers.mapKeys { it.key.name }
                    // Xong onboard: tắt cờ để lần mở sau splash đi thẳng vào app.
                    val prefs = PreferencesManager.getInstance()
                    prefs.setShowOnBoard(false)
                    // Đã mua rồi thì vào thẳng app, đừng chào bán lại.
                    val alreadyPro = prefs.isSUB() || prefs.isLifetime()
                    navController.replaceStart(
                        if (alreadyPro) Routes.HOME else Routes.PREMIUM,
                    )
                },
            )
        }

        composable(Routes.HOME) {
            // Chỉ lần đầu vào Home của mỗi lần mở app; đổi tab qua lại không chiếu lại.
            HomeEntryInterstitial()

            HomeScreen(
                navItems = navItems,
                selectedTab = currentRoute,
                onTabSelected = navController::switchTab,
                onStyleClick = { _, style -> navController.openStyle(style) },
                onMoreStylesClick = { navController.navigate(Routes.DIY) },
                onSearchClick = { navController.navigate(Routes.SEARCH) },
                onSeeAllClick = { section -> navController.navigate(Routes.styleList(section)) },
            )
        }

        composable(
            route = Routes.STYLE_DETAIL,
            arguments = listOf(navArgument(Routes.ARG_STYLE_ID) { type = NavType.StringType }),
        ) { entry ->
            val style = findStyle(entry.arguments?.getString(Routes.ARG_STYLE_ID))
            if (style == null) {
                // Id lạ (deep link cũ, data đổi) -> quay lại thay vì hiện màn rỗng.
                LaunchedEffect(Unit) { navController.popBackStack() }
            } else {
                StyleDetailScreen(
                    style = style,
                    onBack = { navController.popBackStack() },
                    onOpenDiy = { navController.navigate(Routes.DIY) },
                    onApply = { config ->
                        // Lưu show rồi mới qua cổng quyền; Continue ở đó sẽ bật nó lên.
                        OverlayPreferences.get(context).activeShow = config
                        // Show cũ bị thay -> ảnh/GIF của nó thành rác nếu thư viện cũng không giữ.
                        scope.launch { ShowMedia.pruneOrphans(context) }
                        navController.navigate(Routes.PERMISSIONS)
                    },
                    onPreviewSound = { navController.navigate(Routes.stylePreview(style.id)) },
                    onRelatedClick = { related ->
                        navController.openStyle(related)
                    },
                )
            }
        }
        composable(
            route = Routes.STYLE_PREVIEW,
            arguments = listOf(navArgument(Routes.ARG_STYLE_ID) { type = NavType.StringType }),
        ) { entry ->
            val style = findStyle(entry.arguments?.getString(Routes.ARG_STYLE_ID))
            if (style == null) {
                LaunchedEffect(Unit) { navController.popBackStack() }
            } else {
                StylePreviewScreen(style = style, onBack = { navController.popBackStack() })
            }
        }

        composable(Routes.STATUS_BAR) { entry ->
            StatusBarRoute(
                navItems = navItems,
                selectedTab = currentRoute,
                onTabSelected = navController::switchTab,
                onOpenPermissions = { navController.navigate(Routes.STATUS_BAR_PERMISSIONS) },
                onOpenPro = { navController.navigate(Routes.PREMIUM) },
                onOpenEmojiPicker = { navController.navigate(Routes.emojiPicker(it)) },
                onOpenBackgroundPicker = { navController.navigate(Routes.backgroundPicker(it)) },
                onOpenPinPicker = { navController.navigate(Routes.pinPicker(it)) },
                pick = entry.rememberStatusBarPick(),
                onPickConsumed = entry::clearStatusBarPick,
            )
        }

        composable(
            route = Routes.STATUS_BAR_THEME,
            arguments = listOf(navArgument(Routes.ARG_THEME_ID) { type = NavType.StringType }),
        ) { entry ->
            val theme = findStyle(entry.arguments?.getString(Routes.ARG_THEME_ID))
            if (theme == null) {
                LaunchedEffect(Unit) { navController.popBackStack() }
            } else {
                StatusBarRoute(
                    navItems = navItems,
                    theme = theme,
                    onBack = { navController.popBackStack() },
                    onOpenPermissions = { navController.navigate(Routes.STATUS_BAR_PERMISSIONS) },
                    onOpenPro = { navController.navigate(Routes.PREMIUM) },
                    onOpenEmojiPicker = { navController.navigate(Routes.emojiPicker(it)) },
                    onOpenBackgroundPicker = { navController.navigate(Routes.backgroundPicker(it)) },
                    onOpenPinPicker = { navController.navigate(Routes.pinPicker(it)) },
                    pick = entry.rememberStatusBarPick(),
                    onPickConsumed = entry::clearStatusBarPick,
                )
            }
        }

        composable(
            route = Routes.EMOJI_PICKER,
            arguments = listOf(selectedArg()),
        ) { entry ->
            EmojiPickerScreen(
                selected = entry.selectedArg(),
                onOpenPro = { navController.navigate(Routes.PREMIUM) },
                onBack = { navController.popBackStack() },
                onPick = { char -> navController.finishPick(Routes.RESULT_EMOJI, char) },
            )
        }

        composable(
            route = Routes.BACKGROUND_PICKER,
            arguments = listOf(selectedArg()),
        ) { entry ->
            BackgroundPickerScreen(
                backgrounds = rememberStatusBarCatalog(),
                selectedId = entry.selectedArg().takeIf { it.isNotEmpty() },
                onOpenPro = { navController.navigate(Routes.PREMIUM) },
                onBack = { navController.popBackStack() },
                onPick = { id -> navController.finishPick(Routes.RESULT_BACKGROUND_ID, id) },
                onPickImage = { uri -> navController.finishPick(Routes.RESULT_BACKGROUND_URI, uri) },
            )
        }

        composable(
            route = Routes.PIN_PICKER,
            arguments = listOf(selectedArg()),
        ) { entry ->
            PinPackPickerScreen(
                selectedId = entry.selectedArg(),
                onOpenPro = { navController.navigate(Routes.PREMIUM) },
                onBack = { navController.popBackStack() },
                onPick = { id -> navController.finishPick(Routes.RESULT_PIN_PACK, id) },
            )
        }

        composable(Routes.HOW_TO_USE) {
            HowToUseScreen(
                onBack = { navController.popBackStack() },
                onContinue = {
                    // Quay lại màn quyền trước rồi mới mở Cài đặt: cấp xong bấm back là về
                    // đúng chỗ đang dở, không rơi vào màn hướng dẫn nữa.
                    navController.popBackStack()
                    context.openAccessibilitySettings()
                },
            )
        }

        composable(Routes.STATUS_BAR_PERMISSIONS) {
            StatusBarPermissionsRoute(
                onBack = { navController.popBackStack() },
                onOpenHowTo = { navController.navigate(Routes.HOW_TO_USE) },
                onSkip = { navController.popBackStack() },
                // Bật xong thì quay lại đúng màn chỉnh thanh để thấy nó chạy thật.
                onApplied = { navController.popBackStack() },
            )
        }
        composable(Routes.BATTERY) {
            BatteryDashboardRoute(
                navItems = navItems,
                selectedTab = currentRoute,
                onTabSelected = navController::switchTab,
                onCustomChargingStatus = { navController.navigate(Routes.DIY) },
                onThemeClick = { style ->
                    navController.navigate(Routes.statusBarTheme(style.id))
                },
                onSeeAllThemes = {
                    navController.navigate(Routes.styleList(StyleSection.BatteryTheme))
                },
            )
        }
        composable(Routes.DIY) {
            DiyStudioRoute(
                onBack = { navController.popBackStack() },
                // Save & apply now -> qua cổng xin quyền rồi mới bật show.
                onApplyRequested = { navController.navigate(Routes.PERMISSIONS) },
                onOpenPro = { navController.navigate(Routes.PREMIUM) },
            )
        }

        composable(Routes.DIY_EDIT) {
            // Đọc 1 lần lúc vào màn: lưu xong là activeShow đổi, đọc lại sẽ nhảy ô.
            val activeShow = remember { OverlayPreferences.get(context).activeShow }
            DiyStudioRoute(
                initial = activeShow,
                onBack = { navController.popBackStack() },
                onApplyRequested = { navController.navigate(Routes.PERMISSIONS) },
                onOpenPro = { navController.navigate(Routes.PREMIUM) },
            )
        }

        composable(Routes.PERMISSIONS) {
            PermissionsRoute(
                onBack = { navController.popBackStack() },
                onApplied = {
                    // Màn khoe show thay luôn chỗ của màn quyền: quay lại đây không còn nghĩa gì.
                    navController.navigate(Routes.SHOW_LIVE) {
                        popUpTo(Routes.PERMISSIONS) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onDone = {
                    // Xong luồng apply thì về Home và dọn sạch stack (DIY, detail, library...).
                    // Không dùng popBackStack(HOME): mở app từ widget thì Home không có
                    // trong stack, lệnh đó lặng lẽ không làm gì và kẹt lại ở màn quyền.
                    navController.navigate(Routes.HOME) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(Routes.SHOW_LIVE) {
            /** Rời màn này là hết luồng apply -> về Home, không giữ lại gì trong stack. */
            fun goHome() {
                navController.navigate(Routes.HOME) {
                    popUpTo(navController.graph.id) { inclusive = true }
                    launchSingleTop = true
                }
            }

            ShowLiveRoute(
                onBack = ::goHome,
                onCustomize = { navController.navigate(Routes.DIY_EDIT) },
                onAddEmojiBattery = {
                    navController.navigate(Routes.STATUS_BAR) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(Routes.PROFILE) {
            ProfileRoute(
                navItems = navItems,
                selectedTab = currentRoute,
                onTabSelected = navController::switchTab,
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                // "Edit" trên thẻ show đang chạy -> mở chính nó ra sửa, không phải màn trắng.
                onEditShow = { navController.navigate(Routes.DIY_EDIT) },
                onManageOverlay = { navController.switchTab(Routes.STATUS_BAR) },
                onNewDiy = { navController.navigate(Routes.DIY) },
                onStyleClick = { style -> navController.openStyle(style) },
                onApplySaved = { config ->
                    // Chọn lại show trong thư viện = apply nó, vẫn qua cổng quyền như mọi lần.
                    OverlayPreferences.get(context).activeShow = config
                    navController.navigate(Routes.PERMISSIONS)
                },
                onSeeMore = { navController.navigate(Routes.LIBRARY) },
                onOpenWidgets = { navController.navigate(Routes.WIDGETS) },
            )
        }

        composable(Routes.SETTINGS) {
            SettingsRoute(
                onBack = { navController.popBackStack() },
                onOpenPremium = { navController.navigate(Routes.PREMIUM) },
                onOpenLegal = { navController.navigate(Routes.LEGAL) },
            )
        }

        composable(Routes.WIDGETS) {
            WidgetPickerRoute(onBack = { navController.popBackStack() })
        }

        composable(
            route = Routes.STYLE_LIST,
            arguments = listOf(navArgument(Routes.ARG_SECTION) { type = NavType.StringType }),
        ) { entry ->
            val section = StyleSection.of(entry.arguments?.getString(Routes.ARG_SECTION))
            StyleListRoute(
                section = section,
                onBack = { navController.popBackStack() },
                onStyleClick = { style -> navController.openStyle(style) },
            )
        }

        composable(Routes.SEARCH) {
            SearchRoute(
                onBack = { navController.popBackStack() },
                onStyleClick = { style -> navController.openStyle(style) },
            )
        }

        composable(Routes.LIBRARY) {
            LibraryRoute(
                onBack = { navController.popBackStack() },
                onNewDiy = { navController.navigate(Routes.DIY) },
                onStyleClick = { style -> navController.openStyle(style) },
                onApplySaved = { config ->
                    OverlayPreferences.get(context).activeShow = config
                    navController.navigate(Routes.PERMISSIONS)
                },
            )
        }
    }
}

private fun selectedArg() = navArgument(Routes.ARG_SELECTED) {
    type = NavType.StringType
    defaultValue = ""
}

private fun NavBackStackEntry.selectedArg(): String =
    arguments?.getString(Routes.ARG_SELECTED).orEmpty()

/** Trả kết quả về entry đã mở picker rồi đóng picker lại. */
private fun NavHostController.finishPick(key: String, value: String) {
    previousBackStackEntry?.savedStateHandle?.set(key, value)
    popBackStack()
}

/** Đọc mọi kết quả picker đang treo ở entry này. */
@Composable
private fun NavBackStackEntry.rememberStatusBarPick(): StatusBarPick {
    val emoji by savedStateHandle.getStateFlow(Routes.RESULT_EMOJI, "").collectAsState()
    val backgroundId by savedStateHandle
        .getStateFlow(Routes.RESULT_BACKGROUND_ID, "").collectAsState()
    val backgroundUri by savedStateHandle
        .getStateFlow(Routes.RESULT_BACKGROUND_URI, "").collectAsState()
    val pinPack by savedStateHandle.getStateFlow(Routes.RESULT_PIN_PACK, "").collectAsState()
    return StatusBarPick(
        emojiPackId = emoji.takeIf { it.isNotEmpty() },
        backgroundId = backgroundId.takeIf { it.isNotEmpty() },
        backgroundUri = backgroundUri.takeIf { it.isNotEmpty() },
        pinPackId = pinPack.takeIf { it.isNotEmpty() },
    )
}

private fun NavBackStackEntry.clearStatusBarPick() {
    savedStateHandle[Routes.RESULT_EMOJI] = ""
    savedStateHandle[Routes.RESULT_BACKGROUND_ID] = ""
    savedStateHandle[Routes.RESULT_BACKGROUND_URI] = ""
    savedStateHandle[Routes.RESULT_PIN_PACK] = ""
}

/**
 * Bấm 1 ô style: theme pin mở màn chỉnh thanh với theme áp sẵn, charging pin mở màn chi
 * tiết show. Đích suy từ chính style, không theo màn đang đứng — search, thư viện và
 * "MORE LIKE THIS" trộn cả 2 khối nên hỏi chỗ bấm là sai.
 */
private fun NavHostController.openStyle(style: StyleUi) {
    when (style.section) {
        StyleSection.BatteryTheme -> navigate(Routes.statusBarTheme(style.id))
        StyleSection.ChargingPin -> navigate(Routes.styleDetail(style.id))
    }
}

/**
 * Màn sau splash khi đã qua onboard: chào gói Pro đúng 1 lần, ở lần mở app thứ 2.
 *
 * Đã mua rồi thì không chào — [PremiumRoute] cũng tự đóng, nhưng chặn từ đây thì màn không
 * kịp chớp lên.
 */
private fun afterSplashRoute(context: android.content.Context): String {
    val prefs = OverlayPreferences.get(context)
    val alreadyPro = PreferencesManager.getInstance().let { it.isSUB() || it.isLifetime() }
    return if (!alreadyPro && prefs.launchCount == PremiumLaunch) Routes.PREMIUM else Routes.HOME
}

/** Lần mở app thứ mấy thì chào gói Pro. Lần 1 đã có onboard rồi, đừng chồng thêm. */
private const val PremiumLaunch = 2

/**
 * Đi tiếp từ splash/onboard: xoá sạch back stack cũ để bấm back ở Home là thoát app,
 * không quay ngược về splash.
 */
private fun NavHostController.replaceStart(route: String) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}

/**
 * Chuyển tab: giữ 1 entry mỗi tab, lưu/khôi phục state để quay lại tab cũ không bị reset.
 */
private fun NavHostController.switchTab(route: String) {
    if (route == currentDestination?.route) return
    navigate(route) {
        popUpTo(tabRootId()) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Đáy back stack hiện tại — tab đầu tiên thấy sau splash.
 *
 * Không dùng `graph.findStartDestination()` được nữa: start destination là splash, mà splash
 * đã bị pop khỏi stack, nên popUpTo tới nó thành lệnh rỗng và mỗi lần đổi tab lại chồng
 * thêm 1 entry.
 */
private fun NavHostController.tabRootId(): Int =
    currentBackStack.value
        .firstOrNull { it.destination !is NavGraph }
        ?.destination
        ?.id
        ?: graph.findStartDestination().id

/**
 * Mở trang pháp lý bằng trình duyệt.
 *
 * Link chưa khai trong `app_config.xml`, hoặc máy không có trình duyệt: im lặng bỏ qua chứ
 * đừng để văng app vì 1 đường link.
 */
private fun android.content.Context.openLegalPage(page: LegalPage) {
    val url = getString(page.url)
    if (url.isBlank()) return
    runCatching {
        startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, url.toUri()))
    }
}

/** Mở mục Trợ năng trong Cài đặt. Máy lạ không có màn đó thì bỏ qua, đừng để văng app. */
private fun android.content.Context.openAccessibilitySettings() {
    runCatching {
        startActivity(
            android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
