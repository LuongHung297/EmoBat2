package com.compose.emobat.data

import androidx.compose.ui.graphics.Color
import org.json.JSONObject

/**
 * Thanh status bar tự chế mà app vẽ đè lên thanh của hệ thống.
 *
 * Không có chiều cao riêng: thanh luôn cao đúng bằng status bar gốc, vì mục đích là thay
 * chỗ nó chứ không phải thêm một dải nữa. Thanh vẽ đè hẳn lên icon của hệ thống — xem
 * `service/StatusBarAccessibilityService`.
 *
 * Lưu xuống SharedPreferences dưới dạng JSON nên chỉ chứa dữ liệu thuần: màu là ARGB int,
 * ảnh là id trong catalog hoặc chuỗi Uri. Không lưu resource id — id đổi sau mỗi lần build
 * lại, config cũ sẽ trỏ nhầm ảnh.
 *
 * Thứ tự ưu tiên của nền: [backgroundUri] (ảnh người dùng) > [backgroundId] (ảnh catalog) >
 * [backgroundColor]. Không có ảnh thì bắt buộc phải có màu, và màu đó được vẽ thành gradient
 * nhẹ ([gradientColors]) chứ không phẳng lì.
 */
data class StatusBarConfig(
    val marginStartDp: Int = DEFAULT_MARGIN_DP,
    val marginEndDp: Int = DEFAULT_MARGIN_DP,
    /** Màu đồng hồ + wifi + icon pin. Tab "Icon" đổi đúng giá trị này. */
    val iconColor: Int = DEFAULT_ICON_COLOR,
    /** Id nền trong `status_bg/catalog.json`; null = dùng màu. */
    val backgroundId: String? = null,
    /** Ảnh người dùng chọn (đã chép vào bộ nhớ riêng). Thắng cả [backgroundId]. */
    val backgroundUri: String? = null,
    /** Màu đơn sắc — chỉ dùng khi không có ảnh nào. */
    val backgroundColor: Int = DEFAULT_BACKGROUND_COLOR,
    /**
     * Pack nhân vật lấy mặt biểu cảm, vẽ đè lên đúng chỗ icon pin của hệ thống và lệch
     * trái theo [marginEndDp]. null = không vẽ mặt.
     */
    val emojiPackId: String? = null,
    val emojiSizeDp: Int = DEFAULT_EMOJI_DP,
    /** Pack nhân vật lấy icon pin. Độc lập với [emojiPackId]. */
    val pinPackId: String? = null,
    val pinSizeDp: Int = DEFAULT_PIN_DP,
    /** Đồng hồ 24h; tắt = 12h kèm SA/CH theo locale. */
    val use24hClock: Boolean = true,
    /** Kèm số % bên cạnh icon pin. */
    val showPercent: Boolean = true,
    /**
     * Vẽ lại icon thông báo của các app khác ở bên trái.
     *
     * Thanh che mất icon gốc nên tắt cái này là mất hẳn thông báo trên status bar. Cần
     * quyền đọc thông báo, xem [com.compose.emobat.service.StatusBarNotificationListener].
     */
    val showNotificationIcons: Boolean = true,
    /** Xoay ngang thì gỡ thanh xuống — lề tính theo màn dọc. */
    val hideOnLandscape: Boolean = true,
    /**
     * Vuốt xuống mở trung tâm thông báo thì ẩn thanh đi.
     *
     * Shade nằm dưới lớp overlay của mình nên không ẩn là thanh đè lên nó. Mặc định bật.
     */
    val hideOnShade: Boolean = true,
) {
    /** Có ảnh thì màu nền bị bỏ qua hoàn toàn. */
    val hasImage: Boolean get() = backgroundUri != null || backgroundId != null

    /**
     * Nền màu: 2 chặng lệch sáng quanh [backgroundColor] để ra vệt gradient nhẹ,
     * đủ để thanh không bị phẳng chết nhưng vẫn đọc ra là "màu đơn sắc".
     */
    fun gradientColors(): List<Int> = listOf(
        shade(backgroundColor, LIGHTEN),
        shade(backgroundColor, DARKEN),
    )

    val gradientComposeColors: List<Color> get() = gradientColors().map { Color(it) }

    /**
     * Chiều cao cửa sổ overlay, px.
     *
     * Nền chỉ phủ đúng dải status bar ([statusBarPx]), nhưng emoji canh giữa dải đó và cỡ
     * lớn thì thò xuống dưới — cửa sổ phải cao thêm chừng ấy, không thì bị cắt cụt. Phần
     * thừa trong suốt và không nhận touch nên không che gì của app bên dưới.
     */
    fun overlayHeightPx(statusBarPx: Int, density: Float): Int {
        if (emojiPackId == null) return statusBarPx
        val emojiPx = emojiSizeDp * density * EMOJI_GLYPH_RATIO
        return maxOf(statusBarPx.toFloat(), statusBarPx / 2f + emojiPx / 2f).toInt()
    }

    fun toJson(): String = JSONObject().apply {
        put(KEY_MARGIN_START, marginStartDp)
        put(KEY_MARGIN_END, marginEndDp)
        put(KEY_ICON_COLOR, iconColor)
        put(KEY_BACKGROUND_ID, backgroundId)
        put(KEY_BACKGROUND_URI, backgroundUri)
        put(KEY_BACKGROUND_COLOR, backgroundColor)
        put(KEY_EMOJI_PACK, emojiPackId)
        put(KEY_EMOJI_SIZE, emojiSizeDp)
        put(KEY_PIN_PACK, pinPackId)
        put(KEY_PIN_SIZE, pinSizeDp)
        put(KEY_CLOCK_24H, use24hClock)
        put(KEY_SHOW_PERCENT, showPercent)
        put(KEY_SHOW_NOTIFICATIONS, showNotificationIcons)
        put(KEY_HIDE_LANDSCAPE, hideOnLandscape)
        put(KEY_HIDE_SHADE, hideOnShade)
    }.toString()

    companion object {
        const val DEFAULT_MARGIN_DP = 10
        const val DEFAULT_EMOJI_DP = 20
        const val DEFAULT_PIN_DP = 18

        /** Giới hạn slider — cũng là chặn của service, config hỏng không đẩy nội dung ra ngoài. */
        val MARGIN_RANGE = 0..48
        val EMOJI_RANGE = 10..64
        val PIN_RANGE = 10..36

        val DEFAULT_ICON_COLOR = 0xFFFFFFFF.toInt()
        val DEFAULT_BACKGROUND_COLOR = 0xFF2B1E7E.toInt()

        /** Glyph emoji cao hơn textSize một chút; chừa dư cho khỏi bị cắt chân. */
        private const val EMOJI_GLYPH_RATIO = 1.25f

        private const val LIGHTEN = 1.18f
        private const val DARKEN = 0.82f

        private const val KEY_MARGIN_START = "marginStart"
        private const val KEY_MARGIN_END = "marginEnd"
        private const val KEY_ICON_COLOR = "iconColor"
        private const val KEY_BACKGROUND_ID = "backgroundId"
        private const val KEY_BACKGROUND_URI = "backgroundUri"
        private const val KEY_BACKGROUND_COLOR = "backgroundColor"
        private const val KEY_EMOJI_PACK = "emojiPack"
        private const val KEY_EMOJI_SIZE = "emojiSize"
        private const val KEY_PIN_PACK = "pinPack"
        private const val KEY_PIN_SIZE = "pinSize"
        private const val KEY_CLOCK_24H = "use24hClock"
        private const val KEY_SHOW_PERCENT = "showPercent"
        private const val KEY_SHOW_NOTIFICATIONS = "showNotificationIcons"
        private const val KEY_HIDE_LANDSCAPE = "hideOnLandscape"
        private const val KEY_HIDE_SHADE = "hideOnShade"

        /** Default nếu chưa lưu gì hoặc JSON hỏng (đổi format giữa các bản app). */
        fun fromJson(raw: String?): StatusBarConfig {
            if (raw.isNullOrBlank()) return StatusBarConfig()
            return runCatching {
                val json = JSONObject(raw)
                StatusBarConfig(
                    marginStartDp = json.optInt(KEY_MARGIN_START, DEFAULT_MARGIN_DP)
                        .coerceIn(MARGIN_RANGE),
                    marginEndDp = json.optInt(KEY_MARGIN_END, DEFAULT_MARGIN_DP)
                        .coerceIn(MARGIN_RANGE),
                    iconColor = json.optInt(KEY_ICON_COLOR, DEFAULT_ICON_COLOR),
                    backgroundId = json.optStringOrNull(KEY_BACKGROUND_ID),
                    backgroundUri = json.optStringOrNull(KEY_BACKGROUND_URI),
                    backgroundColor = json.optInt(KEY_BACKGROUND_COLOR, DEFAULT_BACKGROUND_COLOR),
                    emojiPackId = json.optStringOrNull(KEY_EMOJI_PACK),
                    emojiSizeDp = json.optInt(KEY_EMOJI_SIZE, DEFAULT_EMOJI_DP)
                        .coerceIn(EMOJI_RANGE),
                    pinPackId = json.optStringOrNull(KEY_PIN_PACK),
                    pinSizeDp = json.optInt(KEY_PIN_SIZE, DEFAULT_PIN_DP).coerceIn(PIN_RANGE),
                    use24hClock = json.optBoolean(KEY_CLOCK_24H, true),
                    showPercent = json.optBoolean(KEY_SHOW_PERCENT, true),
                    showNotificationIcons = json.optBoolean(KEY_SHOW_NOTIFICATIONS, true),
                    hideOnLandscape = json.optBoolean(KEY_HIDE_LANDSCAPE, true),
                    hideOnShade = json.optBoolean(KEY_HIDE_SHADE, true),
                )
            }.getOrElse { StatusBarConfig() }
        }

        private fun JSONObject.optStringOrNull(key: String): String? =
            if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() }

        /** Nhân sáng từng kênh RGB, giữ nguyên alpha. */
        private fun shade(argb: Int, factor: Float): Int {
            fun channel(shift: Int): Int =
                ((argb shr shift and 0xFF) * factor).toInt().coerceIn(0, 255) shl shift
            return (argb and 0xFF000000.toInt()) or channel(16) or channel(8) or channel(0)
        }
    }
}
