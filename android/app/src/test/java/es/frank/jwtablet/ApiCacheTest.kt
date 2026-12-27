package es.frank.jwtablet

import es.frank.jwtablet.data.Api
import org.junit.Assert.assertEquals
import org.junit.Test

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
}
