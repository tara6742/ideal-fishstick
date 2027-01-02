package com.nova.assistente

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HotwordTest {
    @Test fun acordaComChamada() {
        assertEquals("", NovaHotword.extract("Ei Nova"))
        assertEquals("que horas são", NovaHotword.extract("ei Nova, que horas são?"))
        assertEquals("abrir o whatsapp", NovaHotword.extract("Nova abrir o WhatsApp"))
        assertEquals("tocar música", NovaHotword.extract("oi, ok nova tocar música"))
    }

    @Test fun ignoraConversaComum() {
        assertNull(NovaHotword.extract("comprei uma casa nova"))
        assertNull(NovaHotword.extract("que horas são"))
        assertNull(NovaHotword.extract("a novidade é boa"))
    }
}
