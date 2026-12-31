package app.glow.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.glow.BuildConfig
import app.glow.R
import app.glow.core.AgeBand
import app.glow.core.Budget
import app.glow.core.GlowStage
import app.glow.core.Goal
import app.glow.core.Lines
import app.glow.core.Outfit
import app.glow.core.Talk
import app.glow.graph
import app.glow.tr
import java.time.LocalDate

private const val LAST = 5

fun goalText(g: Goal) = when (g) {
    Goal.EXAM -> tr(R.string.goal_exam) to tr(R.string.goal_exam_text)
    Goal.WORK -> tr(R.string.goal_work) to tr(R.string.goal_work_text)
    Goal.LESS_SCROLL -> tr(R.string.goal_less) to tr(R.string.goal_less_text)
}

@Composable
fun Onboarding(done: () -> Unit) {
    val c = LocalContext.current
    val store = c.graph.store
    val s by store.settings.collectAsState()
    var step by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(step > 0) { step-- }
    val access = rememberAccess()

    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp)) {
        if (step > 0) Bar(step / LAST.toFloat())
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 20.dp), Arrangement.spacedBy(14.dp)) {
            when (step) {
                0 -> {
                    Mascot(92, Outfit.PLAIN, Modifier.fillMaxWidth().height(250.dp))
                    Text(tr(R.string.hello_title, BuildConfig.MASCOT), style = MaterialTheme.typography.headlineMedium)
                    Text(tr(R.string.hello_text), style = MaterialTheme.typography.bodyLarge, color = Night.muted)
                    Text(tr(R.string.hello_text_2), style = MaterialTheme.typography.bodyLarge, color = Night.muted)
                }
                1 -> {
                    Head(tr(R.string.goal_ask), tr(R.string.goal_ask_text))
                    Goal.entries.forEach { g -> val (t, b) = goalText(g); Pick(t, b, s.goal == g) { store.update { it.copy(goal = g) } } }
                    Title(tr(R.string.talk_ask), Modifier.padding(top = 10.dp))
                    TalkPicker(s.talk) { x -> store.update { it.copy(talk = x) } }
                }
                2 -> {
                    Head(tr(R.string.age_ask), tr(R.string.age_text))
                    Pick(tr(R.string.age_yes), null, s.age == AgeBand.ADULT) { store.update { it.copy(age = AgeBand.ADULT) } }
                    Pick(tr(R.string.age_no), null, s.age == AgeBand.UNDER_18) { store.update { it.copy(age = AgeBand.UNDER_18) } }
                }
                3 -> {
                    Head(tr(R.string.budget_ask), tr(R.string.budget_text))
                    BudgetPicker(s.budgetMinutes) { m -> store.update { it.copy(budgetMinutes = m) } }
                }
                4 -> {
                    Head(tr(R.string.consent_title), tr(R.string.consent_read))
                    Card {
                        Title(tr(R.string.consent_looks_title, BuildConfig.APP_NAME))
                        Body(tr(R.string.consent_looks_text, BuildConfig.APP_NAME, BuildConfig.APP_NAME))
                        Spacer(Modifier.height(10.dp))
                        Title(tr(R.string.consent_goes_title))
                        Body(tr(R.string.consent_goes_text))
                        Spacer(Modifier.height(10.dp))
                        Title(tr(R.string.consent_net_title))
                        Body(tr(R.string.consent_net_text))
                    }
                }
                5 -> {
                    Head(tr(R.string.access_title), tr(R.string.access_text))
                    AccessList(access)
                }
            }
        }
        when (step) {
            4 -> {
                BigButton(tr(R.string.consent_yes)) { store.update { it.copy(disclosureAccepted = true) }; step++ }
                QuietButton(tr(R.string.consent_no), Modifier.fillMaxWidth()) { step-- }
            }
            LAST -> {
                BigButton(if (access.essentials) tr(R.string.choose_my_apps) else tr(R.string.turn_on_both), enabled = access.essentials) { finish(store, done) }
                if (!access.essentials) QuietButton(tr(R.string.look_around), Modifier.fillMaxWidth()) { finish(store, done) }
            }
            else -> BigButton(if (step == 0) tr(R.string.lets_start) else tr(R.string.next), enabled = step != 2 || s.age != null) { step++ }
        }
    }
}

private fun finish(store: app.glow.data.Store, done: () -> Unit) {
    store.update { it.copy(onboarded = true, since = LocalDate.now().toEpochDay()) }
    done()
}

@Composable
private fun Head(title: String, sub: String) {
    Text(title, style = MaterialTheme.typography.headlineMedium)
    Text(sub, style = MaterialTheme.typography.bodyLarge, color = Night.muted)
}

@Composable
fun Pick(title: String, sub: String?, on: Boolean, click: () -> Unit) = Card(color = if (on) Night.amber else Night.card, onClick = click) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = if (on) Night.sky else Night.text)
    if (sub != null) Body(sub, color = if (on) Night.sky else Night.muted)
}

/** Only what the mascot says. The buttons and pages follow the phone's language. */
@Composable
fun TalkPicker(now: Talk, set: (Talk) -> Unit) = Talk.entries.forEach { x ->
    Pick(if (x == Talk.HINGLISH) "Hinglish" else "English", Lines.mood(x, GlowStage.BRIGHT), now == x) { set(x) }
}

@Composable
fun BudgetPicker(minutes: Int, set: (Int) -> Unit) = Card {
    Text(minutesText(minutes), style = MaterialTheme.typography.displayMedium, color = Night.amber)
    Slider(
        minutes.toFloat(), { set(Budget.clamp(it.toInt())) },
        valueRange = Budget.MIN_MINUTES.toFloat()..Budget.MAX_MINUTES.toFloat(),
    )
    Body(tr(R.string.budget_range, minutesText(Budget.MIN_MINUTES), minutesText(Budget.MAX_MINUTES)))
}

@Composable
fun AccessList(a: AccessState) {
    val c = LocalContext.current
    val askNotes = rememberNotificationAsk()
    if (a.showRestrictedHelp) RestrictedHelp()
    Switch(tr(R.string.usage_access), tr(R.string.usage_access_text, BuildConfig.APP_NAME), a.usage, true) { openUsageAccess(c) }
    Switch(tr(R.string.overlay_access), tr(R.string.overlay_access_text), a.overlay, true) { openOverlayAccess(c) }
    Switch(tr(R.string.notes_access), tr(R.string.notes_access_text), a.notes, false, askNotes)
    Switch(tr(R.string.battery_access), tr(R.string.battery_access_text), a.battery, false) { openAppSettings(c) }
}

/** Shown after a visit to Android's settings that left the access off. See [app.glow.core.RestrictedSettings]. */
@Composable
fun RestrictedHelp() {
    val c = LocalContext.current
    Card(color = Night.raised) {
        Title(tr(R.string.restricted_title))
        Body(tr(R.string.restricted_text))
        Column(Modifier.padding(vertical = 12.dp), Arrangement.spacedBy(6.dp)) {
            Body(tr(R.string.restricted_1, BuildConfig.APP_NAME), color = Night.text)
            Body(tr(R.string.restricted_2), color = Night.text)
            Body(tr(R.string.restricted_3), color = Night.text)
        }
        SoftButton(tr(R.string.restricted_open)) { openAppSettings(c) }
        Body(tr(R.string.restricted_none), Modifier.padding(top = 10.dp))
    }
}

@Composable
private fun Switch(title: String, why: String, on: Boolean, needed: Boolean, click: () -> Unit) =
    Card(onClick = if (on) null else click) {
        Title((if (on) "✓  " else "") + title)
        Body(why)
        if (!on) Body(if (needed) tr(R.string.access_needed) else tr(R.string.access_optional), color = if (needed) Night.amber else Night.mint)
    }
