package com.nova.assistente

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Grade de pixels para desenhar os sprites da Nova. */
class PixelEditorView(context: Context, private val n: Int = 24) : View(context) {

    val px = IntArray(n * n)
    var color: Int = Color.parseColor("#00E5FF")
    private val paint = Paint()
    private val grid = Paint().apply { color = Color.parseColor("#33FFFFFF"); strokeWidth = 1f }

    override fun onMeasure(w: Int, h: Int) {
        val s = MeasureSpec.getSize(w)
        setMeasuredDimension(s, s)
    }

    override fun onDraw(canvas: Canvas) {
        val cell = width.toFloat() / n
        for (y in 0 until n) for (x in 0 until n) {
            val v = px[y * n + x]
            paint.color = if ((x + y) % 2 == 0) Color.parseColor("#1B2B38") else Color.parseColor("#223646")
            canvas.drawRect(x * cell, y * cell, (x + 1) * cell, (y + 1) * cell, paint)
            if (v != 0) { paint.color = v; canvas.drawRect(x * cell, y * cell, (x + 1) * cell, (y + 1) * cell, paint) }
        }
        for (i in 0..n) { canvas.drawLine(i * cell, 0f, i * cell, height.toFloat(), grid); canvas.drawLine(0f, i * cell, width.toFloat(), i * cell, grid) }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action == MotionEvent.ACTION_DOWN) parent?.requestDisallowInterceptTouchEvent(true)
        if (e.action == MotionEvent.ACTION_DOWN || e.action == MotionEvent.ACTION_MOVE) {
            val cell = width.toFloat() / n
            val x = (e.x / cell).toInt()
            val y = (e.y / cell).toInt()
            if (x in 0 until n && y in 0 until n && px[y * n + x] != color) { px[y * n + x] = color; invalidate() }
        }
        return true
    }

    fun clear() { px.fill(0); invalidate() }

    fun toBitmap(): Bitmap = Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888)

    fun load(b: Bitmap) {
        val s = Bitmap.createScaledBitmap(b, n, n, false)
        s.getPixels(px, 0, n, 0, 0, n, n)
        for (i in px.indices) if (Color.alpha(px[i]) < 100) px[i] = 0 else px[i] = px[i] or (0xFF shl 24)
        invalidate()
    }
}

object SpriteUi {

    private val PALETTE = listOf(
        "#00000000", "#FFFFFF", "#000000", "#00E5FF", "#FF5252", "#FFAB40", "#FFE082",
        "#69F0AE", "#448AFF", "#B388FF", "#FF80AB", "#8D6E63", "#9E9E9E", "#7CE0A0"
    )

    /** Escolher a aparência: bola, personagens ou os sprites do usuário. */
    fun showLook(act: Activity, onPickImage: (String) -> Unit, onChanged: () -> Unit) {
        val ids = ArrayList<String>()
        val names = ArrayList<String>()
        ids.add("orb"); names.add("Bola (padrão)")
        for (c in NovaSprites.CHARS) { ids.add("char:${c.id}"); names.add(c.label) }
        ids.add("custom"); names.add("Meus sprites")
        var sel = ids.indexOf(NovaSprites.mode).coerceAtLeast(0)
        AlertDialog.Builder(act, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Aparência da Nova")
            .setSingleChoiceItems(names.toTypedArray(), sel) { _, i -> sel = i }
            .setPositiveButton("Usar") { _, _ ->
                if (ids[sel] == "custom" && !NovaSprites.anyCustom()) {
                    Toast.makeText(act, "Você ainda não criou nenhum sprite. Toque em Criar meus sprites.", Toast.LENGTH_LONG).show()
                } else {
                    NovaSprites.setMode(ids[sel]); onChanged()
                }
            }
            .setNeutralButton("Criar meus sprites") { _, _ -> showSlots(act, onPickImage, onChanged) }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    /** Lista das situações (emoções e falas) para desenhar. */
    fun showSlots(act: Activity, onPickImage: (String) -> Unit, onChanged: () -> Unit) {
        val labels = NovaSprites.SLOTS.map { (id, name) -> (if (NovaSprites.hasCustom(id)) "✓ " else "   ") + name }.toTypedArray()
        AlertDialog.Builder(act, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Qual desenho você quer fazer?")
            .setItems(labels) { _, i ->
                val (id, name) = NovaSprites.SLOTS[i]
                showEditor(act, id, name, onPickImage) { onChanged(); showSlots(act, onPickImage, onChanged) }
            }
            .setPositiveButton("Usar meus sprites") { _, _ ->
                if (NovaSprites.anyCustom()) { NovaSprites.setMode("custom"); onChanged() }
                else Toast.makeText(act, "Desenhe pelo menos o Normal primeiro.", Toast.LENGTH_LONG).show()
            }
            .setNegativeButton("Fechar", null)
            .show()
    }

    fun showEditor(act: Activity, slot: String, name: String, onPickImage: (String) -> Unit, done: () -> Unit) {
        val d = act.resources.displayMetrics.density
        val ed = PixelEditorView(act)
        NovaSprites.custom(slot)?.let { ed.load(it) }
        val box = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL; setPadding((12 * d).toInt(), (8 * d).toInt(), (12 * d).toInt(), 0) }
        box.addView(TextView(act).apply {
            text = "Toque e arraste para pintar. O primeiro quadrado da paleta apaga."; textSize = 12f
        })
        box.addView(ed, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        val pal = LinearLayout(act).apply { orientation = LinearLayout.HORIZONTAL }
        val row2 = LinearLayout(act).apply { orientation = LinearLayout.HORIZONTAL }
        val chips = ArrayList<View>()
        PALETTE.forEachIndexed { i, hex ->
            val c = Color.parseColor(if (hex.length == 9) "#00000000" else hex)
            val chip = View(act).apply {
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(if (i == 0) Color.parseColor("#33FFFFFF") else c); setStroke((2 * d).toInt(), Color.WHITE)
                }
                setOnClickListener { ed.color = if (i == 0) 0 else (c or (0xFF shl 24)) ; Toast.makeText(act, if (i == 0) "Borracha" else "Cor escolhida", Toast.LENGTH_SHORT).show() }
            }
            chips.add(chip)
            val lp = LinearLayout.LayoutParams(0, (34 * d).toInt(), 1f).apply { setMargins((2 * d).toInt(), (4 * d).toInt(), (2 * d).toInt(), 0) }
            (if (i < 7) pal else row2).addView(chip, lp)
        }
        box.addView(pal); box.addView(row2)
        val tools = LinearLayout(act).apply { orientation = LinearLayout.HORIZONTAL }
        tools.addView(Button(act).apply { text = "Base do personagem"; textSize = 11f; setOnClickListener {
            val m = NovaSprites.mode
            val ch = if (m.startsWith("char:")) m.removePrefix("char:") else "blob"
            val big = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
            CharArt.draw(Canvas(big), 48f, 48f, 48f, ch, slot, false, false, 0f, false)
            ed.load(big)
        } }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        tools.addView(Button(act).apply { text = "Limpar"; textSize = 11f; setOnClickListener { ed.clear() } }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        tools.addView(Button(act).apply { text = "Imagem"; textSize = 11f; setOnClickListener { onPickImage(slot) } }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        box.addView(tools)
        AlertDialog.Builder(act, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Desenho: $name")
            .setView(ScrollView(act).apply { addView(box) })
            .setPositiveButton("Salvar") { _, _ ->
                if (ed.px.all { it == 0 }) NovaSprites.deleteCustom(slot) else NovaSprites.saveCustom(slot, ed.toBitmap())
                done()
            }
            .setNeutralButton("Apagar desenho") { _, _ -> NovaSprites.deleteCustom(slot); done() }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
