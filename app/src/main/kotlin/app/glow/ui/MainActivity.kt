package app.glow.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import app.glow.R
import app.glow.graph
import app.glow.service.GuardService
import app.glow.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

enum class Tab(@StringRes val label: Int) { HOME(R.string.tab_home), APPS(R.string.tab_limits), FOCUS(R.string.tab_focus), ME(R.string.tab_me) }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(android.graphics.Color.TRANSPARENT), SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContent { GlowTheme { Root() } }
    }

    override fun onResume() {
        super.onResume()
        GuardService.start(this)
        lifecycleScope.launch(Dispatchers.Default) { graph.engine.completeSessionIfDue(); graph.engine.refresh() }
    }

    @Composable
    private fun Root() {
        val s by graph.store.settings.collectAsState()
        val snap by graph.engine.snapshot.collectAsState()
        LaunchedEffect(s.needsGuard) { if (s.needsGuard) GuardService.start(this@MainActivity) }
        if (!s.onboarded) return Onboarding { GuardService.start(this) }
        var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
        var pro by rememberSaveable { mutableStateOf(false) }
        var feeds by rememberSaveable { mutableStateOf(false) }
        if (feeds && !pro) {
            BackHandler { feeds = false }
            return FeedsPage(s, snap) { feeds = false }
        }
        if (pro) {
            BackHandler { pro = false }
            return Paywall(s) { pro = false }
        }
        BackHandler(tab != Tab.HOME) { tab = Tab.HOME }
        Scaffold(
            containerColor = Night.sky,
            bottomBar = {
                NavigationBar(containerColor = Night.card) {
                    Tab.entries.forEach { t ->
                        NavigationBarItem(
                            selected = tab == t, onClick = { tab = t },
                            icon = { TabIcon(t) }, label = { Text(tr(t.label)) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Night.sky, selectedTextColor = Night.amber, indicatorColor = Night.amber, unselectedIconColor = Night.muted, unselectedTextColor = Night.muted),
                        )
                    }
                }
            },
        ) { pad ->
            when (tab) {
                Tab.HOME -> Page(Modifier.padding(pad)) { Home(s, snap, openLimits = { tab = Tab.APPS }, openFocus = { tab = Tab.FOCUS }, openFeeds = { feeds = true }) }
                Tab.APPS -> Limits(s, snap, Modifier.padding(pad), openFeeds = { feeds = true }) { pro = true }
                Tab.FOCUS -> Page(Modifier.padding(pad)) { Focus(s, snap) { pro = true } }
                Tab.ME -> Page(Modifier.padding(pad)) { Me(s, snap) { pro = true } }
            }
        }
    }
}

@Composable
fun Page(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), Arrangement.spacedBy(14.dp), content = content)
