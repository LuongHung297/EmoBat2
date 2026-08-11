package com.compose.emobat.ui.onboard

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.R
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.NavPurple
import com.compose.emobat.ui.theme.ToggleGreen
import com.compose.emobat.ui.theme.TrackGrey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val ScreenPadding = 20.dp

/** 1 lựa chọn: [id] là thứ lưu lại, [label] là thứ hiện lên. */
data class QuestionOption(val id: String, @StringRes val label: Int)

/**
 * Câu hỏi trong onboard. Trả lời để cá nhân hoá về sau, không có đáp án đúng/sai.
 */
enum class OnboardQuestion(
    @StringRes val title: Int,
    @StringRes val subtitle: Int,
    val options: List<QuestionOption>,
) {
    ChargeHabit(
        title = R.string.question_charge_title,
        subtitle = R.string.question_charge_subtitle,
        options = listOf(
            QuestionOption("every_day", R.string.question_charge_every_day),
            QuestionOption("few_times_week", R.string.question_charge_few_times),
            QuestionOption("once_a_day", R.string.question_charge_once_day),
            QuestionOption("overnight", R.string.question_charge_overnight),
            QuestionOption("rarely", R.string.question_charge_rarely),
        ),
    ),
    Interest(
        title = R.string.question_interest_title,
        subtitle = R.string.question_interest_subtitle,
        options = listOf(
            QuestionOption("animations", R.string.question_interest_animations),
            QuestionOption("battery_health", R.string.question_interest_health),
            QuestionOption("widgets", R.string.question_interest_widgets),
            QuestionOption("sounds", R.string.question_interest_sounds),
            QuestionOption("all", R.string.question_interest_all),
        ),
    ),
}

/** 1 trang trong pager onboard: hỏi 1 câu, hoặc giới thiệu 1 tính năng. */
sealed interface OnboardPage {

    data class Ask(val question: OnboardQuestion) : OnboardPage

    data class Info(
        @DrawableRes val image: Int,
        @StringRes val title: Int,
        @StringRes val body: Int,
    ) : OnboardPage

    /** Trang quảng cáo native chiếm cả màn. Không có nội dung của app, chỉ có nút đi tiếp. */
    data object AdNativeFull : OnboardPage
}

/**
 * Thứ tự các trang. Hỏi trước rồi mới giới thiệu: trả lời xong người dùng đã "đầu tư" chút
 * công, phần giới thiệu sau đó dễ được đọc hơn.
 *
 * Thêm trang = thêm 1 phần tử ở đây; dãy chấm và số trang tự khớp theo.
 */
fun onboardPages(withAd: Boolean = true): List<OnboardPage> = buildList {
    OnboardQuestion.entries.forEach { add(OnboardPage.Ask(it)) }
    // Quảng cáo nằm giữa chứ không đứng cuối: trang này không có nút, đi tiếp bằng cách
    // vuốt — mà vuốt ở trang cuối thì không còn chỗ nào để tới. Tắt native thì bỏ hẳn
    // trang, đừng để lại 1 trang trắng.
    if (withAd) add(OnboardPage.AdNativeFull)
    add(OnboardPage.Info(R.drawable.ob_1, R.string.onboard_pop_title, R.string.onboard_pop_body))
    add(
        OnboardPage.Info(
            image = R.drawable.ob_2,
            title = R.string.onboard_react_title,
            body = R.string.onboard_react_body,
        ),
    )
    add(OnboardPage.Info(R.drawable.ob_3, R.string.onboard_diy_title, R.string.onboard_diy_body))
}

/**
 * Pager onboard: các trang câu hỏi rồi tới các trang giới thiệu.
 *
 * Trang câu hỏi không chọn sẵn đáp án nào — chọn sẵn thì người dùng bấm thẳng nút và câu
 * trả lời thu được chỉ là giá trị mặc định. Chưa chọn thì nút mờ, bấm vào lắc danh sách,
 * giống màn ngôn ngữ. Trang giới thiệu thì đi tiếp được ngay.
 *
 * @param onFinished map câu hỏi -> id đáp án, đủ dùng cho phần cá nhân hoá sau này.
 */
@Composable
fun OnboardPagerScreen(
    modifier: Modifier = Modifier,
    pages: List<OnboardPage> = onboardPages(),
    /** Kiểu nút của từng trang, do Remote Config `show_btn_continue_ob{n}` quyết. */
    showContinue: (Int) -> Boolean = { true },
    /**
     * Native nằm dưới nút, vẽ theo số trang. Truyền vào chứ không gọi thẳng SDK ở đây để
     * `@Preview` của file này còn render được; mặc định không vẽ gì.
     */
    nativeAd: @Composable (page: Int) -> Unit = {},
    onFinished: (Map<OnboardQuestion, String>) -> Unit = {},
) {
    BackHandler(enabled = true) { /* onboard đi 1 chiều */ }

    val state = rememberPagerState { pages.size }
    val answers = remember { mutableStateMapOf<OnboardQuestion, String>() }
    val scope = rememberCoroutineScope()
    val shake = remember { Animatable(0f) }

    val page = state.currentPage
    // Trang giới thiệu không có gì để trả lời nên luôn đi tiếp được.
    val ready = when (val current = pages[page]) {
        is OnboardPage.Ask -> answers[current.question] != null
        is OnboardPage.Info, OnboardPage.AdNativeFull -> true
    }

    fun advance() {
        if (!ready) {
            scope.launch { shake.runShake() }
            return
        }
        if (page == pages.lastIndex) {
            onFinished(answers.toMap())
        } else {
            scope.launch { state.animateScrollToPage(page + 1) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding(),
    ) {
        HorizontalPager(
            state = state,
            modifier = Modifier.weight(1f),
            // Vuốt được, nhưng chỉ khi trang hiện tại đã xong — không thì lướt một phát qua
            // hết và bộ câu trả lời rỗng.
            userScrollEnabled = ready,
        ) { index ->
            when (val item = pages[index]) {
                is OnboardPage.Ask -> QuestionPage(
                    question = item.question,
                    selectedId = answers[item.question],
                    shakeProgress = shake.value,
                    onPick = { answers[item.question] = it },
                )

                is OnboardPage.Info -> InfoPage(page = item)

                // Chỉ dựng quảng cáo cho trang đang xem: pager giữ sẵn trang kề bên, dựng
                // luôn thì tốn 1 lượt nạp cho thứ chưa ai nhìn thấy.
                OnboardPage.AdNativeFull -> if (index == page) OnboardAdPage()
            }
        }

        // Trang quảng cáo không có nút của app: đặt nút ngay dưới quảng cáo là mời bấm nhầm.
        if (pages[page] is OnboardPage.AdNativeFull) {
            SwipeHint()
        } else if (showContinue(page)) {
            OnboardCta(showContinue = true, enabled = ready, onClick = ::advance)
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = ScreenPadding, end = ScreenPadding, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PageDots(count = pages.size, selected = page)
                Spacer(Modifier.weight(1f))
                OnboardCta(
                    showContinue = false,
                    enabled = ready,
                    onClick = ::advance,
                    // OnboardCta tự chừa lề phải cho kiểu mũi tên, ở đây Row đã chừa rồi.
                    modifier = Modifier.offset(x = 24.dp),
                )
            }
        }

        // Trang quảng cáo toàn màn thì thôi, 2 quảng cáo chồng nhau trên 1 trang là quá đà.
        if (pages[page] !is OnboardPage.AdNativeFull) {
            Spacer(Modifier.height(12.dp))
            nativeAd(page)
        }

        Spacer(Modifier.height(20.dp))
        Spacer(Modifier.navigationBarsPadding())
    }
}

/**
 * Gợi ý vuốt, thay chỗ nút ở trang quảng cáo.
 *
 * Mũi tên 2 chiều vì trang này vuốt được cả 2; chữ để mờ cho khỏi tranh chỗ với nút bấm
 * của chính quảng cáo ngay phía trên.
 */
@Composable
private fun SwipeHint(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth().background(Color.White)
            .padding(horizontal = ScreenPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.onboard_swipe_hint),
            color = Ink.copy(alpha = 0.55f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** Trang giới thiệu: ảnh trên, tiêu đề + mô tả canh trái ở dưới. */
@Composable
private fun InfoPage(page: OnboardPage.Info) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = ScreenPadding),
    ) {
        Spacer(Modifier.height(8.dp))
        // Ảnh 3 trang không cùng tỉ lệ nên để nó tự cao theo bề ngang, đừng ép aspect.
        Image(
            painter = painterResource(page.image),
            contentDescription = null,
            modifier = Modifier.fillMaxWidth(),
            contentScale = ContentScale.FillWidth,
        )

        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(page.title),
            color = Ink,
            fontSize = 30.sp,
            lineHeight = 27.sp,
            fontWeight = FontWeight.Black,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(page.body),
            color = Ink,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun QuestionPage(
    question: OnboardQuestion,
    selectedId: String?,
    shakeProgress: Float,
    onPick: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = ScreenPadding),
    ) {
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(question.title),
            color = Ink,
            fontSize = 26.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Black,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(question.subtitle),
            color = Ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )

        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            question.options.forEachIndexed { index, option ->
                OptionRow(
                    label = stringResource(option.label),
                    selected = option.id == selectedId,
                    onClick = { onPick(option.id) },
                    // Lệch pha theo thứ tự hàng -> cả khối uốn như sóng.
                    modifier = Modifier.offset {
                        IntOffset(shakeOffset(shakeProgress, index).roundToInt(), 0)
                    },
                )
            }
        }
    }
}

/** Hàng đáp án: chữ bên trái, nút tròn bên phải. Đang chọn thì viền xanh. */
@Composable
private fun OptionRow(
    label: String,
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
                cornerRadius = 12.dp,
                shadowOffsetY = 4.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
            )
            .noRippleClick(onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = Ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        Image(
            painter = painterResource(
                if (selected) R.drawable.ic_ques_check else R.drawable.ic_ques_uncheck,
            ),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            contentScale = ContentScale.Fit,
        )
    }
}

/** Chấm trang: trang đang xem kéo dài thành gạch, dễ thấy hơn là chỉ đổi màu. */
@Composable
private fun PageDots(count: Int, selected: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { index ->
            val active = index == selected
            val width by animateDpAsState(if (active) 18.dp else 7.dp, label = "dot")
            Box(
                modifier = Modifier
                    .padding(end = 5.dp)
                    .size(width = width, height = 7.dp)
                    .background(if (active) NavPurple else TrackGrey, CircleShape),
            )
        }
    }
}

