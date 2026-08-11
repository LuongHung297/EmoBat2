package com.compose.emobat.ui.permissions

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.compose.emobat.R
import com.compose.emobat.service.EmoBatteryService
import com.compose.emobat.service.StatusBarAccessibilityService
import com.compose.emobat.ui.ads.rememberRewardGate
import com.compose.emobat.service.StatusBarNotifications

/**
 * Cổng quyền của thanh status bar — cùng luồng với cổng của charging show, khác bộ quyền.
 *
 * Trợ năng là bắt buộc (không có thì không vẽ được gì). Quyền đọc thông báo chỉ là khuyến
 * nghị về mặt kỹ thuật, nhưng thiếu nó thì thanh che mất icon thông báo của máy, nên phần
 * mô tả nói thẳng điều đó.
 */
@Composable
fun StatusBarPermissionsRoute(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    /**
     * Mở màn hướng dẫn bật trợ năng. Màn Cài đặt của Android chôn mục này khá sâu và mỗi
     * hãng đặt một chỗ, nên chỉ đường bằng ảnh trước rồi mới đưa sang.
     */
    onOpenHowTo: () -> Unit = {},
    /** Bỏ qua — không bật thanh. */
    onSkip: () -> Unit = {},
    /** Đủ quyền, thanh đã bật. */
    onApplied: () -> Unit = {},
) {
    val context = LocalContext.current
    val rewardGate = rememberRewardGate()
    var accessibilityOn by remember {
        mutableStateOf(StatusBarAccessibilityService.isEnabled(context))
    }
    var notificationAccess by remember { mutableStateOf(StatusBarNotifications.hasAccess(context)) }
    var batteryIgnored by remember { mutableStateOf(context.ignoresBatteryOptimization()) }

    // Quay lại từ màn Settings -> đọc lại trạng thái.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                accessibilityOn = StatusBarAccessibilityService.isEnabled(context)
                notificationAccess = StatusBarNotifications.hasAccess(context)
                batteryIgnored = context.ignoresBatteryOptimization()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        accessibilityOn = StatusBarAccessibilityService.isEnabled(context)
        notificationAccess = StatusBarNotifications.hasAccess(context)
        batteryIgnored = context.ignoresBatteryOptimization()
    }

    PermissionsScaffold(
        headline = stringResource(R.string.perm_status_headline),
        body = stringResource(R.string.perm_status_body),
        items = listOf(
            PermissionItemUi(
                icon = R.drawable.ic_per_over,
                title = stringResource(R.string.perm_a11y),
                description = stringResource(R.string.perm_a11y_desc),
                granted = accessibilityOn,
                level = PermissionLevel.Required,
                actionLabel = stringResource(R.string.perm_a11y_action),
                primaryAction = true,
                onAction = onOpenHowTo,
            ),
            PermissionItemUi(
                icon = R.drawable.ic_per_noti,
                title = stringResource(R.string.perm_notif_access),
                description = stringResource(R.string.perm_notif_access_desc),
                granted = notificationAccess,
                level = PermissionLevel.Recommended,
                actionLabel = stringResource(R.string.perm_notif_access_action),
                onAction = {
                    settingsLauncher.launch(
                        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
                    )
                },
            ),
            PermissionItemUi(
                icon = R.drawable.ic_per_bat,
                title = stringResource(R.string.perm_battery),
                description = stringResource(R.string.perm_status_battery_desc),
                granted = batteryIgnored,
                level = PermissionLevel.Recommended,
                actionLabel = stringResource(R.string.perm_battery_action),
                onAction = {
                    // Dùng màn danh sách của hệ thống: không cần khai
                    // REQUEST_IGNORE_BATTERY_OPTIMIZATIONS (quyền đó bị Play soi rất kỹ).
                    settingsLauncher.launch(
                        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                    )
                },
            ),
        ),
        continueEnabled = accessibilityOn,
        modifier = modifier,
        note = stringResource(R.string.perm_status_note),
        onBack = onBack,
        onContinue = {
            // Bước cuối của luồng apply, và cũng là lần đầu tiên chắc chắn thanh bật được
            // (nút này chỉ mở khi đã cấp accessibility) — chiếu quảng cáo ở đúng đây.
            rewardGate {
                EmoBatteryService.start(context)
                onApplied()
            }
        },
        onSkip = onSkip,
    )
}
