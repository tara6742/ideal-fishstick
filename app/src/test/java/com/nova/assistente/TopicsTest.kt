package com.nova.assistente

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TopicsTest {
    @Before fun setup() {
        NovaTopics.load(File("src/main/assets/topics_pt.txt").readText(Charsets.UTF_8))
        NovaTopics.clear()
    }

    @Test fun arquivoTemAssuntosCompletos() {
        val t = NovaTopics.topics
        assertTrue("poucos assuntos: ${t.size}", t.size >= 100)
        for (x in t) {
            assertTrue("sem resumo: ${x.name}", x.summary.length > 30)
            assertTrue("sem aprofundamento: ${x.name}", x.deep.isNotEmpty())
            for (k in x.keys) assertEquals("chave com acento ou maiuscula: $k", NovaTopics.norm(k), k)
        }
    }

    @Test fun acha_assunto_por_pergunta() {
        assertNotNull(NovaTopics.find(NovaTopics.norm("o que é um buraco negro?")))
        assertNotNull(NovaTopics.find(NovaTopics.norm("me fale sobre a segunda guerra mundial")))
        assertNotNull(NovaTopics.find(NovaTopics.norm("quem foi machado de assis")))
        assertNotNull(NovaTopics.find(NovaTopics.norm("dengue")))
    }

    @Test fun nao_sequestra_perguntas_de_outros_assuntos() {
        assertNull(NovaTopics.find(NovaTopics.norm("quem descobriu a penicilina no sol de ontem")))
        assertNull(NovaTopics.find(NovaTopics.norm("você gosta de gatos?")))
        assertNull(NovaTopics.find(NovaTopics.norm("qual a capital do brasil")))
    }

    @Test fun mais_aprofunda_e_termina() {
        val r = NovaTopics.answer("o que é um buraco negro")
        assertNotNull(r)
        val first = NovaTopics.more("mais")
        assertNotNull(first)
        assertTrue(first!!.contains("horizonte"))
        var n = 0
        while (n < 10) { val x = NovaTopics.more("conte mais") ?: break; if (x.startsWith("Esse foi todo")) break; n++ }
        assertTrue(n in 1..5)
        assertNull(NovaTopics.more("mais"))
    }

    @Test fun mais_sem_contexto_nao_responde() {
        assertNull(NovaTopics.more("mais"))
    }

    @Test fun aprofunda_texto_longo() {
        val txt = (1..30).joinToString(" ") { "Esta é a frase número $it do texto longo." }
        NovaTopics.setText("Teste", txt, 480)
        val a = NovaTopics.more("aprofunde")!!
        assertTrue(a.length in 100..520)
        assertTrue(!a.startsWith("Esse foi"))
    }
}
