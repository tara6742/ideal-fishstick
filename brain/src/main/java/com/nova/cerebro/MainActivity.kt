package com.nova.cerebro

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private val NOVA = "com.nova.assistente"

    private lateinit var info: TextView
    private lateinit var live: TextView
    private lateinit var result: TextView
    private lateinit var link: TextView
    private val main = Handler(Looper.getMainLooper())
    private var alive = false

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun btn(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setTextColor(Color.parseColor("#001018"))
        background = android.graphics.drawable.GradientDrawable().apply { cornerRadius = dp(20).toFloat(); setColor(Color.parseColor("#00E5FF")) }
        setOnClickListener { onClick() }
    }

    private fun lp() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }

    private fun text(t: String, size: Float, color: String) = TextView(this).apply {
        text = t; textSize = size; setTextColor(Color.parseColor(color))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val p = StudyService.prefs(this)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(24), dp(18), dp(24)) }
        box.addView(text("Nova Cérebro", 26f, "#00E5FF"))
        box.addView(text("Um segundo app que estuda sozinho e ajuda a Nova a saber mais.", 13f, "#9FB3C8"))

        link = text("", 14f, "#E8F4F8").apply { setPadding(0, dp(12), 0, 0) }
        box.addView(link)
        box.addView(btn("Abrir a Nova") {
            val i = packageManager.getLaunchIntentForPackage(NOVA)
            if (i != null) startActivity(i) else Toast.makeText(this, "A Nova não está instalada.", Toast.LENGTH_SHORT).show()
        }, lp())

        info = text("", 14f, "#E8F4F8").apply { setPadding(0, dp(12), 0, 0) }
        live = text("", 13f, "#FFB74D")
        box.addView(info); box.addView(live)

        box.addView(btn("Estudar a lista pronta (Wikipédia)") { requestNotif(); StudyService.start(this, StudyService.SEEDS) }, lp())
        box.addView(btn("Estudar a fila que está parada") { requestNotif(); StudyService.start(this, StudyService.QUEUE) }, lp())
        val topic = EditText(this).apply { hint = "Assunto para estudar, ex.: Dragon Ball"; setTextColor(Color.WHITE); setHintTextColor(Color.parseColor("#7A8A99")); setSingleLine() }
        box.addView(topic, lp())
        box.addView(btn("Estudar este assunto") {
            val t = topic.text.toString().trim()
            if (t.isNotEmpty()) { requestNotif(); StudyService.start(this, StudyService.TOPIC, t); topic.setText("") }
        }, lp())
        box.addView(Switch(this).apply {
            text = "Ao estudar um assunto, ler também até 8 links dele"; setTextColor(Color.WHITE); isChecked = p.getBoolean("auto", false)
            setOnCheckedChangeListener { _, c -> p.edit().putBoolean("auto", c).apply() }
        }, lp())
        box.addView(text("Palavras selecionadas", 16f, "#00E5FF").apply { setPadding(0, dp(16), 0, 0) })
        box.addView(text("Ele fica estudando só artigos sobre estas palavras, sem parar, até você tocar em Parar.", 13f, "#9FB3C8"))
        val words = EditText(this).apply {
            hint = "Ex.: dragon ball, buracos negros, Roma antiga"; setTextColor(Color.WHITE); setHintTextColor(Color.parseColor("#7A8A99"))
            setText(p.getString("words", ""))
        }
        box.addView(words, lp())
        box.addView(btn("Estudar só estas palavras até parar") {
            val t = words.text.toString().trim()
            if (t.length < 2) { Toast.makeText(this, "Escreva pelo menos uma palavra.", Toast.LENGTH_SHORT).show(); return@btn }
            p.edit().putString("words", t).apply()
            requestNotif(); StudyService.start(this, StudyService.WORDS)
        }, lp())
        box.addView(btn("Aprender com vídeos do YouTube (essas palavras)") {
            val t = words.text.toString().trim()
            if (t.length < 2) { Toast.makeText(this, "Escreva pelo menos uma palavra.", Toast.LENGTH_SHORT).show(); return@btn }
            p.edit().putString("words", t).apply()
            requestNotif(); StudyService.start(this, StudyService.VIDEOS)
        }, lp())
        box.addView(btn("Pesquisar nos 4 lugares ao mesmo tempo") {
            val t = words.text.toString().trim()
            if (t.length < 2) { Toast.makeText(this, "Escreva pelo menos uma palavra.", Toast.LENGTH_SHORT).show(); return@btn }
            p.edit().putString("words", t).apply()
            requestNotif(); StudyService.start(this, StudyService.MULTI)
        }, lp())
        box.addView(text("4 lugares: Wikipédia, Wikilivros e Wikiversidade, DuckDuckGo e YouTube. Roda tudo junto até acabar ou você tocar em Parar.", 12f, "#9FB3C8"))
        box.addView(text("Vídeos: precisa da acessibilidade do Cérebro ligada (desligue e ligue de novo depois de atualizar), do YouTube instalado e da tela desbloqueada. Ele não ouve o vídeo: tira capturas, lê o texto e a transcrição. Não mexa no celular enquanto ele trabalha.", 12f, "#9FB3C8"))

        box.addView(text("Se adaptar", 16f, "#00E5FF").apply { setPadding(0, dp(16), 0, 0) })
        box.addView(text("Quando a Nova pergunta algo que o Cérebro não sabe bem, a pergunta fica guardada aqui (só no celular). Nada é estudado sozinho.", 13f, "#9FB3C8"))
        box.addView(btn("Estudar o que a Nova não soube") { requestNotif(); StudyService.start(this, StudyService.DOUBTS) }, lp())
        box.addView(Switch(this).apply {
            text = "Guardar as dúvidas da Nova"; setTextColor(Color.WHITE); isChecked = p.getBoolean("log_doubts", true)
            setOnCheckedChangeListener { _, c -> p.edit().putBoolean("log_doubts", c).apply() }
        }, lp())

        box.addView(btn("Parar") { Status.stop = true; Status.line = "Parando…" }, lp())

        box.addView(text("Rede neural", 16f, "#00E5FF").apply { setPadding(0, dp(16), 0, 0) })
        box.addView(text("Treina a rede com o que ele já guardou, continuando de onde parou. Escreva o tempo com unidade: 90 (minutos), 2h, 1h30, 1 dia, 1d 6h. Vazio treina sem parar, até tocar em Parar. O máximo é 67000 horas. Treinar por muito tempo gasta bateria e esquenta o celular: o melhor é deixar carregando.", 13f, "#9FB3C8"))
        val mins = EditText(this).apply {
            hint = "Tempo: 30, 2h, 1h30, 1 dia… (vazio = sem parar)"
            setTextColor(Color.WHITE); setHintTextColor(Color.parseColor("#7A8A99")); setSingleLine(); setText(p.getString("train_min", ""))
        }
        box.addView(mins, lp())
        box.addView(btn("Treinar a rede neural") {
            val t = mins.text.toString().trim()
            val m = if (t.isEmpty()) 0L else parseMinutes(t)
            if (m == null) { Toast.makeText(this, "Não entendi o tempo. Exemplos: 30, 2h, 1h30, 1 dia, 1d 6h", Toast.LENGTH_LONG).show(); return@btn }
            if (m > StudyService.MAX_TRAIN_MIN) { Toast.makeText(this, "O máximo é 67000 horas.", Toast.LENGTH_LONG).show(); return@btn }
            p.edit().putString("train_min", t).apply()
            requestNotif(); StudyService.start(this, StudyService.TRAIN, m.toString())
        }, lp())
        box.addView(btn("Deixar o Cérebro fora da economia de bateria") {
            try { startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) } catch (e: Exception) {
                Toast.makeText(this, "Abra Configurações > Bateria e deixe o Nova Cérebro sem restrição.", Toast.LENGTH_LONG).show()
            }
        }, lp())

        box.addView(text("Explorar apps", 16f, "#00E5FF").apply { setPadding(0, dp(16), 0, 0) })
        box.addView(btn("Escolher apps para explorar") { showApps() }, lp())
        box.addView(btn("Ativar acessibilidade do Cérebro") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }, lp())
        box.addView(btn("Explorar os apps escolhidos agora") { requestNotif(); StudyService.start(this, StudyService.EXPLORE) }, lp())

        box.addView(text("Limite de tamanho", 16f, "#00E5FF").apply { setPadding(0, dp(16), 0, 0) })
        val capBtn = btn("Limite: " + p.getInt("cap_mb", 200) + " MB (toque para mudar)") { }
        box.addView(capBtn, lp())
        capBtn.let { v ->
            v.setOnClickListener {
                val opts = arrayOf("50 MB", "200 MB", "500 MB", "1000 MB")
                val vals = intArrayOf(50, 200, 500, 1000)
                AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle("Limite de tamanho").setItems(opts) { _, i ->
                    p.edit().putInt("cap_mb", vals[i]).apply(); v.text = "Limite: ${vals[i]} MB (toque para mudar)"
                }.show()
            }
        }

        box.addView(text("Testar o cérebro", 16f, "#00E5FF").apply { setPadding(0, dp(16), 0, 0) })
        val q = EditText(this).apply { hint = "Pergunte algo, ou escreva: parecidas com X"; setTextColor(Color.WHITE); setHintTextColor(Color.parseColor("#7A8A99")); setSingleLine() }
        box.addView(q, lp())
        result = text("", 13f, "#E8F4F8")
        box.addView(btn("Perguntar") {
            val t = q.text.toString().trim()
            if (t.isEmpty()) return@btn
            result.text = "Procurando…"
            Thread {
                val out = try {
                    if (t.startsWith("parecidas com ")) {
                        val s = Neural.similar(t.removePrefix("parecidas com "), 10)
                        if (s.isEmpty()) "Não sei essa palavra ainda (ou a rede não foi treinada)." else "A rede acha parecidas: " + s.joinToString(", ")
                    } else {
                        val hs = Search.search(this, t, 2)
                        if (hs.isEmpty()) "Não achei nada." else hs.joinToString("\n\n") { "[${it.title}] cobertura ${Math.round(it.coverage * 100)}%\n${it.text.take(400)}" }
                    }
                } catch (e: Exception) { "Erro: " + e.message }
                main.post { result.text = out }
            }.start()
        }, lp())
        box.addView(result)
        box.addView(btn("Apagar tudo que ele sabe") {
            AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle("Apagar tudo?").setMessage("Isso apaga os textos e a rede neural.")
                .setPositiveButton("Apagar") { _, _ ->
                    Thread { BrainDb.get(this).clear(); Neural.clear(this); main.post { Toast.makeText(this, "Apagado.", Toast.LENGTH_SHORT).show() } }.start()
                }.setNegativeButton("Cancelar", null).show()
        }, lp())

        setContentView(ScrollView(this).apply { addView(box); setBackgroundColor(Color.parseColor("#05080F")) })
    }

    /** Diz se a Nova instalada consegue ler o Cérebro. */
    private fun linkStatus(): String {
        val v = try { packageManager.getPackageInfo(NOVA, 0).versionName } catch (e: PackageManager.NameNotFoundException) {
            return "Nova: não encontrada neste celular."
        }
        return if (packageManager.checkPermission("com.nova.cerebro.permission.READ", NOVA) == PackageManager.PERMISSION_GRANTED)
            "Nova $v: conectada ✓"
        else "Nova $v: sem conexão. Instale a Nova mais nova (2.9 ou maior)."
    }

    /** Lê "30", "2h", "1h30", "1 dia e 6 horas", "1d 6h 30min". Devolve minutos, ou null se não entendeu. */
    private fun parseMinutes(text: String): Long? {
        val t = text.lowercase().replace(',', '.').replace(Regex("\\be\\b|\\+"), " ").trim()
        if (t.isEmpty()) return null
        val re = Regex("(\\d+(?:\\.\\d+)?)\\s*([a-z]*)")
        var total = 0.0
        var pos = 0
        var prev = ""
        for (m in re.findAll(t)) {
            if (t.substring(pos, m.range.first).isNotBlank()) return null
            pos = m.range.last + 1
            val n = m.groupValues[1].toDouble()
            var u = m.groupValues[2]
            if (u.isEmpty()) u = when (prev) { "d" -> "h"; else -> "m" }
            val mult = when (u) {
                "d", "dia", "dias" -> 1440.0
                "h", "hr", "hrs", "hora", "horas" -> 60.0
                "m", "min", "mins", "minuto", "minutos" -> 1.0
                else -> return null
            }
            total += n * mult
            prev = if (mult == 1440.0) "d" else if (mult == 60.0) "h" else "m"
        }
        if (pos == 0 || t.substring(pos).isNotBlank()) return null
        val r = Math.round(total)
        return if (r >= 1) r else null
    }

    private fun requestNotif() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    private fun showApps() {
        val pm = packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val block = Regex("bank|banco|nubank|itau|bradesco|santander|caixa|picpay|pix|whatsapp|telegram|signal|messenger|mensagens|sms|mail|gmail|outlook|dialer|telefone|phone|contacts|contatos|settings|configura|vending|photos|fotos|galeria|gallery|camera|files|arquivos|drive|senha|password|authenticator|gov|receita|inss")
        val apps = pm.queryIntentActivities(launcher, 0)
            .map { Pair(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .filter { it.first != packageName && !block.containsMatchIn((it.first + " " + it.second).lowercase()) }
            .distinctBy { it.first }.sortedBy { it.second.lowercase() }
        val p = StudyService.prefs(this)
        val chosen = (p.getStringSet("explore_apps", emptySet()) ?: emptySet()).toMutableSet()
        val checked = BooleanArray(apps.size) { apps[it].first in chosen }
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setTitle("Apps que ele pode ler")
            .setMultiChoiceItems(apps.map { it.second }.toTypedArray(), checked) { _, i, on -> if (on) chosen.add(apps[i].first) else chosen.remove(apps[i].first) }
            .setPositiveButton("Salvar") { _, _ -> p.edit().putStringSet("explore_apps", HashSet(chosen)).apply() }
            .setNegativeButton("Cancelar", null).show()
    }

    private val tick = object : Runnable {
        override fun run() {
            if (!alive) return
            Thread {
                val db = BrainDb.get(this@MainActivity)
                val pas = db.passages(); val pag = db.pages(); val pen = db.pending(); val mb = db.bytes() / 1_000_000.0
                val v = Neural.vocabSize(this@MainActivity)
                val t = "Trechos: $pas   Assuntos: $pag   Na fila: $pen   Dúvidas da Nova: ${Doubts.list(this@MainActivity).size}\nTamanho: ${"%.1f".format(mb)} MB de ${StudyService.prefs(this@MainActivity).getInt("cap_mb", 200)} MB\n" +
                    (if (v > 0) "Rede neural: treinada ($v palavras)" else "Rede neural: ainda não treinada")
                main.post { info.text = t; live.text = Status.line }
            }.start()
            main.postDelayed(this, 2000)
        }
    }

    override fun onResume() { super.onResume(); link.text = linkStatus(); alive = true; main.post(tick) }
    override fun onPause() { alive = false; super.onPause() }
}
