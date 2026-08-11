package com.compose.photoeditor.firebase

import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.gsx.googleadcompose.GoogleAds.nativead.NativeLayout

/**
 * Every key the app reads from Remote Config, and what each one does.
 *
 * [defaults] is what runs before the first fetch and after a failed one — the shipped behaviour,
 * not placeholders. Sizes are [NativeLayout] ordinals: 0 NORMAL, 1 SMALL, 2 SMALL_2,
 * 3 COLLAPSIBLE, 4 FULL.
 */
object RemoteConfigs {

    val defaults: Map<String, Any> = mapOf(
        // Kill switches. Off empties that format's ad unit list, so nothing can load anywhere.
        "inter_ads_enabled" to true,
        "banner_ads_enabled" to true,
        "native_ads_enabled" to true,   // also skips the splash preload of the onboarding run
        "appopen_ads_enabled" to true,  // splash ad and the return-from-background ad

        // Language screen: the native under the list, and the button under that
        "setAds_language_native_enabled" to true,
        "language_native_size" to 1L,
        "show_btn_continue_language" to true,

        // Wide "Continue" button instead of the arrow. Onboard steps in order:
        // ob0 language, ob1 language-selected, ob2..3 questions, ob4 full-page ad,
        // ob5..7 the three feature pages.
        "show_btn_continue_ob0" to true,
        "show_btn_continue_ob1" to true,
        "show_btn_continue_ob2" to true,
        "show_btn_continue_ob3" to true,
        "show_btn_continue_ob4" to true,
        "show_btn_continue_ob5" to true,
        "show_btn_continue_ob6" to true,
        "show_btn_continue_ob7" to true,

        // Native on that page. The full-page ad page swaps to a Continue button when off,
        // otherwise there would be nothing to look at and nothing to tap.
        "setAds_onboard_native_0_enabled" to true,
        "setAds_onboard_native_1_enabled" to true,
        "setAds_onboard_native_2_enabled" to true,
        "setAds_onboard_native_3_enabled" to true,
        "setAds_onboard_native_4_enabled" to true,
        "setAds_onboard_native_5_enabled" to true,
        "setAds_onboard_native_6_enabled" to true,
        "setAds_onboard_native_7_enabled" to true,

        // Which layout that page's native uses
        "onboard_native_size_0" to 1L,
        "onboard_native_size_1" to 1L,
        "onboard_native_size_2" to 1L,
        "onboard_native_size_3" to 1L,
        "onboard_native_size_4" to 1L,
        "onboard_native_size_5" to 1L,
        "onboard_native_size_6" to 1L,
        "onboard_native_size_7" to 1L
    )

    private val rc: FirebaseRemoteConfig get() = FirebaseRemoteConfig.getInstance()

    val interAds: Boolean get() = rc.getBoolean("inter_ads_enabled")
    val bannerAds: Boolean get() = rc.getBoolean("banner_ads_enabled")
    val nativeAds: Boolean get() = rc.getBoolean("native_ads_enabled")
    val appOpenAds: Boolean get() = rc.getBoolean("appopen_ads_enabled")

    fun showContinue(page: Int): Boolean = bool("show_btn_continue_ob$page")

    fun showContinueLanguage(): Boolean = bool("show_btn_continue_language")

    /**
     * A boolean that survives a missing fetch. [rc] answers false for a key it has never seen,
     * so a flag read before [firebaseRequest] runs — or in a build where Firebase never
     * initialises — would silently mean "off" instead of the shipped behaviour in [defaults].
     */
    private fun bool(key: String): Boolean {
        val fallback = defaults[key] as? Boolean ?: false
        return runCatching {
            val value = rc.getValue(key)
            if (value.source == FirebaseRemoteConfig.VALUE_SOURCE_STATIC) fallback
            else value.asBoolean()
        }.getOrDefault(fallback)
    }

    /** Off whenever natives are off everywhere, so the kill switch needs no per-page edits. */
    fun onboardNativeEnabled(page: Int): Boolean =
        nativeAds && rc.getBoolean("setAds_onboard_native_${page}_enabled")

    fun onboardNativeSize(page: Int): NativeLayout = layout("onboard_native_size_$page")

    fun languageNativeEnabled(): Boolean =
        nativeAds && rc.getBoolean("setAds_language_native_enabled")

    fun languageNativeSize(): NativeLayout = layout("language_native_size")

    /**
     * A number the console can always mistype, so anything out of range reads as NORMAL.
     * Falls back to [defaults] the same way [bool] does, for a key read before the fetch.
     */
    private fun layout(key: String): NativeLayout {
        val ordinal = runCatching {
            val value = rc.getValue(key)
            if (value.source == FirebaseRemoteConfig.VALUE_SOURCE_STATIC) {
                (defaults[key] as? Long) ?: 0L
            } else {
                value.asLong()
            }
        }.getOrDefault(0L)
        return NativeLayout.entries.getOrNull(ordinal.toInt()) ?: NativeLayout.SMALL
    }
}
