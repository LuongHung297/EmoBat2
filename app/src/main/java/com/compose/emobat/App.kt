package com.compose.emobat

import android.app.Application
import com.gsx.googleadcompose.GlobalVariables
import com.gsx.googleadcompose.GoogleAds.AdmOpenResume
import com.gsx.googleadcompose.GoogleIAP.BillingClient
import com.gsx.googleadcompose.data.AdmConfigAdId

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        GlobalVariables.canShowOpenAd = true
        AdmConfigAdId.listBannerAdUnitID             = resources.getStringArray(R.array.banner_ad_unit_id).toList()
        AdmConfigAdId.listInterstitialAdUnitID       = resources.getStringArray(R.array.interstitial_ad_unit_id).toList()
        AdmConfigAdId.listRewardAdUnitID             = resources.getStringArray(R.array.reward_ad_unit_id).toList()
        AdmConfigAdId.listNativeAdUnitID             = resources.getStringArray(R.array.native_ad_unit_id).toList()
        AdmConfigAdId.listOpenAdUnitID               = resources.getStringArray(R.array.open_ad_unit_id).toList()
        BillingClient.enableLogging = true
        BillingClient.init(
            context = this,
            consumableIds = emptyList(),
            nonConsumableIds = listOf(getString(R.string.iap_lifetime)),
            subscriptionIds = listOf(
                getString(R.string.sub_monthly),
                getString(R.string.sub_yearly)
            )
        )


    }

}


