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
import app.glow.R
import app.glow.Snapshot
import app.glow.core.Lines
import app.glow.core.Plan
import app.glow.core.Recap
import app.glow.core.UsageCalculator
import app.glow.data.Settings
import app.glow.graph
import app.glow.locale
import app.glow.money.Banner
import app.glow.share.ShareCard
import app.glow.tr
import app.glow.trn
import java.time.format.TextStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun Home(s: Settings, snap: Snapshot, openLimits: () -> Unit, openFocus: () -> Unit, openFeeds: () -> Unit) {
    val c = LocalContext.current
    val access = rememberAccess()
    if (!access.essentials) Card(color = Night.raised) {
        Title(tr(R.string.home_no_access))
        Body(tr(R.string.home_no_access_text))
        Column(Modifier.padding(top = 12.dp), Arrangement.spacedBy(10.dp)) {
            if (!access.usage) SoftButton(tr(R.string.home_usage)) { openUsageAccess(c) }
            if (!access.overlay) SoftButton(tr(R.string.home_overlay)) { openOverlayAccess(c) }
        }
    }
    if (access.showRestrictedHelp) RestrictedHelp()
    if (s.feedsOn && !rememberFeedAccess().on) Card(color = Night.raised, onClick = openFeeds) {
        Title(tr(R.string.home_feeds_off))
        Body(tr(R.string.home_feeds_off_text))
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Mascot(snap.score, s.outfit, Modifier.fillMaxWidth().height(230.dp))
        Text("${snap.score}%", style = MaterialTheme.typography.displayMedium, color = Night.amber)
        Title(stageText(snap.stage))
        Body(Lines.mood(s.talk, snap.stage), align = TextAlign.Center)
    }
    snap.recap?.let { WeekCard(it) }
    if (s.apps.isEmpty()) BigButton(tr(R.string.home_choose), onClick = openLimits)
    else {
        Card(onClick = openLimits) {
            val left = (s.budgetMinutes - snap.usedMinutes).coerceAtLeast(0)
            Title(if (left == 0) tr(R.string.limit_done) else tr(R.string.left_today, minutesText(left)))
            Bar(snap.usedMinutes.toFloat() / s.budgetMinutes, Modifier.padding(vertical = 10.dp), if (left == 0) Night.coral else Night.mint)
            Body(tr(R.string.home_used, minutesText(snap.usedMinutes), minutesText(s.budgetMinutes)))
            val active = Plan.activeApps(s.apps, s.isPro)
            snap.perApp.filterKeys { it in active }.filterValues { it >= 60_000 }.entries.sortedByDescending { it.value }.take(4).forEach { (pkg, ms) ->
                Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Text(remember(pkg) { c.graph.device.label(pkg) }, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Body(minutesText(UsageCalculator.minutes(ms)))
                }
            }
        }
        BigButton(if (s.session != null) tr(R.string.home_see_session) else tr(R.string.home_start_session), onClick = openFocus)
    }
    Card {
        Title(if (snap.streak.current == 0) tr(R.string.streak_none) else tr(R.string.streak_days, snap.streak.current))
        Body(tr(R.string.streak_best, snap.streak.best))
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), Arrangement.SpaceBetween) {
            snap.week.forEach { d ->
                val today = d.day == snap.day
                val good = d.tracked && d.usedMs <= (d.budgetMinutes + 5) * 60_000L
                val what = if (today) tr(R.string.day_today) else if (!d.tracked) tr(R.string.day_untracked) else if (good) tr(R.string.day_inside) else tr(R.string.day_over)
                Column(
                    Modifier.semantics(mergeDescendants = true) { contentDescription = "${d.day.dayOfWeek.getDisplayName(TextStyle.FULL, locale())}, $what" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.width(26.dp).height(26.dp).background(if (today) Night.amber else if (!d.tracked) Night.raised else if (good) Night.mint else Night.coral, RoundedCornerShape(9.dp)))
                    Text(d.day.dayOfWeek.getDisplayName(TextStyle.NARROW, locale()), color = Night.muted, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
    val scope = rememberCoroutineScope()
    var withTime by rememberSaveable { mutableStateOf(false) }
    Card {
        Title(tr(R.string.share_title))
        Body(tr(R.string.share_text))
        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Body(tr(R.string.share_minutes), Modifier.weight(1f))
            androidx.compose.material3.Switch(withTime, { withTime = it })
        }
        SoftButton(tr(R.string.share_button)) { scope.launch(Dispatchers.Default) { ShareCard.share(c, snap, s.outfit, withTime) } }
    }
    if (Plan.showsAds(s.isPro)) Banner()
    Body("${BuildConfig.APP_NAME} ${BuildConfig.VERSION_NAME}", Modifier.fillMaxWidth(), align = TextAlign.Center)
}

/** Sundays only. Plain numbers, no blame, and like everything we show others it names no apps. */
@Composable
private fun WeekCard(r: Recap) = Card(color = Night.raised) {
    Title(tr(R.string.week_title))
    Text(tr(R.string.week_average, minutesText(r.averageMinutes)), style = MaterialTheme.typography.headlineMedium, color = Night.amber)
    val change = r.changeMinutes
    if (change != null) Body(
        when {
            change <= -Recap.SAME_MINUTES -> tr(R.string.week_less, minutesText(-change))
            change >= Recap.SAME_MINUTES -> tr(R.string.week_more, minutesText(change))
            else -> tr(R.string.week_same)
        },
        color = if (change <= -Recap.SAME_MINUTES) Night.mint else Night.muted,
    )
    Body(tr(R.string.week_inside, r.daysInside, r.daysTracked), Modifier.padding(top = 8.dp))
    if (r.sessions > 0) Body(trn(R.plurals.week_sessions, r.sessions))
}
