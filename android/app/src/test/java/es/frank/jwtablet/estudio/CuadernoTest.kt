package es.frank.jwtablet.estudio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CuadernoTest {
    private val lunes = LocalDate.of(2026, 12, 28)
    private val miercoles = lunes.plusDays(2)

    private fun conEstudiadas(vararg haceSemanas: Long) = Cuaderno(
        haceSemanas.mapIndexed { i, s ->
            Estudio(id = i + 1L, tema = "t$i", semana = lunes.minusWeeks(s).toString(), terminado = true)
        }
    )

    @Test fun `la semana empieza en lunes`() {
        assertEquals(lunes, lunesDe(lunes))
        assertEquals(lunes, lunesDe(LocalDate.of(2027, 1, 3)))
        assertEquals(lunes.minusWeeks(1), lunesDe(LocalDate.of(2026, 12, 27)))
    }

    @Test fun `poner un tema devuelve a ideas el que habia`() {
        val c = Cuaderno().anadir("uno", "", Tipo.DISCURSO, lunes).anadir("dos", "", Tipo.NOTICIAS, lunes)
        assertEquals("dos", c.deSemana(lunes)?.tema)
        assertEquals(listOf("uno"), c.ideas.map { it.tema })
        assertEquals(2, c.estudios.map { it.id }.distinct().size)
    }

    @Test fun `una pausa no borra la constancia y tres seguidas si`() {
        assertEquals(0, Cuaderno().constancia(miercoles))
        assertEquals(2, conEstudiadas(1, 2).constancia(miercoles))
        assertEquals(3, conEstudiadas(0, 1, 2).constancia(miercoles))
        assertEquals(2, conEstudiadas(1, 4).constancia(miercoles))
        assertEquals(1, conEstudiadas(1, 5).constancia(miercoles))
        assertEquals(0, conEstudiadas(4).constancia(miercoles))
    }

    @Test fun `el mapa no pinta pausas anteriores al primer estudio`() {
        assertEquals(listOf(lunes to EstadoSemana.ACTUAL), Cuaderno().mapa(miercoles))
        assertEquals(
            listOf(EstadoSemana.ESTUDIADA, EstadoSemana.PAUSA, EstadoSemana.ACTUAL),
            conEstudiadas(2).mapa(miercoles).map { it.second },
        )
        assertEquals(6, conEstudiadas(20).mapa(miercoles).size)
    }

    @Test fun `un estudio adelantado ya suma y sale en el mapa`() {
        val c = conEstudiadas(-1, 1)
        assertEquals(2, c.constancia(miercoles))
        assertEquals(
            listOf(EstadoSemana.ESTUDIADA, EstadoSemana.ACTUAL, EstadoSemana.ESTUDIADA),
            c.mapa(miercoles).map { it.second },
        )
    }

    @Test fun `pasar al dia siguiente no sale de la semana`() {
        val c = Cuaderno().alternarMovida(lunes)
        assertEquals(lunes.plusDays(1), c.fechaDeEstudio(lunes))
        assertEquals(lunes, c.alternarMovida(lunes).fechaDeEstudio(lunes))
        assertEquals(lunes.plusDays(6), c.copy(dia = 7).fechaDeEstudio(lunes))
    }

    @Test fun `si el dia paso sin tema toca la semana siguiente`() {
        val vacio = Cuaderno()
        assertEquals(lunes, vacio.semanaQueToca(lunes))
        assertEquals(lunes.plusWeeks(1), vacio.semanaQueToca(miercoles))
        assertEquals(lunes, vacio.copy(dia = 3).semanaQueToca(miercoles))
        assertEquals(lunes, vacio.anadir("t", "", Tipo.DISCURSO, lunes).semanaQueToca(miercoles))
    }

    @Test fun `una idea terminada cuenta en la semana si esta libre`() {
        val libre = Cuaderno().anadir("idea", "", Tipo.INVESTIGACION, null).alternarTerminado(1, miercoles)
        assertTrue(libre.estudiada(lunes))
        val ocupada = Cuaderno().anadir("tema", "", Tipo.INVESTIGACION, lunes)
            .anadir("idea", "", Tipo.INVESTIGACION, null).alternarTerminado(2, miercoles)
        assertFalse(ocupada.estudiada(lunes))
        assertNull(ocupada.estudios[1].semana)
    }

    @Test fun `cambiar de dia no mueve ningun estudio de su semana`() {
        val antes = conEstudiadas(0, 1, 2).anadir("proximo", "", Tipo.DISCURSO, lunes.plusWeeks(1)).alternarMovida(lunes)
        for (dia in 1..7) {
            val c = antes.cambiarDia(dia)
            assertEquals(antes.estudios, c.estudios)
            assertEquals(antes.constancia(miercoles), c.constancia(miercoles))
            if (dia != 1) assertEquals(lunes.plusDays(dia - 1L), c.fechaDeEstudio(lunes))
        }
    }

    @Test fun `la primera semana libre salta las ocupadas`() {
        val c = Cuaderno().anadir("a", "", Tipo.DISCURSO, lunes).anadir("b", "", Tipo.DISCURSO, lunes.plusWeeks(1))
        assertEquals(lunes.plusWeeks(2), c.primeraLibre(lunes))
    }

    @Test fun `buscar ignora acentos y mira en todo el estudio`() {
        val c = Cuaderno(
            listOf(
                Estudio(1, "Amor ágape", textos = listOf("Juan 13:34")),
                Estudio(2, "Hipnosis", Tipo.NOTICIAS, preguntas = listOf(Pregunta("¿Qué es?"))),
            )
        )
        assertEquals(listOf(1L), c.buscar("AGAPE").map { it.id })
        assertEquals(listOf(1L), c.buscar("juan 13").map { it.id })
        assertEquals(listOf(2L), c.buscar("", soloAbiertas = true).map { it.id })
        assertEquals(emptyList<Long>(), c.buscar("agape", Tipo.NOTICIAS).map { it.id })
    }

    @Test fun `buscar ordena por semana y deja las ideas al final`() {
        val c = Cuaderno(
            listOf(Estudio(1, "idea"), Estudio(2, "vieja", semana = "2026-01-05"), Estudio(3, "nueva", semana = "2026-12-28"))
        )
        assertEquals(listOf(3L, 2L, 1L), c.buscar("").map { it.id })
    }

    @Test fun `los pasos salen de lo que se ha escrito`() {
        val e = Estudio(1, "t")
        assertEquals(setOf(Paso.ELEGIR), e.pasosHechos())
        assertEquals(setOf(Paso.ELEGIR), e.copy(enlace = "https://jw.org").pasosHechos())
        assertTrue(Paso.PREPARAR in e.copy(enlace = "https://jw.org", preguntas = listOf(Pregunta("¿?"))).pasosHechos())
        assertEquals(4, e.copy(terminado = true).pasosHechos().size)
    }

    @Test fun `enlaces`() {
        assertEquals("https://www.jw.org/es/", limpiarEnlace(" https://www.jw.org/es/ "))
        assertEquals("https://wol.jw.org/es", limpiarEnlace("wol.jw.org/es"))
        assertEquals("", limpiarEnlace("javascript:alert(1)"))
        assertEquals("", limpiarEnlace("intent://algo"))
        assertEquals("", limpiarEnlace("no es un enlace"))
        assertEquals("wol.jw.org", sitioDe("https://wol.jw.org/es/wol/d"))
        assertEquals("jw.org", sitioDe("https://www.jw.org/finder?x=1"))
        assertNull(sitioDe("https://ejemplo.com/jw.org"))
        assertEquals("https://wol.jw.org/es/wol/l/r4/lp-s?q=Mateo+24%3A14", enlaceDeTexto("Mateo 24:14", false))
    }
}
