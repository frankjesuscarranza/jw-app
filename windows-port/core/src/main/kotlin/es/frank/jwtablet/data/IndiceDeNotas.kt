package es.frank.jwtablet.data

/** Las anotaciones de un versículo, ya separadas de las del resto del capítulo. */
data class NotasDelVersiculo(
    val notes: List<Commentary> = emptyList(),
    val footnotes: List<Footnote> = emptyList(),
    val targets: List<CrossTarget> = emptyList(),
    val media: List<Media> = emptyList(),
    val pubs: List<PubReference> = emptyList(),
) {
    val vacias: Boolean
        get() = notes.isEmpty() && footnotes.isEmpty() && targets.isEmpty() && media.isEmpty() && pubs.isEmpty()
}

/**
 * Qué anotaciones lleva cada versículo de un capítulo. Se reparte todo de una sola
 * pasada: preguntarlo versículo a versículo obligaba a recorrer (y trocear) todas las
 * anotaciones del capítulo cada vez. Se consulta con [Chapter.indice].
 */
class IndiceDeNotas(chapter: Chapter) {
    private val porVersiculo: Map<Long, NotasDelVersiculo>

    /** El vsID de la introducción del capítulo (acaba en 000), si tiene algo que enseñar. */
    val intro: String?

    /** Los versículos con alguna anotación, en orden (la introducción va aparte). */
    val anotados: List<String>

    /** Los versículos con nota de estudio. */
    val conNotaDeEstudio: Set<String>

    init {
        val primero = chapter.verses.firstOrNull()?.vsID?.toLongOrNull()
        val idIntro = primero?.let { it / 1000 * 1000 }
        val ids = (listOfNotNull(idIntro) + chapter.verses.mapNotNull { it.vsID.toLongOrNull() }).distinct()

        fun <A> repartir(anotaciones: List<A>, origen: (A) -> String?): Map<Long, List<A>> {
            val mapa = HashMap<Long, MutableList<A>>()
            for (a in anotaciones) {
                val tramos = tramosDeSource(origen(a))
                if (tramos.isEmpty()) continue
                for (id in ids) if (tramos.any { id in it }) mapa.getOrPut(id) { ArrayList() }.add(a)
            }
            return mapa
        }

        val notas = repartir(chapter.commentaries.filter { !it.content.isNullOrBlank() }) { it.source }
        val pies = repartir(chapter.footnotes.filter { !it.content.isNullOrBlank() }) { it.source }
        val cruces = repartir(chapter.crossReferences) { it.source }
        val medios = repartir(chapter.multimedia) { it.source }
        val publicaciones = repartir(chapter.pubReferences.filter { !it.content.isNullOrBlank() }) { it.source }

        porVersiculo = ids.associateWith { id ->
            NotasDelVersiculo(
                notes = notas[id].orEmpty(),
                footnotes = pies[id].orEmpty(),
                targets = cruces[id].orEmpty().flatMap { it.targets },
                media = medios[id].orEmpty(),
                pubs = publicaciones[id].orEmpty(),
            )
        }
        val hayEsquema = chapter.chapterOutlines.any { !it.content.isNullOrBlank() }
        intro = idIntro?.takeIf { hayEsquema || porVersiculo[it]?.vacias == false }?.toString()
        anotados = chapter.verses.map { it.vsID }
            .filter { vs -> vs.toLongOrNull()?.let { porVersiculo[it] }?.vacias == false }
        conNotaDeEstudio = chapter.verses.map { it.vsID }
            .filterTo(HashSet()) { vs -> vs.toLongOrNull()?.let { it in notas } == true }
    }

    fun de(vs: String): NotasDelVersiculo =
        vs.toLongOrNull()?.let { porVersiculo[it] } ?: NotasDelVersiculo()
}
