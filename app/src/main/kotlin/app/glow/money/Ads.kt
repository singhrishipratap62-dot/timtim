package app.glow.money

import android.app.Activity
import android.app.Application
import android.util.Log
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import app.glow.BuildConfig
import app.glow.core.AgeBand
import app.glow.core.Plan
import app.glow.data.Store
import app.glow.graph
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * AdMob: one opt-in rewarded video for a break, one banner on the home tab. Never on the block
 * screen and never as a surprise. Nothing loads until the age question is answered.
 */
class Ads(private val app: Application, private val store: Store) {
    private val ready = MutableStateFlow(false)
    val rewardedReady: StateFlow<Boolean> = ready
    val started = MutableStateFlow(false)
    private var ad: RewardedAd? = null
    private var loadedAt = 0L
    private var loading = false
    private var startedFor: AgeBand? = null

    private val allowed: Boolean
        get() = store.now.let { it.age != null && Plan.showsAds(it.isPro) && (it.age == AgeBand.ADULT || ADS_FOR_UNDER_18) }

    fun start() {
        if (!allowed) return
        val age = store.now.ageOrYoung
        if (startedFor != age) {
            val young = age == AgeBand.UNDER_18
            MobileAds.setRequestConfiguration(
                RequestConfiguration.Builder()
                    .setTagForUnderAgeOfConsent(if (young) RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE else RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_UNSPECIFIED)
                    .setMaxAdContentRating(if (young) RequestConfiguration.MAX_AD_CONTENT_RATING_PG else RequestConfiguration.MAX_AD_CONTENT_RATING_T)
                    .build(),
            )
            startedFor = age
            MobileAds.initialize(app) { }
            started.value = true
        }
        load()
    }

    private fun load() {
        val stale = System.currentTimeMillis() - loadedAt > 50 * 60_000L // Google expires a loaded ad after an hour
        if (loading || (ad != null && !stale) || !allowed) return
        loading = true
        ad = null
        ready.value = false
        RewardedAd.load(app, BuildConfig.AD_REWARDED, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(loaded: RewardedAd) { loading = false; ad = loaded; loadedAt = System.currentTimeMillis(); ready.value = true }
            override fun onAdFailedToLoad(e: LoadAdError) { loading = false; Log.i("Ads", "No rewarded ad: ${e.message}") }
        })
    }

    /** [done] gets true only if the video was watched to the reward. */
    fun showRewarded(activity: Activity, done: (Boolean) -> Unit) {
        val now = ad ?: return done(false)
        ad = null
        ready.value = false
        var earned = false
        now.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() { load(); done(earned) }
            override fun onAdFailedToShowFullScreenContent(e: AdError) { load(); done(false) }
        }
        now.show(activity) { earned = true }
    }

    companion object {
        /**
         * Set to false to show no ads to anyone under 18. Needs a legal check before May 2027, when
         * India's data protection rules on children start to apply (docs/PRD.md, section 12).
         */
        const val ADS_FOR_UNDER_18 = true
    }
}

@Composable
fun Banner(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val ads = context.graph.ads
    val started by ads.started.collectAsState()
    LaunchedEffect(Unit) { ads.start() }
    if (!started) return
    val width = LocalConfiguration.current.screenWidthDp - 32
    val view = remember(width) {
        AdView(context).apply {
            setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, width))
            adUnitId = BuildConfig.AD_BANNER
            loadAd(AdRequest.Builder().build())
        }
    }
    DisposableEffect(view) { onDispose { view.destroy() } }
    AndroidView({ view }, modifier.fillMaxWidth())
}
