package com.compose.emobat.ui.ads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gsx.googleadcompose.GoogleAds.AdmReward
import com.gsx.googleadcompose.utils.PreferencesManager

/** Ô quảng cáo số 0 trong `reward_ad_unit_id`. */
private const val RewardIndex = 0

/**
 * Chiếu reward rồi mới chạy tiếp việc đang làm.
 *
 * Dùng cho nút Apply: xem xong quảng cáo mới sang cổng quyền.
 */
fun interface RewardGate {

    /** [onDone] chạy sau khi quảng cáo đóng — kể cả khi nạp hỏng. */
    operator fun invoke(onDone: () -> Unit)
}

/**
 * Cổng reward dùng chung.
 *
 * Việc cần làm được giữ lại rồi mới chiếu quảng cáo, xong mới gọi. Quảng cáo hỏng hay không
 * có sẵn thì vẫn chạy tiếp: chặn người dùng vì quảng cáo không nạp được là mất chức năng
 * thật để đổi lấy thứ chưa chắc có.
 */
@Composable
fun rememberRewardGate(): RewardGate {
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }

    // Chạy đúng 1 lần cho mỗi lượt: onComplete và onError đều có thể cùng bắn.
    fun finish() {
        val done = pending ?: return
        pending = null
        done()
    }

    // Lambda có receiver: viết `ad ->` là thành 2 tham số và không khớp kiểu.
    val reward = AdmReward {
        onComplete = ::finish
        onError = { finish() }
    }

    val pro = PreferencesManager.getInstance().let { it.isSUB() || it.isLifetime() }

    return remember(reward, pro) {
        RewardGate { onDone ->
            if (pro) {
                onDone()
            } else {
                pending = onDone
                reward.show(RewardIndex)
            }
        }
    }
}
