package com.nova.assistente

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/** O círculo animado da Nova. Muda de cor e velocidade conforme o estado. */
class OrbView(context: Context) : View(context) {

    enum class State { IDLE, LISTENING, THINKING, SPEAKING }

    var state: State = State.IDLE
        set(value) {
            field = value
            invalidate()
        }

    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val box = RectF()
    private var phase = 0f

    private val cyan = Color.parseColor("#00E5FF")
    private val amber = Color.parseColor("#FFB74D")

    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 4000
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        animator.start()
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        (color and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)

    private var moodSlot = "neutro"
    private var lastMood = 0L
    private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    init { NovaSprites.init(context) }

    override fun onDraw(canvas: Canvas) {
        val mode = NovaSprites.mode
        if (mode != "orb" && drawSprite(canvas, mode)) return
        drawOrb(canvas)
    }

    /** Devolve false quando não há o que desenhar (aí volta para a bola). */
    private fun drawSprite(canvas: Canvas, mode: String): Boolean {
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) / 2f
        if (r <= 0f) return true
        val now = System.currentTimeMillis()
        if (now - lastMood > 800) { moodSlot = NovaSprites.moodSlot(); lastMood = now }
        val talking = state == State.SPEAKING
        val open = (now / 170) % 2 == 0L
        val slot = when (state) {
            State.LISTENING -> "ouvindo"
            State.THINKING -> "pensando"
            else -> moodSlot
        }
        if (mode == "custom") {
            val key = if (talking) (if (open) "fala1" else "fala2") else slot
            val bmp = NovaSprites.customFor(key) ?: return false
            val s = r * 1.7f
            val bob = sin(phase * 2f * PI.toFloat()) * s * 0.03f
            bmpPaint.isFilterBitmap = bmp.width > 48
            val ratio = bmp.width.toFloat() / bmp.height
            val w = if (ratio >= 1f) s else s * ratio
            val h = if (ratio >= 1f) s / ratio else s
            box.set(cx - w / 2, cy - h / 2 + bob, cx + w / 2, cy + h / 2 + bob)
            canvas.drawBitmap(bmp, null, box, bmpPaint)
            return true
        }
        val blink = (phase * 4f) % 1f < 0.05f
        CharArt.draw(canvas, cx, cy, r, mode.removePrefix("char:"), slot, talking, open, phase, blink && !talking)
        return true
    }

    private fun drawOrb(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) / 2f * 0.92f
        if (r <= 0f) return

        // Multiplicadores inteiros mantêm o loop da animação sem "pulos".
        val k = when (state) {
            State.IDLE -> 1
            State.LISTENING -> 2
            State.SPEAKING -> 3
            State.THINKING -> 4
        }
        val color = if (state == State.THINKING) amber else cyan
        val pulse = sin(phase * 2f * PI.toFloat() * k)

        // brilho
        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(
            cx, cy, r * 0.8f,
            withAlpha(color, (80 + pulse * 30).toInt()), Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r * 0.8f, paint)
        paint.shader = null

        // anel externo fixo
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f * density
        paint.color = withAlpha(color, 70)
        canvas.drawCircle(cx, cy, r, paint)

        // anéis giratórios
        drawArcs(canvas, cx, cy, r * 0.82f, 3, 70f, 6f, phase * 360f * k, color)
        drawArcs(canvas, cx, cy, r * 0.64f, 4, 40f, 4f, -phase * 360f * k, withAlpha(color, 200))

        // núcleo
        val coreR = r * 0.3f * (1f + 0.07f * pulse)
        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(
            cx, cy, coreR,
            Color.WHITE, color,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, coreR, paint)
        paint.shader = null
    }

    private fun drawArcs(
        canvas: Canvas, cx: Float, cy: Float, radius: Float,
        count: Int, sweep: Float, widthDp: Float, rotation: Float, color: Int
    ) {
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = widthDp * density
        paint.strokeCap = Paint.Cap.ROUND
        paint.color = color
        box.set(cx - radius, cy - radius, cx + radius, cy + radius)
        val step = 360f / count
        for (i in 0 until count) {
            canvas.drawArc(box, rotation + i * step, sweep, false, paint)
        }
        paint.strokeCap = Paint.Cap.BUTT
    }
}
