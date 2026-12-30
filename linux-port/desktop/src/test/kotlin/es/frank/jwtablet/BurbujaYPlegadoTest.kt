package es.frank.jwtablet

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import es.frank.jwtablet.citas.escribirPasaje
import es.frank.jwtablet.citas.paraCopiar
import es.frank.jwtablet.data.TextoDeCita
import es.frank.jwtablet.data.VersoPlano
import es.frank.jwtablet.ui.sitioAlDesplegar
import org.junit.Assert.assertEquals
import org.junit.Test

/** Lo que se copia desde la burbuja, y a qué altura queda lo que se despliega. */
class BurbujaYPlegadoTest {

    @Test
    fun `un pasaje se copia sin los numeros de versiculo y con su cita debajo`() {
        val pasaje = TextoDeCita(listOf(VersoPlano(22, "Pero el padre les dijo:"), VersoPlano(23, "“Coman”.")), sigue = false)
        assertEquals(
            "Pero el padre les dijo: “Coman”.\n(Luc. 15:22, 23)",
            paraCopiar("Luc. 15:22, 23", escribirPasaje(pasaje, Color.Gray)),
        )
    }

    @Test
    fun `un texto sin numeros se copia tal cual`() {
        assertEquals("Sanaré su infidelidad.\n(Os. 14:4)", paraCopiar("Os. 14:4", AnnotatedString("Sanaré su infidelidad. ")))
    }

    @Test
    fun `lo que cabe queda centrado y lo que no, con su titulo arriba`() {
        assertEquals(300f, sitioAlDesplegar(alto = 400, pagina = 1000))
        assertEquals(28f, sitioAlDesplegar(alto = 1500, pagina = 1000))
        // Bajo un título fijo, el hueco empieza donde acaba el título.
        assertEquals(128f, sitioAlDesplegar(alto = 1500, pagina = 1000, tapado = 100))
    }
}
