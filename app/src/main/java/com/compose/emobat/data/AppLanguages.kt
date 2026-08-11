package com.compose.emobat.data

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.compose.emobat.R
import org.xmlpull.v1.XmlPullParser
import java.util.Locale

/**
 * 1 ngôn ngữ app hỗ trợ, dựng từ `res/xml/locales_config.xml`.
 *
 * @param tag thẻ ngôn ngữ BCP-47 ("vi"), thứ truyền cho [AppCompatDelegate].
 * @param label tên tiếng Anh của ngôn ngữ — người đang để máy tiếng lạ vẫn đọc được.
 * @param code chữ trong ngoặc trên hàng chọn.
 * @param flagUrl cờ tải bằng Coil; app không nhúng 18 lá cờ vào APK.
 */
data class AppLanguage(
    val tag: String,
    val label: String,
    val code: String,
    val flagUrl: String,
)

object AppLanguages {

    /** Cỡ cờ tải về: hàng chọn vẽ ở 26dp nên 80px là đủ nét ở màn 3x. */
    private const val FLAG_BASE = "https://flagcdn.com/w80"

    /**
     * Cờ của ngôn ngữ, không phải của tiếng: "en" không có nước nào tên English.
     * Thiếu ánh xạ thì lấy luôn thẻ ngôn ngữ (vd "it" -> cờ Ý), đúng cho phần lớn.
     */
    private val FLAG_OF = mapOf(
        "en" to "us",
        "ar" to "sa",
        "hi" to "in",
        "in" to "id", // Android vẫn dùng mã cũ "in" cho tiếng Indonesia.
        "ja" to "jp",
        "ko" to "kr",
        "ms" to "my",
        "vi" to "vn",
        "zh" to "cn",
        "da" to "dk",
        "el" to "gr",
        "sv" to "se",
        "uk" to "ua",
    )

    /**
     * Chữ trong ngoặc. Mặc định là thẻ ngôn ngữ viết hoa; riêng "en" ghi US cho khớp lá cờ
     * đứng cạnh nó.
     */
    private val CODE_OF = mapOf("en" to "US")

    @Volatile
    private var cached: List<AppLanguage>? = null

    /**
     * Đọc `locales_config.xml` — cùng file mà hệ thống dùng cho mục Ngôn ngữ trong Cài đặt,
     * nên danh sách trong app và ngoài Cài đặt không bao giờ lệch nhau.
     */
    fun load(context: Context): List<AppLanguage> = cached ?: synchronized(this) {
        cached ?: parse(context).also { cached = it }
    }

    /**
     * Ngôn ngữ máy đang để lên đầu danh sách — thứ người dùng nhiều khả năng chọn nhất
     * thì đừng bắt cuộn đi tìm.
     *
     * Đọc từ [Resources.getSystem] chứ không phải resource của app: config của app đã bị
     * [wrap] đổi theo lựa chọn cũ, hỏi nó là hỏi lại chính mình.
     */
    fun systemFirst(languages: List<AppLanguage>): List<AppLanguage> {
        val system = Resources.getSystem().configuration.locales[0].language
        val (top, rest) = languages.partition { it.tag == system }
        return top + rest
    }

    /** Thẻ ngôn ngữ đang áp; null = đang theo hệ thống. */
    fun current(context: Context): String? =
        OverlayPreferences.get(context).languageTag
            ?: AppCompatDelegate.getApplicationLocales().toLanguageTags()
                .takeIf { it.isNotBlank() }
                ?.substringBefore(',')
                ?.substringBefore('-')

    /**
     * Áp ngôn ngữ.
     *
     * [AppCompatDelegate] lo phần hệ thống (API 33+ đẩy xuống LocaleManager nên mục Ngôn ngữ
     * trong Cài đặt cũng thấy). Nhưng bản backport chỉ đổi được Context của
     * `AppCompatActivity`, mà app này toàn `ComponentActivity` — nên tự lưu thêm 1 bản và
     * bọc Context ở [wrap].
     */
    fun apply(context: Context, tag: String) {
        OverlayPreferences.get(context).languageTag = tag
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    }

    /**
     * Bọc Context của activity theo ngôn ngữ đã chọn. Gọi trong `attachBaseContext`.
     *
     * Chưa chọn gì thì trả nguyên Context — để hệ thống tự quyết, đừng ghim cứng.
     */
    fun wrap(base: Context): Context {
        val tag = OverlayPreferences.get(base).languageTag ?: return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        return base.createConfigurationContext(config)
    }

    private fun parse(context: Context): List<AppLanguage> {
        val tags = mutableListOf<String>()
        runCatching {
            context.resources.getXml(R.xml.locales_config).use { parser ->
                while (parser.next() != XmlPullParser.END_DOCUMENT) {
                    if (parser.eventType != XmlPullParser.START_TAG) continue
                    if (parser.name != "locale") continue
                    val tag = (0 until parser.attributeCount)
                        .firstOrNull { parser.getAttributeName(it) == "name" }
                        ?.let { parser.getAttributeValue(it) }
                    if (!tag.isNullOrBlank()) tags += tag
                }
            }
        }

        return tags.map { tag ->
            val locale = Locale.forLanguageTag(tag)
            AppLanguage(
                tag = tag,
                // Tên hiển thị bằng tiếng Anh; locale lạ thì rơi về chính thẻ đó.
                label = locale.getDisplayLanguage(Locale.ENGLISH).ifBlank { tag },
                code = CODE_OF[tag] ?: tag.uppercase(Locale.ENGLISH),
                flagUrl = "$FLAG_BASE/${FLAG_OF[tag] ?: tag}.png",
            )
        }
    }
}
