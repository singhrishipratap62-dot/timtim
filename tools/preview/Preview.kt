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

fun canvas(w: Int, h: Int, body: (Graphics2D) -> Unit) = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB).also {
    val g = it.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
    g.color = Color(0x10122B); g.fillRect(0, 0, w, h)
    body(g)
}

fun Graphics2D.mascot(x: Double, y: Double, z: Double, score: Int, o: Outfit) {
    val t = transform; translate(x, y); scale(z, z); draw(this, MascotScene.build(score, o, .1f)); transform = t
}

/** Usage: sheet <file.png>, or store <folder> for the Play Store icon and banner. */
fun main(args: Array<String>) {
    if (args[0] == "store") {
        val dir = File(args[1])
        ImageIO.write(canvas(512, 512) { it.mascot(256 - 60 * 3.4, 18.0, 3.4, 96, Outfit.PLAIN) }, "png", File(dir, "icon-512.png"))
        ImageIO.write(canvas(1024, 500) { g ->
            // Small far-off lights, same every time
            val r = java.util.Random(7)
            repeat(46) { g.paint = rgba(0xFFD98A, .12f + r.nextFloat() * .4f); val d = 1.5 + r.nextDouble() * 3; g.fill(Ellipse2D.Double(r.nextDouble() * 1024, r.nextDouble() * 500, d, d)) }
            g.mascot(600.0, 12.0, 3.4, 96, Outfit.SCARF)
            g.color = Color(0xFFC94D); g.font = Font(Font.SANS_SERIF, Font.BOLD, 104); g.drawString("Timtim", 68, 236)
            g.color = Color(0xF4F3FF); g.font = Font(Font.SANS_SERIF, Font.PLAIN, 38); g.drawString("Scroll less. Glow more.", 72, 306)
        }, "png", File(dir, "banner-1024x500.png"))
        return
    }
    val scores = listOf(95, 70, 50, 30, 8); val z = 2.0
    val w = (MascotScene.WIDTH * z).toInt(); val h = (MascotScene.HEIGHT * z).toInt()
    ImageIO.write(canvas(w * 5, h * 4) { g ->
        Outfit.entries.forEachIndexed { r, o -> scores.forEachIndexed { c, s -> g.mascot((c * w).toDouble(), (r * h).toDouble(), z, s, o) } }
    }, "png", File(args[1]))
}
