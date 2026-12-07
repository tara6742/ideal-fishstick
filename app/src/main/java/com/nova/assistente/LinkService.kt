package com.nova.assistente

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import org.json.JSONObject
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Deixa este celular ser controlado por outro com a Nova vinculada (ver NovaLink).
 * Só roda se você ligou o vínculo, e mostra sempre uma notificação, com o botão Desvincular.
 */
class LinkService : Service() {

    companion object {
        private const val CHANNEL = "nova_link"
        private const val NOTIF_ID = 4202
        private const val ACTION_STOP = "com.nova.assistente.LINK_STOP"

        @Volatile
        var running = false

        fun start(ctx: Context) {
            val i = Intent(ctx, LinkService::class.java)
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i) else ctx.startService(i)
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, LinkService::class.java))
        }

        /** Comandos que nunca rodam por controle remoto: ligações, mensagens, dinheiro e coisas destrutivas. */
        private val DENY = Regex(
            "\\b(ligar|liga|ligue|telefonar|telefone|chamar|chama|chame)\\b.*\\b(para|pra|pro)\\b|" +
                "\\b(mensagem|msg|sms|whatsapp|zap|enviar|envia|envie|mandar|manda|mande|email)\\b|" +
                "\\b(pix|pagar|pague|comprar|compre|apagar|apague|excluir|exclua|desinstalar|senha|banco|desbloquear)\\b"
        )
    }

    private val main = Handler(Looper.getMainLooper())
    private lateinit var prefs: android.content.SharedPreferences
    private lateinit var core: AssistantCore
    private lateinit var commands: CommandProcessor
    @Volatile private var alive = false
    @Volatile private var currentId = ""
    private var keys: NovaLink.Keys? = null
    private var ringtone: Ringtone? = null
    private val seen = ArrayDeque<String>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prefs = getSharedPreferences("nova", Context.MODE_PRIVATE)
        NovaKb.init(this)
        core = AssistantCore(prefs)
        commands = CommandProcessor(this)
        commands.onAsync = { msg -> reply(currentId, msg) }
        commands.onCode = { reply(currentId, "Para programar, use o app da Nova nesse celular.") }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            prefs.edit().remove("link_role").remove("link_code").apply()
            stopSelf()
            return START_NOT_STICKY
        }
        val code = prefs.getString("link_code", "").orEmpty()
        if (prefs.getString("link_role", "") != "host" || !NovaLink.valid(code)) {
            stopSelf()
            return START_NOT_STICKY
        }
        keys = NovaLink.Keys(code)
        startForegroundCompat("Este celular pode ser controlado por outro com a Nova.")
        if (!alive) {
            alive = true
            running = true
            Thread { loop() }.start()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        alive = false
        running = false
        stopRing()
        super.onDestroy()
    }

    // ------------------------------------------------------------------

    private fun loop() {
        val k = keys ?: return
        var since = System.currentTimeMillis() / 1000
        var backoff = 3000L
        while (alive) {
            try {
                NovaLink.stream(k.topicCmd, since, { alive }, { backoff = 3000L }) { payload, time ->
                    if (time > since) since = time
                    handle(k, payload)
                }
            } catch (e: Exception) {
                // sem internet ou conexão caiu: tenta de novo
            }
            if (!alive) break
            try { Thread.sleep(backoff) } catch (e: InterruptedException) { break }
            backoff = Math.min(backoff * 2, 60000L)
        }
    }

    private fun handle(k: NovaLink.Keys, payload: String) {
        val o = NovaLink.decrypt(k, payload) ?: return
        val id = o.optString("id")
        if (id.isEmpty() || seen.contains(id)) return
        if (Math.abs(System.currentTimeMillis() - o.optLong("t")) > NovaLink.MAX_AGE_MS) return
        seen.addLast(id)
        if (seen.size > 60) seen.removeFirst()

        val text = o.optString("text")
        currentId = id
        val out = try {
            when (o.optString("type")) {
                "ping" -> "Nova ativa. Bateria em " + battery() + " por cento."
                "ring" -> { main.post { ring() }; "Tocando o alarme para você achar o celular." }
                "stopring" -> { main.post { stopRing() }; "Alarme parado." }
                "screen" -> screenText()
                "cmd" -> runCommand(text)
                else -> "Comando desconhecido."
            }
        } catch (e: Exception) {
            "Deu um erro ao executar isso."
        }
        showLast(o.optString("type"), text)
        reply(id, out)
    }

    private fun runCommand(text: String): String {
        if (text.isBlank()) return "Comando vazio."
        if (DENY.containsMatchIn(NovaBrain.norm(text))) {
            return "Por segurança, ligações, mensagens, pagamentos e apagar coisas não podem ser feitos de longe."
        }
        val box = arrayOfNulls<String>(1)
        val latch = CountDownLatch(1)
        main.post {
            try {
                box[0] = commands.handle(text)
            } catch (e: Exception) {
                box[0] = "Tive um problema ao executar isso."
            }
            latch.countDown()
        }
        latch.await(8, TimeUnit.SECONDS)
        val r = box[0]
        return when {
            r == CommandProcessor.ASYNC -> "Feito, estou executando."
            r != null -> r
            else -> core.ask(text)
        }
    }

    private fun screenText(): String {
        val svc = NovaAccessibilityService.instance
            ?: return "O controle do celular (acessibilidade) não está ativo nesse celular."
        val t = svc.screenParts().joinToString(". ").replace(Regex("\\s+"), " ").trim()
        return if (t.isEmpty()) "Não achei texto na tela." else "Na tela: " + t.take(900)
    }

    private fun reply(ref: String, text: String) {
        val k = keys ?: return
        if (ref.isEmpty()) return
        val msg = JSONObject().put("t", System.currentTimeMillis()).put("id", NovaLink.randomId())
            .put("ref", ref).put("type", "rsp").put("text", text.take(1200))
        NovaLink.publish(k.topicRsp, NovaLink.encrypt(k, msg))
    }

    private fun battery(): Int {
        val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }

    // ---- achar o celular ----

    private fun ring() {
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.setStreamVolume(AudioManager.STREAM_ALARM, am.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0)
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            stopRing()
            val r = RingtoneManager.getRingtone(this, uri)
            r.audioAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
            if (Build.VERSION.SDK_INT >= 28) r.isLooping = true
            r.play()
            ringtone = r
            main.postDelayed({ stopRing() }, 30000)
        } catch (e: Exception) {
            // sem som disponível
        }
    }

    private fun stopRing() {
        try { ringtone?.stop() } catch (e: Exception) { }
        ringtone = null
    }

    // ---- notificação ----

    private fun startForegroundCompat(text: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Nova vinculada", NotificationManager.IMPORTANCE_LOW))
        }
        val n = buildNotification(text)
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    private fun buildNotification(text: String): Notification {
        val stop = PendingIntent.getService(
            this, 1, Intent(this, LinkService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL) else Notification.Builder(this)
        return b.setContentTitle("Nova vinculada")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Desvincular", stop).build())
            .build()
    }

    private fun showLast(type: String, text: String) {
        val label = if (type == "cmd") "Último comando: $text" else "Última ação remota: $type"
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildNotification(label.take(80)))
    }
}
