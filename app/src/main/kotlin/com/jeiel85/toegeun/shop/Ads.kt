package com.jeiel85.toegeun.shop

import android.app.Activity
import android.os.Handler
import android.os.Looper
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.libraries.ads.mobile.sdk.rewarded.OnUserEarnedRewardListener
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback
import kotlin.concurrent.thread

/**
 * Google's sample ids: they serve test ads only, to anyone, and earn nothing. The game has no AdMob app of its own yet;
 * when it has, its ids go here (and the consent that Europe asks for has to be asked before the first ad: see BACKLOG.md).
 */
private const val ADS_APP = "ca-app-pub-3940256099942544~3347511713"
private const val ADS_REWARD = "ca-app-pub-3940256099942544/5224354917"
/** An ad that could not be had is asked for again after so long. */
private const val AGAIN = 30_000L

/**
 * Google's ads: only the kind that somebody chooses to watch for something. No ad ever comes up by itself in this game. Nothing of it is started while the ads are bought off (`free`).
 * All of it runs on the main thread. `tell`, if given, is told what happens ("ads ready", "ads reward loaded", "ads reward earned", …).
 */
class PlayAds(private val activity: Activity, private val free: () -> Boolean, private val tell: ((String) -> Unit)? = null) {
    private val main = Handler(Looper.getMainLooper())
    private var started = false
    private var ready = false
    private var gift: RewardedAd? = null
    private var askingGift = false
    /** Whether an ad with a reward can be shown (read from the game's own thread too). */
    @Volatile var hasGift = false; private set

    /** Starts the ads, once, and off the main thread as their maker asks. */
    fun start() {
        if (started || free()) return
        started = true
        thread(name = "ads") {
            MobileAds.initialize(activity.applicationContext, InitializationConfig.Builder(ADS_APP).build())
            main.post { ready = true; tell?.invoke("ads ready"); load() }
        }
    }
    private fun has(ad: RewardedAd?) { gift = ad; hasGift = ad != null }

    /** Gets the next ads ready, unless they are. (The answers come on threads of their own: each is taken to the main thread.) */
    private fun load() {
        if (!ready || free()) return
        if (gift == null && !askingGift) {
            askingGift = true
            RewardedAd.load(AdRequest.Builder(ADS_REWARD).build(), object : AdLoadCallback<RewardedAd> {
                override fun onAdLoaded(ad: RewardedAd) { main.post { has(ad); askingGift = false; tell?.invoke("ads reward loaded") } }
                override fun onAdFailedToLoad(adError: LoadAdError) { main.post { askingGift = false; tell?.invoke("ads reward none ${adError.code}"); main.postDelayed({ load() }, AGAIN) } }
            })
        }
    }

    /** Shows the ad with a reward; `then` is told, once it is closed, whether the reward was earned. */
    fun watch(then: (Boolean) -> Unit) {
        val ad = gift; if (ad == null) { then(false); load(); return }
        has(null)
        var earned = false; var gone = false
        fun on() { main.post { if (!gone) { gone = true; tell?.invoke("ads reward closed $earned"); then(earned); load() } } }
        ad.adEventCallback = object : RewardedAdEventCallback {
            override fun onAdShowedFullScreenContent() { tell?.invoke("ads reward shown") }
            override fun onAdDismissedFullScreenContent() = on()
            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) = on()
        }
        ad.show(activity, OnUserEarnedRewardListener { main.post { earned = true; tell?.invoke("ads reward earned") } })
    }
}
