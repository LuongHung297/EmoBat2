package com.compose.emobat.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.compose.emobat.R

/**
 * Font mặc định toàn app — 5 file static, mỗi file 1 độ đậm thật.
 *
 * Nặng nhất là Bold 700, nên `FontWeight.Black` (900) sẽ rơi về Bold; muốn đậm hơn
 * phải bổ sung file weight 800/900 vào đây.
 */
val SpaceGrotesk = FontFamily(
    Font(R.font.sg_light, FontWeight.Light),
    Font(R.font.sg_regular, FontWeight.Normal),
    Font(R.font.sg_medium, FontWeight.Medium),
    Font(R.font.sg_semibold, FontWeight.SemiBold),
    Font(R.font.sg_bold, FontWeight.Bold),
)

/** Gắn 1 font family cho toàn bộ text style của Material 3. */
private fun Typography.withFontFamily(family: FontFamily) = Typography(
    displayLarge = displayLarge.copy(fontFamily = family),
    displayMedium = displayMedium.copy(fontFamily = family),
    displaySmall = displaySmall.copy(fontFamily = family),
    headlineLarge = headlineLarge.copy(fontFamily = family),
    headlineMedium = headlineMedium.copy(fontFamily = family),
    headlineSmall = headlineSmall.copy(fontFamily = family),
    titleLarge = titleLarge.copy(fontFamily = family),
    titleMedium = titleMedium.copy(fontFamily = family),
    titleSmall = titleSmall.copy(fontFamily = family),
    bodyLarge = bodyLarge.copy(fontFamily = family),
    bodyMedium = bodyMedium.copy(fontFamily = family),
    bodySmall = bodySmall.copy(fontFamily = family),
    labelLarge = labelLarge.copy(fontFamily = family),
    labelMedium = labelMedium.copy(fontFamily = family),
    labelSmall = labelSmall.copy(fontFamily = family),
)

val Typography = Typography().withFontFamily(SpaceGrotesk)
