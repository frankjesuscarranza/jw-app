package es.frank.jwtablet.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

/**
 * El texto de los versículos citados, por la misma ruta y la misma caché en disco que
 * la Biblia. Cada capítulo se pide y se limpia una sola vez aunque lo citen cinco
 * textos a la vez, y los últimos quedan en memoria. Se usa desde el hilo principal.
 */
class VersiculosCitados(private val api: Api, private val alcance: CoroutineScope) {

    /** Solo los versículos: las notas y referencias del capítulo ni se decodifican. */
    @Serializable
    private data class SoloVersiculos(val verses: List<Verse> = emptyList())

    private val capitulos = object : LinkedHashMap<String, List<VersoPlano>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<VersoPlano>>) = size > 24
    }
    private val enCurso = HashMap<String, Deferred<List<VersoPlano>?>>()

    private fun clave(libro: Int, capitulo: Int) = "${Api.BIBLIA_SIMBOLO}/$libro/$capitulo"

    /** El texto de la cita si ya está en memoria; null si hay que pedirlo. */
    fun yaListo(texto: TextoCitado): TextoDeCita? {
        val listos = TextosDeReunion.capitulosDe(texto).associateWith {
            capitulos[clave(texto.libro, it)] ?: return null
        }
        return TextosDeReunion.elegir(texto, listos)
    }

    /** El texto de la cita, o null si no se ha podido traer. */
    suspend fun traer(texto: TextoCitado): TextoDeCita? {
        val listos = HashMap<Int, List<VersoPlano>>()
        for (c in TextosDeReunion.capitulosDe(texto)) listos[c] = capitulo(texto.libro, c) ?: return null
        return TextosDeReunion.elegir(texto, listos).takeIf { it.versos.isNotEmpty() }
    }

    private suspend fun capitulo(libro: Int, capitulo: Int): List<VersoPlano>? {
        val clave = clave(libro, capitulo)
        capitulos[clave]?.let { return it }
        // La petición vive en el ViewModel: si la tarjeta que la pidió sale de la vista, no se pierde.
        return enCurso.getOrPut(clave) {
            alcance.async {
                try {
                    val r = api.getCached("/api/v1/bible/$clave", 90 * Api.DIA)
                    val versos = if (!r.ok) null else withContext(Dispatchers.Default) {
                        runCatching {
                            api.json.decodeFromString<Envelope<SoloVersiculos>>(r.body).data?.verses
                                ?.map(TextosDeReunion::limpiar)
                        }.getOrNull()?.takeIf { it.isNotEmpty() }
                    }
                    versos?.also { capitulos[clave] = it }
                } finally {
                    enCurso.remove(clave)
                }
            }
        }.await()
    }
}
