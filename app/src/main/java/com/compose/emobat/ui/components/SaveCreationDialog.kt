package com.compose.emobat.ui.components

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.text.HtmlCompat
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.R
import com.compose.emobat.ui.theme.AccentGreen
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.SurfaceCream

/**
 * Sheet "Save your creation" — dùng chung cho nút Save ở DIY Studio và Apply ở màn chi tiết.
 *
 * @param initialName tên gợi ý sẵn trong ô nhập
 * @param onSaveAndApply lưu rồi áp dụng luôn
 * @param onSaveToLibrary chỉ lưu vào thư viện, không apply — show đang chạy giữ nguyên
 */
@Composable
fun SaveCreationDialog(
    onDismiss: () -> Unit,
    onSaveAndApply: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialName: String = stringResource(R.string.save_default_name),
    onSaveToLibrary: (String) -> Unit = {},
    onGoPro: () -> Unit = {},
) {
    var name by rememberSaveable(initialName) { mutableStateOf(initialName) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(5.dp)
                        .background(Ink.copy(alpha = 0.18f), RoundedCornerShape(3.dp)),
                )

                Spacer(Modifier.height(18.dp))
                Text(
                    text = stringResource(R.string.save_title),
                    color = Ink,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Start),
                )

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neoBox(
                            backgroundColor = SurfaceCream,
                            borderWidth = 1.5.dp,
                            cornerRadius = 10.dp,
                            shadowOffsetY = 0.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DialogIcon(R.drawable.ic_edit_pen)
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (name.isEmpty()) {
                            Text(
                                text = stringResource(R.string.save_name_hint),
                                color = Ink.copy(alpha = 0.4f),
                                fontSize = 14.sp,
                            )
                        }
                        BasicTextField(
                            value = name,
                            onValueChange = { name = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Ink, fontSize = 14.sp),
                            cursorBrush = SolidColor(Ink),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                DialogButton(
                    icon = R.drawable.ic_edit_apply,
                    label = stringResource(R.string.save_apply),
                    backgroundColor = AccentGreen,
                    onClick = { onSaveAndApply(name.ifBlank { initialName }) },
                )

                Spacer(Modifier.height(12.dp))
                DialogButton(
                    icon = R.drawable.ic_edit_save,
                    label = stringResource(R.string.save_library),
                    backgroundColor = Color.White,
                    onClick = { onSaveToLibrary(name.ifBlank { initialName }) },
                )
            }
        }
    }
}

/** Nút của dialog: khung neo-brutalism, icon bên trái, chữ đen đậm. */
@Composable
private fun DialogButton(
    @DrawableRes icon: Int,
    label: String,
    backgroundColor: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .neoBox(
                backgroundColor = backgroundColor,
                cornerRadius = 12.dp,
                shadowOffsetY = 4.dp,
            )
            .noRippleClick(onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        DialogIcon(icon)
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            color = Ink,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun DialogIcon(@DrawableRes icon: Int) {
    Image(
        painter = painterResource(icon),
        contentDescription = null,
        modifier = Modifier.size(18.dp),
        contentScale = ContentScale.Fit,
    )
}

/** Ghi chú Pro: chữ chạy liền, "Go Pro" là phần bấm được. */
@Composable
private fun ProNote(onGoPro: () -> Unit) {
    val note = HtmlCompat
        .fromHtml(stringResource(R.string.save_pro_note), HtmlCompat.FROM_HTML_MODE_COMPACT)
        .toString()

    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = note,
            color = Ink.copy(alpha = 0.5f),
            fontSize = 11.sp,
            lineHeight = 16.sp,
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = stringResource(R.string.save_go_pro),
            color = GoProOrange,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            textDecoration = TextDecoration.Underline,
            modifier = Modifier
                .align(Alignment.Bottom)
                .noRippleClick(onGoPro),
        )
    }
}

private val GoProOrange = Color(0xFFE8842A)


