package com.compose.emobat.ui.premium

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import com.compose.emobat.R

/**
 * Màn Pro nối với Google Play.
 *
 * Mua xong thì tự đóng: [rememberIsPremium] đổi sang true ngay khi Play báo về, không cần
 * người dùng bấm X.
 */
@Composable
fun PremiumRoute(
    modifier: Modifier = Modifier,
    onClose: () -> Unit = {},
) {
    val context = LocalContext.current
    val premium = rememberIsPremium()
    val plans = rememberPremiumPlans()
    val actions = rememberPremiumActions()

    LaunchedEffect(premium) {
        if (premium) onClose()
    }

    // Link pháp lý ở đây mở thẳng trình duyệt, không dùng màn đọc trong app: màn Pro là
    // luồng thanh toán, đẩy người dùng lạc sang màn khác giữa chừng là mất mạch.
    val termsUrl = stringResource(R.string.term_of_use_url)
    val privacyUrl = stringResource(R.string.privacy_policy_url)

    fun open(url: String) {
        // Chưa khai link trong app_config, hoặc máy không có trình duyệt: im lặng bỏ qua,
        // đừng để văng app vì 1 đường link.
        if (url.isBlank()) return
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
    }

    PremiumScreen(
        modifier = modifier,
        plans = plans,
        onBuy = actions.onBuy,
        onRestore = actions.onRestore,
        onTerms = { open(termsUrl) },
        onPrivacy = { open(privacyUrl) },
        onClose = onClose,
    )
}
