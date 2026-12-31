package app.glow.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.glow.R
import app.glow.Snapshot
import app.glow.core.BlockReason
import app.glow.core.Stamp
import app.glow.data.Settings
import app.glow.tr
import kotlinx.coroutines.delay

/** A value that re-reads itself every second, for countdowns. */
@Composable
fun <T> everySecond(key: Any?, read: () -> T): T {
    val v by produceState(read(), key) { while (true) { value = read(); delay(500) } }
    return v
}

/**
 * Android colours the clock and battery icons for the app underneath, and a window drawn over it cannot change that.
 * So the strip behind them gets a middle tone on which dark and light icons can both be read.
 */
@Composable
private fun Modifier.clockGlow(): Modifier {
    val density = LocalDensity.current
    val strip = WindowInsets.statusBars.getTop(density).toFloat()
    val end = strip + with(density) { 40.dp.toPx() }
    if (strip == 0f) return this
    return drawBehind {
        drawRect(
            Brush.verticalGradient(0f to Night.dusk, strip / end to Night.dusk, 1f to Night.sky, startY = 0f, endY = end),
            size = Size(size.width, end),
        )
    }
}

@Composable
fun BlockScreen(
    appName: String, reason: BlockReason, snapshot: Snapshot, settings: Settings, line: String,
    stamp: () -> Stamp, feedName: String? = null, onBack: () -> Unit, onBreak: () -> Unit,
) {
    val left = settings.session?.let { s -> everySecond(s) { s.remainingMs(stamp()) } }
    Column(
        Modifier.fillMaxSize().clockGlow().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp, 12.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            when (reason) {
                BlockReason.FOCUS_LOCK -> tr(R.string.block_locked)
                BlockReason.FOCUS_SESSION -> tr(R.string.block_session)
                BlockReason.FOCUS_WINDOW -> tr(R.string.block_hours)
                BlockReason.BUDGET_SPENT -> tr(R.string.block_budget, minutesText(settings.budgetMinutes))
                BlockReason.SHORT_FEED -> tr(R.string.block_feed, feedName ?: tr(R.string.short_videos))
            },
            style = MaterialTheme.typography.titleMedium, color = Night.muted, textAlign = TextAlign.Center,
        )
        if (left != null) Text(clockText(left), style = MaterialTheme.typography.displayMedium, color = Night.amber)
        Mascot(snapshot.score, settings.outfit, Modifier.mascotHeight(250))
        Text(line, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Body(if (feedName == null) tr(R.string.block_app_paused, appName) else tr(R.string.block_feed_only, feedName, appName), align = TextAlign.Center)
        Spacer(Modifier.height(28.dp))
        BigButton(if (feedName == null) tr(R.string.back_to_focus) else tr(R.string.back_to_app, appName)) { onBack() }
        Spacer(Modifier.height(6.dp))
        QuietButton(if (reason == BlockReason.FOCUS_LOCK) tr(R.string.get_out) else tr(R.string.short_break)) { onBreak() }
    }
}
