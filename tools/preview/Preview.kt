import app.glow.core.*
import java.awt.*
import app.glow.core.Shape
import java.awt.geom.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/** Draws the mascot sheet to a PNG without Android, to check art changes by eye. */
fun rgba(c: Int, a: Float) = Color((c shr 16) and 255, (c shr 8) and 255, c and 255, (a.coerceIn(0f, 1f) * 255).toInt())

fun draw(g: Graphics2D, shapes: List<Shape>) {
    for (s in shapes) when (s) {
        is Shape.Light -> {
            g.paint = RadialGradientPaint(s.cx, s.cy, s.r, floatArrayOf(0f, .45f, 1f), arrayOf(rgba(s.color, s.alpha), rgba(s.color, s.alpha * .45f), rgba(s.color, 0f)))
            g.fill(Ellipse2D.Float(s.cx - s.r, s.cy - s.r, 2 * s.r, 2 * s.r))
        }
        is Shape.Oval -> {
            val old = g.transform
            g.rotate(Math.toRadians(s.rotation.toDouble()), s.cx.toDouble(), s.cy.toDouble())
            g.paint = rgba(s.color, s.alpha)
            val e = Ellipse2D.Float(s.cx - s.rx, s.cy - s.ry, 2 * s.rx, 2 * s.ry)
            val w = s.stroke
            if (w == null) g.fill(e) else { g.stroke = BasicStroke(w); g.draw(e) }
            g.transform = old
        }
        is Shape.Curve -> {
            val p = Path2D.Float().apply { moveTo(s.x, s.y); s.segments.forEach { quadTo(it.cx, it.cy, it.x, it.y) } }
            g.paint = rgba(s.color, s.alpha)
            val w = s.stroke
            if (w == null) g.fill(p) else { g.stroke = BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND); g.draw(p) }
        }
    }
}

fun main(args: Array<String>) {
    val scores = listOf(95, 70, 50, 30, 8); val z = 2.0
    val w = (MascotScene.WIDTH * z).toInt(); val h = (MascotScene.HEIGHT * z).toInt()
    val img = BufferedImage(w * 5, h * 4, BufferedImage.TYPE_INT_RGB)
    val g = img.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    g.color = Color(0x10122B); g.fillRect(0, 0, img.width, img.height)
    Outfit.entries.forEachIndexed { r, o -> scores.forEachIndexed { c, s ->
        val t = g.transform; g.translate(c * w, r * h); g.scale(z, z); draw(g, MascotScene.build(s, o, .1f)); g.transform = t
    } }
    ImageIO.write(img, "png", File(args[0]))
}
