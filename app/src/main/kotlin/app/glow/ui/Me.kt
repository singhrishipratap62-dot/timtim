package app.glow.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.glow.BuildConfig
import app.glow.Snapshot
import app.glow.core.Outfit
import app.glow.core.Plan
import app.glow.core.SettingChange
import app.glow.core.StrictMode
import app.glow.data.Settings
import app.glow.graph
import app.glow.money.BuyResult
import app.glow.service.GuardService
import java.time.LocalDate

fun outfitName(o: Outfit) = when (o) { Outfit.PLAIN -> "Just me"; Outfit.SCARF -> "Muffler"; Outfit.TOPPER -> "Topper cap"; Outfit.ASTRONAUT -> "Astronaut" }

@Composable
fun Me(s: Settings, snap: Snapshot, openPro: () -> Unit) {
    val c = LocalContext.current
    val g = c.graph
    val mine = Outfit.unlocked(snap.streak.best, s.isPro)
    var note by remember { mutableStateOf<String?>(null) }

    if (!s.isPro) Card(color = Night.raised, onClick = openPro) {
        Title("Get Pro")
        Body("No ads, every app you want, strict mode and all outfits.")
    } else Card { Title("You have Pro"); Body("Thank you for keeping the light on.") }

    Text("Outfits", style = MaterialTheme.typography.headlineMedium)
    Body("Earn them with streaks. Once earned, they stay yours.")
    Outfit.entries.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
            pair.forEach { o ->
                val open = o in mine
                Card(Modifier.weight(1f), if (s.outfit == o) Night.raised else Night.card, { if (open) g.store.update { it.copy(outfit = o) } else openPro() }) {
                    Mascot(90, o, Modifier.fillMaxWidth().height(110.dp).alpha(if (open) 1f else 0.45f), animate = false)
                    Title(outfitName(o))
                    Body(if (s.outfit == o) "Wearing it" else if (open) "Tap to wear" else "${o.streakDays} day streak")
                }
            }
        }
    }

    Text("Settings", style = MaterialTheme.typography.headlineMedium)
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Title("Strict mode"); Body("While a block is running, limits can only get tighter. You can always uninstall the app.") }
            Switch(s.strict && s.isPro, { on ->
                note = null
                when {
                    !Plan.strictAvailable(s.isPro) -> openPro()
                    !on && !StrictMode.allows(SettingChange.StrictOff, s.strict, snap.rule) -> note = "Not while a block is running."
                    else -> g.store.update { it.copy(strict = on) }
                }
            })
        }
        note?.let { Body(it, color = Night.coral) }
    }
    Text("Permissions", style = MaterialTheme.typography.titleMedium)
    AccessList(rememberAccess())
    Body(if (GuardService.running) "The guard is running." else "The guard is not running. Turn on the permissions above, then open the app again.")

    var confirm by remember { mutableStateOf(false) }
    val lockedNow = snap.rule != null && (s.strict || s.session?.isLock == true)
    SoftButton("Delete all my data", enabled = !lockedNow) { confirm = true }
    if (confirm) AlertDialog(
        { confirm = false },
        confirmButton = { TextButton({ confirm = false; g.history.clear(); g.store.wipe(LocalDate.now().toEpochDay()); g.engine.refresh() }) { Text("Delete", color = Night.coral) } },
        dismissButton = { TextButton({ confirm = false }) { Text("Keep it") } },
        title = { Text("Delete everything?") },
        text = { Text("Your apps, limits, streak and past days go away for good, and you start fresh. Purchases stay with your Google account.") },
        containerColor = Night.card,
    )
    if (BuildConfig.PRIVACY_URL.isNotEmpty()) QuietButton("Privacy policy", Modifier.fillMaxWidth()) { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.PRIVACY_URL))) }
    if (BuildConfig.SUPPORT_EMAIL.isNotEmpty()) QuietButton("Write to us", Modifier.fillMaxWidth()) { runCatching { c.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${BuildConfig.SUPPORT_EMAIL}"))) } }
}

@Composable
fun Paywall(s: Settings, close: () -> Unit) {
    val activity = androidx.activity.compose.LocalActivity.current ?: return
    val billing = activity.graph.billing
    val prices by billing.prices.collectAsState()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var pick by remember { mutableStateOf(Plan.ANNUAL) }
    val result: (BuyResult) -> Unit = { r ->
        busy = false
        when (r) { BuyResult.Done -> if (activity.graph.store.now.isPro) close() else message = "No Pro purchase was found on this Google account."; BuyResult.Cancelled -> Unit; is BuyResult.Failed -> message = r.message }
    }
    Page(Modifier.fillMaxSize().safeDrawingPadding()) {
        Mascot(96, Outfit.ASTRONAUT, Modifier.fillMaxWidth().height(140.dp))
        Text("${BuildConfig.APP_NAME} Pro", style = MaterialTheme.typography.headlineMedium)
        listOf("Limit as many apps as you like", "No ads: breathe for 15 seconds instead", "Strict mode for days you don't trust yourself", "As many focus hours as you need", "Every outfit, right away").forEach { Text("✦  $it", style = MaterialTheme.typography.bodyLarge) }
        if (s.isPro) Card { Title("You already have Pro") }
        else {
            Pick("${prices[Plan.ANNUAL] ?: "..."} a year", "Renews every year until you cancel", pick == Plan.ANNUAL) { pick = Plan.ANNUAL }
            Pick("${prices[Plan.MONTHLY] ?: "..."} a month", "Renews every month until you cancel", pick == Plan.MONTHLY) { pick = Plan.MONTHLY }
            Pick("${prices[Plan.LIFETIME] ?: "..."} once", "Pay one time, keep it", pick == Plan.LIFETIME) { pick = Plan.LIFETIME }
            BigButton(if (busy) "One moment..." else "Continue", Modifier.padding(top = 4.dp), enabled = !busy && billing.available) { busy = true; message = null; billing.buy(activity, pick, result) }
            message?.let { Body(it, color = Night.coral) }
            if (billing.simulated) Body("Test build: no real money is charged.")
            if (!billing.available) Body("Purchases are not set up in this version.")
            Body("Payment goes through Google Play. Cancel any time in Play Store > Payments & subscriptions.")
            QuietButton("Restore my purchase", Modifier.fillMaxWidth()) { busy = true; message = null; billing.restore(result) }
        }
        QuietButton("Not now", Modifier.fillMaxWidth(), close)
    }
}
