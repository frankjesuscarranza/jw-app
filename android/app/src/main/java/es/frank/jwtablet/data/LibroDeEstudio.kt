package es.frank.jwtablet.data

import es.frank.jwtablet.ui.T

/** Lo que toca estudiar de un libro: su nombre y los capítulos, cada uno con su enlace. */
data class LibroDeEstudio(val titulo: String, val etiqueta: String, val capitulos: List<Capitulo>) {
    /** «Capítulo 23», y la cita que lo abre. */
    data class Capitulo(val nombre: String, val ref: MeetingRef)

    companion object {
        /** Lo que puede quedar entre cita y cita: signos y una conjunción. */
        private val ENLACE = Regex("[\\s.,;]+|(?<![\\p{L}])(?:y|e|i|and)(?![\\p{L}])")
        private val SIMBOLO = Regex("^[a-z]{1,5}(?:-\\d)?\\s+")
        private val UN_CAPITULO = Regex("\\bch?ap\\.")
        private val CAPITULOS = Regex("\\bch?aps\\.")

        /**
         * El libro de un punto que solo dice qué se estudia («wcg cap. 23.»), como el estudio
         * bíblico de la congregación; null si el punto dice algo más.
         */
        fun de(parte: MeetingPart): LibroDeEstudio? {
            val titulo = parte.refs.firstOrNull()?.pub.orEmpty()
            if (titulo.isEmpty() || parte.body.isEmpty() || parte.refs.any { it.pub != titulo }) return null
            val resto = parte.refs.fold(parte.body.joinToString(" ")) { texto, ref -> texto.replaceFirst(ref.label, " ") }
            if (ENLACE.replace(resto, "").isNotEmpty()) return null
            return LibroDeEstudio(
                titulo,
                parte.refs.first().label,
                parte.refs.map { Capitulo(nombre(it.label), it) },
            )
        }

        /** «wcg cap. 23» → «Capítulo 23». */
        private fun nombre(etiqueta: String): String {
            val sinSimbolo = SIMBOLO.replace(etiqueta, "").trim(' ', ',', '.')
            return CAPITULOS.replace(UN_CAPITULO.replace(sinSimbolo, T.capituloEntero), T.capitulosEntero)
                .replaceFirstChar { it.uppercase() }
        }
    }
}
