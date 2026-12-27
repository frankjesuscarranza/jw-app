package es.frank.jwtablet.estudio

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AlmacenEstudiosTest {
    @get:Rule val carpeta = TemporaryFolder()

    // Sin confinar: cada cambio se escribe antes de volver, y la prueba no espera.
    private fun almacen(archivo: File) = AlmacenEstudios(archivo, CoroutineScope(Dispatchers.Unconfined))

    @Test fun `lo guardado se recupera al volver a abrir`() {
        val archivo = File(carpeta.root, "estudios.json")
        val a = almacen(archivo)
        a.cambiar { it.anadir("Amor ágape", "wol.jw.org", Tipo.INVESTIGACION, null) }
        a.cambiar { it.cambiar(1) { e -> e.copy(notas = "línea 1\nlínea 2") } }
        assertEquals(a.cuaderno.value, almacen(archivo).cuaderno.value)
        assertEquals("línea 1\nlínea 2", almacen(archivo).cuaderno.value.estudios.single().notas)
    }

    @Test fun `un archivo de la primera version se abre igual`() {
        val archivo = File(carpeta.root, "estudios.json").apply {
            writeText("""{"estudios":[{"id":1,"tema":"Hipnosis","semana":"2026-12-28","terminado":true}],"dia":3}""")
        }
        val c = almacen(archivo).cuaderno.value
        assertEquals("Hipnosis", c.estudios.single().tema)
        assertEquals(3, c.dia)
        assertEquals("", c.nombre)
    }

    @Test fun `un archivo ilegible se aparta y no se pierde`() {
        val archivo = File(carpeta.root, "estudios.json").apply { writeText("{roto") }
        assertEquals(Cuaderno(), almacen(archivo).cuaderno.value)
        assertEquals("{roto", File(archivo.path + ".ilegible").readText())
        assertTrue(archivo.exists())
    }
}
