package com.compose.emobat.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.compose.emobat.R
import com.compose.emobat.ui.theme.Ink



@Composable
fun BackIcon(
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    tint: Color? = null,
) {
    Image(
        painter = painterResource(R.drawable.ic_back),
        contentDescription = stringResource(R.string.detail_back),
        modifier = modifier.size(size),
        contentScale = ContentScale.Fit,
        colorFilter = tint?.let { ColorFilter.tint(it, BlendMode.SrcIn) },
    )
}

/** Mũi ">" của các hàng bấm được. Vẽ tay vì asset chevron nhỏ quá, scale lên bị rỗ. */
@Composable
fun ChevronIcon(
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    tint: Color = Ink.copy(alpha = 0.6f),
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = 2.dp.toPx()
        drawLine(
            tint,
            Offset(this.size.width * 0.35f, this.size.height * 0.15f),
            Offset(this.size.width * 0.7f, this.size.height * 0.5f),
            stroke,
            StrokeCap.Round,
        )
        drawLine(
            tint,
            Offset(this.size.width * 0.7f, this.size.height * 0.5f),
            Offset(this.size.width * 0.35f, this.size.height * 0.85f),
            stroke,
            StrokeCap.Round,
        )
    }
}

@Composable
fun SettingsIcon(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    Image(
        painter = painterResource(R.drawable.ici_setting),
        contentDescription = stringResource(R.string.profile_settings),
        modifier = modifier.size(size),
        contentScale = ContentScale.Fit,
    )
}
