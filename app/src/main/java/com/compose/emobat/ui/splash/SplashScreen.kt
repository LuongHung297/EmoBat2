package com.compose.emobat.ui.splash

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.R
import com.compose.emobat.firebase.firebaseRequest
import com.compose.emobat.ui.theme.AccentGreen
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.ScreenCream
import com.compose.emobat.ui.theme.TrackGrey
import com.compose.photoeditor.firebase.RemoteConfigs
import com.gsx.googleadcompose.GoogleAds.AdmOpenResume
import com.gsx.googleadcompose.GoogleAds.nativead.AdmNativeSequenceState
import com.gsx.googleadcompose.GoogleConsent.AdmUMP
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/** Thời gian giữ màn splash trước khi đi tiếp. Đủ để thanh chạy hết 1 lượt. */
private const val SplashMillis = 1400

/**
 * Màn mở app: nền `bg_splash` + logo + thanh chạy.
 *
 * Chỉ là chỗ dừng có kiểm soát, không làm việc nặng — nơi quyết định đi đâu là
 * [SplashRoute].
 */
@Composable
fun SplashScreen(
    modifier: Modifier = Modifier,
    onFinished: () -> Unit = {},
) {
    // Bắt đầu ở 0 rồi mới đổi sang 1 sau frame đầu: đặt thẳng 1 thì animateFloatAsState
    // không có gì để chạy, thanh sẽ đầy ngay.
    var started by remember { mutableStateOf(false) }
    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = SplashMillis, easing = LinearEasing),
        label = "splash",
    )
    val ump = AdmUMP()
    var configDone by remember { mutableStateOf(false) }
    started = true

    LaunchedEffect(Unit) {
        ump.initUMP(
            onAdsInitialized = {
                // Everything here waits for the fetch. Reading a flag before it lands gives the
                // in-app default, which is on — so a console that says "no ads" would still see
                // the loads it asked to prevent.
                firebaseRequest.request {
                    configDone = true

                }
            },
            gatherConsentFinished = {
                // The only callback the SDK always fires. onAdsInitialized runs behind
                // `if (canRequestAds)`, so a user who refuses consent — or a device that is
                // offline when the form is asked for — never reaches it, and hanging the whole
                // splash on it means those users never get into the app at all.
                if (!configDone) {
                    firebaseRequest.request { configDone = true }
                }
            }
        )
    }
    // Hỏi Play xem có bản mới không; xong hết mới cho vào app.
    val updateDone = rememberAppUpdateGate()

    LaunchedEffect(configDone, updateDone) {
        if (!configDone || !updateDone) return@LaunchedEffect
        delay(SplashMillis.toLong().milliseconds)
        onFinished()
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenCream),
    ) {
        // Art vẽ sẵn sticker quanh mép, giữa để trống cho logo — nên crop chứ không fit.
        Image(
            painter = painterResource(R.drawable.bg_splash),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Nhích khối logo lên trên giữa màn: dưới còn thanh chạy, canh giữa tuyệt đối
            // sẽ thành lệch xuống.
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .neoBox(cornerRadius = 26.dp, shadowOffsetY = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_laucher),
                    contentDescription = null,
                    modifier = Modifier,
                    contentScale = ContentScale.Crop,
                )
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.splash_title),
                color = Ink,
                fontSize = 34.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.splash_tagline),
                color = Ink.copy(alpha = 0.7f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.weight(1.25f))
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 60.dp, end = 60.dp, bottom = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LoadingBar(progress = progress)
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.splash_loading),
                color = Ink.copy(alpha = 0.5f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** Thanh chạy kiểu neo: khung viền đen, ruột xanh chạy theo [progress] 0..1. */
@Composable
private fun LoadingBar(progress: Float, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
            .neoBox(
                backgroundColor = TrackGrey,
                borderWidth = 2.dp,
                cornerRadius = 7.dp,
                // Thanh mảnh: bóng dày bằng nút bấm sẽ nặng hơn cả thanh.
                shadowOffsetY = 2.dp,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(AccentGreen),
        )
    }
}
