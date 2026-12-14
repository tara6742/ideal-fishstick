package com.nova.assistente

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Ligação com o segundo app, o Nova Cérebro (com.nova.cerebro). Ele guarda muito mais texto e tem uma rede neural
 * pequena treinada no celular. Quando a Nova não sabe algo, ela pergunta a ele antes de ir à internet.
 * Só funciona se o Cérebro estiver instalado e assinado com a mesma chave (permissão de assinatura).
 */
object NovaBrainLink {

    private const val AUTH = "com.nova.cerebro.provider"
    private var ctx: Context? = null
    private var down = false

    fun init(c: Context) { if (ctx == null) ctx = c.applicationContext }

    fun installed(): Boolean = try {
        ctx?.packageManager?.resolveContentProvider(AUTH, 0) != null
    } catch (e: Exception) { false }

    /** Trechos do cérebro para a pergunta. Lista vazia se ele não está instalado ou não respondeu. */
    fun search(question: String, k: Int): List<NovaKb.Hit> = ask("search", question, k)

    /** Igual à busca, mas se o Cérebro não souber ele mesmo pesquisa na internet, estuda e responde. Pode demorar alguns segundos. */
    fun research(question: String, k: Int): List<NovaKb.Hit> = ask("research", question, k)

    private fun ask(path: String, question: String, k: Int): List<NovaKb.Hit> {
        val c = ctx ?: return emptyList()
        if (down) return emptyList()
        val out = ArrayList<NovaKb.Hit>()
        try {
            val cur = c.contentResolver.query(Uri.parse("content://$AUTH/$path"), null, null, arrayOf(question, k.toString()), null) ?: return out
            cur.use {
                while (it.moveToNext()) out.add(NovaKb.Hit(it.getString(0), it.getString(1), it.getDouble(2), it.getDouble(3)))
            }
        } catch (e: SecurityException) {
            lastError = "permissao"
        } catch (e: Exception) {
            // cérebro não instalado ou fora do ar
        }
        return out
    }

    @Volatile
    var lastError: String? = null

    fun status(): String {
        val c = ctx ?: return "Não consegui falar com o Cérebro agora."
        if (!installed()) return "O Nova Cérebro não está instalado. É o segundo app: instale-o e depois reinstale a Nova, para eles se conectarem."
        try {
            val cur = c.contentResolver.query(Uri.parse("content://$AUTH/stats"), null, null, null, null)
            if (cur != null) cur.use {
                if (it.moveToFirst()) {
                    val vocab = it.getInt(4)
                    return "O Cérebro tem ${it.getInt(0)} trechos de ${it.getInt(1)} assuntos, com ${it.getLong(3) / 1_000_000} MB, e ${it.getInt(2)} assuntos na fila. " +
                        (if (vocab > 0) "A rede neural dele já aprendeu $vocab palavras." else "A rede neural ainda não foi treinada.")
                }
            }
        } catch (e: SecurityException) {
            return "O Cérebro está instalado, mas não me deixou ler. Os dois apps precisam ser da mesma versão de compilação. Reinstale a Nova depois do Cérebro."
        } catch (e: Exception) { }
        return "O Cérebro está instalado, mas não respondeu. Abra o app dele uma vez."
    }

    fun open(): String {
        val c = ctx ?: return "Não consegui abrir."
        val i = c.packageManager.getLaunchIntentForPackage("com.nova.cerebro") ?: return "O Nova Cérebro não está instalado."
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        c.startActivity(i)
        return "Abrindo o Cérebro."
    }
}
