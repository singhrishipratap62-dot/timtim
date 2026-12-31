package app.glow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.glow.BuildConfig
import app.glow.Snapshot
import app.glow.core.GlowStage
import app.glow.core.Plan
import app.glow.core.UsageCalculator
import app.glow.data.Settings
import app.glow.graph
import app.glow.money.Banner
import app.glow.share.ShareCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.format.TextStyle
import java.util.Locale

private fun mood(s: GlowStage) = when (s) {
    GlowStage.BRIGHT -> "Poori roshni. Aise hi chalte raho."
    GlowStage.STEADY -> "Achha chal raha hai."
    GlowStage.FLICKER -> "Thoda jhilmila raha hoon. Dekh lena."
    GlowStage.DIM -> "Roshni kam ho rahi hai yaar."
    GlowStage.EMBER -> "Bas ek chingaari bachi hai. Kal phir se."
}

@Composable
fun Home(s: Settings, snap: Snapshot, openLimits: () -> Unit, openFocus: () -> Unit, openFeeds: () -> Unit) {
    val c = LocalContext.current
    val access = rememberAccess()
    if (!access.essentials) Card(color = Night.raised) {
        Title("I can't watch your limits yet")
        Body("Turn these on and I'll start counting.")
        Column(Modifier.padding(top = 12.dp), Arrangement.spacedBy(10.dp)) {
            if (!access.usage) SoftButton("Turn on usage access") { openUsageAccess(c) }
            if (!access.overlay) SoftButton("Turn on display over apps") { openOverlayAccess(c) }
        }
    }
    if (access.showRestrictedHelp) RestrictedHelp()
    if (s.feedsOn && !rememberFeedAccess().on) Card(color = Night.raised, onClick = openFeeds) {
        Title("Short videos are not covered")
        Body("Android's switch for it is off. Tap to turn it on.")
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Mascot(snap.score, s.outfit, Modifier.fillMaxWidth().height(230.dp))
        Text("${snap.score}%", style = MaterialTheme.typography.displayMedium, color = Night.amber)
        Title(stageText(snap.stage))
        Body(mood(snap.stage), align = TextAlign.Center)
    }
    if (s.apps.isEmpty()) BigButton("Choose apps to limit", onClick = openLimits)
    else {
        Card(onClick = openLimits) {
            val left = (s.budgetMinutes - snap.usedMinutes).coerceAtLeast(0)
            Title(if (left == 0) "Today's limit is used up" else "${minutesText(left)} left today")
            Bar(snap.usedMinutes.toFloat() / s.budgetMinutes, Modifier.padding(vertical = 10.dp), if (left == 0) Night.coral else Night.mint)
            Body("${minutesText(snap.usedMinutes)} of ${minutesText(s.budgetMinutes)} used")
            val active = Plan.activeApps(s.apps, s.isPro)
            snap.perApp.filterKeys { it in active }.filterValues { it >= 60_000 }.entries.sortedByDescending { it.value }.take(4).forEach { (pkg, ms) ->
                Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Text(remember(pkg) { c.graph.device.label(pkg) }, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Body(minutesText(UsageCalculator.minutes(ms)))
                }
            }
        }
        BigButton(if (s.session != null) "See my focus session" else "Start a focus session", onClick = openFocus)
    }
    Card {
        Title(if (snap.streak.current == 0) "Your streak starts with today" else "${snap.streak.current} day streak")
        Body("Best so far: ${snap.streak.best}. A day counts when you stay inside your limit.")
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), Arrangement.SpaceBetween) {
            snap.week.forEach { d ->
                val today = d.day == snap.day
                val good = d.tracked && d.usedMs <= (d.budgetMinutes + 5) * 60_000L
                val what = if (today) "today" else if (!d.tracked) "not tracked" else if (good) "inside the limit" else "over the limit"
                Column(
                    Modifier.semantics(mergeDescendants = true) { contentDescription = "${d.day.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)}, $what" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.width(26.dp).height(26.dp).background(if (today) Night.amber else if (!d.tracked) Night.raised else if (good) Night.mint else Night.coral, RoundedCornerShape(9.dp)))
                    Text(d.day.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.ENGLISH), color = Night.muted, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
    val scope = rememberCoroutineScope()
    var withTime by rememberSaveable { mutableStateOf(false) }
    Card {
        Title("Show off your glow")
        Body("A picture for your WhatsApp Status or Story. It never names your apps.")
        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Body("Include my minutes", Modifier.weight(1f))
            androidx.compose.material3.Switch(withTime, { withTime = it })
        }
        SoftButton("Share picture") { scope.launch(Dispatchers.Default) { ShareCard.share(c, snap, s.outfit, withTime) } }
    }
    if (Plan.showsAds(s.isPro)) Banner()
    Body("${BuildConfig.APP_NAME} ${BuildConfig.VERSION_NAME}", Modifier.fillMaxWidth(), align = TextAlign.Center)
}
