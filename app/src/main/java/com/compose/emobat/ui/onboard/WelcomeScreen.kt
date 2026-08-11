package com.compose.emobat.ui.onboard

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.compose.emobat.R
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.NavPurple

/** Tỉ lệ gốc của `banner_wellcome` (824x520) — khai ra để ảnh không bị méo hay cắt. */
private const val BannerAspect = 824f / 520f

private val ScreenPadding = 28.dp

/**
 * Trang đầu của onboard.
 *
 * Không có nút back: splash đã bị pop khỏi back stack nên bấm back là thoát app, và
 * [BackHandler] ở đây chặn luôn cho chắc — quay lại splash thì lại chạy thanh loading
 * một lần nữa, vô nghĩa.
 */
@Composable
fun WelcomeScreen(
    modifier: Modifier = Modifier,
    onNext: () -> Unit = {},
) {
    BackHandler(enabled = true) { /* chặn back, không có màn nào phía sau để về */ }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White).statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Banner chạm mép trên, kể cả sau status bar — art có vùng trong suốt nên không
        // che mất giờ/pin của hệ thống.
        Image(
            painter = painterResource(R.drawable.banner_wellcome),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(BannerAspect),
            contentScale = ContentScale.FillWidth,
        )

        Spacer(Modifier.height(28.dp))
        Text(
            text = stringResource(R.string.onboard_welcome_title),
            color = Ink,
            fontSize = 27.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = ScreenPadding),
        )

        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.onboard_welcome_body),
            color = Ink,
            fontSize = 14.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = ScreenPadding),
        )

        Spacer(Modifier.weight(1f))

        Row(
            modifier = Modifier
                .align(Alignment.End)
                .padding(end = ScreenPadding, bottom = 26.dp)
                .noRippleClick(onNext),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
        ) {
            Text(
                text = stringResource(R.string.onboard_get_started),
                color = NavPurple,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(8.dp))
            Image(
                painter = painterResource(R.drawable.ic_ob_next),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                contentScale = ContentScale.Fit,
            )
        }

        Spacer(Modifier.navigationBarsPadding())
    }
}

