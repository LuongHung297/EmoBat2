package com.compose.emobat.ui.premium

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.compose.emobat.data.OverlayPreferences
import com.compose.emobat.ui.ads.rememberRewardGate

/**
 * Trạng thái khoá của đồ Pro, dùng chung cho DIY và màn thanh status bar.
 *
 * Mở khoá theo từng món: xem 1 quảng cáo là mở đúng món vừa bấm, và nhớ luôn — bắt xem lại
 * mỗi lần dùng thì người dùng bỏ chức năng chứ không xem thêm.
 */
class ProLockState internal constructor(
    private val premium: Boolean,
    private val unlocked: Set<String>,
    private val onRequest: (String) -> Unit,
) {

    /** [id] là khoá lưu vào prefs, nên phải đủ riêng giữa các loại (`emoji:xxx`, `bg:xxx`...). */
    fun locked(id: String, isPro: Boolean): Boolean =
        isPro && !premium && id !in unlocked

    /** Bấm vào món đang khoá: mở hộp thoại hỏi xem quảng cáo hay mua Pro. */
    fun request(id: String) = onRequest(id)
}

/**
 * Dựng [ProLockState] và hộp thoại đi kèm.
 *
 * Gọi [ProLockDialog] ở đâu đó trong cùng màn, không thì bấm vào món khoá sẽ không thấy gì.
 */
@Composable
fun rememberProLock(): ProLockHolder {
    val context = LocalContext.current
    val prefs = remember(context) { OverlayPreferences.get(context) }
    val premium = rememberIsPremium()
    val rewardGate = rememberRewardGate()

    var unlocked by remember { mutableStateOf(prefs.unlockedProItems) }
    var pending by remember { mutableStateOf<String?>(null) }

    val state = ProLockState(
        premium = premium,
        unlocked = unlocked,
        onRequest = { id -> pending = id },
    )

    return ProLockHolder(
        state = state,
        pending = pending,
        onDismiss = { pending = null },
        onWatchAd = {
            val id = pending ?: return@ProLockHolder
            pending = null
            rewardGate {
                prefs.unlockProItem(id)
                // Đọc lại từ prefs chứ không tự cộng vào set cũ: prefs là nguồn duy nhất.
                unlocked = prefs.unlockedProItems
            }
        },
    )
}

/** Gói [ProLockState] cùng mấy thứ mà [ProLockDialog] cần. */
class ProLockHolder internal constructor(
    val state: ProLockState,
    internal val pending: String?,
    internal val onDismiss: () -> Unit,
    internal val onWatchAd: () -> Unit,
)
