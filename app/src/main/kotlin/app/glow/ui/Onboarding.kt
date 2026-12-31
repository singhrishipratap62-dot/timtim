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
import app.glow.core.AgeBand
import app.glow.core.Budget
import app.glow.core.Goal
import app.glow.core.Outfit
import app.glow.graph
import java.time.LocalDate

private const val LAST = 5

fun goalText(g: Goal) = when (g) {
    Goal.EXAM -> "Prepare for an exam" to "JEE, NEET, UPSC, boards, anything"
    Goal.WORK -> "Get work done" to "Fewer check-ins, longer stretches"
    Goal.LESS_SCROLL -> "Just scroll less" to "Get the evening back"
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
                    Text("Namaste, main ${BuildConfig.MASCOT}", style = MaterialTheme.typography.headlineMedium)
                    Text("I'm a firefly, and I glow when you're off the feed. The more you scroll, the dimmer I get.", style = MaterialTheme.typography.bodyLarge, color = Night.muted)
                    Text("Pick the apps that eat your day. I'll stand at the door.", style = MaterialTheme.typography.bodyLarge, color = Night.muted)
                }
                1 -> {
                    Head("What do you want more time for?", "I'll choose my words to match.")
                    Goal.entries.forEach { g -> val (t, b) = goalText(g); Pick(t, b, s.goal == g) { store.update { it.copy(goal = g) } } }
                }
                2 -> {
                    Head("Are you 18 or older?", "Some features, like paying to break a lock, are for adults only. It stays on this phone.")
                    Pick("Yes, 18 or older", null, s.age == AgeBand.ADULT) { store.update { it.copy(age = AgeBand.ADULT) } }
                    Pick("No, under 18", null, s.age == AgeBand.UNDER_18) { store.update { it.copy(age = AgeBand.UNDER_18) } }
                }
                3 -> {
                    Head("How much is enough for a day?", "This is one shared limit for all the apps you pick. You can change it later.")
                    BudgetPicker(s.budgetMinutes) { m -> store.update { it.copy(budgetMinutes = m) } }
                }
                4 -> {
                    Head("Before I start watching", "Please read this one.")
                    Card {
                        Title("What ${BuildConfig.APP_NAME} looks at")
                        Body("${BuildConfig.APP_NAME} reads which apps are on your phone, which app is open and how long you use each one. It needs this to count your limit and to show the block screen at the right time, also when ${BuildConfig.APP_NAME} is closed.")
                        Spacer(Modifier.height(10.dp))
                        Title("Where it goes")
                        Body("Nowhere. Your app list and app use stay on this phone. We have no server for them, and we never read what is inside your apps or messages.")
                        Spacer(Modifier.height(10.dp))
                        Title("What does use the internet")
                        Body("Google shows the ads and handles payments. RevenueCat, a payment service, checks if you have Pro. None of them get your app list or app use from us.")
                    }
                }
                5 -> {
                    Head("Two switches, then we're set", "Android asks you to turn these on yourself.")
                    AccessList(access)
                }
            }
        }
        when (step) {
            4 -> {
                BigButton("I agree, continue") { store.update { it.copy(disclosureAccepted = true) }; step++ }
                QuietButton("No, go back", Modifier.fillMaxWidth()) { step-- }
            }
            LAST -> {
                BigButton(if (access.essentials) "Choose my apps" else "Turn on both to continue", enabled = access.essentials) { finish(store, done) }
                if (!access.essentials) QuietButton("Look around first", Modifier.fillMaxWidth()) { finish(store, done) }
            }
            else -> BigButton(if (step == 0) "Let's start" else "Next", enabled = step != 2 || s.age != null) { step++ }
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

@Composable
fun BudgetPicker(minutes: Int, set: (Int) -> Unit) = Card {
    Text(minutesText(minutes), style = MaterialTheme.typography.displayMedium, color = Night.amber)
    Slider(
        minutes.toFloat(), { set(Budget.clamp(it.toInt())) },
        valueRange = Budget.MIN_MINUTES.toFloat()..Budget.MAX_MINUTES.toFloat(),
    )
    Body("a day, from ${minutesText(Budget.MIN_MINUTES)} to ${minutesText(Budget.MAX_MINUTES)}")
}

@Composable
fun AccessList(a: AccessState) {
    val c = LocalContext.current
    val askNotes = rememberNotificationAsk()
    if (a.showRestrictedHelp) RestrictedHelp()
    Switch("Usage access", "Lets me count your time. Find ${BuildConfig.APP_NAME} in the list and allow it.", a.usage, true) { openUsageAccess(c) }
    Switch("Display over other apps", "Lets me show the block screen on top of the app you opened.", a.overlay, true) { openOverlayAccess(c) }
    Switch("Notifications", "Shows time left and tells you when a session is done.", a.notes, false, askNotes)
    Switch("Unrestricted battery", "Stops the phone from putting me to sleep. Open the battery row and choose Unrestricted or Always allow.", a.battery, false) { openAppSettings(c) }
}

/** Shown after a visit to Android's settings that left the access off. See [app.glow.core.RestrictedSettings]. */
@Composable
fun RestrictedHelp() {
    val c = LocalContext.current
    Card(color = Night.raised) {
        Title("Was the switch greyed out?")
        Body("Android does that to apps that didn't come from the Play Store. To allow it:")
        Column(Modifier.padding(vertical = 12.dp), Arrangement.spacedBy(6.dp)) {
            Body("1. Open ${BuildConfig.APP_NAME}'s info page with the button below.", color = Night.text)
            Body("2. Tap the three dots at the top, then \"Allow restricted settings\".", color = Night.text)
            Body("3. Come back here and turn the access on.", color = Night.text)
        }
        SoftButton("Open the info page") { openAppSettings(c) }
        Body("No three dots? Try to turn the access on first, then look again.", Modifier.padding(top = 10.dp))
    }
}

@Composable
private fun Switch(title: String, why: String, on: Boolean, needed: Boolean, click: () -> Unit) =
    Card(onClick = if (on) null else click) {
        Title((if (on) "✓  " else "") + title)
        Body(why)
        if (!on) Body(if (needed) "Needed. Tap to open" else "Recommended. Tap to open", color = if (needed) Night.amber else Night.mint)
    }
