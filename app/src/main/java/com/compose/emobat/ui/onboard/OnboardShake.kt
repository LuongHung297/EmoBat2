package com.compose.emobat.ui.onboard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import kotlin.math.PI
import kotlin.math.sin

/** Biên độ lắc lớn nhất, tính bằng px. */
private const val Amplitude = 14f

/** Mỗi hàng phía dưới bắt đầu trễ hơn hàng trên bằng này (theo tiến độ 0..1). */
private const val Stagger = 0.07f

/** Số lần đảo chiều trong 1 lượt lắc. */
private const val Waves = 3

private const val DurationMs = 460

/**
 * Chạy 1 lượt lắc. [Animatable] ở đây giữ *tiến độ* 0..1 chứ không giữ độ lệch, để mỗi hàng
 * tự suy ra độ lệch của mình từ cùng một mốc thời gian.
 */
suspend fun Animatable<Float, *>.runShake() {
    snapTo(0f)
    animateTo(1f, tween(durationMillis = DurationMs, easing = LinearEasing))
}

/**
 * Độ lệch ngang của hàng thứ [index] tại [progress].
 *
 * Các hàng lệch pha nhau: hàng dưới vào nhịp muộn hơn hàng trên nên cả khối uốn như sóng,
 * không phải cả mảng cứng trượt qua trượt lại. Biên độ tắt dần về 0 để không cần animation
 * riêng cho lúc dừng.
 */
fun shakeOffset(progress: Float, index: Int): Float {
    if (progress <= 0f || progress >= 1f) return 0f
    val local = ((progress - index * Stagger) / (1f - index * Stagger)).coerceIn(0f, 1f)
    if (local <= 0f || local >= 1f) return 0f
    return sin(local * PI * Waves).toFloat() * Amplitude * (1f - local)
}
