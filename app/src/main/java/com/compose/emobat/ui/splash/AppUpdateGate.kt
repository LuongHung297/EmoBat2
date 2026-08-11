package com.compose.emobat.ui.splash

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.delay

/**
 * Chờ tối đa chừng này rồi đi tiếp dù Play chưa trả lời.
 *
 * Không có mốc này thì máy không có Play Store, mạng chập chờn, hoặc Play đang bận sẽ treo
 * người dùng ở màn splash vô thời hạn.
 */
private const val TimeoutMs = 4_000L

/**
 * Hỏi Play xem có bản mới không, xong mới cho vào app.
 *
 * Trả về `true` khi đã xong: không có bản mới, Play không trả lời kịp, hoặc người dùng vừa
 * đóng màn cập nhật. Bắt buộc cập nhật ([AppUpdateType.IMMEDIATE]) nên nếu có bản mới thì
 * Play chiếm cả màn, không vào app được cho tới khi cập nhật xong hoặc thoát ra.
 */
@Composable
fun rememberAppUpdateGate(): Boolean {
    val context = LocalContext.current
    var done by remember { mutableStateOf(false) }

    // Bỏ qua kết quả: người dùng cập nhật thì app tự khởi động lại, huỷ thì cứ cho vào —
    // chặn cứng ở đây là app không mở được nữa khi Play lỗi.
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { done = true }

    LaunchedEffect(Unit) {
        val manager = runCatching { AppUpdateManagerFactory.create(context) }.getOrNull()
        if (manager == null) {
            done = true
            return@LaunchedEffect
        }

        manager.appUpdateInfo
            .addOnSuccessListener { info ->
                val pending = info.updateAvailability() ==
                    UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS
                val available = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                val allowed = info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)

                // `pending` = bản cập nhật đang dở từ lần trước, phải mở lại cho nó chạy tiếp.
                if ((available || pending) && allowed) {
                    val started = runCatching {
                        manager.startUpdateFlowForResult(
                            info,
                            launcher,
                            AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build(),
                        )
                    }.getOrDefault(false)
                    if (!started) done = true
                } else {
                    done = true
                }
            }
            .addOnFailureListener { done = true }

        // Máy không có Play Store thì listener ở trên có khi không bao giờ bắn.
        delay(TimeoutMs)
        done = true
    }

    return done
}
