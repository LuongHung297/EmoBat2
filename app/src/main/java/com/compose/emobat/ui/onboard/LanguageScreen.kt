package com.compose.emobat.ui.onboard

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.R
import com.compose.emobat.data.AppLanguage
import com.compose.emobat.data.AppLanguages
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.ToggleGreen
import com.compose.emobat.ui.theme.TrackGrey
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val ScreenPadding = 20.dp
private val RowGap = 12.dp

/**
 * Chọn ngôn ngữ, ngay sau màn welcome.
 *
 * Danh sách lấy từ `locales_config.xml` nên thêm ngôn ngữ chỉ cần sửa file đó. Ngôn ngữ
 * chỉ được áp khi bấm "Get Started" — bấm thử từng dòng mà áp ngay thì mỗi lần bấm là
 * activity dựng lại, màn nhấp nháy.
 *
 * Không tích sẵn dòng nào: tích sẵn thì người dùng bấm thẳng "Get Started" và không nhận ra
 * mình vừa chọn gì. Chưa chọn thì nút mờ đi, bấm vào chỉ lắc danh sách cho biết còn thiếu.
 */
@Composable
fun LanguageScreen(
    modifier: Modifier = Modifier,
    /** Kiểu nút đi tiếp: màn ngôn ngữ là ob0, xem `show_btn_continue_ob0`. */
    showContinue: Boolean = true,
    /**
     * Native dưới nút. Truyền vào chứ không gọi thẳng SDK ở đây để `@Preview` của file này
     * còn render được; mặc định không vẽ gì.
     */
    nativeAd: @Composable () -> Unit = {},
    onNext: (AppLanguage) -> Unit = {},
) {
    BackHandler(enabled = true) { /* onboard đi 1 chiều, không có màn nào phía sau */ }

    val context = LocalContext.current
    val languages = remember(context) { AppLanguages.systemFirst(AppLanguages.load(context)) }
    var selectedTag by rememberSaveable { mutableStateOf("") }
    val selected = languages.firstOrNull { it.tag == selectedTag }

    val scope = rememberCoroutineScope()
    val shake = remember { Animatable(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding(),
    ) {
        Text(
            text = stringResource(R.string.language_title),
            color = Ink,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(start = ScreenPadding, end = ScreenPadding, top = 20.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.language_subtitle),
            color = Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = ScreenPadding),
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = ScreenPadding,
                end = ScreenPadding,
                top = 16.dp,
                bottom = 8.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(RowGap),
        ) {
            itemsIndexed(languages, key = { _, item -> item.tag }) { index, language ->
                LanguageRow(
                    language = language,
                    selected = language.tag == selectedTag,
                    onClick = { selectedTag = language.tag },
                    // Lệch pha theo thứ tự hàng -> cả danh sách uốn như sóng, không phải
                    // một mảng cứng trượt qua trượt lại.
                    modifier = Modifier.offset {
                        IntOffset(shakeOffset(shake.value, index).roundToInt(), 0)
                    },
                )
            }
        }

        // Chưa chọn thì nút mờ nhưng vẫn bấm được — bấm vào là lắc danh sách.
        OnboardCta(
            showContinue = showContinue,
            enabled = selected != null,
            onClick = {
                if (selected != null) onNext(selected) else scope.launch { shake.runShake() }
            },
            modifier = Modifier
                .align(if (showContinue) Alignment.CenterHorizontally else Alignment.End)
                .padding(top = 6.dp, bottom = 20.dp),
        )

        Spacer(Modifier.height(12.dp))
        nativeAd()

        Spacer(Modifier.navigationBarsPadding())
    }
}

/** Hàng chọn: cờ tròn, tên ngôn ngữ, nút tích bên phải. Dòng đang chọn viền xanh. */
@Composable
private fun LanguageRow(
    language: AppLanguage,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .neoBox(
                backgroundColor = Color.White,
                borderColor = if (selected) ToggleGreen else Ink,
                borderWidth = if (selected) 2.5.dp else 2.dp,
                cornerRadius = 14.dp,
                shadowOffsetY = 4.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            )
            .noRippleClick(onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Cờ tải từ mạng: 18 lá cờ nhúng vào APK chỉ để hiện 1 lần lúc onboard là phí.
        // Chưa tải xong / không có mạng thì để lại ô tròn xám, hàng không bị nhảy.
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(TrackGrey),
        ) {
            AsyncImage(
                model = language.flagUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }

        Spacer(Modifier.width(14.dp))
        Text(
            text = "${language.label} (${language.code})",
            color = Ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )

        Image(
            painter = painterResource(
                if (selected) R.drawable.ic_check_language else R.drawable.ic_uncheck_language,
            ),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            contentScale = ContentScale.Fit,
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun LanguageScreenPreview() {
    LanguageScreen()
}

