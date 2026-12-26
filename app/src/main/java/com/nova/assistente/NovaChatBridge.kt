package com.nova.assistente

/** Deixa módulos sem tela mandarem uma fala para a Nova. A tela principal liga o `say`. */
object NovaChatBridge {
    @Volatile var sayFn: ((String) -> Unit)? = null
    fun say(s: String) { try { sayFn?.invoke(s) } catch (e: Exception) { } }
}
