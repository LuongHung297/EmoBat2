package com.compose.emobat.ui.premium

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.compose.emobat.R
import com.gsx.googleadcompose.GoogleIAP.BillingAction
import com.gsx.googleadcompose.GoogleIAP.rememberPremiumState
import androidx.compose.ui.res.stringResource

/**
 * Cầu nối tới SDK thanh toán.
 *
 * Tách khỏi [PremiumScreen]: SDK build bằng Kotlin mới hơn compiler của project nên file nào
 * chạm tới nó là Android Studio không render `@Preview` được nữa.
 */
@Composable
fun rememberIsPremium(): Boolean {
    val premium by rememberPremiumState()
    return premium
}

/**
 * 3 gói bán, giá lấy từ Google Play. Chưa nối được Play thì [price] rỗng — màn hình tự để
 * trống chỗ đó chứ không bịa giá.
 */
@Composable
fun rememberPremiumPlans(): List<PremiumPlan> {
    val context = LocalContext.current
    val billing = BillingAction()

    val monthly = stringResource(R.string.sub_monthly)
    val yearly = stringResource(R.string.sub_yearly)
    val lifetime = stringResource(R.string.iap_lifetime)

    return listOf(
        PremiumPlan(
            id = monthly,
            label = R.string.premium_monthly,
            price = billing.getPrice(monthly).orEmpty(),
            subscription = true,
        ),
        PremiumPlan(
            id = yearly,
            label = R.string.premium_yearly,
            price = billing.getPrice(yearly).orEmpty(),
            subscription = true,
        ),
        PremiumPlan(
            id = lifetime,
            label = R.string.premium_lifetime,
            price = billing.getPrice(lifetime).orEmpty(),
            subscription = false,
        ),
    )
}

/** Hành động mua/khôi phục, để [PremiumScreen] không phải biết gì về SDK. */
@Composable
fun rememberPremiumActions(): PremiumActions {
    val billing = BillingAction()
    return remember(billing) {
        PremiumActions(
            onBuy = { plan ->
                // Gói lẻ và gói thuê bao đi 2 luồng khác nhau của Play Billing.
                if (plan.subscription) billing.subscribe(plan.id) else billing.purchase(plan.id)
            },
            onRestore = billing::restore,
        )
    }
}

class PremiumActions(
    val onBuy: (PremiumPlan) -> Unit,
    val onRestore: () -> Unit,
)
