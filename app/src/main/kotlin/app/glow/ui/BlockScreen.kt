package app.glow.ui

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.glow.Snapshot
import app.glow.core.BlockReason
import app.glow.core.Stamp
import app.glow.data.Settings
import kotlinx.coroutines.delay

/** A value that re-reads itself every second, for countdowns. */
@Composable
fun <T> everySecond(key: Any?, read: () -> T): T {
    val v by produceState(read(), key) { while (true) { value = read(); delay(500) } }
    return v
}

@Composable
fun BlockScreen(
    appName: String, reason: BlockReason, snapshot: Snapshot, settings: Settings, line: String,
    stamp: () -> Stamp, onBack: () -> Unit, onBreak: () -> Unit,
) {
    val left = settings.session?.let { s -> everySecond(s) { s.remainingMs(stamp()) } }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            when (reason) {
                BlockReason.FOCUS_LOCK -> "Focus lock is on"
                BlockReason.FOCUS_SESSION -> "You're in a focus session"
                BlockReason.FOCUS_WINDOW -> "These are your focus hours"
                BlockReason.BUDGET_SPENT -> "Today's ${minutesText(settings.budgetMinutes)} are used up"
            },
            style = MaterialTheme.typography.titleMedium, color = Night.muted, textAlign = TextAlign.Center,
        )
        if (left != null) Text(clockText(left), style = MaterialTheme.typography.displayMedium, color = Night.amber)
        Mascot(snapshot.score, settings.outfit, Modifier.fillMaxWidth().height(250.dp))
        Text(line, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Body("$appName is paused", align = TextAlign.Center)
        Spacer(Modifier.height(28.dp))
        BigButton("Back to focus") { onBack() }
        Spacer(Modifier.height(6.dp))
        QuietButton(if (reason == BlockReason.FOCUS_LOCK) "I need to get out" else "I need a short break") { onBreak() }
    }
}
