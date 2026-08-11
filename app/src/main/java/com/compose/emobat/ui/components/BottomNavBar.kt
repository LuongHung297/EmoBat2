package com.compose.emobat.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.R
import com.compose.emobat.ui.ads.BottomNavNativeAd
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.NavPillCream

/** Tab ở bottom bar. */
data class NavItemUi(
    val id: String,
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
)

val appNavItems = listOf(
    NavItemUi("home", R.drawable.ic_nav_home, R.string.nav_home),
    NavItemUi("statusbar", R.drawable.ic_nav_icon, R.string.nav_status),
    NavItemUi("battery", R.drawable.ic_nav_bat, R.string.nav_battery),
    NavItemUi("profile", R.drawable.ic_nav_profile, R.string.nav_profile),
)

@Composable
fun BottomNavBar(
    items: List<NavItemUi>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val selected = item.id == selectedId
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .weight(1f)
                        .then(
                            if (selected) {
                                Modifier.neoBox(
                                    backgroundColor = NavPillCream,
                                    borderWidth = 1.5.dp,
                                    cornerRadius = 4.dp,
                                    shadowOffsetY = 3.dp,
                                )
                            } else {
                                Modifier
                            },
                        )
                        .noRippleClick { onSelect(item.id) },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(item.icon),
                        contentDescription = stringResource(item.label),
                        colorFilter = ColorFilter.tint(if (selected) Ink else Color.White),
                    )
                }
            }
        }

        // Quảng cáo nằm dưới hàng tab, vẫn trong composable này: 4 màn dùng chung nên không
        // màn nào phải nhớ tự chèn.
        BottomNavNativeAd(modifier = Modifier.padding(top = 10.dp))
    }
}
