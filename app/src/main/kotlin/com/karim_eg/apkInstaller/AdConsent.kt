package com.karim_eg.apkInstaller

import android.app.Activity
import android.os.Bundle
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Google UMP consent, and the ad request that consent decides.
 *
 * The Mobile Ads SDK starts on the first [gather], whatever the consent state. Starting it does not request an ad, and
 * consent decides whether an ad may be personalised, not whether the app may ask for one: until consent allows
 * personalised ads every request carries "npa", the non-personalised request Google allows without it. It used to
 * start only from inside the consent answer, so a fresh install whose consent update failed never started the SDK at
 * all - the started flag was already set, every later call only refreshed consent, and the session had no ads.
 */
object AdConsent {
    private val started = AtomicBoolean(false)
    /** True once ads may be requested. They may from the first gather: non-personalised until consent says otherwise. */
    private val _canRequestAds = MutableStateFlow(false)
    val canRequestAds: StateFlow<Boolean> = _canRequestAds.asStateFlow()
    /** True once consent allows a personalised ad. */
    private val _personalisedAds = MutableStateFlow(false)
    val personalisedAds: StateFlow<Boolean> = _personalisedAds.asStateFlow()
    private val _privacyRequired = MutableStateFlow(false)
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyRequired.asStateFlow()

    /**
     * The request every slot uses: personalised once consent allows it, non-personalised ("npa") until then. "npa" is
     * read from the AdMob adapter's network extras, which is the documented way to ask for a non-personalised ad.
     */
    fun adRequest(): AdRequest {
        if (_personalisedAds.value) return AdRequest.Builder().build()
        val extras = Bundle().apply { putString("npa", "1") }
        return AdRequest.Builder().addNetworkExtrasBundle(AdMobAdapter::class.java, extras).build()
    }

    fun gather(activity: Activity) {
        start(activity)
        val info = UserMessagingPlatform.getConsentInformation(activity)
        val params = ConsentRequestParameters.Builder().build()
        // A previous session may already allow personalised ads: apply that right away, then refresh.
        update(activity, info)
        info.requestConsentInfoUpdate(activity, params, {
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                update(activity, info)
            }
        }, { update(activity, info) })
    }

    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) {
            update(activity, UserMessagingPlatform.getConsentInformation(activity))
        }
    }

    /** Starts the SDK once per process, on its own thread, without waiting for consent. */
    private fun start(activity: Activity) {
        if (!started.compareAndSet(false, true)) return
        val ctx = activity.applicationContext
        Thread { MobileAds.initialize(ctx) {} }.start()
    }

    private fun update(activity: Activity, info: ConsentInformation) {
        _privacyRequired.value =
            info.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        _personalisedAds.value = info.canRequestAds()
        // Ads may be requested from the first call; consent only decides whether they are personalised.
        _canRequestAds.value = true
    }
}
