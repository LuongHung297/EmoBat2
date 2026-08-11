package com.compose.emobat.firebase

import com.compose.photoeditor.firebase.RemoteConfigs
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import com.gsx.googleadcompose.data.AdmConfigAdId
import com.gsx.googleadcompose.utils.PreferencesManager

enum class SHOW_TYPE { AD_ONLY, ALL }

object firebaseRequest {

    fun request(onDoneFetch: () -> Unit) {
        val remoteConfig = FirebaseRemoteConfig.getInstance()
        val settings = remoteConfigSettings { minimumFetchIntervalInSeconds = 0 }
        remoteConfig.setConfigSettingsAsync(settings)
        remoteConfig.setDefaultsAsync(RemoteConfigs.defaults)
        remoteConfig.fetchAndActivate().addOnCompleteListener {
            runCatching {
                PreferencesManager.getInstance().removeAds(remoteConfig.getBoolean("set_remove_ads"))
                applyKillSwitches()
                onDoneFetch.invoke()

            }

        }

    }

    /**
     * Empties the ad unit lists App.onCreate filled, for whichever formats the console turned
     * off. Nothing to load, so nothing loads — no call site has to remember to ask.
     *
     * Here rather than in App.onCreate because the flags are only worth anything after the
     * fetch; read before it, they are the in-app defaults, which are all on.
     */
    private fun applyKillSwitches() {
        if (!RemoteConfigs.interAds) AdmConfigAdId.listInterstitialAdUnitID = emptyList()
        if (!RemoteConfigs.bannerAds) AdmConfigAdId.listBannerAdUnitID = emptyList()
        if (!RemoteConfigs.nativeAds) AdmConfigAdId.listNativeAdUnitID = emptyList()
        if (!RemoteConfigs.appOpenAds) AdmConfigAdId.listOpenAdUnitID = emptyList()
    }
}
