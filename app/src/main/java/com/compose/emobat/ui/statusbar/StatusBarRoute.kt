package com.compose.emobat.ui.statusbar

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.compose.emobat.data.OverlayPreferences
import com.compose.emobat.data.ShowMedia
import com.compose.emobat.data.StatusBarConfig
import com.compose.emobat.data.rememberBatteryStatus
import com.compose.emobat.service.EmoBatteryService
import com.compose.emobat.service.StatusBarAccessibilityService
import com.compose.emobat.service.StatusBarNotifications
import com.compose.emobat.ui.components.NavItemUi
import com.compose.emobat.ui.components.appNavItems
import com.compose.emobat.ui.home.StyleUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Bản có hành vi thật của màn Status Bar: kiểm tra service trợ năng đã bật chưa, ghi config
 * xuống prefs — [StatusBarAccessibilityService] nghe pref đổi và vẽ lại thanh ngay.
 */
@Composable
fun StatusBarRoute(
    modifier: Modifier = Modifier,
    navItems: List<NavItemUi> = appNavItems,
    selectedTab: String = "statusbar",
    /** Theme vừa bấm ở Home; null = mở tab bình thường, giữ nguyên config đang có. */
    theme: StyleUi? = null,
    onTabSelected: (String) -> Unit = {},
    /** Thiếu quyền -> qua cổng quyền thay vì mở thẳng trang Cài đặt. */
    onOpenPermissions: () -> Unit = {},
    /** Mở màn bán gói Pro, từ hộp thoại mở khoá. */
    onOpenPro: () -> Unit = {},
    /** Có = màn con mở từ Home (hiện nút back, giấu bottom nav). */
    onBack: (() -> Unit)? = null,
    /** Mở màn chọn emoji; tham số là emoji đang chọn để bên đó tô sẵn. */
    onOpenEmojiPicker: (String) -> Unit = {},
    onOpenBackgroundPicker: (String?) -> Unit = {},
    onOpenPinPicker: (String) -> Unit = {},
    /** Thứ vừa chọn ở các màn picker; rỗng = không có gì mới. */
    pick: StatusBarPick = StatusBarPick(),
    onPickConsumed: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { OverlayPreferences.get(context) }

    var hasAccessibility by remember {
        mutableStateOf(StatusBarAccessibilityService.isEnabled(context))
    }
    // Màn Settings bật/tắt được cùng công tắc này, nên đọc lại pref chứ không giữ
    // giá trị của lần vào tab đầu tiên.
    var enabled by remember { mutableStateOf(prefs.enabled) }
    /**
     * Bản nháp. Mọi thay đổi chỉ chạy trong ô preview; chỉ nút Apply dưới cùng mới ghi
     * xuống prefs — rời màn giữa chừng là thanh thật không đổi gì.
     *
     * Vào từ Home theo 1 theme thì nháp mở sẵn với nền của theme đó.
     */
    var draft by remember { mutableStateOf(theme?.applyTo(prefs.statusBar) ?: prefs.statusBar) }
    var hasNotificationAccess by remember {
        mutableStateOf(StatusBarNotifications.hasAccess(context))
    }

    // Picker trả kết quả qua savedStateHandle của nav; nhận xong phải dọn, không thì
    // quay lại màn này lần sau nó áp lại lựa chọn cũ.
    LaunchedEffect(pick) {
        if (pick.isEmpty) return@LaunchedEffect
        draft = pick.applyTo(draft)
        onPickConsumed()
    }

    val status = rememberBatteryStatus()
    val backgrounds = rememberStatusBarCatalog()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasAccessibility = StatusBarAccessibilityService.isEnabled(context)
                hasNotificationAccess = StatusBarNotifications.hasAccess(context)
                enabled = prefs.enabled
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        // Uri của photo picker hết hiệu lực sau khi máy khởi động lại -> chép hẳn vào app,
        // không thì thanh mất nền sau lần reboot đầu tiên.
        scope.launch {
            val local = withContext(Dispatchers.IO) {
                ShowMedia.importToLocal(
                    context = context,
                    source = uri,
                    prefix = "statusbg",
                    stamp = System.currentTimeMillis(),
                    dir = ShowMedia.STATUS_DIR,
                )
            } ?: return@launch
            draft = draft.copy(backgroundUri = local.toString(), backgroundId = null)
        }
    }

    /** Ghi nháp xuống thật. Thiếu quyền thì vẫn ghi rồi mới sang cổng quyền: cấp xong là
     *  thanh hiện ra đúng thứ vừa chỉnh, không phải quay lại bấm lần nữa. */
    fun apply() {
        prefs.statusBar = draft
        if (!hasAccessibility) {
            onOpenPermissions()
            return
        }
        EmoBatteryService.start(context)
        enabled = prefs.enabled
    }

    StatusBarScreen(
        config = draft,
        onConfigChange = { draft = it },
        modifier = modifier,
        hasAccessibility = hasAccessibility,
        hasNotificationAccess = hasNotificationAccess,
        enabled = enabled,
        percent = status.percent,
        backgrounds = backgrounds,
        navItems = navItems,
        selectedTab = selectedTab,
        onTabSelected = onTabSelected,
        onApply = ::apply,
        onOpenPro = onOpenPro,
        onOpenEmojiPicker = { onOpenEmojiPicker(draft.emojiPackId.orEmpty()) },
        onOpenBackgroundPicker = { onOpenBackgroundPicker(draft.backgroundId) },
        onOpenPinPicker = { onOpenPinPicker(draft.pinPackId.orEmpty()) },
        onBack = onBack,
        onGrantPermission = onOpenPermissions,
        onToggleOverlay = { on ->
            if (on) EmoBatteryService.start(context) else EmoBatteryService.stop(context)
            enabled = prefs.enabled
        },
        onGrantNotificationAccess = onOpenPermissions,
        onPickBackgroundImage = {
            pickImage.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        },
    )
}

/**
 * Kết quả từ 3 màn picker. Gộp 1 chỗ để [StatusBarRoute] không phải nhận 6-7 tham số rời.
 *
 * Chỉ trường nào khác null mới đè lên nháp.
 */
data class StatusBarPick(
    val emojiPackId: String? = null,
    val backgroundId: String? = null,
    val backgroundUri: String? = null,
    val pinPackId: String? = null,
) {
    val isEmpty: Boolean
        get() = emojiPackId == null && backgroundId == null &&
            backgroundUri == null && pinPackId == null

    fun applyTo(config: StatusBarConfig): StatusBarConfig {
        var next = config
        // Chuỗi rỗng = ô "không dùng" ở picker, khác hẳn null = không chọn gì.
        if (emojiPackId != null) next = next.copy(emojiPackId = emojiPackId.ifBlank { null })
        // Ảnh và nền catalog loại trừ nhau: chọn cái này là bỏ cái kia.
        if (backgroundId != null) next = next.copy(backgroundId = backgroundId, backgroundUri = null)
        if (backgroundUri != null) next = next.copy(backgroundUri = backgroundUri, backgroundId = null)
        if (pinPackId != null) next = next.copy(pinPackId = pinPackId.ifBlank { null })
        return next
    }
}
