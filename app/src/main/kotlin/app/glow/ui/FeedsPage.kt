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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import app.glow.Snapshot
import app.glow.core.FeedRule
import app.glow.core.Feeds
import app.glow.core.SettingChange
import app.glow.core.StrictMode
import app.glow.data.Settings
import app.glow.graph
import app.glow.service.FeedService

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

    Text("Block only Reels and Shorts", style = MaterialTheme.typography.headlineMedium)
    if (!s.feedConsent) {
        Notice()
        BigButton("I agree") { g.store.update { x -> x.copy(feedConsent = true, feeds = rules.filter { it.second }.map { it.first.key }.toSet()) } }
        QuietButton("No thanks", Modifier.fillMaxWidth(), close)
        return@Page
    }
    if (!access.on) {
        Card(color = Night.raised) {
            Title("One switch left")
            Column(Modifier.padding(vertical = 10.dp), Arrangement.spacedBy(6.dp)) {
                Body("1. Open Android's accessibility settings below.", color = Night.text)
                Body("2. Find ${BuildConfig.APP_NAME}. It can be under \"Downloaded apps\" or \"Installed apps\".", color = Night.text)
                Body("3. Turn it on and tap Allow.", color = Night.text)
            }
            BigButton("Open accessibility settings") { openFeedAccess(c) }
        }
        if (access.showRestrictedHelp) RestrictedHelp()
    }
    Card {
        rules.forEach { (r, here) ->
            FeedRow(r, r.key in s.feeds, here, s.feedBroken.any { it.startsWith("${r.key}:") }) { on ->
                note = null
                if (on) g.store.update { it.copy(feeds = it.feeds + r.key) }
                else if (mayAllow(r.key)) g.store.update { it.copy(feeds = it.feeds - r.key) }
                else note = "Not while a block is running. You can change this once it ends."
            }
        }
    }
    note?.let { Body(it, color = Night.coral) }
    Body("Search, messages, stories and long videos stay open. A Reel that a friend sends you is covered too, because it opens in the same place.")
    BigButton("Done", onClick = close)
    QuietButton("Turn this off completely", Modifier.fillMaxWidth()) {
        if (s.feeds.all(::mayAllow)) {
            g.store.update { it.copy(feedConsent = false, feeds = emptySet(), feedBroken = emptySet()) }
            FeedService.turnOff()
        } else note = "Not while a block is running. You can change this once it ends."
    }
}

@Composable
private fun Notice() {
    Body("Please read this first. It is a different access from the one you gave before.")
    Card {
        Title("What it needs")
        Body("Android's accessibility access. With it, ${BuildConfig.APP_NAME} can see what is on screen in Instagram, YouTube, Snapchat and Facebook, but only in the ones you switch on here.")
        Spacer(Modifier.height(10.dp))
        Title("What it looks for")
        Body("Only whether the part that plays Reels, Shorts or Spotlight is open. Then it covers that part. When you tap \"Back to Instagram\", it presses Back for you.")
        Spacer(Modifier.height(10.dp))
        Title("What it keeps or shares")
        Body("Nothing. It doesn't save what is on screen, and it sends nothing anywhere.")
        Spacer(Modifier.height(10.dp))
        Title("Your choice")
        Body("Your daily limits work without it. You can turn it off at any time, here or in Android's settings.")
    }
}

@Composable
private fun FeedRow(r: FeedRule, on: Boolean, here: Boolean, broken: Boolean, set: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().heightIn(min = 60.dp).toggleable(on, role = Role.Switch, onValueChange = set),
    Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f)) {
        Text("${r.appName} ${r.feedName}", style = MaterialTheme.typography.bodyLarge)
        when {
            on && broken -> Body("I couldn't find it last time, so it may stay open", color = Night.coral)
            !here -> Body("Not on this phone")
            r.key == "facebook" -> Body("Works when Facebook is in English")
        }
    }
    Switch(on, null, colors = SwitchDefaults.colors(checkedThumbColor = Night.sky, checkedTrackColor = Night.amber, uncheckedThumbColor = Night.muted, uncheckedTrackColor = Night.raised, uncheckedBorderColor = Night.muted))
}
