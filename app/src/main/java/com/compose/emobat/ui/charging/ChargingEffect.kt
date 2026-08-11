package com.compose.emobat.ui.charging

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.compose.emobat.data.EffectPlacement
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.compose.emobat.ui.components.AssetMedia
import kotlin.math.sin
import kotlin.random.Random

/** Effect decode ở ~720p là đủ; để nguyên cỡ gốc thì 2 lớp động ăn ~40MB RAM. */
private val EffectAssetMaxSize = 720.dp

/** Chiều cao dải effect ở đáy, tính theo màn. Lottie tự co theo tỉ lệ nên không dùng. */
private const val EffectStripHeightFraction = 0.4f

/**
 * Lớp hiệu ứng vẽ đè lên charging show — **một trong hai**, không chồng cả hai:
 *
 * - [asset] là `.json`/`.lottie`: Lottie — vector nên phóng cỡ nào cũng nét, file nhẹ nhất
 * - [asset] là ảnh (`.webp`): WebP động
 * - còn lại: lớp hạt vẽ bằng code, 4 preset theo [effectId]
 *
 * Kiểm tra file tồn tại chứ không chỉ kiểm tra null: catalog khai sẵn tên file trước khi
 * có art là chuyện thường, khai rồi mà thiếu file thì phải rơi về hạt, không được để trắng.
 *
 * Không dùng GIF lẫn video ở tầng này: GIF chỉ có alpha 1-bit nên viền răng cưa, còn
 * MediaCodec của Android thì bỏ hẳn kênh alpha của VP8/VP9.
 */
@Composable
fun ChargingEffect(
    effectId: String,
    modifier: Modifier = Modifier,
    asset: String? = null,
    placement: EffectPlacement = EffectPlacement.Full,
) {
    val context = LocalContext.current
    val assetExists = remember(asset) { asset != null && context.hasAsset(asset) }

    if (asset == null || !assetExists) {
        // Hạt bay khắp màn (mưa rơi từ trên, bong bóng nổi lên) nên luôn phủ kín,
        // không theo placement.
        ParticleLayer(effectId = effectId, modifier = modifier)
        return
    }

    // Cố ý KHÔNG safeDrawingPadding: hiệu ứng phải tràn qua thanh điều hướng và tai thỏ,
    // thụt vào là hở một vệt nền ở mép.
    Box(modifier = modifier) {
        val slot = Modifier
            .align(placement.alignment())
            .fillMaxWidth()
            // Full mới cần chiếm hết chiều cao; dải ngang để tự co theo tỉ lệ art.
            .then(if (placement == EffectPlacement.Full) Modifier.fillMaxHeight() else Modifier)

        if (isLottieAsset(asset)) {
            LottieEffect(asset = asset, placement = placement, modifier = slot)
        } else {
            AssetMedia(
                path = asset,
                maxSize = EffectAssetMaxSize,
                // WebP không suy được tỉ lệ trước khi decode nên phải chặn chiều cao.
                modifier = if (placement == EffectPlacement.Full) {
                    slot
                } else {
                    slot.fillMaxHeight(EffectStripHeightFraction)
                },
                contentScale = placement.contentScale(),
            )
        }
    }
}

private fun EffectPlacement.alignment(): Alignment = when (this) {
    EffectPlacement.Full, EffectPlacement.Center -> Alignment.Center
    EffectPlacement.Bottom -> Alignment.BottomCenter
    EffectPlacement.Top -> Alignment.TopCenter
}

private fun EffectPlacement.contentScale(): ContentScale = when (this) {
    // Phủ kín thì phải cắt phần thừa, không được để lộ mép.
    EffectPlacement.Full -> ContentScale.Crop
    // Dải ngang: rộng bằng màn, cao theo tỉ lệ gốc.
    EffectPlacement.Bottom, EffectPlacement.Top -> ContentScale.FillWidth
    // Giữa màn: không cắt, lọt trọn trong khung.
    EffectPlacement.Center -> ContentScale.Fit
}

private val LottieExtensions = setOf("json", "lottie")

private fun isLottieAsset(path: String): Boolean =
    path.substringAfterLast('.', "").lowercase() in LottieExtensions

/**
 * Lottie chạy lặp vô hạn.
 *
 * Vector nên không có chuyện mờ khi phóng to — khác hẳn WebP, và đó là lý do nên tải
 * JSON thẳng từ LottieFiles thay vì export ra GIF/WebM rồi convert.
 */
@Composable
private fun LottieEffect(
    asset: String,
    placement: EffectPlacement,
    modifier: Modifier = Modifier,
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.Asset(asset))
    LottieAnimation(
        composition = composition,
        iterations = LottieConstants.IterateForever,
        modifier = modifier,
        alignment = placement.alignment(),
        contentScale = placement.contentScale(),
    )
}

private fun android.content.Context.hasAsset(path: String): Boolean =
    runCatching { assets.open(path).close() }.isSuccess

/**
 * Vị trí hạt đọc trong `graphicsLayer` (pha draw) nên mỗi frame chỉ vẽ lại layer,
 * không recompose — 20 hạt vẫn mượt trên máy yếu.
 */
@Composable
private fun ParticleLayer(
    effectId: String,
    modifier: Modifier = Modifier,
) {
    val spec = EffectSpec.of(effectId) ?: return
    val particles = remember(effectId) {
        List(spec.count) { index -> Particle.create(index, spec) }
    }
    // Đồng hồ chung cho mọi hạt; mỗi hạt tự lệch pha bằng delay riêng.
    val frameMillis by produceState(0L, effectId) {
        while (true) {
            withInfiniteAnimationFrameMillis { value = it }
        }
    }

    BoxWithConstraints(modifier = modifier.clipToBounds()) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        if (widthPx <= 0f || heightPx <= 0f) return@BoxWithConstraints

        particles.forEach { particle ->
            Text(
                text = spec.glyph,
                fontSize = particle.fontSize.sp,
                modifier = Modifier.graphicsLayer {
                    val progress = particle.progressAt(frameMillis)
                    val drift = sin(progress * particle.waves * TWO_PI) * particle.driftFraction
                    translationX = (particle.startX + drift) * widthPx
                    translationY = if (spec.fallsDown) {
                        (progress * 1.15f - 0.15f) * heightPx
                    } else {
                        (1.05f - progress * 1.2f) * heightPx
                    }
                    alpha = particle.alphaAt(progress) * spec.maxAlpha
                    val scale = particle.scaleAt(progress)
                    scaleX = scale
                    scaleY = scale
                },
            )
        }
    }
}

/** Cấu hình 1 loại hiệu ứng. [glyph] là ký tự vẽ ra, khớp emoji trong diy_catalog.json. */
private data class EffectSpec(
    val glyph: String,
    val count: Int,
    val fallsDown: Boolean,
    val minDurationMs: Int,
    val maxDurationMs: Int,
    val minFontSize: Int,
    val maxFontSize: Int,
    val maxDrift: Float,
    val maxAlpha: Float,
    val twinkles: Boolean,
) {
    companion object {
        fun of(effectId: String): EffectSpec? = when (effectId) {
            "sparkle" -> EffectSpec("✨", 16, false, 2200, 4200, 10, 22, 0.05f, 0.95f, true)
            "bubbles" -> EffectSpec("🫧", 14, false, 3200, 6000, 12, 30, 0.10f, 0.8f, false)
            "rain" -> EffectSpec("💧", 22, true, 900, 1800, 9, 18, 0.02f, 0.75f, false)
            "fire" -> EffectSpec("🔥", 14, false, 1300, 2400, 14, 30, 0.06f, 0.9f, false)
            else -> null // "none" và id lạ -> không vẽ gì.
        }
    }
}

private const val TWO_PI = (Math.PI * 2).toFloat()

private class Particle(
    val startX: Float,
    val fontSize: Int,
    val durationMs: Int,
    val delayMs: Int,
    val driftFraction: Float,
    val waves: Float,
    val twinkles: Boolean,
) {
    /** 0f..1f theo vòng đời của riêng hạt này. */
    fun progressAt(frameMillis: Long): Float {
        val shifted = (frameMillis + delayMs) % durationMs
        return shifted / durationMs.toFloat()
    }

    /** Hiện dần lúc vào, mờ dần lúc ra; hạt lấp lánh thì nhấp nháy thêm. */
    fun alphaAt(progress: Float): Float {
        val fade = when {
            progress < FADE -> progress / FADE
            progress > 1f - FADE -> (1f - progress) / FADE
            else -> 1f
        }
        if (!twinkles) return fade
        return fade * (0.55f + 0.45f * sin(progress * 6f * TWO_PI))
    }

    fun scaleAt(progress: Float): Float = 0.75f + 0.35f * sin(progress * Math.PI.toFloat())

    companion object {
        private const val FADE = 0.18f

        /** Seed theo index: mỗi hạt khác nhau nhưng ổn định qua các lần recompose. */
        fun create(index: Int, spec: EffectSpec): Particle {
            val random = Random(index * 7919 + spec.glyph.hashCode())
            return Particle(
                startX = random.nextFloat() * 0.92f,
                fontSize = random.nextInt(spec.minFontSize, spec.maxFontSize + 1),
                durationMs = random.nextInt(spec.minDurationMs, spec.maxDurationMs + 1),
                delayMs = random.nextInt(0, spec.maxDurationMs),
                driftFraction = random.nextFloat() * spec.maxDrift,
                waves = 1f + random.nextFloat() * 2f,
                twinkles = spec.twinkles,
            )
        }
    }
}
