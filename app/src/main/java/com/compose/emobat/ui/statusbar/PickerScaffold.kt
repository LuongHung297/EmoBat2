package com.compose.emobat.ui.statusbar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.ui.components.BackIcon
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.ScreenCream

internal val PickerPadding = 16.dp
internal val PickerGridGap = 10.dp

/**
 * Khung chung của 3 màn picker mở từ "See More" (nền, emoji, icon pin).
 *
 * @param header phần dính trên đầu danh sách, vd hàng tab category
 */
@Composable
internal fun PickerScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    content: LazyListScope.() -> Unit,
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
                .padding(horizontal = PickerPadding, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .neoBox(
                        backgroundColor = Color.White,
                        borderWidth = 1.5.dp,
                        cornerRadius = 10.dp,
                        shadowOffsetY = 3.dp,
                    )
                    .noRippleClick(onBack),
                contentAlignment = Alignment.Center,
            ) {
                BackIcon(tint = Ink)
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = title,
                color = Ink,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
            )
        }

        header?.invoke()

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp),
            content = content,
        )

        Spacer(Modifier.navigationBarsPadding())
    }
}

/** Chia list thành các hàng [columns] ô, hàng cuối lẻ thì chèn Spacer cho cân lưới. */
internal fun <T> LazyListScope.gridRows(
    cells: List<T>,
    columns: Int,
    cell: @Composable (T, Modifier) -> Unit,
) {
    items(cells.chunked(columns)) { row ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PickerPadding, vertical = PickerGridGap / 2),
            horizontalArrangement = Arrangement.spacedBy(PickerGridGap),
        ) {
            row.forEach { item -> cell(item, Modifier.weight(1f)) }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}
