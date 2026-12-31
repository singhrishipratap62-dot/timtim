package app.glow.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp

/** The four tab icons, drawn on a 24 by 24 grid. The label under each one names it for screen readers. */
@Composable
fun TabIcon(tab: Tab) {
    val color = LocalContentColor.current
    Canvas(Modifier.size(24.dp)) {
        scale(size.width / 24f, size.height / 24f, Offset.Zero) {
            val line = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            when (tab) {
                Tab.HOME -> drawPath(Path().apply { moveTo(4f, 11f); lineTo(12f, 4f); lineTo(20f, 11f); lineTo(20f, 20f); lineTo(14.5f, 20f); lineTo(14.5f, 14.5f); lineTo(9.5f, 14.5f); lineTo(9.5f, 20f); lineTo(4f, 20f); close() }, color, style = line)
                Tab.APPS -> {
                    drawPath(Path().apply { moveTo(7f, 4f); lineTo(17f, 4f); lineTo(17f, 7f); lineTo(12f, 12f); lineTo(7f, 7f); close(); moveTo(12f, 12f); lineTo(17f, 17f); lineTo(17f, 20f); lineTo(7f, 20f); lineTo(7f, 17f); close() }, color, style = line)
                }
                Tab.FOCUS -> {
                    drawCircle(color, 8.5f, Offset(12f, 12f), style = line)
                    drawCircle(color, 3.2f, Offset(12f, 12f))
                }
                Tab.ME -> {
                    drawCircle(color, 3.8f, Offset(12f, 8f), style = line)
                    drawArc(color, 180f, 180f, false, Offset(4.5f, 14.5f), Size(15f, 12f), style = line)
                }
            }
        }
    }
}
