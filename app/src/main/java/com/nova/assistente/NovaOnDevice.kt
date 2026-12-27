package com.nova.assistente

import android.content.Context
import android.net.Uri
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Conversa com uma IA que roda dentro do celular, sem internet e sem chave (v5.0).
 * Usa um modelo pequeno no formato .task (Qwen 2.5, licença Apache 2.0) que você baixa uma vez e escolhe no app.
 * É bem mais fraca que a Claude: boa para conversa simples, fraca em fatos, contas e programação.
 */
object NovaOnDevice {
    const val URL_05 = "https://huggingface.co/litert-community/Qwen2.5-0.5B-Instruct/resolve/main/Qwen2.5-0.5B-Instruct_multi-prefill-seq_q8_ekv1280.task"
    const val URL_15 = "https://huggingface.co/litert-community/Qwen2.5-1.5B-Instruct/resolve/main/Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv1280.task"

    @Volatile private var app: Context? = null
    private var llm: LlmInference? = null
    private val hist = ArrayList<Pair<String, String>>()

    fun init(ctx: Context) { if (app == null) app = ctx.applicationContext }
    private fun file(ctx: Context) = File(ctx.filesDir, "llm.task")
    fun available(ctx: Context) = file(ctx).let { it.exists() && it.length() > 100_000_000L }
    fun availableNow() = app?.let { available(it) } ?: false
    fun sizeMb(ctx: Context) = if (available(ctx)) file(ctx).length() / 1_000_000 else 0L

    @Synchronized
    fun remove(ctx: Context) { try { llm?.close() } catch (e: Throwable) { }; llm = null; file(ctx).delete(); hist.clear() }

    /** Copia o arquivo escolhido para dentro do app. Rode fora da thread principal. */
    @Synchronized
    fun importModel(ctx: Context, uri: Uri): String {
        return try {
            try { llm?.close() } catch (e: Throwable) { }
            llm = null
            val tmp = File(ctx.filesDir, "llm.tmp")
            ctx.contentResolver.openInputStream(uri)?.use { i -> tmp.outputStream().use { o -> i.copyTo(o, 1 shl 16) } } ?: return "Não consegui abrir o arquivo."
            if (tmp.length() < 100_000_000L) { tmp.delete(); return "Esse arquivo é pequeno demais para ser o modelo (precisa ter centenas de MB)." }
            file(ctx).delete()
            if (!tmp.renameTo(file(ctx))) return "Não consegui guardar o modelo."
            "Modelo instalado (${file(ctx).length() / 1_000_000} MB). Já pode conversar."
        } catch (e: Throwable) {
            "Falhou ao copiar o modelo (talvez falte espaço): ${e.message}"
        }
    }

    /** Baixa o modelo direto no app, com retomada se for interrompido. Rode fora da thread principal. */
    fun download(ctx: Context, url: String, cancel: AtomicBoolean, onProgress: (Int) -> Unit): String {
        val tmp = File(ctx.filesDir, "llm.tmp")
        return try {
            var have = if (tmp.exists()) tmp.length() else 0L
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 15000; c.readTimeout = 30000; c.instanceFollowRedirects = true
            if (have > 0) c.setRequestProperty("Range", "bytes=$have-")
            val code = c.responseCode
            if (code != 416) {
                if (code != 200 && code != 206) { c.disconnect(); return "O servidor respondeu erro $code. Tente de novo mais tarde." }
                if (code == 200) have = 0
                val total = have + c.contentLengthLong
                val buf = ByteArray(1 shl 16)
                var read = have; var lastP = -1
                c.inputStream.use { i -> FileOutputStream(tmp, code == 206).use { o ->
                    while (true) {
                        if (cancel.get()) { c.disconnect(); return "Pausado. Toque de novo em baixar para continuar de onde parou." }
                        val n = i.read(buf); if (n < 0) break
                        o.write(buf, 0, n); read += n
                        if (total > 0) { val p = (read * 100 / total).toInt(); if (p != lastP) { lastP = p; onProgress(p) } }
                    }
                } }
                c.disconnect()
            }
            if (tmp.length() < 100_000_000L) { tmp.delete(); return "O download veio incompleto. Tente de novo." }
            try { llm?.close() } catch (e: Throwable) { }
            llm = null
            file(ctx).delete()
            if (!tmp.renameTo(file(ctx))) return "Não consegui guardar o modelo."
            "Modelo instalado (${file(ctx).length() / 1_000_000} MB). Já pode conversar."
        } catch (e: Throwable) {
            "A internet caiu ou faltou espaço. Toque em baixar de novo para continuar."
        }
    }

    @Synchronized
    private fun engine(ctx: Context): LlmInference? {
        llm?.let { return it }
        return try {
            val o = LlmInference.LlmInferenceOptions.builder().setModelPath(file(ctx).absolutePath).setMaxTokens(1280).build()
            LlmInference.createFromOptions(ctx, o).also { llm = it }
        } catch (e: Throwable) { NovaLog.err("ia-local", e); null }
    }

    /** Devolve a resposta, ou null se não houver modelo ou se falhar (aí a Nova tenta outra opção). */
    @Synchronized
    fun ask(question: String, persona: String): String? {
        val ctx = app ?: return null
        if (!available(ctx)) return null
        val e = engine(ctx) ?: return null
        return try {
            val sb = StringBuilder()
            sb.append("<|im_start|>system\n").append(persona.take(900)).append("\nResponda em português do Brasil, de forma natural e curta (até três frases), sem listas nem emojis. Se não souber, diga que não sabe.<|im_end|>\n")
            if (hist.isEmpty()) {
                sb.append("<|im_start|>user\noi, tudo bem?<|im_end|>\n<|im_start|>assistant\nOi! Tudo ótimo por aqui. E você, como está?<|im_end|>\n")
                sb.append("<|im_start|>user\nme conta uma curiosidade<|im_end|>\n<|im_start|>assistant\nSabia que o polvo tem três corações? Dois bombeiam sangue para as brânquias e um para o resto do corpo.<|im_end|>\n")
            }
            for ((u, a) in hist.takeLast(3)) sb.append("<|im_start|>user\n").append(u.take(200)).append("<|im_end|>\n<|im_start|>assistant\n").append(a.take(300)).append("<|im_end|>\n")
            sb.append("<|im_start|>user\n").append(question.take(400)).append("<|im_end|>\n<|im_start|>assistant\n")
            val r = e.generateResponse(sb.toString()).replace("<|im_end|>", "").replace("<|im_start|>", "").trim().take(700)
            if (r.isEmpty()) return null
            hist.add(Pair(question, r)); while (hist.size > 6) hist.removeAt(0)
            r
        } catch (t: Throwable) { NovaLog.err("ia-local", t); null }
    }
}
