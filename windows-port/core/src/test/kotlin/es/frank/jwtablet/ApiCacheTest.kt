package es.frank.jwtablet

import es.frank.jwtablet.data.Api
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ApiCacheTest {

    @Test
    fun `la biblia se guarda por idioma`() {
        assertEquals("biblia-es", Api.carpetaDeCache("http://x/api/v1/bible/es/40/5"))
        assertEquals("biblia-pt", Api.carpetaDeCache("http://x/api/v1/bible/pt/books"))
        assertEquals("biblia-en", Api.carpetaDeCache("http://x/api/v1/bible-info/en/40"))
    }

    @Test
    fun `el resto del contenido comparte carpeta`() {
        assertEquals("comun", Api.carpetaDeCache("http://x/api/v1/daily-text/S/2026/12/27"))
        assertEquals("comun", Api.carpetaDeCache("http://x/api/v1/wol/S/articulo"))
    }

    @get:Rule
    val temporal = TemporaryFolder()

    @Test
    fun `lo descargado con la clave antigua se renombra a la comun`() {
        val base = "http://192.168.1.40:3000"
        val cache = temporal.newFolder("api2")
        val biblia = File(cache, "biblia-es").apply { mkdirs() }
        val comun = File(cache, "comun").apply { mkdirs() }

        // Un capítulo, una ficha y el libro del año, guardados como hasta ahora.
        val capitulo = "/api/v1/bible/es/40/5"
        val ficha = "/api/v1/bible-info/es/40"
        val anio = "/api/v1/daily-text/year?langwritten=S&year=2026"
        File(biblia, Api.clave(base + capitulo)).writeText("cap")
        File(biblia, Api.clave(base + ficha)).writeText("ficha")
        File(comun, Api.clave(base + anio)).writeText("año")
        // Un archivo ajeno (otra URL) se queda como está.
        File(comun, Api.clave("$base/api/v1/wol/S/articulo")).writeText("otro")

        assertEquals(3, Api.migrarClaves(cache, base))

        assertEquals("cap", File(biblia, Api.clave("api:$capitulo")).readText())
        assertEquals("ficha", File(biblia, Api.clave("api:$ficha")).readText())
        assertEquals("año", File(comun, Api.clave("api:$anio")).readText())
        assertFalse(File(biblia, Api.clave(base + capitulo)).exists())
        assertTrue(File(comun, Api.clave("$base/api/v1/wol/S/articulo")).exists())

        // Repetirla no mueve nada: ya no queda ninguna clave antigua.
        assertEquals(0, Api.migrarClaves(cache, base))
    }
}
