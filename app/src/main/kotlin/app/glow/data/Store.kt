package app.glow.data

import android.content.Context
import androidx.core.content.edit
import app.glow.core.AgeBand
import app.glow.core.BreakPass
import app.glow.core.Budget
import app.glow.core.FocusSession
import app.glow.core.FocusWindow
import app.glow.core.Goal
import app.glow.core.Outfit
import app.glow.core.Talk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Everything the person chose, plus the few running states that must survive a restart. */
data class Settings(
    val onboarded: Boolean = false,
    val disclosureAccepted: Boolean = false,
    val goal: Goal = Goal.LESS_SCROLL,
    /** Null until they answer; treated as under 18 everywhere until then. */
    val age: AgeBand? = null,
    val budgetMinutes: Int = Budget.DEFAULT_MINUTES,
    /** In the order they were chosen: when Pro lapses the first ones stay protected. */
    val apps: List<String> = emptyList(),
    val windows: List<FocusWindow> = emptyList(),
    val strict: Boolean = false,
    val outfit: Outfit = Outfit.PLAIN,
    val isPro: Boolean = false,
    val session: FocusSession? = null,
    val pass: BreakPass? = null,
    val redeemed: Set<String> = emptySet(),
    val recentLines: List<String> = emptyList(),
    /** First day with tracking on, epoch day. Days before it are never judged. */
    val since: Long = 0,
    /** They read what the accessibility access is for and tapped "I agree". */
    val feedConsent: Boolean = false,
    /** Keys of the switched-off feeds, see [app.glow.core.Feeds]. */
    val feeds: Set<String> = emptySet(),
    /** Rules that did not find their feed, as "key:rule version:app version", and the ones they were told about. */
    val feedBroken: Set<String> = emptySet(),
    val feedTold: Set<String> = emptySet(),
    /** Also close the small floating video of an app that is blocked right now. Has its own notice, so its own yes. */
    val closeFloating: Boolean = false,
    val talk: Talk = Talk.HINGLISH,
) {
    val feedsOn: Boolean get() = feedConsent && feeds.isNotEmpty()
    val ageOrYoung: AgeBand get() = age ?: AgeBand.UNDER_18
    /** The background service runs only when the person agreed to it and gave it something to guard. */
    val needsGuard: Boolean get() = onboarded && disclosureAccepted && (apps.isNotEmpty() || session != null || feedsOn)
}

/**
 * Settings in SharedPreferences behind one [StateFlow]. Writes use commit(): a focus lock or a paid
 * pass must be on disk before we tell anyone it exists.
 */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(read())
    val settings: StateFlow<Settings> = state
    val now: Settings get() = state.value

    @Synchronized
    fun update(change: (Settings) -> Settings) {
        val next = change(state.value)
        if (next == state.value) return
        prefs.edit(commit = true) {
            putBoolean("onboarded", next.onboarded)
            putBoolean("disclosure", next.disclosureAccepted)
            putString("goal", next.goal.id)
            putString("age", next.age?.name)
            putInt("budget", next.budgetMinutes)
            putString("apps", next.apps.joinToString("\n"))
            putString("windows", next.windows.joinToString("\n") { it.encode() })
            putBoolean("strict", next.strict)
            putString("outfit", next.outfit.id)
            putBoolean("pro", next.isPro)
            putString("session", next.session?.encode())
            putString("pass", next.pass?.encode())
            putStringSet("redeemed", next.redeemed)
            putString("lines", next.recentLines.joinToString("\n"))
            putLong("since", next.since)
            putBoolean("feedConsent", next.feedConsent)
            putString("feeds", next.feeds.joinToString("\n"))
            putString("feedBroken", next.feedBroken.joinToString("\n"))
            putString("feedTold", next.feedTold.joinToString("\n"))
            putBoolean("closeFloating", next.closeFloating)
            putString("talk", next.talk.id)
        }
        state.value = next
    }

    /** Forgets everything except what was paid for, so a used pass can't be used twice. */
    fun wipe(today: Long) = update { Settings(isPro = it.isPro, redeemed = it.redeemed, since = today) }

    private fun lines(key: String) = prefs.getString(key, "").orEmpty().split("\n").filter { it.isNotBlank() }

    private fun read() = Settings(
        onboarded = prefs.getBoolean("onboarded", false),
        disclosureAccepted = prefs.getBoolean("disclosure", false),
        goal = Goal.byId(prefs.getString("goal", null)),
        age = AgeBand.entries.firstOrNull { it.name == prefs.getString("age", null) },
        budgetMinutes = Budget.clamp(prefs.getInt("budget", Budget.DEFAULT_MINUTES)),
        apps = lines("apps"),
        windows = lines("windows").mapNotNull { FocusWindow.decode(it) },
        strict = prefs.getBoolean("strict", false),
        outfit = Outfit.byId(prefs.getString("outfit", null)),
        isPro = prefs.getBoolean("pro", false),
        session = FocusSession.decode(prefs.getString("session", null)),
        pass = BreakPass.decode(prefs.getString("pass", null)),
        redeemed = prefs.getStringSet("redeemed", emptySet()).orEmpty().toSet(),
        recentLines = lines("lines"),
        since = prefs.getLong("since", 0),
        feedConsent = prefs.getBoolean("feedConsent", false),
        feeds = lines("feeds").toSet(),
        feedBroken = lines("feedBroken").toSet(),
        feedTold = lines("feedTold").toSet(),
        closeFloating = prefs.getBoolean("closeFloating", false),
        talk = Talk.byId(prefs.getString("talk", null)),
    )
}
