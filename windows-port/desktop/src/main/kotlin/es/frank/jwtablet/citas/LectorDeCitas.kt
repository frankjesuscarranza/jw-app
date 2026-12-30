package es.frank.jwtablet.citas

import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.CitasEnTexto
import es.frank.jwtablet.data.Envelope
import es.frank.jwtablet.data.MeetingRef
import es.frank.jwtablet.data.TextoCitado
import es.frank.jwtablet.data.TextoDeCita
import es.frank.jwtablet.data.TextosDeReunion
import es.frank.jwtablet.data.VersiculosCitados
import es.frank.jwtablet.data.WolCite
import es.frank.jwtablet.data.WolDocument
import es.frank.jwtablet.reuniones.CitaAbierta
import es.frank.jwtablet.reuniones.cargarCita
import java.net.URLEncoder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext

/** Algo citado en cualquier pantalla de la app, que se puede enseñar en la burbuja. */
sealed interface LoCitado {
    /** Un pasaje de la Biblia. */
    data class Pasaje(val texto: TextoCitado) : LoCitado

    /** Un pasaje enlazado en la Biblioteca (`/wol/bc/…`) sin decir cuál es: «40, 41». */
    data class Enlace(val ruta: String, val etiqueta: String) : LoCitado

    data class Publicacion(val ref: MeetingRef) : LoCitado

    /** Un capítulo o artículo de la Biblioteca, desde el párrafo [parrafo]. */
    data class Documento(val ruta: String, val etiqueta: String, val parrafo: Int) : LoCitado

    /** Un texto bíblico que ya se tiene escrito, sin nada que pedir. */
    data class Escrito(val titulo: String, val html: String) : LoCitado
}

/** Lo que enseña la burbuja: un pasaje, o párrafos en HTML mínimo. */
data class EnLaBurbuja(
    val titulo: String,
    /** El título abreviado, por si el entero no cabe; vacío si no hay otro. */
    val tituloCorto: String = "",
    val subtitulo: String = "",
    val pasaje: TextoDeCita? = null,
    val html: String = "",
    /** Cómo se cita, para buscarle la portada; vacío si no es una publicación. */
    val publicacion: String = "",
    /** Un texto bíblico, que se puede copiar y compartir. */
    val esDeLaBiblia: Boolean = pasaje != null,
)

/**
 * Trae lo citado por las mismas rutas y la misma caché en disco que las pantallas. Es uno
 * para toda la app: lo que ya enseñó la burbuja sale al instante en la barra de Reuniones,
 * y al revés. Se usa desde el hilo principal.
 */
class LectorDeCitas private constructor(private val api: Api) {

    companion object {
        private const val PARRAFOS_DE_DOCUMENTO = 6
        private val ESTROFA = Regex("^\\d+\\. ")
        private var instancia: LectorDeCitas? = null

        fun de(api: Api): LectorDeCitas =
            instancia?.takeIf { it.api === api } ?: LectorDeCitas(api).also { instancia = it }
    }

    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val versiculos = VersiculosCitados(api, alcance)

    private class Recientes<K, V>(private val tope: Int) : LinkedHashMap<K, V>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>) = size > tope
    }

    private val extractos = Recientes<String, CitaAbierta>(60)
    private val listas = Recientes<Pair<String, LoCitado>, EnLaBurbuja>(40)
    private val enCurso = HashMap<Pair<String, LoCitado>, Deferred<EnLaBurbuja?>>()

    /** El extracto si ya se trajo en esta sesión. */
    internal fun extractoListo(ref: MeetingRef): CitaAbierta? = extractos[ref.path]

    internal suspend fun extracto(ref: MeetingRef): CitaAbierta =
        extractos[ref.path] ?: cargarCita(api, ref).also { if (it.error == null) extractos[ref.path] = it }

    // Con la Biblia en uso: al cambiarla, el mismo pasaje es otro texto.
    private fun clave(cita: LoCitado) = Api.BIBLIA_SIMBOLO to cita

    fun yaListo(cita: LoCitado): EnLaBurbuja? = listas[clave(cita)]

    /** Empieza a traerla, sin esperar: al soltar o apartarse no se pierde lo pedido. */
    fun preparar(cita: LoCitado): Deferred<EnLaBurbuja?>? {
        val clave = clave(cita)
        if (clave in listas) return null
        return enCurso.getOrPut(clave) {
            alcance.async {
                try {
                    runCatching { buscar(cita) }.getOrNull()?.also { listas[clave] = it }
                } finally {
                    enCurso.remove(clave)
                }
            }
        }
    }

    /** Lo citado, o null si no se ha podido traer. */
    suspend fun traer(cita: LoCitado): EnLaBurbuja? = yaListo(cita) ?: preparar(cita)?.await() ?: yaListo(cita)

    private suspend fun buscar(cita: LoCitado): EnLaBurbuja? = when (cita) {
        is LoCitado.Escrito -> EnLaBurbuja(entera(cita.titulo) ?: cita.titulo, cita.titulo, html = cita.html, esDeLaBiblia = true)
        is LoCitado.Pasaje -> pasaje(cita.texto)
        is LoCitado.Enlace -> pedir<WolCite>("wol-cite", cita.ruta, 365 * Api.DIA)?.let {
            pasaje(TextosDeReunion.citadoEn(cita.etiqueta, it.book, it.chapter, it.verse))
        }
        is LoCitado.Publicacion -> extracto(cita.ref).extracto?.let {
            // Arriba, un título; la referencia («lmd lección 3») solo si no hay nada mejor.
            val pub = it.pub.ifEmpty { cita.ref.pub }
            EnLaBurbuja(
                titulo = it.title.ifEmpty { pub }.ifEmpty { cita.ref.label },
                subtitulo = if (it.title.isEmpty() || pub.isEmpty()) cita.ref.label else pub,
                html = if (ESTROFA.containsMatchIn(it.paragraphs.firstOrNull().orEmpty()) && it.paragraphs.size > 6) {
                    cantico(it.paragraphs)
                } else {
                    parrafos(it.paragraphs.map(::sinEtiquetas))
                },
                publicacion = cita.ref.label,
            )
        }
        is LoCitado.Documento -> pedir<WolDocument>("wol-document", cita.ruta, 60 * Api.DIA)?.let { doc ->
            val desde = if (cita.parrafo > 0) doc.blocks.indexOfFirst { it.pid >= cita.parrafo }.coerceAtLeast(0) else 0
            EnLaBurbuja(
                titulo = doc.title.ifEmpty { cita.etiqueta },
                subtitulo = doc.location,
                html = parrafos(
                    doc.blocks.asSequence().drop(desde)
                        .filter { it.text.isNotBlank() && it.type != "antetitulo" && it.type != "pregunta" }
                        .take(PARRAFOS_DE_DOCUMENTO).map { it.text }.toList(),
                ),
                publicacion = doc.location,
            )
        }
    }

    /** Los extractos llegan en texto plano: un «<» suelto no debe tomarse por una etiqueta. */
    private fun sinEtiquetas(texto: String) = texto.replace("&", "&amp;").replace("<", "&lt;")

    /** La letra de un cántico: verso a verso, con un respiro entre estrofas. */
    private fun cantico(versos: List<String>) = buildString {
        versos.forEachIndexed { i, verso ->
            if (i > 0) append(if (ESTROFA.containsMatchIn(verso) || verso.startsWith("(")) "<br><br>" else "<br>")
            append(sinEtiquetas(verso))
        }
    }

    private fun parrafos(textos: List<String>) = textos.joinToString("<br><br>")

    private suspend fun pasaje(texto: TextoCitado): EnLaBurbuja? {
        val versos = versiculos.traer(texto) ?: return null
        val indice = indice()
        val entera = CitasEnTexto.detectar(texto.etiqueta, indice).firstOrNull()?.inicio == 0
        // «versículo 21» no dice de dónde: se escribe el pasaje entero.
        val corto = if (entera) texto.etiqueta else TextosDeReunion.nombrar(texto, indice) ?: texto.etiqueta
        return EnLaBurbuja(entera(corto) ?: corto, corto, pasaje = versos)
    }

    /** La cita con el nombre del libro entero; null si no es una cita. */
    suspend fun entera(cita: String): String? {
        indice()
        return enteraYa(cita)
    }

    /** Lo mismo sin esperar: null también si los libros aún no se han traído. */
    fun enteraYa(cita: String): String? =
        libros?.takeIf { it.first == api.simbolo }?.let { CitasEnTexto.entera(cita, it.second, nombres) }

    private var libros: Pair<String, Map<String, Pair<Int, Int>>>? = null
    private var nombres: Map<Int, String> = emptyMap()

    private suspend fun indice(): Map<String, Pair<Int, Int>> {
        libros?.let { if (it.first == api.simbolo) return it.second }
        val nuevo = runCatching { CitasEnTexto.indice(api) }.getOrDefault(emptyMap())
        if (nuevo.isNotEmpty()) {
            nombres = runCatching { CitasEnTexto.nombres(api) }.getOrDefault(emptyMap())
            libros = api.simbolo to nuevo
        }
        return nuevo
    }

    // La misma dirección que pide la Biblioteca, para compartir su caché.
    private suspend inline fun <reified D> pedir(servicio: String, ruta: String, edad: Long): D? {
        val r = api.getCached(
            "/api/v1/$servicio?langwritten=${Api.CODIGO}&path=${URLEncoder.encode(ruta, "UTF-8")}&v=1",
            edad,
        )
        if (!r.ok) return null
        return withContext(Dispatchers.Default) {
            runCatching { api.json.decodeFromString<Envelope<D>>(r.body).data }.getOrNull()
        }
    }
}
