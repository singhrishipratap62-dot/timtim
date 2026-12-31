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
import app.glow.R
import app.glow.Snapshot
import app.glow.core.Outfit
import app.glow.core.Plan
import app.glow.core.SettingChange
import app.glow.core.StrictMode
import app.glow.data.Settings
import app.glow.graph
import app.glow.money.BuyResult
import app.glow.service.GuardService
import app.glow.tr
import java.time.LocalDate

fun outfitName(o: Outfit) = when (o) { Outfit.PLAIN -> tr(R.string.outfit_plain); Outfit.SCARF -> tr(R.string.outfit_scarf); Outfit.TOPPER -> tr(R.string.outfit_topper); Outfit.ASTRONAUT -> tr(R.string.outfit_astronaut) }

@Composable
fun Me(s: Settings, snap: Snapshot, openPro: () -> Unit) {
    val c = LocalContext.current
    val g = c.graph
    val mine = Outfit.unlocked(snap.streak.best, s.isPro)
    var note by remember { mutableStateOf<String?>(null) }

    if (!s.isPro) Card(color = Night.raised, onClick = openPro) {
        Title(tr(R.string.pro_get))
        Body(tr(R.string.pro_get_text))
    } else Card { Title(tr(R.string.pro_have)); Body(tr(R.string.pro_thanks)) }

    Text(tr(R.string.outfits), style = MaterialTheme.typography.headlineMedium)
    Body(tr(R.string.outfits_text))
    Outfit.entries.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
            pair.forEach { o ->
                val open = o in mine
                Card(Modifier.weight(1f), if (s.outfit == o) Night.raised else Night.card, { if (open) g.store.update { it.copy(outfit = o) } else openPro() }) {
                    Mascot(90, o, Modifier.fillMaxWidth().height(110.dp).alpha(if (open) 1f else 0.45f), animate = false)
                    Title(outfitName(o))
                    Body(if (s.outfit == o) tr(R.string.outfit_wearing) else if (open) tr(R.string.outfit_wear) else tr(R.string.outfit_needs, o.streakDays))
                }
            }
        }
    }

    Text(tr(R.string.settings), style = MaterialTheme.typography.headlineMedium)
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Title(tr(R.string.strict)); Body(tr(R.string.strict_text)) }
            Switch(s.strict && s.isPro, { on ->
                note = null
                when {
                    !Plan.strictAvailable(s.isPro) -> openPro()
                    !on && !StrictMode.allows(SettingChange.StrictOff, s.strict, snap.rule) -> note = tr(R.string.locked_short)
                    else -> g.store.update { it.copy(strict = on) }
                }
            })
        }
        note?.let { Body(it, color = Night.coral) }
    }
    Text(tr(R.string.talk_title, BuildConfig.MASCOT), style = MaterialTheme.typography.titleMedium)
    TalkPicker(s.talk) { x -> g.store.update { it.copy(talk = x) } }
    if (canPickLanguage()) SoftButton(tr(R.string.app_language)) { openLanguage(c) }
    Text(tr(R.string.permissions), style = MaterialTheme.typography.titleMedium)
    AccessList(rememberAccess())
    Body(if (GuardService.running) tr(R.string.guard_on) else tr(R.string.guard_off))

    var confirm by remember { mutableStateOf(false) }
    val lockedNow = snap.rule != null && (s.strict || s.session?.isLock == true)
    SoftButton(tr(R.string.wipe), enabled = !lockedNow) { confirm = true }
    if (confirm) AlertDialog(
        { confirm = false },
        confirmButton = { TextButton({ confirm = false; g.history.clear(); g.store.wipe(LocalDate.now().toEpochDay()); g.engine.refresh() }) { Text(tr(R.string.delete), color = Night.coral) } },
        dismissButton = { TextButton({ confirm = false }) { Text(tr(R.string.wipe_no)) } },
        title = { Text(tr(R.string.wipe_title)) },
        text = { Text(tr(R.string.wipe_text)) },
        containerColor = Night.card,
    )
    if (BuildConfig.PRIVACY_URL.isNotEmpty()) QuietButton(tr(R.string.privacy), Modifier.fillMaxWidth()) { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.PRIVACY_URL))) }
    if (BuildConfig.SUPPORT_EMAIL.isNotEmpty()) QuietButton(tr(R.string.write_us), Modifier.fillMaxWidth()) { runCatching { c.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${BuildConfig.SUPPORT_EMAIL}"))) } }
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
        when (r) { BuyResult.Done -> if (activity.graph.store.now.isPro) close() else message = tr(R.string.restore_none); BuyResult.Cancelled -> Unit; is BuyResult.Failed -> message = r.message }
    }
    Page(Modifier.fillMaxSize().safeDrawingPadding()) {
        Mascot(96, Outfit.ASTRONAUT, Modifier.fillMaxWidth().height(140.dp))
        Text("${BuildConfig.APP_NAME} Pro", style = MaterialTheme.typography.headlineMedium)
        listOf(tr(R.string.pro_line_apps), tr(R.string.pro_line_ads), tr(R.string.pro_line_strict), tr(R.string.pro_line_hours), tr(R.string.pro_line_outfits)).forEach { Text("✦  $it", style = MaterialTheme.typography.bodyLarge) }
        if (s.isPro) Card { Title(tr(R.string.pro_already)) }
        else {
            Pick(tr(R.string.price_year, prices[Plan.ANNUAL] ?: "..."), tr(R.string.renews_year), pick == Plan.ANNUAL) { pick = Plan.ANNUAL }
            Pick(tr(R.string.price_month, prices[Plan.MONTHLY] ?: "..."), tr(R.string.renews_month), pick == Plan.MONTHLY) { pick = Plan.MONTHLY }
            Pick(tr(R.string.price_once, prices[Plan.LIFETIME] ?: "..."), tr(R.string.pay_once), pick == Plan.LIFETIME) { pick = Plan.LIFETIME }
            BigButton(if (busy) tr(R.string.one_moment) else tr(R.string.continue_label), Modifier.padding(top = 4.dp), enabled = !busy && billing.available) { busy = true; message = null; billing.buy(activity, pick, result) }
            message?.let { Body(it, color = Night.coral) }
            if (billing.simulated) Body(tr(R.string.test_no_charge))
            if (!billing.available) Body(tr(R.string.buy_not_set_up))
            Body(tr(R.string.play_terms))
            QuietButton(tr(R.string.restore), Modifier.fillMaxWidth()) { busy = true; message = null; billing.restore(result) }
        }
        QuietButton(tr(R.string.not_now), Modifier.fillMaxWidth(), close)
    }
}
