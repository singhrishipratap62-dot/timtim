package app.glow.ui

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.glow.BuildConfig
import app.glow.R
import app.glow.core.GlowStage
import app.glow.core.MascotScene
import app.glow.core.Outfit
import app.glow.tr

fun stageText(stage: GlowStage): String = when (stage) {
    GlowStage.BRIGHT -> tr(R.string.stage_bright)
    GlowStage.STEADY -> tr(R.string.stage_steady)
    GlowStage.FLICKER -> tr(R.string.stage_flicker)
    GlowStage.DIM -> tr(R.string.stage_dim)
    GlowStage.EMBER -> tr(R.string.stage_ember)
}

/** Up to [max] dp tall, and smaller on a short phone, so that the buttons under the mascot stay in view. */
@Composable
fun Modifier.mascotHeight(max: Int): Modifier =
    fillMaxWidth().height(((LocalConfiguration.current.screenHeightDp - 360) * 0.45f).coerceIn(minOf(110f, max.toFloat()), max.toFloat()).dp)

/** The animated firefly. Stands still when the phone's "remove animations" setting is on. */
@Composable
fun Mascot(score: Int, outfit: Outfit, modifier: Modifier = Modifier, animate: Boolean = true) {
    val context = LocalContext.current
    val moving = animate && remember { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }
    val label = tr(R.string.mascot_label, BuildConfig.MASCOT, stageText(GlowStage.of(score)).lowercase())
    val described = modifier.semantics { contentDescription = label }
    if (moving) {
        val phase by rememberInfiniteTransition(label = "mascot").animateFloat(0f, 1f, infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "phase")
        // The phase is read while drawing, so a frame redraws the canvas and recomposes nothing
        Canvas(described) { drawIntoCanvas { MascotCanvas.draw(it.nativeCanvas, MascotScene.build(score, outfit, phase, phase in 0.92f..0.96f), size.width, size.height) } }
    } else {
        Canvas(described) { drawIntoCanvas { MascotCanvas.draw(it.nativeCanvas, MascotScene.build(score, outfit), size.width, size.height) } }
    }
}
