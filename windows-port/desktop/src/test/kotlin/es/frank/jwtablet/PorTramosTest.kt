package es.frank.jwtablet

import androidx.compose.ui.test.junit4.createComposeRule
import es.frank.jwtablet.ui.porTramos
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Lo largo se compone por partes, pero siempre acaba entero. */
class PorTramosTest {
    @get:Rule
    val regla = createComposeRule()

    @Test
    fun empiezaPorLoVisibleYAcabaEntero() {
        val vistas = mutableListOf<Int>()
        regla.setContent { vistas += porTramos("a", total = 9, primeras = 4, cada = 2) }
        regla.waitForIdle()
        assertEquals(listOf(4, 6, 8, 9), vistas.distinct())
    }

    @Test
    fun deGolpeSaleTodoALaPrimera() {
        val vistas = mutableListOf<Int>()
        regla.setContent { vistas += porTramos("a", total = 9, primeras = 4, cada = 2) { true } }
        regla.waitForIdle()
        assertEquals(listOf(9), vistas.distinct())
    }
}
