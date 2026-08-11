package com.compose.emobat.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.compose.emobat.data.BatteryStatus
import com.compose.emobat.data.EmojiCatalog
import com.compose.emobat.data.LocalAssets
import com.compose.emobat.data.OverlayPreferences
import com.compose.emobat.data.TrollCatalog
import com.compose.emobat.data.TrollFrame
import com.compose.emobat.data.TrollPack
import com.compose.emobat.ui.charging.captionText
import com.compose.emobat.ui.widgets.WidgetSize
import com.compose.emobat.ui.widgets.WidgetStyle

/**
 * Vẽ nội dung widget ra bitmap rồi nhét vào 1 ImageView duy nhất.
 *
 * RemoteViews không dùng được Compose và chỉ nhận vài loại view, nên làm layout XML riêng
 * cho từng kiểu × từng cỡ sẽ thành cả chục file gần giống nhau. Vẽ bitmap thì 1 layout là đủ,
 * và vòng cung tiến độ vốn cũng phải vẽ tay.
 *
 * Cỡ bitmap phải giữ nhỏ: RemoteViews đi qua Binder, ảnh quá to là bị chặn.
 */
object BatteryWidgetRenderer {

    fun render(
        context: Context,
        style: WidgetStyle,
        size: WidgetSize,
        status: BatteryStatus,
        widthPx: Int,
        heightPx: Int,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(
            widthPx.coerceAtLeast(1),
            heightPx.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888,
        )
        val canvas = Canvas(bitmap)
        val full = RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat())

        // Cỡ to hơn chỉ là cùng một ô kéo giãn ra, không nhân bản thêm ô.
        val wide = size != WidgetSize.Small
        drawTile(canvas, full, style, context, status, wide = wide)
        return bitmap
    }

    /** Mặt dự phòng khi chưa apply show nào — khớp ô xem trước ở màn chọn widget. */
    fun faceFor(percent: Int): String = when {
        percent >= 80 -> "😄"
        percent >= 50 -> "🙂"
        percent >= 20 -> "😟"
        else -> "😵"
    }

    private fun drawTile(
        canvas: Canvas,
        rect: RectF,
        style: WidgetStyle,
        context: Context,
        status: BatteryStatus,
        wide: Boolean,
    ) {
        drawBackground(canvas, rect, style.background())
        if (wide) drawWide(canvas, rect, style, context, status)
        else drawCompact(canvas, rect, style, context, status)
    }

    /** Ô hẹp (Small, mỗi nửa của Pair): chỉ hình + %. */
    private fun drawCompact(
        canvas: Canvas,
        rect: RectF,
        style: WidgetStyle,
        context: Context,
        status: BatteryStatus,
    ) {
        when (style) {
            WidgetStyle.Ring -> drawRing(canvas, rect, status.percent)

            WidgetStyle.ClassicBar -> drawClassicBar(canvas, rect, status.percent)

            WidgetStyle.Capsule -> drawCapsule(canvas, rect, context, status)

            WidgetStyle.HeartLevel -> drawHeart(canvas, rect, status.percent)

            WidgetStyle.LiquidJar -> drawJar(canvas, rect, context, status)

            WidgetStyle.EmojiFace, WidgetStyle.PetLevel -> {
                val artSize = rect.height() * 0.5f
                val label = textPaint(rect.height() * 0.22f, Ink, bold = true)
                val text = "${status.percent}%"
                val gap = rect.width() * 0.04f
                val total = artSize + gap + label.measureText(text)
                var x = rect.left + (rect.width() - total) / 2f

                drawArt(canvas, style, context, status, RectF(x, rect.centerY() - artSize / 2, x + artSize, rect.centerY() + artSize / 2))
                x += artSize + gap
                canvas.drawText(text, x, baselineFor(label, rect.centerY()), label)
            }
        }
    }

    /** Ô rộng (Medium): hình bên trái, % to + dòng trạng thái bên phải. */
    private fun drawWide(
        canvas: Canvas,
        rect: RectF,
        style: WidgetStyle,
        context: Context,
        status: BatteryStatus,
    ) {
        val pad = rect.height() * 0.18f
        val artSize = rect.height() - pad * 2
        val artBox = RectF(rect.left + pad, rect.top + pad, rect.left + pad + artSize, rect.bottom - pad)

        when (style) {
            WidgetStyle.Ring -> drawRing(canvas, artBox, status.percent)
            WidgetStyle.ClassicBar -> drawClassicBar(canvas, artBox, status.percent)
            WidgetStyle.HeartLevel -> drawHeartShape(canvas, artBox, status.percent)
            WidgetStyle.LiquidJar -> drawJarShape(canvas, artBox, context, status)
            else -> drawArt(canvas, style, context, status, artBox)
        }

        val textLeft = artBox.right + pad
        val percentPaint = textPaint(rect.height() * 0.32f, Ink, bold = true)
        val captionPaint = textPaint(rect.height() * 0.16f, InkMuted, bold = false)
        val caption = status.captionText(context)

        val blockHeight = percentPaint.textSize + captionPaint.textSize * 1.4f
        var y = rect.centerY() - blockHeight / 2f + percentPaint.textSize
        canvas.drawText("${status.percent}%", textLeft, y, percentPaint)
        y += captionPaint.textSize * 1.4f
        canvas.drawText(ellipsize(caption, captionPaint, rect.right - pad - textLeft), textLeft, y, captionPaint)
    }

    /**
     * Hình chính của ô.
     *
     * - Emoji Face: lấy đúng emoji của show đang bật, không phải mặt cố định.
     * - Pet Level: lấy icon pin của pack đang chọn theo mức pin, giống hệt thanh status bar.
     */
    private fun drawArt(
        canvas: Canvas,
        style: WidgetStyle,
        context: Context,
        status: BatteryStatus,
        box: RectF,
    ) {
        val prefs = OverlayPreferences.get(context)

        if (style == WidgetStyle.PetLevel) {
            val art = petLevelArt(context, prefs, status, box.width().toInt())
            if (art != null) {
                canvas.drawBitmap(art, Rect(0, 0, art.width, art.height), box, imagePaint)
                return
            }
        }

        if (style != WidgetStyle.PetLevel) {
            val icon = showIcon(context, box.width().toInt())
            if (icon != null) {
                canvas.drawIcon(icon, box.centerX(), box.centerY(), box.width())
                return
            }
        }

        // Thiếu art (pack bị gỡ, catalog hỏng) thì vẫn có hình để vẽ.
        val emoji = when (style) {
            WidgetStyle.PetLevel -> "🔋"
            else -> prefs.activeShow?.emojiChar?.takeIf { it.isNotBlank() }
                ?: faceFor(status.percent)
        }
        val paint = textPaint(box.height() * 0.92f, Ink, bold = false)
        canvas.drawText(
            emoji,
            box.centerX() - paint.measureText(emoji) / 2f,
            baselineFor(paint, box.centerY()),
            paint,
        )
    }

    /**
     * Khung pin của pack đang chọn ở màn Status Bar, ứng với mức pin hiện tại.
     *
     * Decode đồng bộ: widget vẽ ra bitmap rồi mới gửi qua Binder nên không hoãn được sang
     * thread khác. Ảnh 360px và [LocalAssets] có cache nên chỉ lần đầu mới chạm đĩa.
     */
    private fun petLevelArt(
        context: Context,
        prefs: OverlayPreferences,
        status: BatteryStatus,
        targetPx: Int,
    ): Bitmap? {
        val pack = TrollCatalog.find(context, prefs.statusBar.pinPackId)
            ?: TrollCatalog.default(context)
            ?: return null
        // frameIndex đếm từ 0, tên file đếm từ 1.
        val frame = TrollPack.frameIndex(status.percent) + 1
        return LocalAssets.decode(
            context = context,
            dir = TrollCatalog.DIR,
            name = pack.assetOf(TrollFrame.Battery, frame),
            targetPx = targetPx,
        )
    }

    /**
     * Icon của show đang chạy, để widget khớp với thứ hiện lúc cắm sạc.
     * null = show không dùng icon (hoặc file đã bị gỡ) -> chỗ gọi vẽ mặt chữ như cũ.
     */
    private fun showIcon(context: Context, targetPx: Int): Bitmap? {
        val asset = OverlayPreferences.get(context).activeShow?.centerAsset ?: return null
        return LocalAssets.decode(context, EmojiCatalog.DIR, asset, targetPx)
    }

    /** Vẽ [showIcon] vừa trong ô vuông cạnh [size], canh giữa [cx]/[cy]. */
    private fun Canvas.drawIcon(icon: Bitmap, cx: Float, cy: Float, size: Float) {
        val half = size / 2f
        drawBitmap(
            icon,
            Rect(0, 0, icon.width, icon.height),
            RectF(cx - half, cy - half, cx + half, cy + half),
            imagePaint,
        )
    }

    private fun drawRing(canvas: Canvas, rect: RectF, percent: Int) {
        val diameter = minOf(rect.width(), rect.height()) * 0.72f
        val stroke = diameter * 0.13f
        val box = RectF(
            rect.centerX() - diameter / 2 + stroke / 2,
            rect.centerY() - diameter / 2 + stroke / 2,
            rect.centerX() + diameter / 2 - stroke / 2,
            rect.centerY() + diameter / 2 - stroke / 2,
        )

        val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        }
        arc.color = TrackGrey
        canvas.drawArc(box, -90f, 360f, false, arc)
        arc.color = Green
        canvas.drawArc(box, -90f, 360f * (percent / 100f), false, arc)

        val label = textPaint(diameter * 0.26f, Ink, bold = true)
        val text = "$percent%"
        canvas.drawText(
            text,
            rect.centerX() - label.measureText(text) / 2f,
            baselineFor(label, rect.centerY()),
            label,
        )
    }

    private fun drawClassicBar(canvas: Canvas, rect: RectF, percent: Int) {
        val bodyWidth = rect.width() * 0.52f
        val bodyHeight = rect.height() * 0.36f
        val stroke = bodyHeight * 0.14f
        val radius = bodyHeight * 0.22f
        val body = RectF(
            rect.centerX() - bodyWidth / 2 - bodyWidth * 0.06f,
            rect.centerY() - bodyHeight / 2,
            rect.centerX() + bodyWidth / 2 - bodyWidth * 0.06f,
            rect.centerY() + bodyHeight / 2,
        )

        canvas.drawRoundRect(
            body,
            radius,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke
                color = Ink
            },
        )
        // Cực dương bên phải.
        canvas.drawRoundRect(
            RectF(
                body.right + stroke,
                body.centerY() - bodyHeight * 0.18f,
                body.right + stroke + bodyWidth * 0.06f,
                body.centerY() + bodyHeight * 0.18f,
            ),
            radius / 2,
            radius / 2,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Ink },
        )

        val inset = stroke * 1.6f
        val fillWidth = (body.width() - inset * 2) * (percent / 100f)
        if (fillWidth > 0f) {
            canvas.drawRoundRect(
                RectF(body.left + inset, body.top + inset, body.left + inset + fillWidth, body.bottom - inset),
                radius / 2,
                radius / 2,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Green },
            )
        }
    }

    /** Viên nhộng: nền đổi màu theo mức pin, emoji + % chữ trắng. */
    private fun drawCapsule(canvas: Canvas, rect: RectF, context: Context, status: BatteryStatus) {
        val inset = rect.height() * 0.14f
        val pill = RectF(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset)
        canvas.drawRoundRect(
            pill,
            pill.height() / 2f,
            pill.height() / 2f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = levelColor(status.percent) },
        )

        val iconSize = pill.height() * 0.62f
        val icon = showIcon(context, iconSize.toInt())
        val emoji = OverlayPreferences.get(context).activeShow?.emojiChar
            ?.takeIf { it.isNotBlank() } ?: faceFor(status.percent)
        val emojiPaint = textPaint(pill.height() * 0.5f, Ink, bold = false)
        val label = textPaint(pill.height() * 0.42f, 0xFFFFFFFF.toInt(), bold = true)
        val text = "${status.percent}%"

        val gap = pill.width() * 0.05f
        val artWidth = if (icon != null) iconSize else emojiPaint.measureText(emoji)
        val total = artWidth + gap + label.measureText(text)
        var x = pill.centerX() - total / 2f
        if (icon != null) {
            canvas.drawIcon(icon, x + iconSize / 2f, pill.centerY(), iconSize)
        } else {
            canvas.drawText(emoji, x, baselineFor(emojiPaint, pill.centerY()), emojiPaint)
        }
        x += artWidth + gap
        canvas.drawText(text, x, baselineFor(label, pill.centerY()), label)
    }

    private fun drawHeart(canvas: Canvas, rect: RectF, percent: Int) {
        val side = minOf(rect.width(), rect.height()) * 0.62f
        val box = RectF(
            rect.centerX() - side / 2,
            rect.centerY() - side / 2,
            rect.centerX() + side / 2,
            rect.centerY() + side / 2,
        )
        drawHeartShape(canvas, box, percent)
    }

    /** Trái tim rỗng, đổ đầy từ dưới lên theo mức pin. */
    private fun drawHeartShape(canvas: Canvas, box: RectF, percent: Int) {
        val heart = heartPath(box)
        val saved = canvas.save()
        canvas.clipPath(heart)
        // Nền tim nhạt, phần đã sạc tô đậm.
        canvas.drawRect(box, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = HeartEmpty })
        val fillTop = box.bottom - box.height() * (percent / 100f)
        canvas.drawRect(
            RectF(box.left, fillTop, box.right, box.bottom),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = HeartFill },
        )
        canvas.restoreToCount(saved)

        val label = textPaint(box.height() * 0.24f, 0xFFFFFFFF.toInt(), bold = true)
        val text = "$percent%"
        canvas.drawText(
            text,
            box.centerX() - label.measureText(text) / 2f,
            baselineFor(label, box.centerY() + box.height() * 0.08f),
            label,
        )
    }

    private fun heartPath(box: RectF): Path {
        val w = box.width()
        val h = box.height()
        return Path().apply {
            moveTo(box.left + w * 0.5f, box.top + h * 0.95f)
            cubicTo(
                box.left - w * 0.15f, box.top + h * 0.5f,
                box.left + w * 0.15f, box.top - h * 0.1f,
                box.left + w * 0.5f, box.top + h * 0.28f,
            )
            cubicTo(
                box.left + w * 0.85f, box.top - h * 0.1f,
                box.left + w * 1.15f, box.top + h * 0.5f,
                box.left + w * 0.5f, box.top + h * 0.95f,
            )
            close()
        }
    }

    private fun drawJar(canvas: Canvas, rect: RectF, context: Context, status: BatteryStatus) {
        val width = minOf(rect.width() * 0.42f, rect.height() * 0.52f)
        val height = rect.height() * 0.66f
        drawJarShape(
            canvas,
            RectF(
                rect.centerX() - width / 2,
                rect.centerY() - height / 2,
                rect.centerX() + width / 2,
                rect.centerY() + height / 2,
            ),
            context,
            status,
        )
    }

    /** Lọ thuỷ tinh đổ đầy từ dưới lên, mặt nước gợn sóng, emoji nổi phía trên. */
    private fun drawJarShape(canvas: Canvas, box: RectF, context: Context, status: BatteryStatus) {
        val radius = box.width() * 0.28f
        val jar = Path().apply { addRoundRect(box, radius, radius, Path.Direction.CW) }

        val saved = canvas.save()
        canvas.clipPath(jar)
        canvas.drawRect(box, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = JarGlass })

        val level = box.bottom - box.height() * (status.percent / 100f)
        val waveHeight = box.height() * 0.05f
        val liquid = Path().apply {
            moveTo(box.left, level)
            cubicTo(
                box.left + box.width() * 0.25f, level - waveHeight,
                box.left + box.width() * 0.75f, level + waveHeight,
                box.right, level,
            )
            lineTo(box.right, box.bottom)
            lineTo(box.left, box.bottom)
            close()
        }
        canvas.drawPath(liquid, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = levelColor(status.percent) })
        canvas.restoreToCount(saved)

        canvas.drawPath(
            jar,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = box.width() * 0.07f
                color = Ink
            },
        )

        val artSize = box.width() * 0.46f
        val icon = showIcon(context, artSize.toInt())
        if (icon != null) {
            canvas.drawIcon(icon, box.centerX(), box.top + box.height() * 0.26f, artSize)
            return
        }
        val emoji = OverlayPreferences.get(context).activeShow?.emojiChar
            ?.takeIf { it.isNotBlank() } ?: faceFor(status.percent)
        val paint = textPaint(artSize, Ink, bold = false)
        canvas.drawText(
            emoji,
            box.centerX() - paint.measureText(emoji) / 2f,
            baselineFor(paint, box.top + box.height() * 0.26f),
            paint,
        )
    }

    /** Xanh khi còn nhiều, vàng khi vơi, đỏ khi sắp cạn. */
    private fun levelColor(percent: Int): Int = when {
        percent >= 50 -> Green
        percent >= 20 -> Amber
        else -> Red
    }

    private fun drawBackground(canvas: Canvas, rect: RectF, color: Int) {
        val radius = minOf(rect.width(), rect.height()) * 0.16f
        canvas.drawRoundRect(
            rect,
            radius,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color },
        )
    }

    private fun WidgetStyle.background(): Int = when (this) {
        WidgetStyle.Ring -> SurfaceMint
        WidgetStyle.PetLevel -> Pink
        WidgetStyle.HeartLevel -> SurfaceBlush
        WidgetStyle.LiquidJar -> SurfaceSky
        else -> SurfaceGrey
    }

    /** Cắt bớt cho vừa bề ngang; Paint không tự xuống dòng. */
    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.take(end) + "…") > maxWidth) end--
        return text.take(end) + "…"
    }


    private fun textPaint(size: Float, color: Int, bold: Boolean) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }

    /** Canh chữ theo tâm dọc: drawText nhận baseline chứ không nhận tâm. */
    private fun baselineFor(paint: Paint, centerY: Float): Float =
        centerY - (paint.descent() + paint.ascent()) / 2f

    private const val Ink = 0xFF111111.toInt()
    private const val InkMuted = 0xFF6B6B72.toInt()
    private const val Green = 0xFF16C79A.toInt()
    private const val TrackGrey = 0xFFDDDDE3.toInt()
    private const val SurfaceGrey = 0xFFF1F1F4.toInt()
    private const val SurfaceMint = 0xFFEAF7EF.toInt()
    private const val Pink = 0xFFFF5B8D.toInt()
    private const val Amber = 0xFFF5B33C.toInt()
    private const val Red = 0xFFE8455F.toInt()
    private const val HeartEmpty = 0xFFF6C9D6.toInt()
    private const val HeartFill = 0xFFFF4E8B.toInt()
    private const val JarGlass = 0xFFE7F1FA.toInt()
    private const val SurfaceBlush = 0xFFFFF0F5.toInt()
    private const val SurfaceSky = 0xFFEFF6FF.toInt()

    private val imagePaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
}
