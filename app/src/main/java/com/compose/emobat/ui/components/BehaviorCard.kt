package com.compose.emobat.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.R
import com.compose.emobat.ui.theme.BadgePink
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.SurfaceCream

/**
 * 1 dòng toggle trong section BEHAVIOR.
 * [needsNotificationAccess] = dòng phụ thuộc quyền đọc thông báo; thiếu quyền thì disable
 * và bấm vào sẽ đẩy sang trang Cài đặt.
 */
data class BehaviorUi(
    val id: String,
    @StringRes val title: Int,
    @StringRes val description: Int,
    val iconBackground: Color,
    /** Ưu tiên icon trong res; chưa có asset thì rơi về [emoji]. */
    @DrawableRes val icon: Int? = null,
    val emoji: String = "",
    /** Dòng chỉ chạy được khi app đọc được thông báo của máy. */
    val needsNotificationAccess: Boolean = false,
)

/** Khối BEHAVIOR: nhiều dòng toggle trong 1 khung viền đen, ngăn nhau bằng divider. */
@Composable
fun BehaviorCard(
    behaviors: List<BehaviorUi>,
    checkedOf: (BehaviorUi) -> Boolean,
    onCheckedChange: (BehaviorUi, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    blockedOf: (BehaviorUi) -> Boolean = { false },
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .neoBox(
                backgroundColor = Color.White,
                cornerRadius = 12.dp,
                shadowOffsetY = 5.dp,
                contentPadding = PaddingValues(vertical = 4.dp),
            ),
    ) {
        behaviors.forEachIndexed { index, behavior ->
            BehaviorRow(
                behavior = behavior,
                checked = checkedOf(behavior),
                blocked = blockedOf(behavior),
                onCheckedChange = { onCheckedChange(behavior, it) },
            )
            if (index != behaviors.lastIndex) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Ink.copy(alpha = 0.12f)),
                )
            }
        }
    }
}

@Composable
fun BehaviorRow(
    behavior: BehaviorUi,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    blocked: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .neoBox(
                    backgroundColor = behavior.iconBackground,
                    borderWidth = 1.5.dp,
                    cornerRadius = 9.dp,
                    shadowOffsetY = 2.dp,
                )
                .alpha(if (blocked) 0.5f else 1f),
            contentAlignment = Alignment.Center,
        ) {
            if (behavior.icon != null) {
                Image(
                    painter = painterResource(behavior.icon),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    contentScale = ContentScale.Fit,
                )
            } else {
                Text(text = behavior.emoji, fontSize = 15.sp)
            }
        }

        Spacer(Modifier.size(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(behavior.title),
                color = if (blocked) Ink.copy(alpha = 0.5f) else Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(
                    if (blocked) R.string.status_needs_notif_access else behavior.description,
                ),
                color = if (blocked) BadgePink else Ink.copy(alpha = 0.55f),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        NeoSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            width = 44.dp,
            height = 26.dp,
        )
    }
}
