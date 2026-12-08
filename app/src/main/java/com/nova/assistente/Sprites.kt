package com.nova.assistente

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.sin

/**
 * Aparência da Nova: a bola de sempre, personagens originais desenhados no app, ou sprites do próprio usuário
 * (um desenho por emoção e por fala). O sprite muda sozinho conforme a emoção do momento.
 */
object NovaSprites {

    class Skin(val id: String, val label: String)

    val CHARS = listOf(
        Skin("blob", "Gosminha"), Skin("robo", "Robozinho"), Skin("gato", "Gatinho"),
        Skin("fantasma", "Fantasminha"), Skin("alien", "Alienzinho")
    )

    /** Um desenho para cada situação. */
    val SLOTS = listOf(
        "neutro" to "Normal", "feliz" to "Feliz", "empolgada" to "Empolgada", "triste" to "Triste",
        "curiosa" to "Curiosa", "sonolenta" to "Com sono", "surpresa" to "Surpresa", "pensando" to "Pensando",
        "ouvindo" to "Ouvindo", "carinho" to "Carinho", "frustrada" to "Frustrada",
        "fala1" to "Falando (boca aberta)", "fala2" to "Falando (boca fechada)"
    )

    private var prefs: SharedPreferences? = null
    private var dir: File? = null
    private val cache = HashMap<String, Bitmap?>()

    @Synchronized
    fun init(ctx: Context) {
        if (prefs != null) return
        val app = ctx.applicationContext
        prefs = app.getSharedPreferences("nova", Context.MODE_PRIVATE)
        dir = File(app.filesDir, "sprites").also { it.mkdirs() }
    }

    val mode: String get() = prefs?.getString("sprite_mode", "orb") ?: "orb"
    fun isOrb() = mode == "orb"
    fun setMode(m: String) { prefs?.edit()?.putString("sprite_mode", m)?.apply() }

    fun charLabel(id: String) = CHARS.firstOrNull { it.id == id }?.label

    // ---- sprites do usuário ----

    @Synchronized
    fun custom(slot: String): Bitmap? {
        if (cache.containsKey(slot)) return cache[slot]
        val f = File(dir ?: return null, "$slot.png")
        val b = if (f.exists()) try { BitmapFactory.decodeFile(f.path) } catch (e: Throwable) { null } else null
        cache[slot] = b
        return b
    }

    fun hasCustom(slot: String) = custom(slot) != null

    /** Sprite para a situação, com reserva: se faltar o desenho, usa o mais parecido. */
    fun customFor(slot: String): Bitmap? = custom(slot) ?: when (slot) {
        "fala1" -> custom("feliz") ?: custom("neutro")
        "empolgada", "carinho" -> custom("feliz") ?: custom("neutro")
        else -> custom("neutro")
    } ?: SLOTS.firstNotNullOfOrNull { custom(it.first) }

    @Synchronized
    fun saveCustom(slot: String, bmp: Bitmap) {
        val d = dir ?: return
        try {
            FileOutputStream(File(d, "$slot.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            cache.remove(slot)
        } catch (e: Throwable) { }
    }

    @Synchronized
    fun deleteCustom(slot: String) {
        File(dir ?: return, "$slot.png").delete()
        cache.remove(slot)
    }

    fun anyCustom() = SLOTS.any { hasCustom(it.first) }

    // ---- qual emoção mostrar ----

    fun moodSlot(): String {
        if (NovaMood.sleepyNow()) return "sonolenta"
        return when (NovaMood.dominantId()) {
            "joy", "gratitude", "pride" -> "feliz"
            "excitement" -> "empolgada"
            "curiosity" -> "curiosa"
            "affection" -> "carinho"
            "surprise" -> "surpresa"
            "nostalgia", "sadness", "anxiety" -> "triste"
            "frustration" -> "frustrada"
            "boredom" -> "sonolenta"
            else -> "neutro"
        }
    }

    // ---- comandos de voz ----

    private val LOOK = Regex("\\b(use|usar|troque|trocar|mude|mudar|volte|voltar|coloque|colocar)\\b.*\\b(bola|circulo|gosminha|blob|robozinho|robo|gatinho|gato|fantasminha|fantasma|alienzinho|alien|meus sprites|meu sprite|sprites)\\b")

    fun command(n: String): String? {
        if (prefs == null) return null
        val m = LOOK.find(n) ?: return null
        val w = m.groupValues[2]
        return when (w) {
            "bola", "circulo" -> { setMode("orb"); "Voltei para a bola." }
            "gosminha", "blob" -> pick("blob")
            "robozinho", "robo" -> pick("robo")
            "gatinho", "gato" -> pick("gato")
            "fantasminha", "fantasma" -> pick("fantasma")
            "alienzinho", "alien" -> pick("alien")
            else -> if (anyCustom()) { setMode("custom"); "Agora estou com os seus sprites." }
            else "Você ainda não criou sprites. Abra Ajustes, Aparência da Nova, Meus sprites."
        }
    }

    private fun pick(id: String): String { setMode("char:$id"); return "Pronto, agora sou o ${charLabel(id)}. Para voltar à bola, diga: volte para a bola." }
}

/** Desenha os personagens originais (sem imagens prontas: tudo é desenhado por código, em qualquer emoção). */
object CharArt {

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val rect = RectF()

    private fun fill(c: Int) { p.style = Paint.Style.FILL; p.shader = null; p.color = c }
    private fun line(c: Int, w: Float) { p.style = Paint.Style.STROKE; p.shader = null; p.color = c; p.strokeWidth = w; p.strokeCap = Paint.Cap.ROUND }

    fun draw(c: Canvas, cx: Float, cy: Float, r: Float, ch: String, slot: String, talk: Boolean, open: Boolean, phase: Float, blink: Boolean) {
        val R = r * 0.8f
        val y = cy + (sin(phase * 2f * PI.toFloat()) * R * 0.04f)
        fill(0x33000000); rect.set(cx - R * 0.6f, cy + R * 0.98f, cx + R * 0.6f, cy + R * 1.08f); c.drawOval(rect, p)
        var ink = Color.parseColor("#102030")
        var eyeScale = 1f
        when (ch) {
            "robo" -> {
                line(Color.parseColor("#7C93A6"), R * 0.06f); c.drawLine(cx, y - R * 0.8f, cx, y - R * 1.05f, p)
                fill(Color.parseColor("#00E5FF")); c.drawCircle(cx, y - R * 1.1f, R * 0.09f, p)
                fill(Color.parseColor("#7C93A6")); rect.set(cx - R * 1.05f, y - R * 0.2f, cx - R * 0.85f, y + R * 0.35f); c.drawRoundRect(rect, R * 0.05f, R * 0.05f, p)
                rect.set(cx + R * 0.85f, y - R * 0.2f, cx + R * 1.05f, y + R * 0.35f); c.drawRoundRect(rect, R * 0.05f, R * 0.05f, p)
                fill(Color.parseColor("#9AB4C8")); rect.set(cx - R * 0.95f, y - R * 0.8f, cx + R * 0.95f, y + R * 0.85f); c.drawRoundRect(rect, R * 0.28f, R * 0.28f, p)
                fill(Color.parseColor("#0B1620")); rect.set(cx - R * 0.76f, y - R * 0.6f, cx + R * 0.76f, y + R * 0.66f); c.drawRoundRect(rect, R * 0.2f, R * 0.2f, p)
                ink = Color.parseColor("#00E5FF")
            }
            "gato" -> {
                fill(Color.parseColor("#FFB86B"))
                path.reset(); path.moveTo(cx - R * 0.9f, y); path.lineTo(cx - R * 0.8f, y - R * 1.1f); path.lineTo(cx - R * 0.2f, y - R * 0.7f); path.close(); c.drawPath(path, p)
                path.reset(); path.moveTo(cx + R * 0.9f, y); path.lineTo(cx + R * 0.8f, y - R * 1.1f); path.lineTo(cx + R * 0.2f, y - R * 0.7f); path.close(); c.drawPath(path, p)
                fill(Color.parseColor("#FF9FB5"))
                path.reset(); path.moveTo(cx - R * 0.72f, y - R * 0.3f); path.lineTo(cx - R * 0.7f, y - R * 0.85f); path.lineTo(cx - R * 0.35f, y - R * 0.62f); path.close(); c.drawPath(path, p)
                path.reset(); path.moveTo(cx + R * 0.72f, y - R * 0.3f); path.lineTo(cx + R * 0.7f, y - R * 0.85f); path.lineTo(cx + R * 0.35f, y - R * 0.62f); path.close(); c.drawPath(path, p)
                fill(Color.parseColor("#FFB86B")); c.drawCircle(cx, y + R * 0.05f, R * 0.95f, p)
                line(Color.parseColor("#7a4a1a"), R * 0.03f)
                for (s in intArrayOf(-1, 1)) {
                    c.drawLine(cx + s * R * 0.55f, y + R * 0.3f, cx + s * R * 1.05f, y + R * 0.22f, p)
                    c.drawLine(cx + s * R * 0.55f, y + R * 0.38f, cx + s * R * 1.05f, y + R * 0.42f, p)
                }
                ink = Color.parseColor("#3B2412")
            }
            "fantasma" -> {
                fill(Color.parseColor("#EAF2FF"))
                path.reset(); path.moveTo(cx - R * 0.9f, y + R * 0.85f); path.lineTo(cx - R * 0.9f, y - R * 0.1f)
                rect.set(cx - R * 0.9f, y - R * 1.0f, cx + R * 0.9f, y + R * 0.8f); path.arcTo(rect, 180f, 180f)
                path.lineTo(cx + R * 0.9f, y + R * 0.85f)
                for (i in 0..3) { val x1 = cx + R * 0.9f - i * R * 0.45f; path.quadTo(x1 - R * 0.225f, y + R * 1.1f, x1 - R * 0.45f, y + R * 0.85f) }
                path.close(); c.drawPath(path, p)
                ink = Color.parseColor("#1A2A3A")
            }
            "alien" -> {
                for (s in intArrayOf(-1, 1)) {
                    line(Color.parseColor("#5FB03A"), R * 0.05f); c.drawLine(cx + s * R * 0.4f, y - R * 0.7f, cx + s * R * 0.62f, y - R * 1.1f, p)
                    fill(Color.parseColor("#FF7AD9")); c.drawCircle(cx + s * R * 0.62f, y - R * 1.12f, R * 0.09f, p)
                }
                fill(Color.parseColor("#8BE04E")); rect.set(cx - R * 0.92f, y - R * 0.8f, cx + R * 0.92f, y + R * 0.92f); c.drawOval(rect, p)
                ink = Color.parseColor("#12331A"); eyeScale = 1.35f
            }
            else -> { // blob
                fill(Color.parseColor("#7CE0A0")); rect.set(cx - R, y - R * 0.85f, cx + R, y + R * 0.95f); c.drawOval(rect, p)
                fill(0x55FFFFFF); rect.set(cx - R * 0.65f, y - R * 0.7f, cx - R * 0.15f, y - R * 0.4f); c.drawOval(rect, p)
                ink = Color.parseColor("#103020")
            }
        }
        face(c, cx, y, R, slot, ink, talk, open, blink, eyeScale)
    }

    private fun heart(c: Canvas, x: Float, y: Float, s: Float) {
        fill(Color.parseColor("#FF4D79"))
        path.reset()
        path.moveTo(x, y + s)
        path.cubicTo(x - s * 1.6f, y - s * 0.2f, x - s * 0.7f, y - s * 1.4f, x, y - s * 0.4f)
        path.cubicTo(x + s * 0.7f, y - s * 1.4f, x + s * 1.6f, y - s * 0.2f, x, y + s)
        c.drawPath(path, p)
    }

    private fun face(c: Canvas, fx: Float, fy: Float, R: Float, slot: String, ink: Int, talk: Boolean, open: Boolean, blink: Boolean, es: Float) {
        val ex = R * 0.34f
        val ey = fy - R * 0.08f
        val er = R * 0.11f * es
        val sw = R * 0.06f
        val xs = floatArrayOf(fx - ex, fx + ex)
        when (slot) {
            "feliz" -> for (x in xs) { line(ink, sw); rect.set(x - er, ey - er * 0.6f, x + er, ey + er * 1.4f); c.drawArc(rect, 200f, 140f, false, p) }
            "carinho" -> for (x in xs) heart(c, x, ey, er * 1.1f)
            "empolgada", "surpresa", "ouvindo" -> for (x in xs) {
                fill(ink); c.drawCircle(x, ey, er * 1.35f, p); fill(Color.WHITE); c.drawCircle(x - er * 0.3f, ey - er * 0.4f, er * 0.4f, p)
            }
            "sonolenta" -> for (x in xs) { line(ink, sw); c.drawLine(x - er, ey + er * 0.3f, x + er, ey + er * 0.3f, p) }
            else -> {
                if (blink) for (x in xs) { line(ink, sw); c.drawLine(x - er, ey, x + er, ey, p) }
                else for (i in 0..1) {
                    val x = xs[i]
                    var ox = 0f; var oy = 0f
                    if (slot == "curiosa") { ox = er * 0.5f; oy = -er * 0.4f }
                    if (slot == "pensando") { ox = -er * 0.5f; oy = -er * 0.7f }
                    fill(ink); rect.set(x - er * 0.8f + ox, ey - er * 1.1f + oy, x + er * 0.8f + ox, ey + er * 1.1f + oy); c.drawOval(rect, p)
                }
            }
        }
        // sobrancelhas, lágrima e detalhes
        line(ink, sw * 0.8f)
        when (slot) {
            "triste" -> {
                c.drawLine(xs[0] - er, ey - er * 2.0f, xs[0] + er, ey - er * 2.8f, p); c.drawLine(xs[1] + er, ey - er * 2.0f, xs[1] - er, ey - er * 2.8f, p)
                fill(Color.parseColor("#6EC6FF")); c.drawCircle(xs[0] - er * 0.2f, ey + er * 2.6f, er * 0.5f, p)
            }
            "frustrada" -> { c.drawLine(xs[0] - er, ey - er * 2.8f, xs[0] + er, ey - er * 1.9f, p); c.drawLine(xs[1] + er, ey - er * 2.8f, xs[1] - er, ey - er * 1.9f, p) }
            "curiosa" -> { c.drawLine(xs[1] - er, ey - er * 2.9f, xs[1] + er, ey - er * 2.4f, p); c.drawLine(xs[0] - er, ey - er * 1.9f, xs[0] + er, ey - er * 1.9f, p) }
            "empolgada" -> { fill(Color.parseColor("#FFE082")); for (a in 0..2) c.drawCircle(fx - R * 0.8f + a * R * 0.8f, fy - R * 0.95f + (a % 2) * R * 0.1f, R * 0.05f, p) }
            "pensando" -> { fill(ink); for (a in 0..2) c.drawCircle(fx + R * 0.55f + a * R * 0.14f, fy - R * 0.72f - a * R * 0.06f, R * 0.04f + a * R * 0.01f, p) }
            "sonolenta" -> { tp.color = ink; tp.textSize = R * 0.3f; c.drawText("z", fx + R * 0.55f, fy - R * 0.55f, tp); tp.textSize = R * 0.2f; c.drawText("z", fx + R * 0.8f, fy - R * 0.75f, tp) }
            "ouvindo" -> { line(ink, sw * 0.7f); for (k in 1..2) { rect.set(fx + R * (0.95f + k * 0.08f) - R * k * 0.12f, fy - R * 0.2f * k, fx + R * (0.95f + k * 0.08f) + R * k * 0.12f, fy + R * 0.2f * k); c.drawArc(rect, -50f, 100f, false, p) } }
        }
        // boca
        val my = fy + R * 0.3f
        if (talk) {
            if (open) { fill(ink); rect.set(fx - R * 0.14f, my - R * 0.08f, fx + R * 0.14f, my + R * 0.18f); c.drawOval(rect, p) }
            else { line(ink, sw); rect.set(fx - R * 0.18f, my - R * 0.08f, fx + R * 0.18f, my + R * 0.12f); c.drawArc(rect, 20f, 140f, false, p) }
            return
        }
        when (slot) {
            "feliz" -> { fill(ink); rect.set(fx - R * 0.22f, my - R * 0.12f, fx + R * 0.22f, my + R * 0.2f); c.drawArc(rect, 0f, 180f, true, p) }
            "empolgada" -> { fill(ink); rect.set(fx - R * 0.28f, my - R * 0.14f, fx + R * 0.28f, my + R * 0.26f); c.drawArc(rect, 0f, 180f, true, p) }
            "triste" -> { line(ink, sw); rect.set(fx - R * 0.18f, my, fx + R * 0.18f, my + R * 0.24f); c.drawArc(rect, 200f, 140f, false, p) }
            "surpresa" -> { fill(ink); c.drawCircle(fx, my + R * 0.04f, R * 0.1f, p) }
            "sonolenta" -> { line(ink, sw); c.drawCircle(fx, my + R * 0.05f, R * 0.05f, p) }
            "frustrada" -> {
                line(ink, sw); path.reset(); path.moveTo(fx - R * 0.22f, my + R * 0.05f)
                for (i in 1..4) path.lineTo(fx - R * 0.22f + i * R * 0.11f, my + R * (if (i % 2 == 1) 0.0f else 0.1f)); c.drawPath(path, p)
            }
            "curiosa", "pensando", "ouvindo" -> { line(ink, sw); c.drawLine(fx - R * 0.1f, my + R * 0.06f, fx + R * 0.15f, my + R * 0.03f, p) }
            else -> { line(ink, sw); rect.set(fx - R * 0.18f, my - R * 0.08f, fx + R * 0.18f, my + R * 0.12f); c.drawArc(rect, 20f, 140f, false, p) }
        }
    }
}
