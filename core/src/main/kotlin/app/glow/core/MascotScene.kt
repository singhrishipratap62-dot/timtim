package app.glow.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The firefly, described as a plain list of shapes in a [WIDTH] x [HEIGHT] box.
 *
 * The app, the home screen widget, the share card and the preview tool all draw this same list,
 * so the mascot cannot look different in different places. Colours are 0xRRGGBB, alpha is 0..1,
 * angles are clockwise degrees around the shape's own centre.
 */
sealed interface Shape {
    val color: Int
    val alpha: Float

    /** Soft light: [color] in the middle fading to nothing at [r]. */
    data class Light(val cx: Float, val cy: Float, val r: Float, override val color: Int, override val alpha: Float) : Shape

    /** [stroke] null means filled. */
    data class Oval(
        val cx: Float, val cy: Float, val rx: Float, val ry: Float,
        override val color: Int, override val alpha: Float = 1f, val rotation: Float = 0f, val stroke: Float? = null,
    ) : Shape

    /** Starts at ([x], [y]); each segment is a quadratic curve (control point, end point). */
    data class Curve(
        val x: Float, val y: Float, val segments: List<Quad>,
        override val color: Int, override val alpha: Float = 1f, val stroke: Float? = null,
    ) : Shape
}

data class Quad(val cx: Float, val cy: Float, val x: Float, val y: Float)

object MascotScene {
    const val WIDTH = 120f
    const val HEIGHT = 140f

    private const val SHELL = 0x4A4FA8
    private const val SHELL_DARK = 0x33377F
    private const val SHELL_LIGHT = 0x6B71CC
    private const val INK = 0x14152E
    private const val WHITE = 0xFFFFFF
    private const val CHEEK = 0xF28C8C
    private const val LIT = 0xFFD257
    private const val LIT_CORE = 0xFFF3C4
    private const val UNLIT = 0x6B6480
    private const val PHONE_LIGHT = 0x8FC7FF

    /**
     * [score] sets how bright the lantern is, and through [GlowStage] the face and posture.
     * [phase] runs 0..1 and loops; it drives breathing, wings and flicker. [blink] closes the eyes.
     */
    fun build(score: Int, outfit: Outfit = Outfit.PLAIN, phase: Float = 0f, blink: Boolean = false): List<Shape> {
        val stage = GlowStage.of(score)
        val wave = sin(phase * 2 * PI).toFloat()
        val level = (score.coerceIn(0, 100) / 100f).let { base ->
            when (stage) {
                GlowStage.FLICKER -> (base - 0.12f * flicker(phase)).coerceAtLeast(0.2f)
                GlowStage.DIM -> (base - 0.06f * flicker(phase)).coerceAtLeast(0.08f)
                else -> base
            }
        }
        val sag = when (stage) { GlowStage.BRIGHT -> 0f; GlowStage.STEADY -> 1f; GlowStage.FLICKER -> 3f; GlowStage.DIM -> 6f; GlowStage.EMBER -> 9f }
        val bob = wave * (if (stage == GlowStage.BRIGHT) 1.6f else 0.8f)
        val hy = 48f + sag * 0.6f + bob          // head centre
        val by = 94f + bob * 0.5f                // lantern centre
        val holdsPhone = stage == GlowStage.DIM || stage == GlowStage.EMBER
        val lantern = mix(UNLIT, LIT, smooth(level))
        val out = ArrayList<Shape>(48)

        // Light around the lantern
        out += Shape.Light(60f, by, 26f + 34f * level, LIT, 0.10f + 0.55f * level)

        // Wings
        val open = when (stage) { GlowStage.BRIGHT -> 34f; GlowStage.STEADY -> 26f; GlowStage.FLICKER -> 16f; GlowStage.DIM -> 6f; GlowStage.EMBER -> 0f }
        val flap = open + wave * (if (open > 20f) 5f else 1.5f)
        for (side in listOf(-1f, 1f)) {
            out += Shape.Oval(60f + side * (25f + flap * 0.12f), 78f - flap * 0.35f, 9f, 22f, 0xBFD4FF, 0.42f, side * (18f + flap))
            out += Shape.Oval(60f + side * (22f + flap * 0.12f), 81f - flap * 0.30f, 5f, 15f, WHITE, 0.25f, side * (18f + flap))
        }

        // Feet
        for (side in listOf(-1f, 1f)) out += Shape.Oval(60f + side * 9f, 121f, 6.5f, 3.6f, SHELL_DARK)

        // Lantern belly
        out += Shape.Oval(60f, by, 21f, 26f, mix(lantern, INK, 0.18f))
        out += Shape.Oval(60f, by - 0.5f, 19.5f, 24.5f, lantern)
        out += Shape.Oval(60f, by + 1f, 12f, 15f, mix(lantern, LIT_CORE, 0.25f + 0.6f * level), 0.85f)
        for (dy in listOf(-8f, 3f, 14f)) {
            val half = 17.5f - (if (dy > 10f) 4.5f else 0f)
            out += Shape.Curve(60f - half, by + dy, listOf(Quad(60f, by + dy + 5f, 60f + half, by + dy)), mix(lantern, INK, 0.35f), 0.45f, 1.4f)
        }

        // Shoulders
        out += Shape.Curve(
            40f, by - 11f,
            listOf(Quad(42f, by - 28f, 60f, by - 28f), Quad(78f, by - 28f, 80f, by - 11f), Quad(60f, by - 4f, 40f, by - 11f)),
            SHELL,
        )

        // Antennae
        val droop = sag * 1.6f
        for (side in listOf(-1f, 1f)) {
            val tipX = 60f + side * (22f + droop * 0.35f)
            val tipY = hy - 42f + droop * 1.4f - wave * 1.2f
            out += Shape.Curve(60f + side * 8f, hy - 19f, listOf(Quad(60f + side * 10f, hy - 36f + droop * 0.4f, tipX, tipY)), SHELL_DARK, 1f, 2.4f)
            out += Shape.Oval(tipX, tipY, 3.4f, 3.4f, mix(SHELL_LIGHT, LIT, 0.8f * level))
        }

        // Head
        out += Shape.Oval(60f, hy, 27f, 23f, SHELL)
        out += Shape.Oval(52f, hy - 11f, 12f, 6f, SHELL_LIGHT, 0.55f, -18f)
        face(out, stage, hy, blink, level)
        outfit(out, outfit, hy, by, level)

        if (holdsPhone) phone(out, by, hy)
        // Arms last, so they sit in front
        for (side in listOf(-1f, 1f)) {
            val sx = 60f + side * 19f
            val sy = by - 15f
            val end = when {
                holdsPhone -> 60f + side * 8.5f to by - 6f
                stage == GlowStage.BRIGHT -> 60f + side * 33f to by - 25f + wave * side * 2f
                else -> 60f + side * 25f to by + 2f
            }
            val mid = if (stage == GlowStage.BRIGHT) 60f + side * 31f to by - 11f else 60f + side * 27f to by - 6f
            out += Shape.Curve(sx, sy, listOf(Quad(mid.first, mid.second, end.first, end.second)), SHELL_DARK, 1f, 4.2f)
        }
        return out
    }

    private fun face(out: MutableList<Shape>, stage: GlowStage, hy: Float, blink: Boolean, level: Float) {
        val lid = when (stage) { GlowStage.BRIGHT -> 0f; GlowStage.STEADY -> 0.08f; GlowStage.FLICKER -> 0.28f; GlowStage.DIM -> 0.45f; GlowStage.EMBER -> 0.6f }
        val lookDown = when (stage) { GlowStage.DIM -> 2.6f; GlowStage.EMBER -> 3.4f; else -> 0f }
        for (side in listOf(-1f, 1f)) {
            val ex = 60f + side * 10.5f
            val ey = hy + 1f
            if (blink) {
                out += Shape.Curve(ex - 6f, ey, listOf(Quad(ex, ey + 4f, ex + 6f, ey)), INK, 1f, 2f)
                continue
            }
            out += Shape.Oval(ex, ey, 7.6f, 8.8f, WHITE)
            out += Shape.Oval(ex - side * 0.8f, ey + 0.6f + lookDown, 4.6f, 5.4f, INK)
            out += Shape.Oval(ex - side * 0.8f + 1.6f, ey - 1.4f + lookDown, 1.5f, 1.7f, if (stage >= GlowStage.DIM) PHONE_LIGHT else WHITE)
            if (lid > 0f) {
                // Eyelid: a cap in the head colour covering the top part of the eye
                val edge = ey - 8.8f + 17.6f * lid
                out += Shape.Curve(
                    ex - 8.6f, edge,
                    listOf(Quad(ex, edge + 2.2f, ex + 8.6f, edge), Quad(ex + 8.8f, ey - 10.4f, ex, ey - 10.4f), Quad(ex - 8.8f, ey - 10.4f, ex - 8.6f, edge)),
                    SHELL,
                )
                out += Shape.Curve(ex - 7.4f, edge, listOf(Quad(ex, edge + 2.2f, ex + 7.4f, edge)), SHELL_DARK, 1f, 1.3f)
            }
            if (stage >= GlowStage.DIM) out += Shape.Curve(ex - 5f, ey + 11f, listOf(Quad(ex, ey + 13f, ex + 5f, ey + 11f)), SHELL_DARK, 0.8f, 1.2f)
        }
        if (stage <= GlowStage.STEADY) for (side in listOf(-1f, 1f)) out += Shape.Oval(60f + side * 19f, hy + 9f, 4f, 2.6f, CHEEK, 0.35f + 0.3f * level)
        val my = hy + 12.5f
        when (stage) {
            GlowStage.BRIGHT -> {
                out += Shape.Curve(54f, my - 1f, listOf(Quad(60f, my + 0.6f, 66f, my - 1f), Quad(65f, my + 7f, 60f, my + 7f), Quad(55f, my + 7f, 54f, my - 1f)), INK)
                out += Shape.Oval(60f, my + 4.7f, 2.8f, 1.6f, CHEEK)
            }
            GlowStage.STEADY -> out += Shape.Curve(55f, my, listOf(Quad(60f, my + 5f, 65f, my)), INK, 1f, 1.9f)
            GlowStage.FLICKER -> out += Shape.Curve(55.5f, my + 2f, listOf(Quad(57.8f, my - 0.5f, 60f, my + 2f), Quad(62.2f, my + 4.2f, 64.5f, my + 2f)), INK, 1f, 1.8f)
            GlowStage.DIM -> out += Shape.Curve(56f, my + 3f, listOf(Quad(60f, my + 0.4f, 64f, my + 3f)), INK, 1f, 1.8f)
            GlowStage.EMBER -> out += Shape.Oval(60f, my + 2.6f, 2.4f, 3f, INK)
        }
    }

    private fun phone(out: MutableList<Shape>, by: Float, hy: Float) {
        out += Shape.Light(60f, hy + 14f, 26f, PHONE_LIGHT, 0.30f)
        val y = by - 12f
        out += rect(52f, y, 16f, 12f, INK)
        out += rect(53.2f, y + 1.1f, 13.6f, 1.2f, PHONE_LIGHT, 0.8f)
    }

    private fun outfit(out: MutableList<Shape>, outfit: Outfit, hy: Float, by: Float, level: Float) {
        when (outfit) {
            Outfit.PLAIN -> Unit
            Outfit.SCARF -> {
                val y = by - 27f
                out += Shape.Curve(68f, y + 5f, listOf(Quad(79f, y + 12f, 76f, y + 25f), Quad(72f, y + 27f, 68f, y + 25f), Quad(70f, y + 14f, 62f, y + 7f)), 0xB93A4E)
                out += Shape.Curve(
                    39f, y,
                    listOf(Quad(60f, y + 9f, 81f, y), Quad(84f, y + 6f, 79f, y + 9f), Quad(60f, y + 17f, 41f, y + 9f), Quad(36f, y + 6f, 39f, y)),
                    0xE0526A,
                )
                for (x in listOf(49f, 60f, 71f)) out += Shape.Curve(x, y + 5.5f, listOf(Quad(x + 1f, y + 9f, x, y + 12f)), 0xFFD9A0, 0.9f, 1.8f)
            }
            Outfit.TOPPER -> {
                val y = hy - 24f
                out += Shape.Curve(44f, y + 1f, listOf(Quad(60f, y - 6f, 76f, y + 1f), Quad(77f, y + 5f, 76f, y + 9f), Quad(60f, y + 2f, 44f, y + 9f), Quad(43f, y + 5f, 44f, y + 1f)), 0x17182F)
                out += poly(0x23254A, 60f to y - 13f, 88f to y - 3f, 60f to y + 5f, 32f to y - 3f)
                out += Shape.Curve(60f, y - 4f, listOf(Quad(74f, y - 3f, 83f, y - 1f), Quad(85f, y + 5f, 84f, y + 11f)), 0xFFC24B, 1f, 1.7f)
                out += Shape.Oval(84f, y + 13f, 2.4f, 4f, 0xFFC24B)
                out += Shape.Oval(60f, y - 4f, 1.8f, 1.2f, 0xFFC24B)
            }
            Outfit.ASTRONAUT -> {
                val y = by - 26f
                out += Shape.Curve(38f, y + 2f, listOf(Quad(60f, y + 14f, 82f, y + 2f), Quad(86f, y + 8f, 80f, y + 12f), Quad(60f, y + 21f, 40f, y + 12f), Quad(34f, y + 8f, 38f, y + 2f)), 0xE8ECF7)
                out += Shape.Oval(60f, y + 13.5f, 3f, 2f, mix(0x8A93B8, 0x57E0A6, level))
                out += Shape.Oval(60f, hy, 34f, 30f, 0xBFE0FF, 0.16f)
                out += Shape.Oval(60f, hy, 34f, 30f, 0xE8ECF7, 0.95f, 0f, 2.6f)
                out += Shape.Curve(36f, hy - 9f, listOf(Quad(41f, hy - 21f, 52f, hy - 24f)), WHITE, 0.75f, 3f)
            }
        }
    }

    private fun rect(x: Float, y: Float, w: Float, h: Float, color: Int, alpha: Float = 1f) =
        poly(color, x to y, x + w to y, x + w to y + h, x to y + h, alpha = alpha)

    private fun poly(color: Int, vararg p: Pair<Float, Float>, alpha: Float = 1f): Shape.Curve {
        val pts = p.toList()
        val segs = (pts.drop(1) + pts.first()).mapIndexed { i, b ->
            val a = pts[i]
            Quad((a.first + b.first) / 2, (a.second + b.second) / 2, b.first, b.second)
        }
        return Shape.Curve(pts[0].first, pts[0].second, segs, color, alpha)
    }

    /** 0 most of the time with two quick dips, like a bulb with a loose wire. */
    private fun flicker(phase: Float): Float {
        val p = phase - kotlin.math.floor(phase)
        return if (p in 0.30f..0.36f || p in 0.42f..0.52f) 1f else 0.25f * (1f - cos(p * 2 * PI).toFloat()) / 2f
    }

    private fun smooth(t: Float) = t * t * (3f - 2f * t)

    fun mix(a: Int, b: Int, t: Float): Int {
        val k = t.coerceIn(0f, 1f)
        fun ch(s: Int) = (((a shr s) and 0xFF) + (((b shr s) and 0xFF) - ((a shr s) and 0xFF)) * k).toInt()
        return (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }
}
