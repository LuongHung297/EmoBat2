package com.compose.emobat.ui.settings

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.R
import com.compose.emobat.data.OverlayPreferences
import com.compose.emobat.service.EmoBatteryService
import com.compose.emobat.ui.components.BackIcon
import com.compose.emobat.ui.components.ChevronIcon
import com.compose.emobat.ui.components.NeoSwitch
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.diy.HorizontalLine
import com.compose.emobat.ui.permissions.appSettingsIntent
import com.compose.emobat.ui.permissions.canDrawOverlay
import com.compose.emobat.ui.permissions.hasNotificationPermission
import com.compose.emobat.ui.permissions.ignoresBatteryOptimization
import com.compose.emobat.ui.theme.EmoBatTheme
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.ScreenCream

private val ScreenPadding = 16.dp

/** Vạch ngăn thụt vào cho khỏi chạm viền card. */
private val DividerPadding = 10.dp

/** TODO: thay bằng URL thật trước khi phát hành lên Play. */

private const val PlayStoreAppUrl = "market://details?id="
private const val PlayStoreWebUrl = "https://play.google.com/store/apps/details?id="

/** Toàn bộ công tắc của màn Settings — gom 1 chỗ để [SettingsScreen] không cần biết prefs. */
data class SettingsUiState(
    val autoPlay: Boolean = false,
    val soundOn: Boolean = true,
    val dismissOnUnlock: Boolean = true,
    val hasShow: Boolean = false,
    val overlayGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
    val batteryIgnored: Boolean = false,
    val versionName: String = "",
)

/** Bản có hành vi thật: đọc/ghi [OverlayPreferences], mở đúng màn hệ thống. */
@Composable
fun SettingsRoute(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    /** Mở màn bán gói Pro. */
    onOpenPremium: () -> Unit = {},
    /** Mở màn điều khoản + chính sách trong app. */
    onOpenLegal: () -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = remember(context) { OverlayPreferences.get(context) }
    val versionName = remember(context) { context.versionName() }

    fun read() = SettingsUiState(
        autoPlay = prefs.chargingShowEnabled,
        soundOn = prefs.chargingSoundEnabled,
        dismissOnUnlock = prefs.dismissShowOnUnlock,
        hasShow = prefs.activeShow != null,
        overlayGranted = context.canDrawOverlay(),
        notificationsGranted = context.hasNotificationPermission(),
        batteryIgnored = context.ignoresBatteryOptimization(),
        versionName = versionName,
    )

    var state by remember { mutableStateOf(read()) }

    // Quay lại từ màn hệ thống (cấp quyền, pin) -> đọc lại tất cả, không chỉ quyền:
    // noti thường trực của service cũng tắt được show từ ngoài app.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) state = read()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { state = read() }

    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { state = read() }

    SettingsScreen(
        state = state,
        modifier = modifier,
        onBack = onBack,
        onAutoPlayChange = { checked ->
            // Thiếu quyền vẽ đè thì công tắc không lật được — nói rõ lý do thay vì im lặng.
            if (checked && !context.canDrawOverlay()) {
                context.toast(R.string.settings_needs_overlay)
            } else {
                EmoBatteryService.setChargingShowEnabled(context, checked)
            }
            state = read()
        },
        onSoundChange = {
            prefs.chargingSoundEnabled = it
            state = read()
        },
        onDismissChange = {
            prefs.dismissShowOnUnlock = it
            state = read()
        },
        onFixOverlay = {
            settingsLauncher.launch(
                Intent(
                    android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}"),
                ),
            )
        },
        onFixNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                settingsLauncher.launch(context.appSettingsIntent())
            }
        },
        onFixBattery = {
            settingsLauncher.launch(
                Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            )
        },
        onUpgrade = onOpenPremium,
        onRate = {
            // Máy không có Play Store (hoặc app chưa lên store) thì rơi về link web.
            if (!context.openUrl(PlayStoreAppUrl + context.packageName)) {
                context.openUrlOrToast(PlayStoreWebUrl + context.packageName)
            }
        },
        onShare = { context.shareApp() },
        onPrivacy = onOpenLegal,
    )
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onAutoPlayChange: (Boolean) -> Unit = {},
    onSoundChange: (Boolean) -> Unit = {},
    onDismissChange: (Boolean) -> Unit = {},
    onFixOverlay: () -> Unit = {},
    onFixNotifications: () -> Unit = {},
    onFixBattery: () -> Unit = {},
    onUpgrade: () -> Unit = {},
    onRate: () -> Unit = {},
    onShare: () -> Unit = {},
    onPrivacy: () -> Unit = {},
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
                    .neoBox(
                        cornerRadius = 10.dp,
                        shadowOffsetY = 3.dp,
                    )
                    .noRippleClick(onBack),
                contentAlignment = Alignment.Center,
            ) {
                BackIcon()
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.settings_title),
                color = Ink,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding),
        ) {
            SettingsSection(R.string.settings_section_show) {
                SwitchRow(
                    icon = R.drawable.ic_setting_auto_play,
                    title = stringResource(R.string.settings_autoplay),
                    description = stringResource(
                        if (state.hasShow) {
                            R.string.settings_autoplay_desc
                        } else {
                            R.string.settings_no_show
                        },
                    ),
                    checked = state.autoPlay,
                    onCheckedChange = onAutoPlayChange,
                )
                HorizontalLine(horizontalPadding = DividerPadding)
                SwitchRow(
                    icon = R.drawable.ic_setting_charg_sound,
                    title = stringResource(R.string.settings_sound),
                    description = stringResource(R.string.settings_sound_desc),
                    checked = state.soundOn,
                    onCheckedChange = onSoundChange,
                )
                HorizontalLine(horizontalPadding = DividerPadding)
                SwitchRow(
                    icon = R.drawable.ic_setting_auto_dismiss,
                    title = stringResource(R.string.settings_dismiss_unlock),
                    description = stringResource(R.string.settings_dismiss_unlock_desc),
                    checked = state.dismissOnUnlock,
                    onCheckedChange = onDismissChange,
                )
            }

            SettingsSection(R.string.settings_section_permissions) {
                PermissionRow(
                    icon = R.drawable.ic_setting_displayover_app,
                    title = stringResource(R.string.perm_overlay),
                    granted = state.overlayGranted,
                    onFix = onFixOverlay,
                )
                HorizontalLine(horizontalPadding = DividerPadding)
                PermissionRow(
                    icon = R.drawable.ic_per_noti,
                    title = stringResource(R.string.perm_notifications),
                    granted = state.notificationsGranted,
                    onFix = onFixNotifications,
                )
                HorizontalLine(horizontalPadding = DividerPadding)
                PermissionRow(
                    icon = R.drawable.ic_setting_battery,
                    title = stringResource(R.string.perm_battery),
                    granted = state.batteryIgnored,
                    onFix = onFixBattery,
                )
            }

            SettingsSection(R.string.settings_section_pro) {
                UpgradeRow(onClick = onUpgrade)
            }

            SettingsSection(R.string.settings_section_about) {
                ActionRow(
                    icon = R.drawable.ic_setting_rate,
                    title = stringResource(R.string.settings_rate),
                    onClick = onRate,
                )
                HorizontalLine(horizontalPadding = DividerPadding)
                ActionRow(
                    icon = R.drawable.ic_setting_share,
                    title = stringResource(R.string.settings_share),
                    onClick = onShare,
                )
                HorizontalLine(horizontalPadding = DividerPadding)
                ActionRow(
                    icon = R.drawable.ic_setting_privacy,
                    title = stringResource(R.string.settings_privacy),
                    onClick = onPrivacy,
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.settings_version_value, state.versionName),
                color = Ink.copy(alpha = 0.45f),
                fontSize = 11.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(18.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

// ---- Thành phần ----

@Composable
private fun SettingsSection(
    label: Int,
    content: @Composable () -> Unit,
) {
    Text(
        text = stringResource(label),
        color = Ink,
        fontSize = 12.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .neoBox(backgroundColor = Color.White, cornerRadius = 14.dp, shadowOffsetY = 5.dp),
    ) {
        content()
    }
}

@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    description: String? = null,
    @DrawableRes icon: Int? = null,
) {
    SettingsRow(icon = icon, title = title, description = description) {
        NeoSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionRow(
    @DrawableRes icon: Int,
    title: String,
    granted: Boolean,
    onFix: () -> Unit,
) {
    SettingsRow(
        icon = icon,
        title = title,
        // Đã cấp rồi thì hàng không bấm được: bấm vào cũng chẳng có gì để làm.
        onClick = onFix.takeIf { !granted },
    ) {
        StatusGlyph(granted = granted)
    }
}

/** Vòng tròn ✓ xanh / ✗ đỏ ở cuối hàng quyền. */
@Composable
private fun StatusGlyph(granted: Boolean, size: Dp = 22.dp) {
    Image(
        painter = painterResource(
            if (granted) R.drawable.ic_setting_checked else R.drawable.ic_setting_uncheck,
        ),
        contentDescription = stringResource(
            if (granted) R.string.settings_perm_on else R.string.settings_perm_fix,
        ),
        modifier = Modifier.size(size),
        contentScale = ContentScale.Fit,
    )
}

/** Hàng bán Pro: icon to hơn hàng thường + chữ "Upgrade" thay cho mũi chevron. */
@Composable
private fun UpgradeRow(onClick: () -> Unit) {
    SettingsRow(
        icon = R.drawable.ic_setting_premium,
        iconSize = 34.dp,
        title = stringResource(R.string.settings_pro_title),
        description = stringResource(R.string.settings_pro_plan),
        onClick = onClick,
    ) {
        Text(
            text = stringResource(R.string.settings_pro_action),
            color = Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            textDecoration = TextDecoration.Underline,
        )
    }
}

@Composable
private fun ActionRow(
    title: String,
    onClick: () -> Unit,
    @DrawableRes icon: Int? = null,
) {
    SettingsRow(title = title, icon = icon, onClick = onClick) { ChevronIcon() }
}

/** Khung chung của mọi hàng: icon (tuỳ chọn) - tiêu đề/mô tả - phần đuôi. */
@Composable
private fun SettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    @DrawableRes icon: Int? = null,
    iconSize: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.noRippleClick(onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Image(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(iconSize),
                contentScale = ContentScale.Fit,
            )
            Spacer(Modifier.width(10.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
            if (description != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = description,
                    color = Ink.copy(alpha = 0.55f),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        trailing()
    }
}

// ---- Intent ra ngoài app ----

private fun Context.versionName(): String = runCatching {
    packageManager.getPackageInfo(packageName, 0).versionName
}.getOrNull().orEmpty()

/** false = không có app nào mở được link (vd máy không có Play Store). */
private fun Context.openUrl(url: String): Boolean = runCatching {
    startActivity(
        Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
    true
}.getOrElse { error ->
    if (error is ActivityNotFoundException) false else throw error
}

private fun Context.openUrlOrToast(url: String) {
    if (!openUrl(url)) toast(R.string.settings_no_app)
}

private fun Context.shareApp() {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, getString(R.string.settings_share_text))
    }
    runCatching { startActivity(Intent.createChooser(intent, getString(R.string.settings_share))) }
        .onFailure { toast(R.string.settings_no_app) }
}

private fun Context.toast(message: Int) {
    Toast.makeText(this, getString(message), Toast.LENGTH_SHORT).show()
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun SettingsScreenPreview() {
    EmoBatTheme {
        SettingsScreen(
            state = SettingsUiState(
                autoPlay = true,
                hasShow = true,
                overlayGranted = true,
                notificationsGranted = true,
                versionName = "1.0",
            ),
        )
    }
}
