package app.glow.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import app.glow.BuildConfig
import app.glow.Snapshot
import app.glow.core.Outfit
import app.glow.ui.MascotCanvas
import app.glow.ui.minutesText
import app.glow.ui.stageText
import java.io.File

/** A 1080 x 1920 picture for WhatsApp Status and Instagram Stories. Never names the apps someone uses. */
object ShareCard {
    private const val W = 1080
    private const val H = 1920

    fun draw(s: Snapshot, outfit: Outfit, showTime: Boolean): Bitmap {
        val b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, 0f, H.toFloat(), 0xFF171A45.toInt(), 0xFF0B0C1F.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), p)
        p.shader = null
        // A fixed, hand-picked night sky
        p.color = 0xFFFFFFFF.toInt()
        listOf(120 to 210, 330 to 120, 610 to 180, 930 to 140, 1000 to 420, 80 to 560, 960 to 760, 140 to 900, 860 to 300, 230 to 380).forEachIndexed { i, (x, y) ->
            p.alpha = 70 + i % 3 * 50
            c.drawCircle(x.toFloat(), y.toFloat(), 3f + i % 3, p)
        }
        fun text(t: String, y: Float, size: Float, color: Int, bold: Boolean = true) {
            p.color = color
            p.textAlign = Paint.Align.CENTER
            p.typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
            p.textSize = size
            while (p.measureText(t) > W - 140 && p.textSize > 24f) p.textSize -= 2f
            c.drawText(t, W / 2f, y, p)
        }
        text("Aaj ka glow", 300f, 60f, 0xFFAEB2DA.toInt(), false)
        text("${s.score}%", 520f, 230f, 0xFFFFC94D.toInt())
        text(stageText(s.stage), 610f, 58f, 0xFFF4F2FF.toInt())
        c.save()
        c.translate(140f, 650f)
        MascotCanvas.draw(c, app.glow.core.MascotScene.build(s.score, outfit), 800f, 780f)
        c.restore()
        val facts = buildList {
            add("${s.streak.current}" to if (s.streak.current == 1) "day streak" else "days streak")
            add("${s.sessionsToday}" to "focus today")
            if (showTime) add(minutesText(s.usedMinutes) to "scrolled")
        }
        val gap = 30f
        val cell = (W - 140f - gap * (facts.size - 1)) / facts.size
        facts.forEachIndexed { i, (big, small) ->
            val x = 70f + i * (cell + gap)
            p.color = 0xFF232757.toInt()
            c.drawRoundRect(RectF(x, 1470f, x + cell, 1660f), 44f, 44f, p)
            p.textAlign = Paint.Align.CENTER
            p.color = 0xFFF4F2FF.toInt(); p.typeface = Typeface.DEFAULT_BOLD; p.textSize = 66f
            while (p.measureText(big) > cell - 40) p.textSize -= 2f
            c.drawText(big, x + cell / 2, 1562f, p)
            p.color = 0xFFAEB2DA.toInt(); p.typeface = Typeface.DEFAULT; p.textSize = 36f
            c.drawText(small, x + cell / 2, 1622f, p)
        }
        text(BuildConfig.APP_NAME, 1790f, 54f, 0xFFFFC94D.toInt())
        return b
    }

    /** Writes the picture and opens Android's share sheet. Call off the main thread. */
    fun share(context: Context, s: Snapshot, outfit: Outfit, showTime: Boolean) {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "glow.png")
        file.outputStream().use { draw(s, outfit, showTime).compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(null, uri)
        context.startActivity(Intent.createChooser(send, "Share your glow").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
