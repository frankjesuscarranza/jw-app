package es.frank.jwtablet.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** El punto que solo dice qué se estudia pasa a ser el libro con sus capítulos. */
class LibroDeEstudioTest {
    private val libro = "Seamos valientes al andar con Dios"

    private fun parte(texto: String, vararg etiquetas: String, pub: String = libro) = MeetingPart(
        "punto", "8. Estudio bíblico de la congregación", "30 mins.", listOf(texto),
        refs = etiquetas.mapIndexed { i, e -> MeetingRef(e, "/wol/pc/$i", pub) },
    )

    private fun nombres(parte: MeetingPart) = LibroDeEstudio.de(parte)!!.capitulos.map { it.nombre }

    @Test
    fun `un capitulo se escribe entero y sin el simbolo`() {
        val parte = parte("wcg cap. 23.", "wcg cap. 23")
        assertEquals(libro, LibroDeEstudio.de(parte)!!.titulo)
        assertEquals(listOf("Capítulo 23"), nombres(parte))
    }

    @Test
    fun `varias citas del mismo libro son sus capitulos, en orden`() {
        assertEquals(
            listOf("Introducción a la sección 2", "Línea de tiempo", "Capítulo 22"),
            nombres(
                parte(
                    "wcg introducción a la sección 2, línea de tiempo y cap. 22.",
                    "wcg introducción a la sección 2", "línea de tiempo", "cap. 22",
                ),
            ),
        )
        assertEquals(listOf("Capítulos 24, 25"), nombres(parte("wcg caps. 24, 25.", "wcg caps. 24, 25")))
    }

    @Test
    fun `un punto que dice algo mas se queda como estaba`() {
        assertNull(LibroDeEstudio.de(parte("Eze 9:1-11 (th lección 5).", "th lección 5")))
        assertNull(LibroDeEstudio.de(parte("wcg cap. 23.", "wcg cap. 23", pub = "")))
        assertNull(LibroDeEstudio.de(MeetingPart("punto", "1. Discurso", body = listOf("Análisis."))))
    }
}
