package com.compose.emobat.ui.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import com.compose.emobat.R
import com.compose.emobat.data.EffectPlacement

/** Category của charging show — chip ở đầu Home, đồng thời là khoá gợi ý "MORE LIKE THIS". */
enum class StyleCategory(
    @DrawableRes val icon: Int,
    @StringRes val label: Int,
) {
    Trending(R.drawable.ic_trending, R.string.cat_trending),
    New(R.drawable.ic_new, R.string.cat_new),
    Cute(R.drawable.ic_cute, R.string.cat_cute),
    Neon(R.drawable.ic_neon, R.string.cat_neon),
    Money(R.drawable.ic_money, R.string.cat_money),
}

/**
 * Card style trong lưới "TRENDING NOW".
 *
 * [previewBackground]: 2 màu = gradient chéo, 1 màu = nền phẳng.
 */
data class StyleUi(
    val id: String,
    /** Ảnh trong res. 0 = không có, ô sẽ vẽ [iconAsset] thay. */
    @DrawableRes val preview: Int = 0,
    val name: String,
    val installs: String,
    val previewBackground: List<Color>,
    val category: StyleCategory = StyleCategory.Trending,
    val isPro: Boolean = false,
    /** Kiểu nội dung hiển thị ở dòng mô tả: looping video, static, live... */
    val format: String = "looping video",
    /** Hiệu ứng lúc chạy thật; khớp id trong assets/diy_catalog.json. */
    val effectId: String = "none",
    /** WebP/Lottie trong assets/; có thì dùng thay lớp hạt của [effectId]. */
    val effectAsset: String? = null,
    /** Ảnh nền toàn màn trong `assets/backgrounds/`; có thì đè lên gradient. */
    val backgroundAsset: String? = null,
    /**
     * Chỉ hiện giờ + %, bỏ dòng "còn bao lâu đầy".
     *
     * Nền vẽ sẵn đã nhiều chi tiết; chồng thêm 3 dòng chữ là rối và che mất tranh.
     */
    val minimalText: Boolean = false,
    /** Vùng vẽ của [effectAsset]: lửa/xe phải nằm đáy màn, hạt rải đều thì phủ kín. */
    val effectPlacement: EffectPlacement = EffectPlacement.Full,
    /** Tên file trong res/raw phát 1 lần khi cắm sạc; "none" = im. */
    val soundId: String = "none",
    /**
     * Id nền trong `status_bg/catalog.json` mà theme này áp cho thanh status bar.
     * null = không có ảnh riêng, chỉ lấy màu đầu của [previewBackground].
     */
    val statusBarBackgroundId: String? = null,
    /** Pack nhân vật lấy mặt biểu cảm, id trong `trolls/catalog.json`. */
    val statusBarEmojiPackId: String? = null,
    /** Pack nhân vật lấy icon pin. Thường trùng pack mặt cho đồng bộ. */
    val statusBarPinPackId: String? = null,
    /**
     * Icon nhân vật của style, id trong `emoji/catalog.json`. Vừa là ảnh trên thẻ vừa là
     * ảnh giữa màn sạc. Đọc từ thư mục nên đổi bộ icon không phải build lại.
     */
    val iconAsset: String? = null,
) {
    constructor(
        id: String,
        @DrawableRes preview: Int,
        name: String,
        installs: String,
        previewBackground: Color,
        category: StyleCategory = StyleCategory.Trending,
        isPro: Boolean = false,
        format: String = "looping video",
    ) : this(id, preview, name, installs, listOf(previewBackground), category, isPro, format)
}

/** Style theo id, null nếu không có (route nhận id từ deep link/back stack). */
fun findStyle(id: String?, styles: List<StyleUi> = homeStyles): StyleUi? =
    styles.firstOrNull { it.id == id }

/**
 * Gợi ý cùng khối và cùng category, bỏ chính nó.
 *
 * Phải chặn theo [StyleSection] nữa: theme thanh status bar và charging show là 2 thứ khác
 * nhau, bấm gợi ý mà nhảy sang loại kia thì mở nhầm màn.
 */
fun relatedStyles(
    style: StyleUi,
    styles: List<StyleUi> = homeStyles,
    limit: Int = 3,
): List<StyleUi> {
    val pool = styles.filter { it.section == style.section && it.id != style.id }
    // Cùng category lên trước; hết thì độn tiếp trong cùng khối, vì đa số category chỉ có
    // 1 item nên lọc chặt sẽ để dãy gợi ý trống.
    val (sameCategory, rest) = pool.partition { it.category == style.category }
    return (sameCategory + rest).take(limit)
}

/** 1 màu -> SolidColor (Shader cần tối thiểu 2 stop), nhiều màu -> gradient chéo. */
fun List<Color>.toBackgroundBrush(): Brush = when (size) {
    0 -> SolidColor(Color.Transparent)
    1 -> SolidColor(first())
    else -> Brush.linearGradient(this)
}

/**
 * Khối style trên Home. Mỗi khối hiện [HOME_SECTION_LIMIT] ô, bấm "See All" mở màn danh sách
 * đầy đủ của đúng khối đó.
 */
enum class StyleSection(@StringRes val title: Int) {
    BatteryTheme(R.string.home_battery_theme),
    ChargingPin(R.string.home_charging_pin);

    companion object {
        /** Đọc lại từ tham số route; tên lạ thì về khối đầu thay vì crash. */
        fun of(name: String?): StyleSection =
            entries.firstOrNull { it.name == name } ?: BatteryTheme
    }
}

/** Số ô mỗi khối trên Home, tính cả ô "More Styles" đứng cuối. */
const val HOME_SECTION_LIMIT = 4

/**
 * Chip category ở đầu Home. Suy ra từ dữ liệu chứ không lấy cả enum: khai 1 category mà
 * chưa có style nào thì chip đó bấm vào ra lưới rỗng.
 */
val homeCategories: List<StyleCategory>
    get() = StyleCategory.entries.filter { category ->
        homeStyles.any { it.category == category }
    }

val chargingPinStyles = listOf(
    // Mẫu dùng ảnh nền vẽ sẵn trong `assets/backgrounds/`. Đứng đầu danh sách để Home
    // hiện ngay 3 cái đầu; nền đã nhiều chi tiết nên bật minimalText cho bớt chữ đè lên.
    StyleUi(
        id = "candy_haze",
        backgroundAsset = "backgrounds/candy_haze.webp",
        name = "Candy Haze",
        installs = "287",
        previewBackground = listOf(Color(0xFFFEE5F4), Color(0xFFF7C6DE)),
        category = StyleCategory.Cute,
        effectId = "sakura",
        effectAsset = "effects/sakura.json",
        soundId = "coin",
        minimalText = true,
    ),
    StyleUi(
        id = "cloud_pop",
        backgroundAsset = "backgrounds/cloud_pop.webp",
        name = "Cloud Pop",
        installs = "264",
        previewBackground = listOf(Color(0xFFD6F0FD), Color(0xFFE0EED8)),
        category = StyleCategory.Cute,
        effectId = "bubbles",
        soundId = "meow",
        minimalText = true,
    ),
    StyleUi(
        id = "mint_bloom",
        backgroundAsset = "backgrounds/mint_bloom.webp",
        name = "Mint Bloom",
        installs = "251",
        previewBackground = listOf(Color(0xFFC4E4E8), Color(0xFF5A9376)),
        category = StyleCategory.New,
        effectId = "sparkle",
        soundId = "meow",
        minimalText = true,
    ),
    StyleUi(
        id = "beach_day",
        backgroundAsset = "backgrounds/beach_day.webp",
        name = "Beach Day",
        installs = "238",
        previewBackground = listOf(Color(0xFF84C7EA), Color(0xFFF2E5E2)),
        category = StyleCategory.Trending,
        effectId = "bubbles",
        soundId = "coin",
        minimalText = true,
    ),
    StyleUi(
        id = "heart_confetti",
        backgroundAsset = "backgrounds/heart_confetti.webp",
        name = "Heart Confetti",
        installs = "225",
        previewBackground = listOf(Color(0xFFFDFDFD), Color(0xFFBFE3F5)),
        category = StyleCategory.Trending,
        effectId = "sparkle",
        soundId = "coin",
        minimalText = true,
    ),
    StyleUi(
        id = "rose_dream",
        backgroundAsset = "backgrounds/rose_dream.webp",
        name = "Rose Dream",
        installs = "212",
        previewBackground = listOf(Color(0xFFFFDFE4), Color(0xFFFEBBC0)),
        category = StyleCategory.Cute,
        effectId = "sakura",
        effectAsset = "effects/sakura.json",
        soundId = "meow",
        minimalText = true,
    ),
    StyleUi(
        id = "cream_doodle",
        backgroundAsset = "backgrounds/cream_doodle.webp",
        name = "Cream Doodle",
        installs = "196",
        previewBackground = listOf(Color(0xFFE1DBCE), Color(0xFFE2D8CE)),
        category = StyleCategory.New,
        effectId = "sparkle",
        soundId = "coin",
        minimalText = true,
    ),
    StyleUi(
        id = "hamster",
        iconAsset = "emoji_0064",
        name = "Neon Pulse • Editor's Pick",
        installs = "214",
        previewBackground = listOf(Color(0xFF7B61FF), Color(0xFF3EC8E0)),
        category = StyleCategory.Neon,
        effectId = "sparkle",
        soundId = "zap",
    ),
    StyleUi(
        id = "cat_star",
        iconAsset = "emoji_0388",
        name = "Star Eyes • Sparkle",
        installs = "186",
        previewBackground = listOf(Color(0xFF00FFFF), Color(0xFF639BEB)),
        category = StyleCategory.Cute,
        effectId = "bubbles",
        soundId = "meow",
    ),
    StyleUi(
        id = "cool_cat",
        iconAsset = "emoji_0532",
        name = "Cool Cat • Summer",
        installs = "152",
        previewBackground = listOf(Color(0xFFFEE05B), Color(0xFFFF944E)),
        category = StyleCategory.Cute,
        effectId = "sparkle",
        soundId = "coin",
    ),
    StyleUi(
        id = "volt_green",
        iconAsset = "emoji_0748",
        name = "Volt Green",
        installs = "273",
        previewBackground = listOf(Color(0xFF00E5A0), Color(0xFF16C79A)),
        category = StyleCategory.New,
        effectId = "sparkle",
        soundId = "zap",
    ),
    StyleUi(
        id = "galaxy",
        iconAsset = "emoji_0793",
        name = "Galaxy",
        installs = "241",
        previewBackground = listOf(Color(0xFF1B1F3B), Color(0xFF3A2E6E)),
        category = StyleCategory.Money,
        isPro = true,
        effectId = "sparkle",
        soundId = "zap",
    ),
    StyleUi(
        id = "heart_beat",
        iconAsset = "emoji_0136",
        name = "Heart Beat",
        installs = "128",
        previewBackground = listOf(Color(0xFFFF4E8B), Color(0xFFE0316F)),
        category = StyleCategory.Trending,
        effectId = "bubbles",
        soundId = "coin",
    ),

    // 15 mẫu trending: nền gradient 2 màu + hiệu ứng chọn theo chủ đề icon (lửa/xe lăn
    // nằm đáy màn, hạt và sét phủ kín). Xếp cuối nên Home vẫn hiện 3 mẫu cũ; chip
    // "Trending" và màn See All mới lôi hết ra.
    StyleUi(
        id = "pixel_heart",
        iconAsset = "emoji_0694",
        name = "Pixel Hearts",
        installs = "268",
        previewBackground = listOf(Color(0xFFFF7AA2), Color(0xFFFFC46B)),
        category = StyleCategory.Trending,
        effectId = "sparkle",
        soundId = "coin",
    ),
    StyleUi(
        id = "lucky_money",
        iconAsset = "emoji_0145",
        name = "Lucky Money",
        installs = "241",
        previewBackground = listOf(Color(0xFFFFC24B), Color(0xFFE07A1F)),
        category = StyleCategory.Trending,
        effectId = "rolling",
        effectAsset = "effects/rolling.json",
        effectPlacement = EffectPlacement.Bottom,
        soundId = "coin",
    ),
    StyleUi(
        id = "sun_flare",
        iconAsset = "emoji_0487",
        name = "Sun Flare",
        installs = "233",
        previewBackground = listOf(Color(0xFFFFB25A), Color(0xFFFF5F3D)),
        category = StyleCategory.Trending,
        effectId = "blaze",
        effectAsset = "effects/fire.json",
        effectPlacement = EffectPlacement.Bottom,
        soundId = "zap",
    ),
    StyleUi(
        id = "cherry_drift",
        iconAsset = "emoji_0586",
        name = "Cherry Drift",
        installs = "227",
        previewBackground = listOf(Color(0xFFFFD1E3), Color(0xFFE86AA6)),
        category = StyleCategory.Trending,
        effectId = "sakura",
        effectAsset = "effects/sakura.json",
        soundId = "none",
    ),
    StyleUi(
        id = "sunflower_field",
        iconAsset = "emoji_0559",
        name = "Sunflower Field",
        installs = "219",
        previewBackground = listOf(Color(0xFFFFE27A), Color(0xFF5FBF6B)),
        category = StyleCategory.Trending,
        effectId = "sparkle",
        soundId = "none",
    ),
    StyleUi(
        id = "moon_glow",
        iconAsset = "emoji_0577",
        name = "Moon Glow",
        installs = "205",
        previewBackground = listOf(Color(0xFF1B2452), Color(0xFF4E5FA8)),
        category = StyleCategory.Trending,
        effectId = "sparkle",
        soundId = "none",
    ),
    StyleUi(
        id = "ice_break",
        iconAsset = "emoji_0820",
        name = "Ice Break",
        installs = "198",
        previewBackground = listOf(Color(0xFF9BE7FF), Color(0xFF2E86C1)),
        category = StyleCategory.Trending,
        effectId = "bubbles",
        soundId = "coin",
    ),
    StyleUi(
        id = "frostbite",
        iconAsset = "emoji_0829",
        name = "Frostbite",
        installs = "186",
        previewBackground = listOf(Color(0xFFDDEFFF), Color(0xFF6C93C4)),
        category = StyleCategory.Trending,
        effectId = "rain",
        soundId = "none",
    ),
    StyleUi(
        id = "swamp_volt",
        iconAsset = "emoji_0757",
        name = "Swamp Volt",
        installs = "177",
        previewBackground = listOf(Color(0xFF6FD36B), Color(0xFF1F7A4C)),
        category = StyleCategory.Trending,
        effectId = "lightning",
        effectAsset = "effects/lightning.json",
        soundId = "zap",
    ),
    StyleUi(
        id = "steel_storm",
        iconAsset = "emoji_0568",
        name = "Steel Storm",
        installs = "169",
        previewBackground = listOf(Color(0xFF5A6472), Color(0xFF232A38)),
        category = StyleCategory.Trending,
        effectId = "lightning",
        effectAsset = "effects/lightning.json",
        soundId = "zap",
    ),
    StyleUi(
        id = "ember_panda",
        iconAsset = "emoji_0496",
        name = "Ember Panda",
        installs = "162",
        previewBackground = listOf(Color(0xFFFF9A5A), Color(0xFFC0392B)),
        category = StyleCategory.Trending,
        effectId = "blaze",
        effectAsset = "effects/fire.json",
        effectPlacement = EffectPlacement.Bottom,
        soundId = "none",
    ),
    StyleUi(
        id = "bubble_bunny",
        iconAsset = "emoji_0604",
        name = "Bubble Bunny",
        installs = "154",
        previewBackground = listOf(Color(0xFFFFB6D5), Color(0xFF7FD6E8)),
        category = StyleCategory.Trending,
        effectId = "bubbles",
        soundId = "meow",
    ),
    StyleUi(
        id = "puppy_pop",
        iconAsset = "emoji_0730",
        name = "Puppy Pop",
        installs = "147",
        previewBackground = listOf(Color(0xFFA8D8FF), Color(0xFF4F7FE8)),
        category = StyleCategory.Trending,
        effectId = "bubbles",
        soundId = "meow",
    ),
    StyleUi(
        id = "cookie_rush",
        iconAsset = "emoji_0847",
        name = "Cookie Rush",
        installs = "133",
        previewBackground = listOf(Color(0xFFF3D3A0), Color(0xFFA9622F)),
        category = StyleCategory.Trending,
        effectId = "rolling",
        effectAsset = "effects/rolling.json",
        effectPlacement = EffectPlacement.Bottom,
        soundId = "coin",
    ),
    StyleUi(
        id = "love_rain",
        iconAsset = "emoji_0415",
        name = "Love Rain",
        installs = "118",
        previewBackground = listOf(Color(0xFFFF9AB5), Color(0xFFD4145A)),
        category = StyleCategory.Trending,
        effectId = "rain",
        soundId = "coin",
    ),
)

/**
 * Theme pin — mỗi mẫu ứng đúng 1 nền trong `status_bg/catalog.json`: ảnh preview, gradient
 * và [StyleUi.statusBarBackgroundId] đều lấy từ nền đó, nên bấm vào là thanh ra đúng thứ
 * vừa nhìn thấy.
 */
val batteryThemeStyles = listOf(
    StyleUi(
        id = "night_city",
        preview = R.drawable.bg_status_1_part1,
        name = "Night City",
        installs = "296",
        previewBackground = listOf(Color(0xFF241C8C), Color(0xFF7A5BE8)),
        category = StyleCategory.Neon,
        statusBarBackgroundId = "night_city",
        statusBarEmojiPackId = "troll_0001",
        statusBarPinPackId = "troll_0001",
    ),
    StyleUi(
        id = "moonrise",
        preview = R.drawable.bg_status_1_part2,
        name = "Moonrise",
        installs = "168",
        previewBackground = listOf(Color(0xFF2B2170), Color(0xFF8A6BF0)),
        category = StyleCategory.Money,
        statusBarBackgroundId = "moonrise",
        statusBarEmojiPackId = "troll_0002",
        statusBarPinPackId = "troll_0002",
    ),
    StyleUi(
        id = "skyline",
        preview = R.drawable.bg_status_2_part1,
        name = "Skyline",
        installs = "205",
        previewBackground = listOf(Color(0xFF1F2F6B), Color(0xFF5B8BE0)),
        category = StyleCategory.Trending,
        statusBarBackgroundId = "skyline",
        statusBarEmojiPackId = "troll_0003",
        statusBarPinPackId = "troll_0003",
    ),
    StyleUi(
        id = "dusk",
        preview = R.drawable.bg_status_2_part2,
        name = "Dusk",
        installs = "137",
        previewBackground = listOf(Color(0xFF3A2A7A), Color(0xFF8F6BE0)),
        category = StyleCategory.New,
        statusBarBackgroundId = "dusk",
        statusBarEmojiPackId = "troll_0004",
        statusBarPinPackId = "troll_0004",
    ),
    StyleUi(
        id = "harbor",
        preview = R.drawable.bg_status_3_part1,
        name = "Harbor",
        installs = "259",
        previewBackground = listOf(Color(0xFF1E3A6B), Color(0xFF4F8BD4)),
        category = StyleCategory.Trending,
        statusBarBackgroundId = "harbor",
        statusBarEmojiPackId = "troll_0005",
        statusBarPinPackId = "troll_0005",
    ),
    StyleUi(
        id = "daybreak",
        preview = R.drawable.bg_status_3_part2,
        name = "Daybreak",
        installs = "112",
        previewBackground = listOf(Color(0xFF2F6BA8), Color(0xFF9FD4E8)),
        category = StyleCategory.Cute,
        statusBarBackgroundId = "daybreak",
        statusBarEmojiPackId = "troll_0006",
        statusBarPinPackId = "troll_0006",
    ),
)

/**
 * Pool chung cho tìm kiếm, trending và [findStyle] — cả 2 khối gộp lại.
 * Theme pin đứng trước nên bảng trending chính là 6 nền.
 */
val homeStyles = batteryThemeStyles + chargingPinStyles

fun stylesOf(section: StyleSection): List<StyleUi> = when (section) {
    StyleSection.BatteryTheme -> batteryThemeStyles
    StyleSection.ChargingPin -> chargingPinStyles
}

/**
 * Khối gốc của 1 style. Cần vì style đi ra khỏi Home (search, thư viện, "MORE LIKE THIS")
 * thì chỗ bấm không còn biết nó thuộc khối nào — hỏi chính dữ liệu thay vì đoán theo màn.
 * Id lạ (show DIY tự tạo) coi như charging pin.
 */
val StyleUi.section: StyleSection
    get() = if (batteryThemeStyles.any { it.id == id }) {
        StyleSection.BatteryTheme
    } else {
        StyleSection.ChargingPin
    }
