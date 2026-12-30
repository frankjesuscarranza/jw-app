package es.frank.jwtablet.integracion

import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Las muestras de `servidor/pruebas/`, las mismas con las que se prueba el servidor. */
object CasosDePrueba {
    private val carpeta: File = generateSequence(File("").absoluteFile) { it.parentFile }
        .map { File(it, "servidor/pruebas") }.first { it.isDirectory }

    val datos: JsonObject = json("casos.json").jsonObject

    fun texto(archivo: String): String = File(carpeta, archivo).readText()

    fun json(archivo: String): JsonElement = Json.parseToJsonElement(texto(archivo))

    /** Prepara todo lo que contesta wol.jw.org en las muestras. */
    fun prepararRed() {
        for ((url, r) in datos.getValue("red").jsonObject) {
            fun texto(clave: String) = r.jsonObject[clave]?.jsonPrimitive?.content
            val destino = texto("redirige")
            val html = texto("html")
            if (destino != null) {
                RedDeMentira.redirige(url, destino)
            } else {
                RedDeMentira.responde(url, html?.let { File(carpeta, it).readText() } ?: documento(r.jsonObject))
            }
        }
    }

    private fun documento(r: JsonObject): String {
        val json = r.getValue("json").jsonObject
        fun JsonObject.conContenido(clave: String): JsonObject =
            r[clave]?.let { JsonObject(this + ("content" to JsonPrimitive(File(carpeta, it.jsonPrimitive.content).readText()))) } ?: this
        val items = json["items"]?.jsonArray?.map { it.jsonObject.conContenido("contentDelItem") }
        return (if (items == null) json.conContenido("content") else JsonObject(json + ("items" to JsonArray(items)))).toString()
    }

    /** Una línea por dato, sin lo vacío; igual que en `paridad.test.mjs`. */
    fun lineas(valor: JsonElement, camino: String = ""): List<String> = when (valor) {
        is JsonObject -> valor.keys.sorted().flatMap { lineas(valor.getValue(it), "$camino.$it") }
        is JsonArray -> if (valor.isEmpty()) emptyList() else {
            listOf("$camino#=${valor.size}") + valor.flatMapIndexed { i, v -> lineas(v, "$camino[$i]") }
        }
        is JsonPrimitive -> {
            val numero = if (valor.isString) null else valor.content.toDoubleOrNull()
            val texto = if (numero != null && numero % 1 == 0.0) numero.toLong().toString() else valor.content
            val vacio = if (valor.isString) texto.isEmpty() else texto == "0" || texto == "false" || texto == "null"
            if (vacio) emptyList() else listOf("$camino=$texto")
        }
    }
}
