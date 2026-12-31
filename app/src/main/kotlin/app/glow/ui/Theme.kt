package app.glow.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.glow.R
import app.glow.tr

object Night {
    val sky = Color(0xFF10122B)
    val card = Color(0xFF1B1E42)
    val raised = Color(0xFF282C5C)
    val dusk = Color(0xFF7278C4)
    val text = Color(0xFFF4F2FF)
    val muted = Color(0xFFAEB2DA)
    val amber = Color(0xFFFFC94D)
    val mint = Color(0xFF57E0A6)
    val coral = Color(0xFFFF9384)
}

private val colors = darkColorScheme(
    primary = Night.amber, onPrimary = Night.sky, secondary = Night.mint, onSecondary = Night.sky,
    background = Night.sky, onBackground = Night.text, surface = Night.sky, onSurface = Night.text,
    surfaceVariant = Night.card, onSurfaceVariant = Night.muted, surfaceContainer = Night.card,
    surfaceContainerHigh = Night.card, surfaceContainerHighest = Night.raised, outline = Night.raised,
    error = Night.coral, onError = Night.sky,
)

/** Baloo 2 by Ek Type, one file for every weight, with Latin and Devanagari letters. Licence: docs/licences/baloo2-OFL.txt */
@OptIn(ExperimentalTextApi::class)
private val baloo = FontFamily(
    listOf(400, 600, 700, 800).map { Font(R.font.baloo2, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it))) },
)

private val type = Typography().run {
    fun TextStyle.ours(size: Int, line: Int, weight: FontWeight = fontWeight ?: FontWeight.Normal) =
        copy(fontFamily = baloo, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, letterSpacing = 0.sp)
    copy(
        displayMedium = displayMedium.ours(46, 52, FontWeight.ExtraBold),
        headlineMedium = headlineMedium.ours(27, 34, FontWeight.ExtraBold),
        headlineSmall = headlineSmall.ours(23, 30, FontWeight.Bold), // dialog titles
        titleMedium = titleMedium.ours(18, 25, FontWeight.Bold),
        bodyLarge = bodyLarge.ours(17, 24),
        bodyMedium = bodyMedium.ours(15, 21),
        bodySmall = bodySmall.ours(13, 18), // the small label on a filled-in text field
        labelLarge = labelLarge.ours(17, 22, FontWeight.Bold),
        labelMedium = labelMedium.ours(13, 17, FontWeight.SemiBold),
    )
}

@Composable
fun GlowTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = colors, typography = type) {
    Surface(color = Night.sky, contentColor = Night.text, content = content)
}

@Composable
fun BigButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = Night.amber, onClick: () -> Unit) = Button(
    onClick, modifier.fillMaxWidth().heightIn(min = 54.dp), enabled,
    shape = RoundedCornerShape(18.dp),
    colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Night.sky, disabledContainerColor = Night.raised, disabledContentColor = Night.muted),
) { Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center) }

@Composable
fun SoftButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) = OutlinedButton(
    onClick, modifier.fillMaxWidth().heightIn(min = 52.dp), enabled, shape = RoundedCornerShape(18.dp),
    colors = ButtonDefaults.outlinedButtonColors(contentColor = Night.text, disabledContentColor = Night.muted),
) { Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center) }

@Composable
fun QuietButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
    TextButton(onClick, modifier.heightIn(min = 48.dp)) { Text(text, color = Night.muted, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center) }

@Composable
fun Card(modifier: Modifier = Modifier, color: Color = Night.card, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    val body: @Composable () -> Unit = { Column(Modifier.padding(PaddingValues(18.dp)), content = content) }
    if (onClick == null) Surface(modifier.fillMaxWidth(), shape, color, Night.text, content = body)
    else Surface(onClick, modifier.fillMaxWidth(), true, shape, color, Night.text, content = body)
}

/** A plain progress bar. The library's own end dot is left out, because it reads as a mark that means something. */
@Composable
fun Bar(part: Float, modifier: Modifier = Modifier, color: Color = Night.amber) = LinearProgressIndicator(
    { part.coerceIn(0f, 1f) }, modifier.fillMaxWidth(), color = color, trackColor = Night.raised, gapSize = 0.dp, drawStopIndicator = {},
)

@Composable
fun Title(text: String, modifier: Modifier = Modifier) = Text(text, modifier, style = MaterialTheme.typography.titleMedium)

@Composable
fun Body(text: String, modifier: Modifier = Modifier, color: Color = Night.muted, align: TextAlign = TextAlign.Start) =
    Text(text, modifier, color = color, style = MaterialTheme.typography.bodyMedium, textAlign = align)

fun minutesText(m: Int): String = when {
    m < 60 -> tr(R.string.time_min, m)
    m % 60 == 0 -> tr(R.string.time_h, m / 60)
    else -> tr(R.string.time_h_min, m / 60, m % 60)
}

fun clockText(ms: Long): String {
    val s = (ms + 999) / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

/** Material's own colours leave a switch that is off almost invisible on the night sky. */
@Composable
fun NightSwitch(on: Boolean, change: ((Boolean) -> Unit)?) = Switch(
    on, change,
    colors = SwitchDefaults.colors(
        checkedThumbColor = Night.sky, checkedTrackColor = Night.amber,
        uncheckedThumbColor = Night.muted, uncheckedTrackColor = Night.raised, uncheckedBorderColor = Night.muted,
    ),
)
