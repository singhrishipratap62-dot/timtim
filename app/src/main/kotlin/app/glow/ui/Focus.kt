package app.glow.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.glow.Snapshot
import app.glow.core.BreakPolicy
import app.glow.core.FocusSession
import app.glow.core.FocusWindow
import app.glow.core.GlowEngine
import app.glow.core.Plan
import app.glow.core.Pledge
import app.glow.core.SettingChange
import app.glow.core.StrictMode
import app.glow.core.localDateTime
import app.glow.data.Settings
import app.glow.graph
import app.glow.service.GuardService
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

@Composable
private fun Chip(text: String, on: Boolean, click: () -> Unit) = FilterChip(
    on, click, { Text(text) },
    colors = FilterChipDefaults.filterChipColors(containerColor = Night.raised, labelColor = Night.text, selectedContainerColor = Night.amber, selectedLabelColor = Night.sky), border = null,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Focus(s: Settings, snap: Snapshot, openPro: () -> Unit) {
    val c = LocalContext.current
    val g = c.graph
    val session = s.session
    if (session != null) return Running(s, snap, session)

    var minutes by rememberSaveable { mutableIntStateOf(25) }
    var pledge by rememberSaveable { mutableStateOf<Pledge?>(null) }
    var lock by rememberSaveable { mutableStateOf(false) }
    val canLock = Plan.pledgeAvailable(s.ageOrYoung, s.isPro)
    val prices by g.billing.prices.collectAsState()

    Text("Focus session", style = MaterialTheme.typography.headlineMedium)
    Card {
        Text(minutesText(minutes), style = MaterialTheme.typography.displayMedium, color = Night.amber)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { FocusSession.PRESETS.forEach { p -> Chip("$p min", minutes == p) { minutes = p } } }
        Slider(minutes.toFloat(), { minutes = (it / 5).toInt() * 5 }, valueRange = FocusSession.MIN_MINUTES.toFloat()..FocusSession.MAX_MINUTES.toFloat())
        Body("Your chosen apps stay shut until it ends. Finishing adds ${GlowEngine.PER_SESSION}% glow, up to ${GlowEngine.MAX_SESSION_BONUS}% a day.")
    }
    if (canLock) Card {
        Row(
            Modifier.toggleable(lock, role = Role.Switch) { lock = it; pledge = if (it) Pledge.TWENTY_NINE else null },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) { Title("Make it a focus lock"); Body("Pick a price now. That is what a break will cost you later.") }
            Switch(lock, null)
        }
        if (lock) {
            FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pledge.entries.forEach { p -> Chip(prices[p.productId] ?: "₹${p.rupees}", pledge == p) { pledge = p } }
            }
            Body("You pay nothing if you finish. Breaking it buys ${BreakPolicy.PASS_MINUTES} minutes in your apps. It is a normal Google Play purchase: we keep it and it is not given back when you finish. There is always a free way out that takes 10 minutes.", Modifier.padding(top = 8.dp))
        }
    }
    BigButton(if (s.apps.isEmpty()) "Choose apps in Limits first" else if (lock) "Lock it for ${minutesText(minutes)}" else "Start ${minutesText(minutes)}", enabled = s.apps.isNotEmpty()) {
        g.engine.startSession(minutes, pledge.takeIf { lock })
        GuardService.start(c)
    }
    Windows(s, snap, openPro)
}

@Composable
private fun Running(s: Settings, snap: Snapshot, session: FocusSession) {
    val g = LocalContext.current.graph
    val left = everySecond(session) { session.remainingMs(g.device.stamp()) }
    val exit = everySecond(session) { session.slowExitRemainingMs(g.device.stamp()) }
    if (left == 0L) androidx.compose.runtime.LaunchedEffect(session) { g.engine.completeSessionIfDue() }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Title(if (session.isLock) "Focus lock" else "Focus session")
        Text(clockText(left), style = MaterialTheme.typography.displayMedium, color = Night.amber)
        Mascot(maxOf(snap.score, 60), s.outfit, Modifier.mascotHeight(250))
        Body("Phone neeche, kaam upar. I'll tell you when it's done.", align = TextAlign.Center)
    }
    when {
        !session.isLock -> SoftButton("End early") { g.engine.stopSession() }
        exit == null -> SoftButton("Free: end the lock in 10 minutes") { g.engine.requestSlowExit() }
        exit > 0 -> Card { Title("The lock ends in ${clockText(exit)}") }
        else -> SoftButton("End the lock now") { g.engine.stopSession() }
    }
}

private fun time(m: Int): String = "%d:%02d %s".format(if (m / 60 % 12 == 0) 12 else m / 60 % 12, m % 60, if (m < 720) "AM" else "PM")

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Windows(s: Settings, snap: Snapshot, openPro: () -> Unit) {
    val c = LocalContext.current
    val g = c.graph
    var note by remember { mutableStateOf(false) }
    val now = localDateTime(System.currentTimeMillis(), ZoneId.systemDefault())
    /** Changing a window that is running right now can be refused by strict mode. */
    fun change(w: FocusWindow, next: FocusWindow?) {
        if (!StrictMode.allows(SettingChange.EditWindow(w.isActive(now)), s.strict, snap.rule)) { note = true; return }
        note = false
        g.store.update { x -> x.copy(windows = x.windows.mapNotNull { if (it.id == w.id) next else it }) }
        g.engine.refresh()
    }
    fun ask(start: Int, done: (Int) -> Unit) = TimePickerDialog(c, { _, h, m -> done(h * 60 + m) }, start / 60, start % 60, false).show()

    Text("Focus hours", Modifier.padding(top = 10.dp), style = MaterialTheme.typography.headlineMedium)
    Body("Times when your chosen apps stay shut every week, like coaching hours or bedtime.")
    if (note) Body("Not while a block is running. You can change this once it ends.", color = Night.coral)
    s.windows.forEachIndexed { i, w ->
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Title("${time(w.startMinute)} to ${time(w.endMinute)}", Modifier.weight(1f))
                Switch(w.enabled, { change(w, w.copy(enabled = it)) })
            }
            if (i >= Plan.maxWindows(s.isPro)) Body("Off. More than one needs Pro", color = Night.coral)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DayOfWeek.entries.forEach { d ->
                    Chip(d.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), d in w.days) { change(w, w.copy(days = if (d in w.days) w.days - d else w.days + d)) }
                }
            }
            Row {
                QuietButton("Start") { ask(w.startMinute) { change(w, w.copy(startMinute = it)) } }
                QuietButton("End") { ask(w.endMinute) { change(w, w.copy(endMinute = it)) } }
                QuietButton("Delete") { change(w, null) }
            }
        }
    }
    SoftButton("Add focus hours") {
        if (s.windows.size >= Plan.maxWindows(s.isPro)) openPro()
        else g.store.update { x -> x.copy(windows = x.windows + FocusWindow(System.currentTimeMillis(), DayOfWeek.entries.take(6).toSet(), 8 * 60, 13 * 60, enabled = false)) }
    }
}
