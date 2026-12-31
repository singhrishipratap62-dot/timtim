package app.glow.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.glow.core.BlockReason
import app.glow.core.BreakOption
import app.glow.core.BreakPolicy
import app.glow.core.Lines
import app.glow.graph
import app.glow.money.BuyResult
import kotlinx.coroutines.delay

/** Where a break is earned. This is the app's own screen, so the ad and Google's payment sheet are shown inside our app. */
class BreakActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(android.graphics.Color.TRANSPARENT), SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        val pkg = intent.getStringExtra(PKG).orEmpty()
        val g = graph
        g.ads.start()
        // A pass that was paid for but never used (app killed, call came in) is handed over first
        if (g.engine.redeemPasses(g.billing.passes.value)) return openApp(pkg)
        setContent { GlowTheme { Screen(pkg) } }
    }

    @Composable
    private fun Screen(pkg: String) {
        val g = graph
        val s by g.store.settings.collectAsState()
        val snap by g.engine.snapshot.collectAsState()
        val adReady by g.ads.rewardedReady.collectAsState()
        val prices by g.billing.prices.collectAsState()
        val reason = snap.rule ?: remember { BlockReason.entries.firstOrNull { it.name == intent.getStringExtra(REASON) } } ?: BlockReason.BUDGET_SPENT
        var slow by rememberSaveable { mutableStateOf(false) }
        var breathe by rememberSaveable { mutableIntStateOf(0) }
        var message by remember { mutableStateOf<String?>(null) }
        var busy by remember { mutableStateOf(false) }
        val app = remember { g.device.label(pkg) }

        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            Arrangement.Center, Alignment.CenterHorizontally,
        ) {
            when {
                breathe > 0 -> Breathe(breathe) { breathe = 0; if (!slow) { g.engine.grantBreak(BreakPolicy.BREAK_MINUTES); openApp(pkg) } }
                slow -> TypeIt { g.engine.grantBreak(BreakPolicy.SLOW_BREAK_MINUTES); openApp(pkg) }
                else -> {
                    Mascot(snap.score, s.outfit, Modifier.fillMaxWidth().height(170.dp))
                    Text(if (reason == BlockReason.FOCUS_LOCK) "Leave the lock?" else "Take a short break?", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Body(
                        when {
                            reason == BlockReason.FOCUS_LOCK -> "You set this up before you started. Both ways out are fine."
                            snap.breaksToday >= BreakPolicy.MAX_BREAKS_PER_DAY -> "Today's ${BreakPolicy.MAX_BREAKS_PER_DAY} quick breaks are done. The slow one still works."
                            else -> "Pick how you want to open $app."
                        },
                        align = TextAlign.Center,
                    )
                    Spacer(Modifier.height(24.dp))
                    val exitLeft = s.session?.let { x -> everySecond(x) { x.slowExitRemainingMs(g.device.stamp()) } }
                    BreakPolicy.options(reason, s.session, s.isPro, adReady, snap.breaksToday).forEach { o ->
                        when (o) {
                            is BreakOption.WatchAd -> SoftButton("Watch an ad for ${o.minutes} minutes", enabled = !busy) {
                                busy = true
                                g.ads.showRewarded(this@BreakActivity) { earned ->
                                    busy = false
                                    if (earned) { g.engine.grantBreak(o.minutes); openApp(pkg) } else message = "The video did not finish, so no break this time. You can try again."
                                }
                            }
                            is BreakOption.Breathe -> SoftButton("Breathe ${o.seconds} seconds for ${o.minutes} minutes") { breathe = o.seconds }
                            is BreakOption.SlowUnlock -> SoftButton("Free: breathe 1 minute for ${o.minutes} minutes") { slow = true; breathe = o.seconds }
                            is BreakOption.BuyPass -> SoftButton("Pay ${prices[o.pledge.productId] ?: "₹${o.pledge.rupees}"} for ${o.minutes} minutes", enabled = !busy && g.billing.available) {
                                busy = true
                                g.billing.buy(this@BreakActivity, o.pledge.productId) { r ->
                                    busy = false
                                    when (r) {
                                        BuyResult.Done -> if (g.engine.redeemPasses(g.billing.passes.value)) openApp(pkg) else message = "Google is still confirming the payment. Your break is safe. Open this screen again once it is through."
                                        BuyResult.Cancelled -> Unit
                                        is BuyResult.Failed -> message = r.message
                                    }
                                }
                            }
                            is BreakOption.SlowExit -> when {
                                exitLeft == null -> SoftButton("Free: end the lock in 10 minutes") { g.engine.requestSlowExit() }
                                exitLeft > 0 -> Card { Title("The lock ends in ${clockText(exitLeft)}"); Body("You can leave this screen. It keeps counting.") }
                                else -> SoftButton("End the lock now") { if (g.engine.stopSession()) openApp(pkg) }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    message?.let { Body(it, color = Night.coral, align = TextAlign.Center) }
                    if (reason == BlockReason.FOCUS_LOCK && g.billing.simulated) Body("Test build: no real money is charged.", align = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    // Every way out looks the same, so paying is never the pushed choice. Staying is.
                    BigButton("Stay focused") { home() }
                }
            }
        }
        // A pass confirmed late (slow UPI) lands here
        val passes by g.billing.passes.collectAsState()
        LaunchedEffect(passes) { if (!busy && g.engine.redeemPasses(passes)) openApp(pkg) }
    }

    private fun openApp(pkg: String) {
        packageManager.getLaunchIntentForPackage(pkg)?.let { startActivity(it) }
        finish()
    }

    private fun home() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    companion object {
        private const val PKG = "pkg"
        private const val REASON = "reason"
        fun intent(c: Context, pkg: String, reason: BlockReason) = Intent(c, BreakActivity::class.java).putExtra(PKG, pkg).putExtra(REASON, reason.name)
    }
}

@Composable
private fun Breathe(seconds: Int, done: () -> Unit) {
    var left by rememberSaveable { mutableIntStateOf(seconds) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(Unit) {
        while (left > 0) {
            delay(1000)
            if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) left-- // only counts while you look at it
        }
        done()
    }
    val step = (seconds - left) % 8
    Text(if (step < 4) "Saans andar" else "Saans bahar", style = MaterialTheme.typography.headlineMedium)
    Mascot(if (step < 4) 95 else 65, app.glow.core.Outfit.PLAIN, Modifier.fillMaxWidth().height(240.dp))
    Text("$left", style = MaterialTheme.typography.displayMedium, color = Night.amber)
    Body("Stay on this screen until it reaches zero.")
}

@Composable
private fun TypeIt(done: () -> Unit) {
    val target = remember { Lines.typingSentences.random() }
    var text by rememberSaveable { mutableStateOf("") }
    fun clean(t: String) = t.lowercase().filter { it.isLetter() || it == ' ' }.split(" ").filter { it.isNotEmpty() }.joinToString(" ")
    Text("Type this to open", style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(16.dp))
    Card { Title(target) }
    Spacer(Modifier.height(16.dp))
    OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), label = { Text("Your sentence") })
    Spacer(Modifier.height(16.dp))
    BigButton("Open for ${BreakPolicy.SLOW_BREAK_MINUTES} minutes", enabled = clean(text) == clean(target), onClick = done)
}
