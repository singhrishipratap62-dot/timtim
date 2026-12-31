package app.glow.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.glow.R
import app.glow.Snapshot
import app.glow.core.Feeds
import app.glow.core.Plan
import app.glow.core.SettingChange
import app.glow.core.StrictMode
import app.glow.data.Settings
import app.glow.device.InstalledApp
import app.glow.graph
import app.glow.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun Limits(s: Settings, snap: Snapshot, modifier: Modifier, openFeeds: () -> Unit, openPro: () -> Unit) {
    val c = LocalContext.current
    val g = c.graph
    val scope = rememberCoroutineScope()
    val apps by produceState<List<InstalledApp>?>(null) { value = withContext(Dispatchers.Default) { g.device.apps() } }
    var find by rememberSaveable { mutableStateOf("") }
    var note by remember { mutableStateOf<String?>(null) }
    val strictNote = tr(R.string.locked_change)
    fun recount() = scope.launch(Dispatchers.Default) { g.engine.refresh() }

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text(tr(R.string.limits_daily), Modifier.padding(bottom = 10.dp), style = MaterialTheme.typography.headlineMedium)
            BudgetPicker(s.budgetMinutes) { m ->
                if (StrictMode.allows(SettingChange.SetBudget(s.budgetMinutes, m), s.strict, snap.rule)) { g.store.update { it.copy(budgetMinutes = m) }; recount() } else note = strictNote
            }
        }
        item {
            val names = Feeds.all.filter { it.key in s.feeds }.map { it.feedName }.distinct()
            Card(Modifier.padding(top = 6.dp), onClick = openFeeds) {
                Title(tr(R.string.feeds_title))
                Body(if (!s.feedsOn) tr(R.string.limits_feeds_text) else tr(R.string.limits_feeds_on, names.joinToString(", ")), color = if (s.feedsOn) Night.mint else Night.muted)
            }
        }
        item {
            Text(tr(R.string.limits_apps), Modifier.padding(top = 14.dp), style = MaterialTheme.typography.headlineMedium)
            Body(if (s.isPro) tr(R.string.limits_count, s.apps.size) else tr(R.string.limits_free_count, minOf(s.apps.size, Plan.FREE_APPS), Plan.FREE_APPS))
            note?.let { Body(it, color = Night.coral) }
            if (!s.isPro && s.apps.size >= Plan.FREE_APPS) QuietButton(tr(R.string.limits_more_pro)) { openPro() }
            OutlinedTextField(find, { find = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text(tr(R.string.limits_find)) }, singleLine = true)
        }
        if (apps == null) item { Body(tr(R.string.limits_loading)) }
        items(apps.orEmpty().filter { find.isBlank() || it.label.contains(find.trim(), true) }, key = { it.packageName }) { a ->
            val index = s.apps.indexOf(a.packageName)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 60.dp).toggleable(index >= 0, role = Role.Checkbox) { on ->
                    note = null
                    when {
                        on && s.apps.size >= Plan.maxApps(s.isPro) -> openPro()
                        on -> g.store.update { it.copy(apps = it.apps + a.packageName) }
                        !StrictMode.allows(SettingChange.RemoveApp(a.packageName), s.strict, snap.rule) -> note = strictNote
                        else -> g.store.update { it.copy(apps = it.apps - a.packageName) }
                    }
                    recount()
                },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val icon by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, a.packageName) { value = withContext(Dispatchers.Default) { g.device.icon(a.packageName, 96)?.asImageBitmap() } }
                val i = icon
                if (i != null) Image(i, null, Modifier.size(40.dp)) else androidx.compose.foundation.layout.Spacer(Modifier.size(40.dp))
                androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                    Text(a.label, style = MaterialTheme.typography.bodyLarge)
                    if (index >= Plan.maxApps(s.isPro)) Body(tr(R.string.limits_need_pro), color = Night.coral)
                }
                Checkbox(index >= 0, null)
            }
        }
    }
}
