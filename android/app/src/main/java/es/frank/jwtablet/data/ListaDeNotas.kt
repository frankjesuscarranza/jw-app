package es.frank.jwtablet.data

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/** Varios comentarios de preparación bajo una misma pregunta, guardados como un solo texto JSON. */
object ListaDeNotas {
    private val formato = ListSerializer(String.serializer())

    /**
     * Las notas de [guardado]. Si aún no hay lista, vale [suelta]: el comentario único
     * que guardaban las versiones 0.6.24 y 0.6.25.
     */
    fun leer(guardado: String?, suelta: String?): List<String> {
        val lista = guardado?.let { runCatching { Json.decodeFromString(formato, it) }.getOrNull() }
        return limpiar(lista ?: listOfNotNull(suelta))
    }

    /** El texto que se guarda, o null si no queda ninguna nota. */
    fun escribir(notas: List<String>): String? =
        limpiar(notas).takeIf { it.isNotEmpty() }?.let { Json.encodeToString(formato, it) }

    private fun limpiar(notas: List<String>) = notas.map { it.trim() }.filter { it.isNotEmpty() }
}
