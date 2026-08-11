package com.compose.emobat.ui.premium

import androidx.annotation.StringRes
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.R
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.theme.AccentGreen
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.ScreenCream
import com.compose.emobat.ui.theme.ToggleGreen

private val ScreenPadding = 20.dp

/** Chiều cao khối nút nổi ở đáy, để phần cuộn chừa đúng chỗ đó. */
private val ButtonArea = 84.dp

/** Độ mờ khi chưa chọn gói nào. */
private const val DisabledAlpha = 0.4f

/** 1 gói bán. [price] rỗng = chưa lấy được giá từ Play. */
data class PremiumPlan(
    val id: String,
    @StringRes val label: Int,
    val price: String,
    /** Thuê bao đi luồng `subscribe`, mua đứt đi luồng `purchase`. */
    val subscription: Boolean,
)

/** Các dòng quyền lợi, theo thứ tự hiện trên màn. */
private val Perks = listOf(
    R.string.premium_perk_shows,
    R.string.premium_perk_backgrounds,
    R.string.premium_perk_packs,
    R.string.premium_perk_export,
    R.string.premium_perk_ads,
)

/**
 * Màn bán gói Pro.
 *
 * Bấm 1 gói là chọn, nút "Continue" nổi ở đáy mới là chỗ xác nhận mua. Bấm phát mua ngay
 * thì chỉ cần trượt tay là mở luôn màn thanh toán của Play.
 *
 * [initialPlanId] là gói chọn sẵn khi mở màn.
 */
@Composable
fun PremiumScreen(
    modifier: Modifier = Modifier,
    plans: List<PremiumPlan> = emptyList(),
    initialPlanId: String? = plans[1].id,
    onBuy: (PremiumPlan) -> Unit = {},
    onRestore: () -> Unit = {},
    onTerms: () -> Unit = {},
    onPrivacy: () -> Unit = {},
    onClose: () -> Unit = {},
) {
    // Danh sách gói về sau lần đọc đầu (giá lấy từ Play), nên chốt lựa chọn theo id chứ
    // không theo vị trí.
    var selectedId by rememberSaveable(initialPlanId) { mutableStateOf(initialPlanId) }
    val selected = plans.firstOrNull { it.id == selectedId }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenCream)
            .statusBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(8.dp))
            Image(
                painter = painterResource(R.drawable.ic_premium_big),
                contentDescription = null,
                modifier = Modifier,
                contentScale = ContentScale.Fit,
            )

            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.premium_title),
                color = Ink,
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.premium_subtitle),
                color = Ink,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp),
            )

            Spacer(Modifier.height(18.dp))
            PerkCard()

            Spacer(Modifier.height(16.dp))
            plans.forEach { plan ->
                PlanRow(
                    plan = plan,
                    selected = plan.id == selectedId,
                    onClick = { selectedId = plan.id },
                )
                Spacer(Modifier.height(12.dp))
            }

            Spacer(Modifier.height(4.dp))
            FooterLinks(onTerms = onTerms, onRestore = onRestore, onPrivacy = onPrivacy)

            // Chừa đúng chỗ cho nút nổi, không thì nội dung cuối trang nằm khuất dưới nó.
            Spacer(Modifier.height(ButtonArea))
            Spacer(Modifier.navigationBarsPadding())
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                // Nền đặc: nội dung cuộn qua dưới nút, trong suốt thì chữ chui ra sau nút.
                .background(ScreenCream)
                .padding(start = ScreenPadding, end = ScreenPadding, top = 12.dp, bottom = 16.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .alpha(if (selected != null) 1f else DisabledAlpha)
                    .neoBox(
                        backgroundColor = AccentGreen,
                        cornerRadius = 12.dp,
                        shadowOffsetY = 5.dp,
                    )
                    .noRippleClick { selected?.let(onBuy) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.premium_continue),
                    color = Ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                )
            }
            Spacer(Modifier.navigationBarsPadding())
        }

        Image(
            painter = painterResource(R.drawable.ic_premium_close_),
            contentDescription = stringResource(R.string.premium_close),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = ScreenPadding, top = 4.dp)
                .noRippleClick(onClose),
            contentScale = ContentScale.Fit,
        )
    }
}

/** Khối quyền lợi: các dòng cách nhau bằng đường kẻ mảnh, không phải từng thẻ rời. */
@Composable
private fun PerkCard(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .neoBox(
                backgroundColor = Color.White,
                cornerRadius = 14.dp,
                shadowOffsetY = 5.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            ),
    ) {
        Perks.forEachIndexed { index, perk ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_ques_check),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    contentScale = ContentScale.Fit,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(perk),
                    color = Ink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (index != Perks.lastIndex) {
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Ink.copy(alpha = 0.12f)),
                )
            }
        }
    }
}

/** Hàng gói: tên bên trái, giá bên phải. Gói đang chọn nền xanh, viền dày hơn. */
@Composable
private fun PlanRow(
    plan: PremiumPlan,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .neoBox(
                backgroundColor = if (selected) AccentGreen else Color.White,
                borderWidth = if (selected) 3.dp else 2.dp,
                cornerRadius = 12.dp,
                shadowOffsetY = 5.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            )
            .noRippleClick(onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(plan.label),
            color = Ink,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = plan.price,
            // Giá trên nền xanh mà tô xanh nữa thì chìm.
            color = if (selected) Ink else ToggleGreen,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun FooterLinks(
    onTerms: () -> Unit,
    onRestore: () -> Unit,
    onPrivacy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FooterLink(text = stringResource(R.string.premium_terms), onClick = onTerms)
        // Restore không gạch chân: nó là hành động, không phải đường dẫn ra ngoài.
        Text(
            text = stringResource(R.string.premium_restore),
            color = Ink,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.noRippleClick(onRestore),
        )
        FooterLink(text = stringResource(R.string.premium_privacy), onClick = onPrivacy)
    }
}

@Composable
private fun FooterLink(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        color = Ink,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        textDecoration = TextDecoration.Underline,
        modifier = Modifier.noRippleClick(onClick),
    )
}
