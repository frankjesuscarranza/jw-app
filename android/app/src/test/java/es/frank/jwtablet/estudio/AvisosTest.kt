package es.frank.jwtablet.estudio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class AvisosTest {
    private val lunes = LocalDate.of(2026, 12, 28)
    private val domingo: LocalDateTime = lunes.minusDays(1).atTime(12, 0)

    private fun con(vararg tipos: TipoAviso) =
        tipos.fold(Cuaderno()) { c, t -> c.ajustarAviso(t) { it.copy(activo = true) } }

    @Test fun `sin activar nada no avisa`() = assertNull(Cuaderno().proximoAviso(domingo))

    @Test fun `el dia de estudio a su hora`() {
        val c = con(TipoAviso.DIA_DE_ESTUDIO)
        assertEquals(Aviso(TipoAviso.DIA_DE_ESTUDIO, lunes, lunes.atTime(17, 0)), c.proximoAviso(domingo))
        val pronto = c.ajustarAviso(TipoAviso.DIA_DE_ESTUDIO) { it.copy(hora = 8, minuto = 30) }
        assertEquals(lunes.atTime(8, 30), pronto.proximoAviso(domingo)?.cuando)
    }

    @Test fun `una vez dado pasa a la semana siguiente`() {
        val c = con(TipoAviso.DIA_DE_ESTUDIO)
        assertEquals(lunes.plusWeeks(1).atTime(17, 0), c.proximoAviso(lunes.atTime(17, 0))?.cuando)
    }

    @Test fun `si se pasa al martes avisa el martes`() {
        val c = con(TipoAviso.DIA_DE_ESTUDIO).alternarMovida(lunes)
        assertEquals(lunes.plusDays(1).atTime(17, 0), c.proximoAviso(domingo)?.cuando)
    }

    @Test fun `al cambiar el dia de estudio el aviso va detras`() {
        val c = con(TipoAviso.DIA_DE_ESTUDIO).cambiarDia(4)
        assertEquals(lunes.minusWeeks(1).plusDays(3).atTime(17, 0), c.proximoAviso(domingo.minusDays(5))?.cuando)
        assertEquals(lunes.plusDays(3).atTime(17, 0), c.proximoAviso(domingo)?.cuando)
    }

    @Test fun `un estudio terminado ya no avisa esa semana`() {
        val c = con(TipoAviso.DIA_DE_ESTUDIO, TipoAviso.PENDIENTE)
            .anadir("t", "", Tipo.DISCURSO, lunes).cambiar(1) { it.copy(terminado = true) }
        assertEquals(lunes.plusWeeks(1), c.proximoAviso(domingo)?.lunes)
    }

    @Test fun `elegir tema avisa la vispera solo si falta`() {
        val c = con(TipoAviso.ELEGIR_TEMA)
        assertEquals(Aviso(TipoAviso.ELEGIR_TEMA, lunes, lunes.minusDays(1).atTime(19, 0)), c.proximoAviso(domingo))
        assertEquals(lunes.plusWeeks(1), c.anadir("t", "", Tipo.DISCURSO, lunes).proximoAviso(domingo)?.lunes)
    }

    @Test fun `pendiente avisa al dia siguiente y nunca fuera de la semana`() {
        val c = con(TipoAviso.PENDIENTE)
        assertEquals(lunes.plusDays(1).atTime(19, 0), c.proximoAviso(domingo.plusDays(1))?.cuando)
        assertNull(c.copy(dia = 7).proximoAviso(domingo))
    }
}
