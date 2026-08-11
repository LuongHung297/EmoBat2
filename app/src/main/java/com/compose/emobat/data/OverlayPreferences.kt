package com.compose.emobat.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.compose.emobat.ui.widgets.WidgetStyle
import org.json.JSONArray
import org.json.JSONObject

/**
 * Cấu hình thanh status bar tự chế, dùng chung giữa UI và service.
 * SharedPreferences là đủ: dữ liệu bé, đọc đồng bộ trong service.
 */
class OverlayPreferences private constructor(private val prefs: SharedPreferences) {

    /** Master switch của thanh status bar. */
    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)
        set(value) = prefs.edit { putBoolean(KEY_ENABLED, value) }

    /** Toàn bộ hình dạng của thanh, lưu dưới dạng JSON. */
    var statusBar: StatusBarConfig
        get() = StatusBarConfig.fromJson(prefs.getString(KEY_STATUS_BAR, null))
        set(value) = prefs.edit { putString(KEY_STATUS_BAR, value.toJson()) }

    // ---- Cảnh báo pin (bắn notification) ----

    // Mặc định tắt hết: bật 1 cảnh báo là service chạy nền + noti thường trực,
    // không tự làm thay người dùng ngay lần mở app đầu tiên.
    var fullChargeAlarm: Boolean
        get() = prefs.getBoolean(KEY_ALERT_FULL, false)
        set(value) = prefs.edit { putBoolean(KEY_ALERT_FULL, value) }

    var overheatAlert: Boolean
        get() = prefs.getBoolean(KEY_ALERT_HEAT, false)
        set(value) = prefs.edit { putBoolean(KEY_ALERT_HEAT, value) }

    var lowBatteryAlert: Boolean
        get() = prefs.getBoolean(KEY_ALERT_LOW, false)
        set(value) = prefs.edit { putBoolean(KEY_ALERT_LOW, value) }

    /** Kiểu vẽ của widget trên màn hình chính. */
    var widgetStyle: WidgetStyle
        get() = runCatching { WidgetStyle.valueOf(prefs.getString(KEY_WIDGET_STYLE, "") ?: "") }
            .getOrDefault(WidgetStyle.EmojiFace)
        set(value) = prefs.edit { putString(KEY_WIDGET_STYLE, value.name) }

    /** Id style đã thả tim ở Home — tab Favorites bên Profile đọc cái này. */
    var favoriteStyleIds: Set<String>
        get() = prefs.getStringSet(KEY_FAVORITES, emptySet()).orEmpty()
        // Copy sang set mới: SharedPreferences không đảm bảo đọc lại được set vừa put.
        set(value) = prefs.edit { putStringSet(KEY_FAVORITES, value.toSet()) }

    /**
     * Từ khoá đã tìm, mới nhất đứng đầu.
     *
     * Lưu JSON array chứ không phải StringSet: set không giữ thứ tự, mà "recent" thì thứ tự
     * chính là nội dung.
     */
    var recentSearches: List<String>
        get() = runCatching {
            val array = JSONArray(prefs.getString(KEY_RECENT_SEARCHES, null) ?: return emptyList())
            (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) }
        }.getOrDefault(emptyList())
        set(value) = prefs.edit {
            putString(KEY_RECENT_SEARCHES, JSONArray(value.take(MAX_RECENT_SEARCHES)).toString())
        }

    /** Tìm lại từ khoá cũ thì nó nhảy lên đầu, không nhân đôi. */
    fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        recentSearches = listOf(trimmed) +
            recentSearches.filterNot { it.equals(trimmed, ignoreCase = true) }
    }

    fun removeRecentSearch(query: String) {
        recentSearches = recentSearches.filterNot { it.equals(query, ignoreCase = true) }
    }

    fun isFavorite(styleId: String): Boolean = styleId in favoriteStyleIds

    /** Bật/tắt tim, trả về trạng thái sau khi đổi. Dùng chung cho Home và màn chi tiết. */
    fun toggleFavorite(styleId: String): Boolean {
        val current = favoriteStyleIds
        val liked = styleId !in current
        favoriteStyleIds = if (liked) current + styleId else current - styleId
        return liked
    }

    /**
     * Ngôn ngữ người dùng chọn ở onboard (thẻ BCP-47), null = theo hệ thống.
     *
     * Lưu riêng chứ không chỉ dựa vào AppCompat: dưới API 33 phải tự bọc Context lúc
     * `attachBaseContext`, mà lúc đó kho của AppCompat chưa chắc đã sẵn sàng.
     */
    var languageTag: String?
        get() = prefs.getString(KEY_LANGUAGE, null)?.takeIf { it.isNotBlank() }
        set(value) = prefs.edit { putString(KEY_LANGUAGE, value) }

    /**
     * Món Pro đã mở khoá bằng cách xem quảng cáo. Khoá dạng `emoji:emoji_0003`.
     *
     * Mở là mở hẳn: bắt xem lại quảng cáo mỗi lần dùng thì người dùng bỏ chức năng chứ
     * không xem thêm.
     */
    val unlockedProItems: Set<String>
        get() = prefs.getStringSet(KEY_UNLOCKED_PRO, emptySet()).orEmpty()

    fun unlockProItem(id: String) {
        // Copy sang set mới: SharedPreferences không đảm bảo đọc lại được set vừa put.
        prefs.edit { putStringSet(KEY_UNLOCKED_PRO, unlockedProItems + id) }
    }

    /**
     * Số lần mở app. Dùng để biết đây có phải lần thứ 2 hay không — màn Pro chào lần đó.
     */
    var launchCount: Int
        get() = prefs.getInt(KEY_LAUNCH_COUNT, 0)
        set(value) = prefs.edit { putInt(KEY_LAUNCH_COUNT, value) }

    /**
     * Đáp án các câu hỏi ở onboard: tên câu hỏi -> id đáp án.
     *
     * Chưa có chỗ nào đọc, nhưng hỏi rồi vứt đi thì lần sau muốn cá nhân hoá lại phải hỏi
     * lại người dùng.
     */
    var onboardAnswers: Map<String, String>
        get() = runCatching {
            val json = JSONObject(prefs.getString(KEY_ONBOARD_ANSWERS, null) ?: return emptyMap())
            json.keys().asSequence().associateWith { json.optString(it) }
        }.getOrDefault(emptyMap())
        set(value) = prefs.edit {
            putString(KEY_ONBOARD_ANSWERS, JSONObject(value.toMap<String, Any>()).toString())
        }

    /** Có cảnh báo nào bật không — service cần biết để không bỏ qua việc theo dõi ngưỡng. */
    val anyAlertEnabled: Boolean
        get() = fullChargeAlarm || overheatAlert || lowBatteryAlert

    /** Bật màn hình sạc custom (độc lập với icon nổi [enabled]). */
    var chargingShowEnabled: Boolean
        get() = prefs.getBoolean(KEY_SHOW_ENABLED, false)
        set(value) = prefs.edit { putBoolean(KEY_SHOW_ENABLED, value) }

    /**
     * Cho phép show phát tiếng. Tắt cái này là câm toàn bộ, kể cả show có [ChargingShowConfig.soundId].
     * Mặc định bật: show tự chọn tiếng "none" nên bật sẵn cũng không gây ồn bất ngờ.
     */
    var chargingSoundEnabled: Boolean
        get() = prefs.getBoolean(KEY_SHOW_SOUND, true)
        set(value) = prefs.edit { putBoolean(KEY_SHOW_SOUND, value) }

    /** Mở khoá máy là đóng show ngay, thay vì đợi hết giờ tự đóng. */
    var dismissShowOnUnlock: Boolean
        get() = prefs.getBoolean(KEY_SHOW_DISMISS_UNLOCK, true)
        set(value) = prefs.edit { putBoolean(KEY_SHOW_DISMISS_UNLOCK, value) }

    /** Show đang áp dụng; null = chưa apply cái nào. */
    var activeShow: ChargingShowConfig?
        get() = ChargingShowConfig.fromJson(prefs.getString(KEY_ACTIVE_SHOW, null))
        set(value) = prefs.edit { putString(KEY_ACTIVE_SHOW, value?.toJson()) }

    /** Service chỉ cần sống khi có ít nhất 1 tính năng nền đang bật. */
    val serviceWanted: Boolean get() = enabled || chargingShowEnabled || anyAlertEnabled

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    companion object {
        private const val FILE = "emobat_overlay"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_STATUS_BAR = "status_bar"
        private const val KEY_SHOW_ENABLED = "charging_show_enabled"
        private const val KEY_SHOW_SOUND = "charging_show_sound"
        private const val KEY_SHOW_DISMISS_UNLOCK = "charging_show_dismiss_unlock"
        private const val KEY_ACTIVE_SHOW = "active_show"
        private const val KEY_ALERT_FULL = "alert_full_charge"
        private const val KEY_ALERT_HEAT = "alert_overheat"
        private const val KEY_ALERT_LOW = "alert_low_battery"
        private const val KEY_LANGUAGE = "language_tag"
        private const val KEY_ONBOARD_ANSWERS = "onboard_answers"
        private const val KEY_LAUNCH_COUNT = "launch_count"
        private const val KEY_UNLOCKED_PRO = "unlocked_pro_items"
        private const val KEY_FAVORITES = "favorite_styles"
        private const val KEY_WIDGET_STYLE = "widget_style"
        private const val KEY_RECENT_SEARCHES = "recent_searches"

        /** Giữ vừa đủ để chip không tràn quá 3 hàng. */
        private const val MAX_RECENT_SEARCHES = 10

        @Volatile
        private var instance: OverlayPreferences? = null

        fun get(context: Context): OverlayPreferences = instance ?: synchronized(this) {
            instance ?: OverlayPreferences(
                context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE),
            ).also { instance = it }
        }
    }
}
