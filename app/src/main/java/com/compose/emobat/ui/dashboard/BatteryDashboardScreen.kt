package com.compose.emobat.ui.dashboard

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.text.style.TextDecoration
import com.compose.emobat.ui.home.StyleCard
import com.compose.emobat.ui.home.StyleUi
import com.compose.emobat.ui.home.batteryThemeStyles
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.R
import com.compose.emobat.data.BatteryHistory
import com.compose.emobat.data.BatteryStatus
import com.compose.emobat.data.ChargingState
import com.compose.emobat.data.OverlayPreferences
import com.compose.emobat.data.rememberBatteryStatus
import com.compose.emobat.service.EmoBatteryService
import com.compose.emobat.ui.components.BehaviorCard
import com.compose.emobat.ui.components.BehaviorUi
import com.compose.emobat.ui.components.BottomNavBar
import com.compose.emobat.ui.components.NavItemUi
import com.compose.emobat.ui.components.SectionLabel
import com.compose.emobat.ui.components.appNavItems
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.theme.AccentGreen
import com.compose.emobat.ui.theme.BadgePink
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.NavPurple
import com.compose.emobat.ui.theme.PurplePill
import com.compose.emobat.ui.theme.ScreenCream
import com.compose.emobat.ui.theme.SurfaceCream
import com.compose.emobat.ui.theme.ToggleGreen
import com.compose.emobat.ui.theme.TrackGrey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val ScreenPadding = 16.dp
private const val ChartHours = 8

// Id cảnh báo, dùng chung giữa hàng toggle và OverlayPreferences.
private const val AlertFullCharge = "full_alarm"
private const val AlertOverheat = "overheat"
private const val AlertLowBattery = "low_reminder"

private val dashboardBehaviors = listOf(
    BehaviorUi(
        id = "full_alarm",
        icon = R.drawable.ic_full_charg,
        title = R.string.dash_full_alarm,
        description = R.string.dash_full_alarm_desc,
        iconBackground = Color(0xFFE0D7FF),
    ),
    BehaviorUi(
        id = "overheat",
        icon = R.drawable.ic_heat,
        title = R.string.dash_overheat,
        description = R.string.dash_overheat_desc,
        iconBackground = Color(0xFFCFE6FF),
    ),
    BehaviorUi(
        id = "low_reminder",
        icon = R.drawable.ic_lowbat,
        title = R.string.dash_low_reminder,
        description = R.string.dash_low_reminder_desc,
        iconBackground = Color(0xFFD3F5DD),
    ),
)

/** Bản có data thật: đọc pin qua broadcast + lịch sử trong phiên. */
@Composable
fun BatteryDashboardRoute(
    modifier: Modifier = Modifier,
    navItems: List<NavItemUi> = appNavItems,
    selectedTab: String = "battery",
    onTabSelected: (String) -> Unit = {},
    onCustomChargingStatus: () -> Unit = {},
    onThemeClick: (StyleUi) -> Unit = {},
    onSeeAllThemes: () -> Unit = {},
) {
    val context = LocalContext.current
    var refreshKey by remember { mutableIntStateOf(0) }
    var historyReady by remember { mutableStateOf(false) }

    // Nạp lịch sử đã lưu (service ghi xuống DB). Room chặn truy vấn trên main thread.
    LaunchedEffect(context) {
        BatteryHistory.attach(context)
        historyReady = true
    }

    val status = rememberBatteryStatus(refreshKey)
    val prefs = remember(context) { OverlayPreferences.get(context) }
    fun readAlerts() = mapOf(
        AlertFullCharge to prefs.fullChargeAlarm,
        AlertOverheat to prefs.overheatAlert,
        AlertLowBattery to prefs.lowBatteryAlert,
    )

    var alertStates by remember { mutableStateOf(readAlerts()) }

    // 3 công tắc này còn nằm ở màn Settings — quay lại tab thì đọc lại pref.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) alertStates = readAlerts()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Đọc lại lịch sử mỗi khi status đổi (record() chạy trước khi state phát ra).
    // Chart + phiên sạc gom nhóm bằng SQL nên phải suspend; "+x% giờ này" đọc cache RAM.
    val buckets by produceState(emptyList<BatteryHistory.HourBucket>(), status, historyReady) {
        value = BatteryHistory.hourlyBuckets(context, ChartHours)
    }
    val lastEvent by produceState<BatteryHistory.ChargeEvent?>(null, status, historyReady) {
        value = BatteryHistory.latestChargeEvent(context)
    }
    val changeThisHour = remember(status, historyReady) { BatteryHistory.percentChangeLastHour() }

    BatteryDashboardScreen(
        status = status,
        buckets = buckets,
        lastEvent = lastEvent,
        percentChangeThisHour = changeThisHour,
        onRefresh = { refreshKey++ },
        alertStates = alertStates,
        onAlertChange = { id, checked ->
            when (id) {
                AlertFullCharge -> prefs.fullChargeAlarm = checked
                AlertOverheat -> prefs.overheatAlert = checked
                AlertLowBattery -> prefs.lowBatteryAlert = checked
            }
            alertStates = alertStates + (id to checked)
            // Cảnh báo cần service đọc pin liên tục; tắt hết thì service tự dừng.
            EmoBatteryService.startIfWanted(context)
        },
        onCustomChargingStatus = onCustomChargingStatus,
        onThemeClick = onThemeClick,
        onSeeAllThemes = onSeeAllThemes,
        navItems = navItems,
        selectedTab = selectedTab,
        onTabSelected = onTabSelected,
        modifier = modifier,
    )
}

@Composable
fun BatteryDashboardScreen(
    status: BatteryStatus,
    modifier: Modifier = Modifier,
    buckets: List<BatteryHistory.HourBucket> = emptyList(),
    lastEvent: BatteryHistory.ChargeEvent? = null,
    percentChangeThisHour: Int? = null,
    behaviors: List<BehaviorUi> = dashboardBehaviors,
    navItems: List<NavItemUi> = appNavItems,
    onRefresh: () -> Unit = {},
    /** Trạng thái 3 cảnh báo, đọc từ prefs — không phải state tạm của màn. */
    alertStates: Map<String, Boolean> = emptyMap(),
    onAlertChange: (String, Boolean) -> Unit = { _, _ -> },
    themes: List<StyleUi> = batteryThemeStyles,
    onCustomChargingStatus: () -> Unit = {},
    onThemeClick: (StyleUi) -> Unit = {},
    onSeeAllThemes: () -> Unit = {},
    selectedTab: String = "battery",
    onTabSelected: (String) -> Unit = {},
) {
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
            item { DashboardHeader(onRefresh = onRefresh) }

            item {
                LevelCard(
                    status = status,
                    percentChangeThisHour = percentChangeThisHour,
                    modifier = Modifier.padding(horizontal = ScreenPadding),
                )
            }

            item {
                StatGrid(
                    status = status,
                    modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 12.dp),
                )
            }

            item {
                CustomStatusButton(
                    onClick = onCustomChargingStatus,
                    modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 4.dp),
                )
            }

            item {
                BatteryThemeRow(
                    themes = themes,
                    onThemeClick = onThemeClick,
                    onSeeAll = onSeeAllThemes,
                )
            }

            item {
                SectionLabel(
                    text = stringResource(R.string.dash_behavior),
                    modifier = Modifier.padding(
                        start = ScreenPadding,
                        end = ScreenPadding,
                        top = 8.dp,
                        bottom = 10.dp,
                    ),
                )
            }

            item {
                BehaviorCard(
                    behaviors = behaviors,
                    checkedOf = { alertStates[it.id] == true },
                    onCheckedChange = { behavior, checked ->
                        onAlertChange(behavior.id, checked)
                    },
                    modifier = Modifier.padding(horizontal = ScreenPadding),
                )
            }

            item {
                SectionLabel(
                    text = stringResource(R.string.dash_today),
                    modifier = Modifier.padding(
                        start = ScreenPadding,
                        end = ScreenPadding,
                        top = 20.dp,
                        bottom = 10.dp,
                    ),
                )
            }

            item {
                HistoryCard(
                    buckets = buckets,
                    lastEvent = lastEvent,
                    modifier = Modifier.padding(horizontal = ScreenPadding),
                )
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

/** Nút mở DIY Studio để tự dựng màn hình sạc. */
@Composable
private fun CustomStatusButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .neoBox(
                    backgroundColor = AccentGreen,
                    borderWidth = 1.5.dp,
                    shape = RoundedCornerShape(percent = 50),
                    shadowOffsetY = 4.dp,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 9.dp),
                )
                .noRippleClick(onClick),
        ) {
            Text(
                text = stringResource(R.string.dash_custom_status),
                color = Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** Khối BATTERY THEME: hàng ngang vài theme + "See More" mở danh sách đầy đủ. */
@Composable
private fun BatteryThemeRow(
    themes: List<StyleUi>,
    onThemeClick: (StyleUi) -> Unit,
    onSeeAll: () -> Unit,
) {
    Column(modifier = Modifier.padding(top = 16.dp)) {
        Text(
            text = stringResource(R.string.home_battery_theme),
            color = Ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            modifier = Modifier.padding(
                start = ScreenPadding,
                end = ScreenPadding,
                bottom = 10.dp,
            ),
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = ScreenPadding),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(themes, key = { it.id }) { theme ->
                StyleCard(
                    style = theme,
                    // Tim của StyleCard đang tắt; dashboard không giữ trạng thái này.
                    liked = false,
                    onClick = { onThemeClick(theme) },
                    onLikeToggle = {},
                    modifier = Modifier.width(ThemeCardWidth),
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.profile_see_more),
                color = Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.noRippleClick(onSeeAll),
            )
        }
    }
}

@Composable
private fun DashboardHeader(onRefresh: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.dash_title),
                color = Ink,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.dash_subtitle),
                color = Ink.copy(alpha = 0.55f),
                fontSize = 12.sp,
            )
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .neoBox(backgroundColor = SurfaceCream, cornerRadius = 10.dp, shadowOffsetY = 4.dp)
                .noRippleClick(onRefresh),
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(R.drawable.ic_refest),"")
        }
    }
}

@Composable
private fun LevelCard(
    status: BatteryStatus,
    percentChangeThisHour: Int?,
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
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RingGauge(
            fraction = status.percent / 100f,
            color = if (status.isHot) BadgePink else AccentGreen,
            modifier = Modifier.size(170.dp),
        ) {
            Text(
                text = "${status.percent}%",
                color = Ink,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(status.state.label),
                color = Ink.copy(alpha = 0.55f),
                fontSize = 12.sp,
            )
        }

        Spacer(Modifier.height(14.dp))
        val pillShape = RoundedCornerShape(percent = 50)
        Box(
            modifier = Modifier
                .background(PurplePill, pillShape)
                .border(1.dp, Ink, pillShape)
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            Text(
                text = summaryLine(status, percentChangeThisHour),
                color = Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** "1h 12m until full • +18% this hour" — phần nào thiếu dữ liệu thì bỏ. */
@Composable
private fun summaryLine(status: BatteryStatus, percentChangeThisHour: Int?): String {
    val parts = buildList {
        val minutes = status.timeToFullMinutes
        when {
            status.state == ChargingState.Full -> add(stringResource(ChargingState.Full.label))
            minutes != null -> add(stringResource(R.string.dash_until_full, formatDuration(minutes)))
            status.isCharging -> add(stringResource(R.string.dash_estimating))
            else -> add(stringResource(status.state.label))
        }
        if (percentChangeThisHour != null && percentChangeThisHour != 0) {
            val signed = if (percentChangeThisHour > 0) "+$percentChangeThisHour%"
            else "$percentChangeThisHour%"
            add(stringResource(R.string.dash_change_this_hour, signed))
        }
    }
    return parts.joinToString(" • ")
}

@Composable
private fun StatGrid(
    status: BatteryStatus,
    modifier: Modifier = Modifier,
) {
    val unknown = stringResource(R.string.dash_value_unknown)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                label = stringResource(R.string.dash_temperature),
                value = stringResource(
                    R.string.dash_value_temperature,
                    formatDecimal(status.temperatureC),
                    stringResource(
                        if (status.isHot) R.string.dash_temp_hot else R.string.dash_temp_normal,
                    ),
                ),
                valueColor = if (status.isHot) BadgePink else Ink,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                label = stringResource(R.string.dash_voltage),
                value = stringResource(R.string.dash_value_voltage, formatDecimal(status.voltageV)),
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                label = stringResource(R.string.dash_health),
                value = stringResource(status.health.label),
                valueColor = if (status.health.isOk) ToggleGreen else BadgePink,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                label = stringResource(R.string.dash_capacity),
                value = status.designCapacityMah
                    ?.let { stringResource(R.string.dash_value_capacity, it) }
                    ?: unknown,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Ink,
) {
    Column(
        modifier = modifier.neoBox(
            backgroundColor = Color.White,
            cornerRadius = 10.dp,
            shadowOffsetY = 4.dp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        ),
    ) {
        Text(
            text = label,
            color = Ink.copy(alpha = 0.45f),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HistoryCard(
    buckets: List<BatteryHistory.HourBucket>,
    lastEvent: BatteryHistory.ChargeEvent?,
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
        if (buckets.none { it.hasData }) {
            Text(
                text = stringResource(R.string.dash_no_history),
                color = Ink.copy(alpha = 0.55f),
                fontSize = 11.sp,
                modifier = Modifier.padding(vertical = 24.dp),
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                buckets.forEach { bucket ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(
                                (bucket.averagePercent / 100f).coerceIn(0.08f, 1f),
                            )
                            .neoBox(
                                backgroundColor = when {
                                    !bucket.hasData -> TrackGrey.copy(alpha = 0.4f)
                                    bucket.charged -> AccentGreen
                                    else -> TrackGrey
                                },
                                borderWidth = 1.5.dp,
                                cornerRadius = 6.dp,
                                shadowOffsetY = 2.dp,
                            ),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
//            Row(
//                modifier = Modifier.fillMaxWidth(),
//                horizontalArrangement = Arrangement.spacedBy(8.dp),
//            ) {
//                buckets.forEach { bucket ->
//                    Text(
//                        text = "${bucket.hourOfDay}",
//                        color = Ink.copy(alpha = 0.4f),
//                        fontSize = 8.sp,
//                        modifier = Modifier.weight(1f),
//                    )
//                }
//            }
        }

        Spacer(Modifier.height(12.dp))
        ChargeEventCard(event = lastEvent)
    }
}

@Composable
private fun ChargeEventCard(event: BatteryHistory.ChargeEvent?) {
    val cardShape = RoundedCornerShape(10.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .neoBox( backgroundColor = PurplePill,
                cornerRadius = 8.dp,

       ).padding(16.dp)
    ) {
        if (event == null) {
            Text(
                text = stringResource(R.string.dash_no_event),
                color = Ink,
                fontSize = 14.sp,
            )
            return@Column
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.dash_event_title),
                color = Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = formatClock(event.endedAt),
                color = Ink,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(
                R.string.dash_event_body,
                event.gainedPercent,
                event.durationMinutes,
                stringResource(event.plug.label),
                formatDecimal(event.peakTemperatureC),
            ),
            color = Color(0xff030319),
            fontSize = 12.sp,
        )
    }
}

/** Vòng tròn tiến độ viền đen, nội dung nằm giữa. */
@Composable
private fun RingGauge(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    strokeWidth: androidx.compose.ui.unit.Dp = 24.dp,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val outline = 2.dp.toPx()
            val inset = stroke / 2f + outline
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            val radius = arcSize.minDimension / 2f

            drawArc(
                color = ScreenCream,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke),
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * fraction.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Butt),
            )
            drawCircle(
                color = Color.Black,
                radius = radius + stroke / 2f,
                style = Stroke(width = outline),
            )
            drawCircle(
                color = Color.Black,
                radius = radius - stroke / 2f,
                style = Stroke(width = outline),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) { content() }
    }
}

/** Mũi tên xoay của nút refresh. */
@Composable
private fun RefreshGlyph(color: Color = Ink) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val stroke = 2.dp.toPx()
        val inset = stroke
        drawArc(
            color = color,
            startAngle = 40f,
            sweepAngle = 280f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(size.width - inset * 2, size.height - inset * 2),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        // Đầu mũi tên.
        val tip = Offset(size.width * 0.92f, size.height * 0.30f)
        drawLine(color, tip, Offset(tip.x - stroke * 2.2f, tip.y - stroke), stroke, StrokeCap.Round)
        drawLine(color, tip, Offset(tip.x - stroke * 0.6f, tip.y + stroke * 2f), stroke, StrokeCap.Round)
    }
}

private fun formatDuration(minutes: Int): String {
    val hours = minutes / 60
    val mins = minutes % 60
    return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
}

private fun formatDecimal(value: Float): String = String.format(Locale.US, "%.2f", value)
    .trimEnd('0')
    .trimEnd('.')

private fun formatClock(timestamp: Long): String =
    SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))

/** Bề ngang 1 ô theme trong hàng ngang. */
private val ThemeCardWidth = 132.dp
