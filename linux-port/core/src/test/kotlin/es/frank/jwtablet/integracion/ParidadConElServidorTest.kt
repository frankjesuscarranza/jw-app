package es.frank.jwtablet.integracion

import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.InfoLibros
import es.frank.jwtablet.data.WolCite
import es.frank.jwtablet.data.WolDocument
import es.frank.jwtablet.data.WolIndex
import java.net.URLEncoder
import java.security.MessageDigest
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * La app en modo integrado y el servidor deben dar el mismo JSON: los dos se comparan con
 * `servidor/pruebas/esperado/`. Si esto falla tras cambiar un parser, falta cambiar el otro
 * (ver `servidor/pruebas/paridad.test.mjs`).
 */
class ParidadConElServidorTest {
    @get:Rule
    val temporal = TemporaryFolder()

    private lateinit var api: Api

    @Before
    fun preparar() {
        RedDeMentira.empezar()
        CasosDePrueba.prepararRed()
        api = EntornoDePrueba(temporal.root).api
    }

    private fun pedir(ruta: String): JsonElement = runBlocking {
        val r = api.get(ruta)
        assertTrue("$ruta: ${r.code} ${r.error}", r.ok)
        Json.parseToJsonElement(r.body).jsonObject.getValue("data")
    }

    @Test
    fun `la Biblioteca y los extractos salen igual que en el servidor`() {
        for (caso in CasosDePrueba.datos.getValue("casos").jsonArray.map { it.jsonObject }) {
            fun campo(clave: String) = caso[clave]?.jsonPrimitive?.content
            val nombre = campo("igualQue") ?: campo("nombre")
            val real = pedir("/api/v1/${campo("app")}?langwritten=S&path=${URLEncoder.encode(campo("ruta"), "UTF-8")}&v=1")
            val esperado = CasosDePrueba.json("esperado/$nombre.json")
            // Leídos como los lee la app: escribir o no un campo por defecto da lo mismo.
            fun leido(json: JsonElement): Any = when (campo("app")) {
                "wol-library" -> api.json.decodeFromJsonElement<WolIndex>(json)
                "wol-document" -> api.json.decodeFromJsonElement<WolDocument>(json)
                "wol-cite" -> api.json.decodeFromJsonElement<WolCite>(json)
                else -> CasosDePrueba.lineas(json)
            }
            assertEquals(campo("nombre"), leido(esperado), leido(real))
        }
    }

    @Test
    fun `las reuniones de una semana salen igual que en el servidor`() {
        val datos = CasosDePrueba.datos.getValue("reuniones").jsonObject
        fun campo(clave: String) = datos.getValue(clave).jsonPrimitive.content
        val semana = pedir("/api/v1/meetings?langwritten=S&year=${campo("anio")}&week=${campo("semana")}&v=12")
        val huella = MessageDigest.getInstance("SHA-256")
            .digest(CasosDePrueba.lineas(semana).joinToString("\n").toByteArray())
            .joinToString("") { "%02x".format(it) }
        assertEquals(campo("huella"), huella)
    }

    @Test
    fun `las fichas de los libros se leen igual que en el servidor en los tres idiomas`() {
        for ((idioma, esperado) in CasosDePrueba.json("esperado/libros.json").jsonObject) {
            val html = CasosDePrueba.texto("muestras/libros-$idioma.html")
            val real = buildJsonObject {
                putJsonArray("datos") { InfoLibros.parseDatos(html).forEach { add(it) } }
                putJsonArray("grupos") {
                    for (g in InfoLibros.parseGrupos(html)) addJsonObject {
                        put("group", g.group)
                        putJsonArray("names") { g.names.forEach { add(it) } }
                        put("summary", g.summary)
                    }
                }
                putJsonArray("tabla") {
                    for (f in InfoLibros.parseTabla(html)) addJsonObject {
                        put("completed", f.completed)
                        put("name", f.name)
                        put("place", f.place)
                        put("timeCovered", f.timeCovered)
                        put("writer", f.writer)
                    }
                }
            }
            assertEquals(idioma, CasosDePrueba.lineas(esperado), CasosDePrueba.lineas(real))
        }
    }

    @Test
    fun `lo que no existe da error, y las rutas de fuera ni se piden`() = runBlocking {
        assertFalse(api.get("/api/v1/wol-document?langwritten=S&path=/wol/d/r4/lp-s/0").ok)
        val antes = RedDeMentira.pedidas.size
        for (ruta in listOf("https://otro.sitio/", "/es/wol/library/../../x", "/es/otra/cosa")) {
            assertFalse(ruta, api.get("/api/v1/wol-library?langwritten=S&path=${URLEncoder.encode(ruta, "UTF-8")}").ok)
        }
        assertTrue(RedDeMentira.pedidas.drop(antes).none { "finder" !in it && "/wol/h/" !in it })
    }
}
