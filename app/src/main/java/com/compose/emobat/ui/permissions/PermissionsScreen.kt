package com.compose.emobat.ui.permissions

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.getSystemService
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.R
import com.compose.emobat.data.OverlayPreferences
import com.compose.emobat.ui.ads.rememberRewardGate
import com.compose.emobat.service.EmoBatteryService
import com.compose.emobat.ui.components.BackIcon
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.theme.AccentGreen
import com.compose.emobat.ui.theme.BadgePink
import com.compose.emobat.ui.theme.ChipYellow
import com.compose.emobat.ui.theme.EmoBatTheme
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.ScreenCream

private val ScreenPadding = 16.dp

/** Nút Continue lúc chưa đủ quyền — nhạt nhưng vẫn giữ khung. */
private val DisabledGreen = Color(0xFFD6F5B8)

/** Mức bắt buộc của 1 quyền. */
enum class PermissionLevel { Required, Recommended }

/** Bản có hành vi thật: đọc trạng thái quyền, mở đúng màn hệ thống. */
@Composable
fun PermissionsRoute(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    /** Bỏ qua bước này — về thẳng Home. */
    onDone: () -> Unit = {},
    /** Đã bật show xong -> sang màn khoe show đang chạy. */
    onApplied: () -> Unit = {},
) {
    val context = LocalContext.current
    val rewardGate = rememberRewardGate()
    var notificationsGranted by remember { mutableStateOf(context.hasNotificationPermission()) }
    var overlayGranted by remember { mutableStateOf(context.canDrawOverlay()) }
    var batteryIgnored by remember { mutableStateOf(context.ignoresBatteryOptimization()) }

    // Quay lại từ màn Settings -> đọc lại trạng thái.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsGranted = context.hasNotificationPermission()
                overlayGranted = context.canDrawOverlay()
                batteryIgnored = context.ignoresBatteryOptimization()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> notificationsGranted = granted }

    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        overlayGranted = context.canDrawOverlay()
        batteryIgnored = context.ignoresBatteryOptimization()
    }

    PermissionsScreen(
        notificationsGranted = notificationsGranted,
        overlayGranted = overlayGranted,
        batteryIgnored = batteryIgnored,
        modifier = modifier,
        onBack = onBack,
        onRequestNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                settingsLauncher.launch(context.appSettingsIntent())
            }
        },
        onRequestOverlay = {
            settingsLauncher.launch(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}"),
                ),
            )
        },
        onRequestBattery = {
            // Dùng màn danh sách của hệ thống: không cần khai REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
            // (quyền đó bị Play soi rất kỹ).
            settingsLauncher.launch(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        },
        onContinue = {
            // Đủ quyền rồi thì bật show ngay tại đây: đây là bước cuối của luồng apply.
            // Show chỉ hiện lúc cắm sạc nên màn kế tiếp phải nói rõ là đã bật —
            // không thì người dùng bấm xong chẳng thấy gì thay đổi.
            if (OverlayPreferences.get(context).activeShow == null) {
                onDone()
            } else {
                // Quảng cáo chỉ chiếu ở đúng lần apply thành công: tới được đây là quyền đã
                // đủ, bấm Continue là show bật thật.
                rewardGate {
                    EmoBatteryService.setChargingShowEnabled(context, true)
                    onApplied()
                }
            }
        },
        onSkip = onDone,
    )
}

/** Cổng quyền của charging show. Bố cục nằm ở [PermissionsScaffold]. */
@Composable
fun PermissionsScreen(
    notificationsGranted: Boolean,
    overlayGranted: Boolean,
    batteryIgnored: Boolean,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onRequestNotifications: () -> Unit = {},
    onRequestOverlay: () -> Unit = {},
    onRequestBattery: () -> Unit = {},
    onContinue: () -> Unit = {},
    onSkip: () -> Unit = {},
) {
    PermissionsScaffold(
        headline = stringResource(R.string.perm_headline),
        body = stringResource(R.string.perm_body),
        items = listOf(
            PermissionItemUi(
                icon = R.drawable.ic_per_noti,
                title = stringResource(R.string.perm_notifications),
                description = stringResource(R.string.perm_notifications_desc),
                granted = notificationsGranted,
                level = PermissionLevel.Recommended,
                actionLabel = stringResource(R.string.perm_notifications_action),
                onAction = onRequestNotifications,
            ),
            PermissionItemUi(
                icon = R.drawable.ic_per_over,
                title = stringResource(R.string.perm_overlay),
                description = stringResource(R.string.perm_overlay_desc),
                granted = overlayGranted,
                level = PermissionLevel.Required,
                actionLabel = stringResource(R.string.perm_overlay_action),
                primaryAction = true,
                onAction = onRequestOverlay,
            ),
            PermissionItemUi(
                icon = R.drawable.ic_per_bat,
                title = stringResource(R.string.perm_battery),
                description = stringResource(R.string.perm_battery_desc),
                granted = batteryIgnored,
                level = PermissionLevel.Recommended,
                actionLabel = stringResource(R.string.perm_battery_action),
                onAction = onRequestBattery,
            ),
        ),
        // Continue chỉ mở khi quyền bắt buộc (overlay) đã cấp.
        continueEnabled = overlayGranted,
        modifier = modifier,
        onBack = onBack,
        onContinue = onContinue,
        onSkip = onSkip,
    )
}

/** 1 thẻ quyền trong cổng. [primaryAction] = nút xanh, dành cho quyền bắt buộc. */
data class PermissionItemUi(
    @DrawableRes val icon: Int,
    val title: String,
    val description: String,
    val granted: Boolean,
    val level: PermissionLevel,
    val actionLabel: String,
    val primaryAction: Boolean = false,
    val onAction: () -> Unit,
)

/**
 * Khung cổng quyền: tiêu đề, ảnh, danh sách thẻ, nút Continue + "Not now".
 *
 * Charging show và status bar cần bộ quyền khác nhau nhưng luồng y hệt, nên phần khung
 * nằm ở đây, mỗi bên chỉ đưa vào [items] và chữ của mình.
 */
@Composable
fun PermissionsScaffold(
    headline: String,
    body: String,
    items: List<PermissionItemUi>,
    continueEnabled: Boolean,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.perm_title),
    note: String? = stringResource(R.string.perm_oem_note),
    continueLabel: String = stringResource(R.string.perm_apply),
    onBack: () -> Unit = {},
    onContinue: () -> Unit = {},
    onSkip: () -> Unit = {},
) {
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
                    .neoBox(backgroundColor = Color.White, cornerRadius = 10.dp, shadowOffsetY = 3.dp)
                    .noRippleClick(onBack),
                contentAlignment = Alignment.Center,
            ) {
                BackIcon(size = 15.dp)
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = title,
                color = Ink,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(10.dp))
            Image(
                painter = painterResource(R.drawable.ic_per_bag),
                contentDescription = null,
                modifier = Modifier.size(96.dp),
                contentScale = ContentScale.Fit,
            )

            Spacer(Modifier.height(18.dp))
            Text(
                text = headline,
                color = Ink,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 27.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = body,
                color = Ink.copy(alpha = 0.55f),
                fontSize = 12.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
            )

            items.forEach { item ->
                Spacer(Modifier.height(14.dp))
                PermissionCard(item)
            }

            if (note != null) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = note,
                    color = Ink.copy(alpha = 0.45f),
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(18.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ScreenCream)
                .padding(horizontal = ScreenPadding, vertical = 12.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .neoBox(
                        // Chưa cấp quyền bắt buộc thì làm nhạt đi, nhưng vẫn giữ khung
                        // để nút không biến mất khỏi bố cục.
                        backgroundColor = if (continueEnabled) AccentGreen else DisabledGreen,
                        cornerRadius = 12.dp,
                        shadowOffsetY = 5.dp,
                    )
                    .noRippleClick { if (continueEnabled) onContinue() },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = continueLabel,
                    color = if (continueEnabled) Ink else Ink.copy(alpha = 0.45f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.perm_not_now),
                color = Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.noRippleClick(onSkip),
            )
        }
    }
}

@Composable
private fun PermissionCard(item: PermissionItemUi) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .neoBox(
                backgroundColor = Color.White,
                cornerRadius = 14.dp,
                shadowOffsetY = 5.dp,
                contentPadding = PaddingValues(14.dp),
            ),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(item.icon),
                contentDescription = null,
                contentScale = ContentScale.Fit,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.title,
                        color = Ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    StatusBadge(granted = item.granted, level = item.level)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item.description,
                    color = Ink.copy(alpha = 0.55f),
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                )
            }
        }

        // Đã cấp thì bỏ hẳn nút — chỉ còn nhãn GRANTED ở trên.
        if (!item.granted) {
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .neoBox(
                        backgroundColor = if (item.primaryAction) AccentGreen else Color.White,
                        cornerRadius = 11.dp,
                        shadowOffsetY = 4.dp,
                    )
                    .noRippleClick(item.onAction),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = item.actionLabel,
                    color = Ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/** GRANTED / REQUIRED / RECOMMENDED — 3 trạng thái, mỗi cái 1 màu. */
@Composable
private fun StatusBadge(granted: Boolean, level: PermissionLevel) {
    val (label, background) = when {
        granted -> R.string.perm_granted to AccentGreen
        level == PermissionLevel.Required -> R.string.perm_required to BadgePink
        else -> R.string.perm_recommended to ChipYellow
    }
    Box(
        modifier = Modifier.neoBox(
            backgroundColor = background,
            borderWidth = 1.5.dp,
            cornerRadius = 6.dp,
            shadowOffsetY = 2.dp,
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
        ),
    ) {
        Text(
            text = stringResource(label),
            color = if (granted || level != PermissionLevel.Required) Ink else Color.White,
            fontSize = 8.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.5.sp,
        )
    }
}

// ---- Trạng thái quyền ----
// internal: màn Settings đọc lại đúng 3 quyền này, không nhân bản logic.

internal fun Context.hasNotificationPermission(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

internal fun Context.canDrawOverlay(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)

internal fun Context.ignoresBatteryOptimization(): Boolean =
    getSystemService<PowerManager>()?.isIgnoringBatteryOptimizations(packageName) ?: false

internal fun Context.appSettingsIntent() = Intent(
    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
    Uri.parse("package:$packageName"),
)

