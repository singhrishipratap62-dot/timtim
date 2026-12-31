package app.glow.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import app.glow.core.MascotScene
import app.glow.core.Outfit
import app.glow.core.Shape

/** Draws [MascotScene] on an ordinary Android canvas. Used by Compose, the widget and share cards. */
object MascotCanvas {
    private fun argb(c: Int, a: Float) = ((a.coerceIn(0f, 1f) * 255).toInt() shl 24) or c

    /** Fits the mascot inside [w] x [h], centred. */
    fun draw(canvas: Canvas, shapes: List<Shape>, w: Float, h: Float) {
        val k = minOf(w / MascotScene.WIDTH, h / MascotScene.HEIGHT)
        canvas.save()
        canvas.translate((w - MascotScene.WIDTH * k) / 2, (h - MascotScene.HEIGHT * k) / 2)
        canvas.scale(k, k)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        val rect = RectF()
        val path = Path()
        for (s in shapes) {
            paint.shader = null
            paint.color = argb(s.color, s.alpha)
            when (s) {
                is Shape.Light -> {
                    paint.style = Paint.Style.FILL
                    paint.color = -1
                    paint.shader = RadialGradient(
                        s.cx, s.cy, s.r,
                        intArrayOf(argb(s.color, s.alpha), argb(s.color, s.alpha * .45f), argb(s.color, 0f)),
                        floatArrayOf(0f, .45f, 1f), Shader.TileMode.CLAMP,
                    )
                    canvas.drawCircle(s.cx, s.cy, s.r, paint)
                }
                is Shape.Oval -> {
                    stroke(paint, s.stroke)
                    rect.set(s.cx - s.rx, s.cy - s.ry, s.cx + s.rx, s.cy + s.ry)
                    canvas.save()
                    canvas.rotate(s.rotation, s.cx, s.cy)
                    canvas.drawOval(rect, paint)
                    canvas.restore()
                }
                is Shape.Curve -> {
                    stroke(paint, s.stroke)
                    path.rewind()
                    path.moveTo(s.x, s.y)
                    s.segments.forEach { path.quadTo(it.cx, it.cy, it.x, it.y) }
                    canvas.drawPath(path, paint)
                }
            }
        }
        canvas.restore()
    }

    private fun stroke(p: Paint, width: Float?) {
        p.style = if (width == null) Paint.Style.FILL else Paint.Style.STROKE
        p.strokeWidth = width ?: 0f
    }

    fun bitmap(score: Int, outfit: Outfit, w: Int, h: Int): Bitmap =
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { draw(Canvas(it), MascotScene.build(score, outfit), w.toFloat(), h.toFloat()) }
}
