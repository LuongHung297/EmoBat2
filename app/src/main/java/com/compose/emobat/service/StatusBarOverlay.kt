package com.compose.emobat.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.Typeface
import android.view.View
import com.compose.emobat.Helper.systemStatusBarHeightPx
import com.compose.emobat.data.StatusBarConfig
import com.compose.emobat.data.TrollPack
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

/**
 * Thanh status bar do app vẽ, nằm đè lên thanh của hệ thống, cao đúng bằng thanh gốc.
 *
 * Cửa sổ chứa nó là TYPE_ACCESSIBILITY_OVERLAY (xem [StatusBarAccessibilityService]) nên
 * nằm trên lớp status bar hệ thống và che hẳn đồng hồ/wifi/pin của máy — vì vậy view này
 * phải tự vẽ đủ cụm đó.
 *
 * Vẽ bằng Canvas chứ không dựng ComposeView: WindowManager không nhận ComposeView khi
 * chưa có lifecycle owner. Bố cục phải khớp với `ui/statusbar/StatusBarBar` — đó là ô
 * preview người dùng nhìn thấy lúc chỉnh.
 *
 * Ảnh nền do service nạp và đẩy vào qua [setBackgroundParts]: decode ảnh là việc của
 * I/O thread, view chỉ vẽ.
 */
class StatusBarOverlay(context: Context) : View(context) {

    private val density = context.resources.displayMetrics.density

    /** Nền + cụm icon chỉ sống trong dải này; phần view cao hơn là chỗ cho emoji thò ra. */
    private val barHeightPx = context.systemStatusBarHeightPx().toFloat()

    private var config = StatusBarConfig()
    private var percent = 0
    private var art: Bitmap? = null
    private var emojiFrames: List<Bitmap> = emptyList()
    private var pinFrames: List<Bitmap> = emptyList()
    private var notificationIcons: List<Drawable> = emptyList()
    private var notificationsTruncated = false
    private var gradient: LinearGradient? = null
    private var clockFormat = formatFor(use24h = true)

    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val imagePaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val arcBox = RectF()
    private val srcRect = Rect()
    private val dstRect = RectF()

    /** Đổi cấu hình / mức pin rồi vẽ lại. Gọi trên main thread. */
    fun bind(config: StatusBarConfig, percent: Int) {
        if (config.backgroundColor != this.config.backgroundColor) gradient = null
        if (config.use24hClock != this.config.use24hClock) {
            clockFormat = formatFor(config.use24hClock)
        }
        this.config = config
        this.percent = percent
        invalidate()
    }

    /** Ảnh nền đã decode. null = vẽ gradient từ màu đơn sắc. */
    fun setBackgroundImage(art: Bitmap?) {
        this.art = art
        invalidate()
    }

    /**
     * 5 khung mặt nhân vật và 5 khung icon pin, đánh số theo mức pin từ cạn tới đầy.
     * Rỗng = pack đó không chọn / thiếu file.
     */
    fun setPackFrames(emoji: List<Bitmap>, pin: List<Bitmap>) {
        this.emojiFrames = emoji
        this.pinFrames = pin
        invalidate()
    }

    /**
     * Icon thông báo của app khác, đã nạp sẵn Drawable. Xếp cạnh đồng hồ.
     *
     * @param truncated còn thông báo nữa mà [icons] đã bị cắt ở nguồn — vẫn vẽ dấu tràn
     *   dù danh sách này lọt hết vào thanh.
     */
    fun setNotificationIcons(icons: List<Drawable>, truncated: Boolean) {
        this.notificationIcons = icons
        this.notificationsTruncated = truncated
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        gradient = null
    }


    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        if (w <= 0f || barHeightPx <= 0f) return

        drawBackground(canvas, w, barHeightPx)

        val start = config.marginStartDp * density
        val end = w - config.marginEndDp * density
        if (end <= start) return

        val centerY = barHeightPx / 2f
        textPaint.color = config.iconColor

        // Dựng ngược từ mép phải: mặt nhân vật ngoài cùng, đúng chỗ icon pin cũ.
        var right = end

        val emojiPx = config.emojiSizeDp * density
        val pinPx = config.pinSizeDp * density
        val face = emojiFrames.frameFor(percent)
        val pin = pinFrames.frameFor(percent)

        textPaint.color = config.iconColor

        if (config.showPercent) {
            textPaint.textSize = PERCENT_SP * density
            val label = "$percent%"
            right -= textPaint.measureText(label)
            canvas.drawText(label, right, baseline(textPaint, centerY), textPaint)
            right -= GAP_DP * density
        }

        val pinLeft = right - pinPx
        if (pin != null) drawFrame(canvas, pin, pinLeft, centerY, pinPx)

        // Mặt tràn sang trái nửa bề rộng so với mép trái icon pin; wifi phải lùi thêm
        // đúng chừng ấy mới không bị đè.
        right = pinLeft - (if (face != null) emojiPx / 2f else 0f) - GAP_DP * density

        val wifiSize = WIFI_DP * density
        right -= wifiSize
        drawWifi(canvas, right, centerY, wifiSize)

        textPaint.textSize = CLOCK_SP * density
        val clock = clockFormat.format(Date())
        canvas.drawText(clock, start, baseline(textPaint, centerY), textPaint)

        // Icon thông báo nối tiếp đồng hồ, dừng lại trước cụm bên phải để khỏi chồng.
        if (config.showNotificationIcons) {
            drawNotificationIcons(
                canvas = canvas,
                left = start + textPaint.measureText(clock) + GAP_DP * density,
                limit = right,
                centerY = centerY,
            )
        }

        // Vẽ cuối cùng để nằm trên icon pin.
        if (face != null) drawFrame(canvas, face, pinLeft - emojiPx / 2f, centerY, emojiPx)
    }

    /** Vẽ 1 khung vuông, canh giữa theo chiều dọc của dải. */
    private fun drawFrame(canvas: Canvas, frame: Bitmap, left: Float, centerY: Float, size: Float) {
        dstRect.set(left, centerY - size / 2f, left + size, centerY + size / 2f)
        srcRect.set(0, 0, frame.width, frame.height)
        canvas.drawBitmap(frame, srcRect, dstRect, imagePaint)
    }

    /** Khung ứng với mức pin; rỗng thì không vẽ gì. */
    private fun List<Bitmap>.frameFor(percent: Int): Bitmap? =
        getOrNull(TrollPack.frameIndex(percent))

    private fun drawBackground(canvas: Canvas, w: Float, h: Float) {
        art?.let { bitmap ->
            dstRect.set(0f, 0f, w, h)
            drawCropped(canvas, bitmap, dstRect)
            return
        }

        val colors = config.gradientColors()
        val shader = gradient ?: LinearGradient(
            0f,
            0f,
            w,
            h,
            colors.first(),
            colors.last(),
            Shader.TileMode.CLAMP,
        ).also { gradient = it }
        backgroundPaint.shader = shader
        canvas.drawRect(0f, 0f, w, h, backgroundPaint)
    }

    /** center-crop: thanh rất dẹt nên fit sẽ để lộ 2 dải trống ở hai đầu. */
    private fun drawCropped(canvas: Canvas, bitmap: Bitmap, dst: RectF) {
        if (bitmap.width <= 0 || bitmap.height <= 0) return
        val scale = max(dst.width() / bitmap.width, dst.height() / bitmap.height)
        val srcWidth = (dst.width() / scale).toInt().coerceIn(1, bitmap.width)
        val srcHeight = (dst.height() / scale).toInt().coerceIn(1, bitmap.height)
        val left = (bitmap.width - srcWidth) / 2
        val top = (bitmap.height - srcHeight) / 2
        srcRect.set(left, top, left + srcWidth, top + srcHeight)
        canvas.drawBitmap(bitmap, srcRect, dst, imagePaint)
    }

    /**
     * Icon thông báo, cắt bớt khi chạm [limit] (mép trái cụm wifi) và thay bằng dấu "…"
     * để người dùng biết còn thông báo chưa hiện — không cắt câm như trước.
     */
    private fun drawNotificationIcons(canvas: Canvas, left: Float, limit: Float, centerY: Float) {
        if (notificationIcons.isEmpty()) return

        val size = NOTIFICATION_DP * density
        val gap = NOTIFICATION_GAP_DP * density
        val step = size + gap
        val room = limit - left
        if (room < size) return

        textPaint.textSize = NOTIFICATION_DP * density
        val markWidth = textPaint.measureText(OVERFLOW_MARK)

        // Số icon lọt được nếu không phải chừa chỗ cho dấu tràn.
        val fits = ((room + gap) / step).toInt()
        val overflow = notificationsTruncated || fits < notificationIcons.size
        val shown = when {
            !overflow -> notificationIcons.size
            // Chừa chỗ cho "…": bớt đi bề rộng của nó rồi đếm lại.
            else -> ((room - markWidth + gap) / step).toInt()
                .coerceIn(0, notificationIcons.size)
        }

        var x = left
        notificationIcons.take(shown).forEach { icon ->
            icon.setTint(config.iconColor)
            icon.setBounds(
                x.toInt(),
                (centerY - size / 2f).toInt(),
                (x + size).toInt(),
                (centerY + size / 2f).toInt(),
            )
            icon.draw(canvas)
            x += step
        }

        if (overflow && x + markWidth <= limit) {
            canvas.drawText(OVERFLOW_MARK, x, baseline(textPaint, centerY), textPaint)
        }
    }

    /** Sóng wifi: 3 cung + chấm, vẽ tay để đổi màu theo config mà không cần bộ asset riêng. */
    private fun drawWifi(canvas: Canvas, left: Float, centerY: Float, size: Float) {
        strokePaint.color = config.iconColor
        strokePaint.strokeWidth = size * 0.12f

        val cx = left + size / 2f
        val bottom = centerY + size * 0.36f

        repeat(3) { index ->
            val radius = size * (0.22f + index * 0.19f)
            arcBox.set(cx - radius, bottom - radius, cx + radius, bottom + radius)
            canvas.drawArc(arcBox, 215f, 110f, false, strokePaint)
        }
        canvas.drawCircle(cx, bottom, strokePaint.strokeWidth * 0.7f, strokePaint)
    }

    private fun baseline(paint: Paint, centerY: Float): Float =
        centerY - (paint.descent() + paint.ascent()) / 2f

    private fun formatFor(use24h: Boolean) =
        SimpleDateFormat(if (use24h) "H:mm" else "h:mm a", Locale.getDefault())

    private companion object {
        const val CLOCK_SP = 13f
        const val PERCENT_SP = 12f
        const val WIFI_DP = 15f
        const val GAP_DP = 6f
        const val NOTIFICATION_DP = 14f
        const val NOTIFICATION_GAP_DP = 4f

        /** Dấu báo còn thông báo chưa vẽ hết. */
        const val OVERFLOW_MARK = "…"
    }
}
