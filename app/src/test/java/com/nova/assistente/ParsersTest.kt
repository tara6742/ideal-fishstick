package com.nova.assistente

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ParsersTest {

    @Test fun calcSoma() = assertEquals("O resultado é 4.", NovaJarvis.calc("quanto e 2 mais 2"))
    @Test fun calcPorcentagem() = assertEquals("O resultado é 34,5.", NovaJarvis.calc("quanto e 15% de 230"))
    @Test fun calcRaiz() = assertEquals("O resultado é 12.", NovaJarvis.calc("calcule raiz de 144"))
    @Test fun calcPrecedencia() = assertEquals("O resultado é 14.", NovaJarvis.calc("2+3*4"))
    @Test fun calcParenteses() = assertEquals("O resultado é 20.", NovaJarvis.calc("(2+3)*4"))
    @Test fun calcDivisao() = assertEquals("O resultado é 2,5.", NovaJarvis.calc("quanto e 10 dividido por 4"))
    @Test fun calcIgnoraTelefone() = assertNull(NovaJarvis.calc("11 99999-9999"))
    @Test fun calcIgnoraNumeroSolto() = assertNull(NovaJarvis.calc("2024"))
    @Test fun calcIgnoraConta() = assertNull(NovaJarvis.calc("conta de luz"))

    @Test fun converteKmParaMilhas() = assertEquals("10 km são 6,213712 milhas.", NovaJarvis.convert("converta 10 km em milhas"))
    @Test fun converteTemperatura() = assertEquals("100 fahrenheit são 37,777778 celsius.", NovaJarvis.convert("converta 100 fahrenheit para celsius"))
    @Test fun converteUnidadesIncompativeis() = assertEquals("Essas unidades não combinam.", NovaJarvis.convert("converta 1 litro para kg"))

    @Test fun formataInteiroEDecimal() {
        assertEquals("7", NovaJarvis.fmt(7.0))
        assertEquals("0,5", NovaJarvis.fmt(0.5))
    }

    @Test fun agendaAmanhaAsNove() {
        val now = Calendar.getInstance().apply { set(2026, Calendar.JUNE, 10, 14, 0, 0); set(Calendar.MILLISECOND, 0) }
        val r = AgendaParse.parse("amanha as 9", now)
        assertNotNull(r)
        val t = Calendar.getInstance().apply { timeInMillis = r!!.time }
        assertEquals(11, t.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, t.get(Calendar.HOUR_OF_DAY))
        assertTrue(r.hasTime && r.hasDate)
    }

    @Test fun agendaDaquiAMinutos() {
        val now = Calendar.getInstance().apply { set(2026, Calendar.JUNE, 10, 14, 0, 0); set(Calendar.MILLISECOND, 0) }
        val r = AgendaParse.parse("daqui a 30 minutos", now)
        assertNotNull(r)
        assertEquals(now.timeInMillis + 30 * 60_000L, r!!.time)
    }
}
