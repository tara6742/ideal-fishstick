package com.nova.assistente

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Autoclicker e macros de toque (v4.8), pela acessibilidade do Android.
 * Grava toques e deslizes (como num joystick), repete no intervalo que você escolher, segura toques longos
 * (por exemplo, para atacar ou minerar no Minecraft) e para pelo botão vermelho PARAR na tela.
 * Não é um robô que "joga sozinho" olhando a tela: só repete o que você gravou.
 * Recusa jogos online competitivos (Brawl Stars, onde a Supercell proíbe automação e bane contas) e apps sensíveis.
 */
object NovaClicker {

    class Act(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val ms: Long) {
        val swipe get() = Math.abs(x2 - x1) > 40 || Math.abs(y2 - y1) > 40
    }

    private val main = Handler(Looper.getMainLooper())
    private var acts = ArrayList<Act>()
    @Volatile private var running = false
    private var stopView: TextView? = null
    private var capView: FrameLayout? = null
    private const val MAX_MIN = 30L

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("nova", Context.MODE_PRIVATE)

    private fun toJson(l: List<Act>) = JSONArray().also { a -> l.forEach { a.put(JSONObject().put("a", it.x1.toDouble()).put("b", it.y1.toDouble()).put("c", it.x2.toDouble()).put("d", it.y2.toDouble()).put("m", it.ms)) } }
    private fun fromJson(a: JSONArray) = ArrayList<Act>().also { l -> for (i in 0 until a.length()) { val o = a.getJSONObject(i); l.add(Act(o.getDouble("a").toFloat(), o.getDouble("b").toFloat(), o.getDouble("c").toFloat(), o.getDouble("d").toFloat(), o.getLong("m"))) } }

    private fun load(ctx: Context) { if (acts.isEmpty()) try { acts = fromJson(JSONArray(prefs(ctx).getString("clicker_acts", "[]"))) } catch (e: Exception) { } }
    private fun save(ctx: Context) { prefs(ctx).edit().putString("clicker_acts", toJson(acts).toString()).apply() }

    private val blockedGames = Regex("""com\.supercell\.brawlstars""")
    private val sensitive = Regex("""bank|banco|nubank|itau|bradesco|santander|caixa|picpay|mercadopago|pagseguro|paypal|wallet|\.pay|whatsapp|telegram|gmail|\.settings|vending|password|authenticator|\.dialer|messaging""")

    /** null se pode clicar no app da frente; senão, o motivo. */
    private fun guard(): String? {
        val p = NovaAccessibilityService.instance?.frontPackage() ?: return null
        if (p == "com.nova.assistente") return null
        if (blockedGames.containsMatchIn(p)) return "Não faço isso no Brawl Stars: a Supercell proíbe automação e bane contas, além de atrapalhar outros jogadores."
        if (sensitive.containsMatchIn(p)) return "Não clico automaticamente nesse app (banco, pagamento, mensagens ou ajustes) por segurança."
        return null
    }

    // ---------------- gestos ----------------
    private fun gesture(svc: AccessibilityService, a: Act, holdMs: Long = 0): Boolean {
        val path = Path()
        path.moveTo(a.x1, a.y1)
        if (a.swipe) path.lineTo(a.x2, a.y2)
        val dur = if (holdMs > 0) holdMs else if (a.swipe) a.ms.coerceIn(60, 3000) else 40L
        val latch = CountDownLatch(1)
        var ok = false
        main.post {
            try {
                val g = GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0, dur.coerceIn(1, GestureDescription.getMaxGestureDuration()))).build()
                val sent = svc.dispatchGesture(g, object : AccessibilityService.GestureResultCallback() {
                    override fun onCompleted(d: GestureDescription?) { ok = true; latch.countDown() }
                    override fun onCancelled(d: GestureDescription?) { latch.countDown() }
                }, null)
                if (!sent) latch.countDown()
            } catch (e: Exception) { latch.countDown() }
        }
        latch.await(dur + 2000, TimeUnit.MILLISECONDS)
        return ok
    }

    // ---------------- gravar toque ou deslize ----------------
    private fun capture(ctx: Context) {
        val svc = NovaAccessibilityService.instance ?: return
        main.post {
            val wm = svc.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val v = FrameLayout(svc)
            v.setBackgroundColor(Color.argb(60, 0, 0, 0))
            val t = TextView(svc).apply { text = "Toque (ou arraste) onde a Nova deve agir"; setTextColor(Color.WHITE); textSize = 18f; setBackgroundColor(Color.argb(160, 0, 0, 0)); setPadding(30, 20, 30, 20) }
            v.addView(t, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
            var dx = 0f; var dy = 0f; var t0 = 0L
            v.setOnTouchListener { _, e ->
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> { dx = e.rawX; dy = e.rawY; t0 = System.currentTimeMillis() }
                    MotionEvent.ACTION_UP -> {
                        val a = Act(dx, dy, e.rawX, e.rawY, (System.currentTimeMillis() - t0).coerceAtLeast(60))
                        acts.add(a); save(ctx)
                        try { wm.removeView(v) } catch (x: Exception) { }
                        capView = null
                        NovaChatBridge.say("Gravado: ${if (a.swipe) "deslize" else "toque"} número ${acts.size}.")
                    }
                }
                true
            }
            val lp = WindowManager.LayoutParams(-1, -1, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT)
            try { wm.addView(v, lp); capView = v } catch (e: Exception) { return@post }
            main.postDelayed({ try { if (capView === v) { wm.removeView(v); capView = null } } catch (e: Exception) { } }, 30_000)
        }
    }

    // ---------------- botão PARAR ----------------
    private fun showStop() {
        val svc = NovaAccessibilityService.instance ?: return
        main.post {
            val wm = svc.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val b = TextView(svc).apply { text = "■ PARAR"; setTextColor(Color.WHITE); textSize = 16f; setBackgroundColor(Color.argb(220, 200, 0, 0)); setPadding(36, 24, 36, 24); setOnClickListener { stop() } }
            val lp = WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT)
            lp.gravity = Gravity.TOP or Gravity.END; lp.y = 120
            try { wm.addView(b, lp); stopView = b } catch (e: Exception) { }
        }
    }

    fun stop() {
        running = false
        main.post {
            val svc = NovaAccessibilityService.instance
            val wm = svc?.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            try { stopView?.let { wm?.removeView(it) } } catch (e: Exception) { }
            stopView = null
        }
    }

    // ---------------- executar ----------------
    /** intervalMs: pausa entre ações. times <= 0: até o tempo máximo. holdMs > 0: segura a primeira ação. */
    private fun run(ctx: Context, intervalMs: Long, times: Int, totalMs: Long, holdMs: Long): String {
        val svc = NovaAccessibilityService.instance ?: return "Ative a acessibilidade do Nova nos Ajustes (e, depois de atualizar, desligue e ligue de novo para liberar os gestos)."
        load(ctx)
        if (acts.isEmpty()) return "Primeiro grave um ponto: diga gravar toque, abra o jogo e toque onde quer clicar."
        if (running) return "Já estou clicando. Toque em PARAR para encerrar."
        val interval = intervalMs.coerceAtLeast(40)
        running = true
        Thread {
            try {
                Thread.sleep(5000)
                showStop()
                val end = System.currentTimeMillis() + minOf(if (totalMs > 0) totalMs else Long.MAX_VALUE, MAX_MIN * 60_000)
                var n = 0
                while (running && System.currentTimeMillis() < end && (times <= 0 || n < times)) {
                    if (n % 20 == 0) { val g = guard(); if (g != null) { NovaChatBridge.say(g); break } }
                    for (a in acts.toList()) {
                        if (!running) break
                        val hold = if (holdMs > 0) minOf(holdMs, maxOf(1L, end - System.currentTimeMillis())) else 0L
                        gesture(svc, a, hold)
                        if (holdMs <= 0) Thread.sleep(interval)
                    }
                    n++
                }
            } catch (e: Exception) {
                NovaLog.err("clicker", e)
            } finally {
                running = false
                stop()
                NovaChatBridge.say("Autoclicker parou.")
            }
        }.start()
        return "Começo em 5 segundos. Abra o jogo agora. Para parar, toque no botão vermelho PARAR (para no máximo em $MAX_MIN minutos)."
    }

    // ---------------- comandos ----------------
    private fun seconds(v: String, unit: String): Long {
        val x = v.replace(',', '.').toDoubleOrNull() ?: return 0
        return when {
            unit.startsWith("mili") || unit == "ms" -> x.toLong()
            unit.startsWith("min") -> (x * 60_000).toLong()
            else -> (x * 1000).toLong()
        }
    }

    fun handle(ctx: Context, n: String): String? {
        fun m(p: String) = Regex(p).find(n)
        if (m("""^(?:parar|pare|para|desligar|desativar|encerrar) (?:o )?(?:auto ?clic\w+|de clicar|cliques?|macro)$""") != null) { stop(); return "Parei." }
        if (m("""^(?:gravar|definir|adicionar|marcar|novo) (?:um |o )?(?:ponto|toque|clique|deslize|movimento)(?: de clique)?$""") != null) {
            if (NovaAccessibilityService.instance == null) return "Ative a acessibilidade do Nova primeiro."
            Thread { Thread.sleep(6000); capture(ctx) }.start()
            return "Abra o jogo agora. Em 6 segundos aparece uma tela escura: toque ou arraste onde a Nova deve agir."
        }
        if (m("""^(?:limpar|apagar|zerar) (?:os )?(?:pontos|toques|cliques|macro)$""") != null) { acts.clear(); save(ctx); return "Pontos apagados." }
        if (m("""^(?:meus pontos|quantos pontos(?: tenho)?|pontos de clique)$""") != null) { load(ctx); return if (acts.isEmpty()) "Nenhum ponto gravado." else "Você tem ${acts.size} ação(ões) gravada(s)." }
        m("""^salvar (?:os )?pontos (?:como |de )?([a-z0-9 ]+)$""")?.let {
            load(ctx)
            val o = try { JSONObject(prefs(ctx).getString("clicker_sets", "{}")) } catch (e: Exception) { JSONObject() }
            o.put(it.groupValues[1].trim(), toJson(acts)); prefs(ctx).edit().putString("clicker_sets", o.toString()).apply()
            return "Salvei os pontos como ${it.groupValues[1].trim()}."
        }
        m("""^(?:usar|carregar) (?:os )?pontos (?:de |do |da )?([a-z0-9 ]+)$""")?.let {
            val o = try { JSONObject(prefs(ctx).getString("clicker_sets", "{}")) } catch (e: Exception) { JSONObject() }
            val a = o.optJSONArray(it.groupValues[1].trim()) ?: return "Não achei esse conjunto."
            acts = fromJson(a); save(ctx); return "Carreguei ${acts.size} ação(ões)."
        }
        m("""^segurar (?:o )?(?:ponto |toque )?(?:por |durante )?(\d+) (segundos?|minutos?)$""")?.let {
            val total = seconds(it.groupValues[1], it.groupValues[2])
            guard()?.let { g -> return g }
            return run(ctx, 40, 0, total, 55_000)
        }
        m("""^clicar (\d+) vezes por segundo$""")?.let {
            val per = it.groupValues[1].toLong().coerceAtLeast(1)
            guard()?.let { g -> return g }
            return run(ctx, 1000 / per, 0, 0, 0)
        }
        m("""^(?:ligar |ativar |iniciar |comecar )?(?:o )?(?:auto ?clic\w+|clique automatico|cliques automaticos)(?: a cada (\d+(?:[.,]\d+)?) ?(milisegundos?|milissegundos?|ms|segundos?|s|minutos?))?(?: (?:por |durante )?(\d+) (vezes|segundos?|minutos?))?$""")?.let {
            val iv = if (it.groupValues[1].isNotEmpty()) seconds(it.groupValues[1], it.groupValues[2]) else 1000L
            var times = 0; var total = 0L
            if (it.groupValues[3].isNotEmpty()) {
                if (it.groupValues[4] == "vezes") times = it.groupValues[3].toInt() else total = seconds(it.groupValues[3], it.groupValues[4])
            }
            guard()?.let { g -> return g }
            return run(ctx, iv, times, total, 0)
        }
        return null
    }

    /** Usado pela tela do app. */
    fun startFromUi(ctx: Context, intervalMs: Long, times: Int): String { guard()?.let { return it }; return run(ctx, intervalMs, times, 0, 0) }
    fun recordFromUi(ctx: Context): String = handle(ctx, "gravar toque") ?: ""
    fun clearFromUi(ctx: Context) { acts.clear(); save(ctx) }
}
