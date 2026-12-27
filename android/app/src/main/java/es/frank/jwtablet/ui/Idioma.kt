package es.frank.jwtablet.ui

import es.frank.jwtablet.data.Api
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

 /**
 * Todos los textos de la interfaz, en el idioma elegido en Perfil.
 * Cambiar de idioma recrea la pantalla entera, así que basta con leerlos al componer.
 */
object T {
    val en: Boolean get() = Api.SIMBOLO == "en"

    // Barra inferior y avisos generales
    val inicio get() = if (en) "Home" else "Inicio"
    val biblia get() = if (en) "Bible" else "Biblia"
    val reuniones get() = if (en) "Meetings" else "Reuniones"
    val biblioteca get() = if (en) "Library" else "Biblioteca"
    val catLibros get() = if (en) "Books" else "Libros"
    val catRevistas get() = if (en) "Magazines" else "Revistas"
    val catFolletos get() = if (en) "Brochures" else "Folletos"
    val catCancionero get() = if (en) "Songbook" else "Cancionero"
    val descargado get() = if (en) "Downloaded" else "Descargado"
    fun nPublicaciones(n: Int) =
        if (en) (if (n == 1) "1 publication" else "$n publications")
        else (if (n == 1) "1 publicación" else "$n publicaciones")
    val noSeDescargo get() = if (en) "Couldn't download. Try again." else "No se pudo descargar. Prueba otra vez."
    val sinVisorPdf get() = if (en) "No PDF viewer on this device." else "No hay visor de PDF en la tablet."
    val eliminarDescarga get() = if (en) "Delete this download?" else "¿Eliminar esta descarga?"
    val bibliotecaSinRed get() = if (en) {
        "The catalog couldn't be loaded. Check the server and try again."
    } else {
        "No se pudo cargar el catálogo. Revisa el servidor y prueba otra vez."
    }
    val desarrollaTuVersion get() = if (en) {
        "Build your own version: this section is left open on purpose. Fork the app and shape it."
    } else {
        "Desarrolla tu propia versión: esta sección queda libre a propósito. Haz un fork y dale tu forma."
    }
    val pruebasDeLaApi get() = if (en) "API tests" else "Pruebas de la API"
    val olvidar get() = if (en) "Dismiss" else "Olvidar"
    val reintentar get() = if (en) "Try again" else "Reintentar"
    val cerrar get() = if (en) "Close" else "Cerrar"

    // Texto diario
    val textoDiario get() = if (en) "Daily Text" else "Texto Diario"
    val hoy get() = if (en) "Today" else "Hoy"
    val diaAnterior get() = if (en) "Previous day" else "Día anterior"
    val diaSiguiente get() = if (en) "Next day" else "Día siguiente"
    val textosCitados get() = if (en) "SCRIPTURES CITED" else "TEXTOS CITADOS"
    /** Prefijo de la cita del tema: «Basado en 1 Cor. 6:18». */
    val basadoEn get() = if (en) "Based on " else "Basado en "
    val textosYFuentes get() = if (en) "Cited texts and sources" else "Textos citados y fuentes"
    val extractoDe get() = if (en) "EXCERPT FROM" else "EXTRACTO DE"
    val verArticulo get() = if (en) "See the article" else "Ver el artículo"
    val abriendo get() = if (en) "Opening…" else "Abriendo…"
    val noCargaDia get() = if (en) "Couldn't load this day's text" else "No se pudo cargar el texto de este día"
    fun descargando(anio: Int) =
        if (en) "Downloading “Examining the Scriptures Daily $anio”…"
        else "Descargando «Examinemos las Escrituras $anio»…"
    fun guardarLibro(anio: Int) = if (en) "Save the $anio book" else "Guardar el libro de $anio"
    val paraLeerSinConexion get() = if (en) "To read the daily text offline" else "Para leer el texto diario sin conexión"
    val respuestaInesperada get() = if (en) "Unexpected server response" else "Respuesta inesperada del servidor"
    fun noConecta(base: String, motivo: String?) =
        (if (en) "Couldn't reach $base" else "No se pudo conectar con $base") + "\n" + motivo.orEmpty()
    val servidorLimitando get() =
        if (en) "The server is rate-limiting requests (429). Wait a moment."
        else "El servidor está limitando las peticiones (429). Espera un momento."
    fun errorN(codigo: Int, detalle: String) =
        (if (en) "Error $codigo" else "Error $codigo") + (if (detalle.isNotBlank()) ": $detalle" else "")
    fun respuestaInesperada(motivo: String?) =
        (if (en) "Unexpected response" else "Respuesta inesperada") + (motivo?.let { ": $it" }.orEmpty())
    fun noSeGuardoLibro(motivo: String?) =
        if (en) "Couldn't save the book: $motivo" else "No se pudo guardar el libro: $motivo"
    val sinVersiculos get() = if (en) "no verses" else "sin versículos"
    val libroIncompleto get() = if (en) "the book arrived incomplete" else "el libro llegó incompleto"
    val noSeEscribio get() = if (en) "the file couldn't be written" else "no se pudo escribir el archivo"

    fun volverAlDiario(fecha: LocalDate, esHoy: Boolean): String = when {
        en && esHoy -> "Back to today's text"
        en -> "Back to the text for " + fecha.format(DateTimeFormatter.ofPattern("MMMM d", Locale.ENGLISH))
        esHoy -> "Volver al texto diario de hoy"
        else -> "Volver al texto diario del " +
            fecha.format(DateTimeFormatter.ofPattern("d 'de' MMMM", Locale.forLanguageTag("es-ES")))
    }

    fun volverA(cita: String) = if (en) "Back to $cita" else "Volver a $cita"

    fun fechaLarga(fecha: LocalDate): String {
        val formato = if (en) DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH)
        else DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale.forLanguageTag("es-ES"))
        return fecha.format(formato).replaceFirstChar { it.uppercase() }
    }

    // Biblia
    fun libroN(n: Int) = if (en) "Book $n" else "Libro $n"
    fun capituloN(n: Int) = if (en) "Chapter $n" else "Capítulo $n"
    fun nCapitulos(n: Int) = when {
        en && n == 1 -> "1 chapter"
        en -> "$n chapters"
        n == 1 -> "1 capítulo"
        else -> "$n capítulos"
    }
    val verLibros get() = if (en) "See all the books" else "Ver todos los libros"
    val verCapitulos get() = if (en) "See the chapters" else "Ver los capítulos"
    val capAnterior get() = if (en) "Previous chapter" else "Capítulo anterior"
    val capSiguiente get() = if (en) "Next chapter" else "Capítulo siguiente"
    val copiado get() = if (en) "Copied" else "Copiado"
    val copiar get() = if (en) "Copy" else "Copiar"
    val compartir get() = if (en) "Share" else "Compartir"
    val guardarFavoritos get() = if (en) "Save to favorites" else "Guardar en favoritos"
    val cerrarSeleccion get() = if (en) "Clear the selection" else "Cerrar la selección"
    fun nVersiculos(n: Int) = when {
        en && n == 1 -> "1 verse"
        en -> "$n verses"
        n == 1 -> "1 versículo"
        else -> "$n versículos"
    }
    val introEsquema get() = if (en) "Introduction and outline" else "Introducción y esquema"
    val anterior get() = if (en) "‹  Previous" else "‹  Anterior"
    val siguiente get() = if (en) "Next  ›" else "Siguiente  ›"
    val noCarga get() = if (en) "Couldn't load" else "No se pudo cargar"
    val todosLibros get() = if (en) "All the books" else "Todos los libros"
    val librosBiblia get() = if (en) "Books of the Bible" else "Libros de la Biblia"
    val idiomaBiblia get() = if (en) "Bible language" else "Idioma de la Biblia"
    val idiomaBibliaExplica get() = if (en) {
        "The Bible is read in this language. Download it whole to read it offline."
    } else {
        "La Biblia se lee en este idioma. Descárgala entera para leerla sin conexión."
    }
    val porDefectoSufijo get() = if (en) " · default" else " · por defecto"
    fun bibliaEn(nombre: String) = if (en) "Bible ($nombre)" else "Biblia ($nombre)"
    val descargar get() = if (en) "Download" else "Descargar"
    fun descargandoBiblia(hechos: Int, total: Int) =
        if (en) "Downloading… $hechos of $total books" else "Descargando… $hechos de $total libros"
    fun noSeDescargaron(n: Int) =
        if (en) "$n books could not be downloaded. Try again." else "No se pudieron descargar $n libros. Prueba otra vez."
    val descargaTerminada get() = if (en) "Whole Bible downloaded." else "Biblia entera descargada."
    val cancelar get() = if (en) "Cancel" else "Cancelar"
    val libros get() = if (en) "Books" else "Libros"
    val anotaciones get() = if (en) "Annotations" else "Anotaciones"
    val grupoLey get() = if (en) "Law" else "Ley"
    val grupoHistoricos get() = if (en) "Historical" else "Históricos"
    val grupoPoeticos get() = if (en) "Poetic" else "Poéticos"
    val grupoProfeticos get() = if (en) "Prophetic" else "Proféticos"
    val grupoEvangelios get() = if (en) "Gospels" else "Evangelios"
    val grupoHechos get() = if (en) "Acts" else "Hechos"
    val grupoCartas get() = if (en) "Letters" else "Cartas"
    val grupoRevelacion get() = if (en) "Revelation" else "Revelación"
    val hebreas get() = if (en) "Hebrew-Aramaic Scriptures" else "Escrituras Hebreoarameas"
    val griegas get() = if (en) "Christian Greek Scriptures" else "Escrituras Griegas Cristianas"
    fun escritoPor(quien: String) = if (en) "Written by $quien" else "Escrito por $quien"
    val ficha get() = if (en) "Overview" else "Ficha"

    /** «c. 41 e. c.» → «Hacia el año 41 de nuestra era»: las fechas de la ficha, sin siglas. */
    fun era(valor: String): String {
        val texto = if (en) {
            valor.replace("c. ", "about ")
        } else {
            valor
                .replace("a. e. c.", "antes de nuestra era")
                .replace("e. c.", "de nuestra era")
                .replace(Regex("^c\\. "), "hacia el ")
                .replace("-", " al ")
                .replace(Regex("(\\d+)(?= (?:antes )?de nuestra era)"), "año $1")
                .replace(Regex("(?<!año )(\\d+)(?= al año )"), "año $1")
                .replace("hasta año", "hasta el año")
        }
        return texto.replaceFirstChar { it.uppercaseChar() }
    }
    val ajustesLectura get() = if (en) "Reading settings" else "Ajustes de lectura"
    val tamanoLetra get() = if (en) "FONT SIZE" else "TAMAÑO DE LA LETRA"
    val escritor get() = if (en) "Writer" else "Escritor"
    val dondeEscribio get() = if (en) "Where written" else "Dónde se escribió"
    val seCompleto get() = if (en) "Completed" else "Se completó"
    val tiempoAbarca get() = if (en) "Time covered" else "Tiempo que abarca"
    fun sobre(nombre: String) = if (en) "About $nombre" else "Sobre $nombre"
    val datosInteresantes get() = if (en) "Interesting facts" else "Datos interesantes"
    val infoJw get() = if (en) "Info and video on jw.org  →" else "Información y vídeo en jw.org  →"
    val introduccion get() = if (en) "Introduction" else "Introducción"
    val versiculo get() = if (en) "Verse" else "Versículo"
    fun versiculoN(n: Int) = if (en) "Verse $n" else "Versículo $n"
    val cerrarNotas get() = if (en) "Close the notes" else "Cerrar notas"
    val sinNotas get() = if (en) "This verse has no notes or references." else "Este versículo no tiene notas ni referencias."
    val notasEstudio get() = if (en) "Study notes" else "Notas de estudio"
    val notasPie get() = if (en) "Footnotes" else "Notas al pie"
    val referencias get() = if (en) "References" else "Referencias"
    val multimedia get() = if (en) "Media" else "Multimedia"
    val esquema get() = if (en) "Outline" else "Esquema"
    val video get() = if (en) "VIDEO" else "VÍDEO"

    // Perfil
    val idiomaDeLaApp get() = if (en) "App language" else "Idioma de la aplicación"
    val idiomaExplica get() = if (en) "The whole app is shown in this language." else "Toda la aplicación se muestra en este idioma."
    val ajustes get() = if (en) "Settings" else "Ajustes"
    val descargas get() = if (en) "Downloads" else "Descargas"
    fun textoDiarioNombre(anio: Int) = if (en) "Daily Text $anio" else "Texto Diario $anio"
    val eliminar get() = if (en) "Delete" else "Eliminar"
    val servidorPersonalizado get() = if (en) "Custom server" else "Servidor personalizado"
    val servidorIntegrado get() = if (en) "Built-in (no server)" else "Integrado (sin servidor)"
    val soloConServidor get() =
        if (en) "Only available with a custom server" else "Solo disponible con un servidor personalizado"
    fun sinDatosBiblia(simbolo: String) =
        if (en) "Couldn't find the Bible data on jw.org ($simbolo)"
        else "No se encontraron los datos de la Biblia en jw.org ($simbolo)"
    fun sinLibroDelAnio(anio: Int) =
        if (en) "The $anio daily text book isn't available yet"
        else "El libro del texto diario de $anio aún no está disponible"
    fun libroDelAnioNoCuadra(anio: Int, dias: Int) =
        if (en) "The $anio daily text book couldn't be read ($dias days found)"
        else "No se pudo leer el libro del texto diario de $anio ($dias días encontrados)"
    fun libreDispositivo(libre: String) =
        if (en) "Free on this device: $libre" else "Libre en el dispositivo: $libre"
    val dondeGuardar get() = if (en) "Where downloads are stored" else "Dónde se guardan las descargas"
    val almacenInterno get() = if (en) "Internal storage" else "Almacenamiento interno"
    fun almacenAdicional(libre: String) =
        if (en) "Additional storage ($libre free)" else "Almacenamiento adicional ($libre libre)"
    fun noSeMovieron(motivo: String?) =
        if (en) "Couldn't move the downloads: $motivo" else "No se pudieron mover las descargas: $motivo"
    val servidor get() = if (en) "Server" else "Servidor"
    val servidorExplica get() =
        if (en) "Built-in mode reads the content straight from jw.org. If you run your own jw-api server, choose it here."
        else "El modo integrado saca el contenido directamente de jw.org. Si tienes un servidor jw-api propio, elígelo aquí."
    val guardar get() = if (en) "Save" else "Guardar"
    fun libroNoGuardado(anio: Int) =
        if (en) "The $anio book isn't saved on the tablet. It can be downloaded from Home."
        else "El libro de $anio no está guardado en la tablet. Se descarga desde Inicio."

    // Estudio
    val estudio get() = if (en) "Study" else "Estudio"
    val semana get() = if (en) "Week" else "Semana"
    /** «sábado» → «sábados»; de lunes a viernes no cambia en español. */
    /** Tareas de la semana y su duración. Se marcan por posición: añadir solo al final. */
    val tema get() = if (en) "Topic" else "Tema"
    val todos get() = if (en) "All" else "Todos"

    // Avisos del estudio

    // Perfil de quien estudia
    val nombre get() = if (en) "Name" else "Nombre"
}
