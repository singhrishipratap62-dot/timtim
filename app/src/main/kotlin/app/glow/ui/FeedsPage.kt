package app.glow.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.glow.BuildConfig
import app.glow.R
import app.glow.Snapshot
import app.glow.core.FeedRule
import app.glow.core.Feeds
import app.glow.core.SettingChange
import app.glow.core.StrictMode
import app.glow.data.Settings
import app.glow.graph
import app.glow.service.FeedService
import app.glow.tr

/** Covering only Reels, Shorts and the like. The notice comes first, on its own: Google Play asks for that. */
@Composable
fun FeedsPage(s: Settings, snap: Snapshot, close: () -> Unit) = key(s.feedConsent) { Content(s, snap, close) } // the key starts the next page at its top

@Composable
private fun Content(s: Settings, snap: Snapshot, close: () -> Unit) = Page(Modifier.safeDrawingPadding()) {
    val c = LocalContext.current
    val g = c.graph
    val access = rememberFeedAccess()
    val rules = remember { Feeds.all.map { it to g.device.installed(it.packageName) }.sortedByDescending { it.second } }
    var note by remember { mutableStateOf<String?>(null) }
    fun mayAllow(key: String) = StrictMode.allows(SettingChange.AllowFeed(key), s.strict, snap.rule)

    Text(tr(R.string.feeds_title), style = MaterialTheme.typography.headlineMedium)
    if (!s.feedConsent) {
        Notice()
        BigButton(tr(R.string.agree)) { g.store.update { x -> x.copy(feedConsent = true, feeds = rules.filter { it.second }.map { it.first.key }.toSet()) } }
        QuietButton(tr(R.string.no_thanks), Modifier.fillMaxWidth(), close)
        return@Page
    }
    if (!access.on) {
        Card(color = Night.raised) {
            Title(tr(R.string.feeds_one_left))
            Column(Modifier.padding(vertical = 10.dp), Arrangement.spacedBy(6.dp)) {
                Body(tr(R.string.feeds_step_1), color = Night.text)
                Body(tr(R.string.feeds_step_2, BuildConfig.APP_NAME), color = Night.text)
                Body(tr(R.string.feeds_step_3), color = Night.text)
            }
            BigButton(tr(R.string.feeds_open_settings)) { openFeedAccess(c) }
        }
        if (access.showRestrictedHelp) RestrictedHelp()
    }
    Card {
        rules.forEach { (r, here) ->
            FeedRow(r, r.key in s.feeds, here, s.feedBroken.any { it.startsWith("${r.key}:") }) { on ->
                note = null
                if (on) g.store.update { it.copy(feeds = it.feeds + r.key) }
                else if (mayAllow(r.key)) g.store.update { it.copy(feeds = it.feeds - r.key) }
                else note = tr(R.string.locked_change)
            }
        }
    }
    var ask by remember { mutableStateOf(false) }
    Card {
        SwitchRow(tr(R.string.floating_title), tr(R.string.floating_text), s.closeFloating) { on ->
            note = null
            if (on) ask = true
            else if (mayAllow(FLOATING)) g.store.update { it.copy(closeFloating = false) }
            else note = tr(R.string.locked_change)
        }
    }
    if (ask) AlertDialog(
        { ask = false },
        confirmButton = { TextButton({ ask = false; g.store.update { it.copy(closeFloating = true) } }) { Text(tr(R.string.agree), color = Night.amber) } },
        dismissButton = { TextButton({ ask = false }) { Text(tr(R.string.no_thanks)) } },
        title = { Text(tr(R.string.floating_ask_title)) },
        text = { Text(tr(R.string.floating_ask_text, BuildConfig.APP_NAME)) },
        containerColor = Night.card,
    )
    note?.let { Body(it, color = Night.coral) }
    Body(tr(R.string.feeds_what_stays))
    BigButton(tr(R.string.done), onClick = close)
    QuietButton(tr(R.string.feeds_off), Modifier.fillMaxWidth()) {
        if (s.feeds.all(::mayAllow) && (!s.closeFloating || mayAllow(FLOATING))) {
            g.store.update { it.copy(feedConsent = false, feeds = emptySet(), feedBroken = emptySet(), closeFloating = false) }
            FeedService.turnOff()
        } else note = tr(R.string.locked_change)
    }
}

@Composable
private fun Notice() {
    Body(tr(R.string.feeds_read_first))
    Card {
        Title(tr(R.string.feeds_needs_title))
        Body(tr(R.string.feeds_needs_text, BuildConfig.APP_NAME))
        Spacer(Modifier.height(10.dp))
        Title(tr(R.string.feeds_looks_title))
        Body(tr(R.string.feeds_looks_text))
        Spacer(Modifier.height(10.dp))
        Title(tr(R.string.feeds_keeps_title))
        Body(tr(R.string.feeds_keeps_text))
        Spacer(Modifier.height(10.dp))
        Title(tr(R.string.feeds_choice_title))
        Body(tr(R.string.feeds_choice_text))
    }
}

private const val FLOATING = "floating"

@Composable
private fun FeedRow(r: FeedRule, on: Boolean, here: Boolean, broken: Boolean, set: (Boolean) -> Unit) = SwitchRow(
    "${r.appName} ${r.feedName}",
    when {
        on && broken -> tr(R.string.feed_state_missing)
        !here -> tr(R.string.feed_state_absent)
        r.key == "facebook" -> tr(R.string.feed_state_english)
        else -> null
    },
    on, warn = on && broken, set,
)

@Composable
private fun SwitchRow(title: String, sub: String?, on: Boolean, warn: Boolean = false, set: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().heightIn(min = 60.dp).toggleable(on, role = Role.Switch, onValueChange = set),
    Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        if (sub != null) Body(sub, color = if (warn) Night.coral else Night.muted)
    }
    Switch(on, null, colors = SwitchDefaults.colors(checkedThumbColor = Night.sky, checkedTrackColor = Night.amber, uncheckedThumbColor = Night.muted, uncheckedTrackColor = Night.raised, uncheckedBorderColor = Night.muted))
}
