package es.frank.jwtablet.ui

import es.frank.jwtablet.data.Orden
import es.frank.jwtablet.data.Api
import es.frank.jwtablet.data.EraDeLibro
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * Todos los textos de la interfaz, en el idioma elegido en Perfil: español, inglés o
 * catalán. Cambiar de idioma recrea la pantalla entera, así que basta con leerlos al
 * componer. Cada texto se declara con [t]: `t(español, inglés, catalán)`.
 */
object T {
    /** Solo para los tests: fuerza un idioma sin tocar las preferencias. */
    internal var forzarIdioma: String? = null

    private val simbolo: String get() = forzarIdioma ?: Api.SIMBOLO
    val en: Boolean get() = simbolo == "en"
    val ca: Boolean get() = simbolo == "cat"

    private fun t(es: String, en: String, ca: String): String = when (simbolo) {
        "en" -> en
        "cat" -> ca
        else -> es
    }

    // Barra inferior y avisos generales
    val inicio get() = t("Inicio", "Home", "Inici")
    val biblia get() = t("Biblia", "Bible", "Bíblia")
    val reuniones get() = t("Reuniones", "Meetings", "Reunions")
    val vidaYMinisterio get() = t("Vida y Ministerio", "Life and Ministry", "Vida i predicació")
    val estudioAtalaya get() = t("Estudio de La Atalaya", "Watchtower Study", "Estudi de La Torre de Guaita")
    val diasExplica get() = t(
        "Elige qué día tienes cada una y la pestaña Reuniones dirá la fecha en vez de la semana.",
        "Choose the day of each one and the Meetings tab will show its date instead of the week.",
        "Tria quin dia tens cadascuna i la pestanya Reunions dirà la data en comptes de la setmana.",
    )
    val sinElegir get() = t("Sin elegir", "Not set", "Sense triar")
    val estaSemana get() = t("Esta semana", "This week", "Aquesta setmana")
    val semanaAnterior get() = t("Semana anterior", "Previous week", "Setmana anterior")
    val semanaSiguiente get() = t("Semana siguiente", "Next week", "Setmana següent")
    val semanaNoDisponible get() = t(
        "El programa de esa semana todavía no está disponible.",
        "That week's program isn't available yet.",
        "El programa d'aquella setmana encara no està disponible.",
    )
    val biblioteca get() = t("Biblioteca", "Library", "Biblioteca")
    val catLibros get() = t("Libros", "Books", "Llibres")
    val catRevistas get() = t("Revistas", "Magazines", "Revistes")
    val catFolletos get() = t("Folletos", "Brochures", "Fullets")
    val catCancionero get() = t("Cancionero", "Songbook", "Cançoner")
    val descargado get() = t("Descargado", "Downloaded", "Baixat")
    val pdfParaDescargar get() = t("PDF para descargar", "PDFs to download", "PDF per baixar")
    val pdfParaDescargarDetalle get() = t(
        "Se guardan en el dispositivo",
        "Saved on this device",
        "Es desen al dispositiu",
    )
    val buscar get() = t("Buscar", "Search", "Cerca")
    val buscarConTecla get() = t("Buscar (Ctrl+F)", "Search (Ctrl+F)", "Cerca (Ctrl+F)")
    val borrarBusqueda get() = t("Borrar la búsqueda", "Clear the search", "Esborra la cerca")
    fun irALaLetra(letra: String) = t("Ir a la letra $letra", "Go to letter $letra", "Ves a la lletra $letra")
    val ordenar get() = t("Ordenar", "Sort", "Ordena")
    fun orden(o: Orden) = when (o) {
        Orden.PROPIO -> t("Orden original", "Original order", "Ordre original")
        Orden.ALFABETICO -> t("Alfabético", "Alphabetical", "Alfabètic")
        Orden.RECIENTES -> t("Más recientes", "Newest first", "Més recents")
        Orden.ANTIGUOS -> t("Más antiguos", "Oldest first", "Més antics")
    }
    val todo get() = t("Todo", "All", "Tot")
    val semanas get() = t("Semanas", "Weeks", "Setmanes")
    val seguirLeyendo get() = t("Seguir leyendo", "Continue reading", "Continua llegint")
    fun nadaCoincide(texto: String) = t(
        "Aquí no hay nada con «$texto».",
        "Nothing here matches “$texto”.",
        "Aquí no hi ha res amb «$texto».",
    )
    val bibliotecaNoCarga get() = t(
        "No se pudo cargar. Comprueba la conexión y prueba otra vez.",
        "Couldn't load it. Check your connection and try again.",
        "No s'ha pogut carregar. Comprova la connexió i torna-ho a provar.",
    )
    val noSeDescargo get() = t(
        "No se pudo descargar. Prueba otra vez.",
        "Couldn't download. Try again.",
        "No s'ha pogut baixar. Torna-ho a provar.",
    )
    val sinVisorPdf get() = t(
        "No hay ningún visor de PDF en este dispositivo.",
        "There's no PDF viewer on this device.",
        "No hi ha cap visor de PDF en aquest dispositiu.",
    )
    val eliminarDescarga get() = t("¿Eliminar esta descarga?", "Delete this download?", "Vols eliminar aquesta baixada?")
    val bibliotecaSinRed get() = t(
        "No se pudo cargar el catálogo. Revisa el servidor y prueba otra vez.",
        "The catalog couldn't be loaded. Check the server and try again.",
        "No s'ha pogut carregar el catàleg. Revisa el servidor i torna-ho a provar.",
    )
    val desarrollaTuVersion get() = t(
        "Desarrolla tu propia versión: esta sección queda libre a propósito. Haz un fork y dale tu forma.",
        "Build your own version: this section is left open on purpose. Fork the app and shape it.",
        "Desenvolupa la teva pròpia versió: aquesta secció queda lliure a propòsit. Fes un fork i dona-li la teva forma.",
    )
    val pruebasDeLaApi get() = t("Pruebas de la API", "API tests", "Proves de l'API")
    val olvidar get() = t("Olvidar", "Dismiss", "Descarta")
    val reintentar get() = t("Reintentar", "Try again", "Torna-ho a provar")
    val citaNoCargada get() = t(
        "No se pudo cargar. Comprueba la conexión o el servidor.",
        "Couldn't load it. Check your connection or the server.",
        "No s'ha pogut carregar. Comprova la connexió o el servidor.",
    )
    val cerrar get() = t("Cerrar", "Close", "Tanca")

    // Texto diario
    val textoDiario get() = t("Texto Diario", "Daily Text", "Text Diari")
    val hoy get() = t("Hoy", "Today", "Avui")
    val diaAnterior get() = t("Día anterior", "Previous day", "Dia anterior")
    val diaSiguiente get() = t("Día siguiente", "Next day", "Dia següent")
    val textosCitados get() = t("TEXTOS CITADOS", "SCRIPTURES CITED", "TEXTOS CITATS")
    /** Prefijo de la cita del tema: «Basado en 1 Cor. 6:18». */
    val basadoEn get() = t("Basado en ", "Based on ", "Basat en ")
    val textosYFuentes get() = t("Textos citados y fuentes", "Cited scriptures and sources", "Textos citats i fonts")
    val extractoDe get() = t("EXTRACTO DE", "EXCERPT FROM", "EXTRACTE DE")
    val verArticulo get() = t("Ver el artículo", "View the article", "Mostra l'article")
    val abriendo get() = t("Abriendo…", "Opening…", "S'està obrint…")
    val noCargaDia get() = t(
        "No se pudo cargar el texto de este día",
        "Couldn't load this day's text",
        "No s'ha pogut carregar el text d'aquest dia",
    )
    fun descargando(anio: Int) = t(
        "Descargando «Examinemos las Escrituras todos los días $anio»…",
        "Downloading “Examining the Scriptures Daily—$anio”…",
        "S'està baixant «Examina les Escriptures cada dia $anio»…",
    )
    fun guardarLibro(anio: Int) = t("Guardar el libro de $anio", "Save the $anio book", "Desa el llibre de $anio")
    val paraLeerSinConexion get() = t(
        "Para leer el texto diario sin conexión",
        "To read the daily text offline",
        "Per llegir el text diari sense connexió",
    )
    val respuestaInesperada get() = t(
        "Respuesta inesperada del servidor",
        "Unexpected server response",
        "Resposta inesperada del servidor",
    )
    fun noConecta(base: String, motivo: String?) =
        t("No se pudo conectar con $base", "Couldn't reach $base", "No s'ha pogut connectar amb $base") +
            (motivo?.takeIf { it.isNotBlank() }?.let { "\n$it" }.orEmpty())
    val servidorLimitando get() = t(
        "El servidor está limitando las peticiones (429). Espera un momento.",
        "The server is rate-limiting requests (429). Wait a moment.",
        "El servidor està limitant les peticions (429). Espera un moment.",
    )
    fun errorN(codigo: Int, detalle: String) =
        "Error $codigo" + (if (detalle.isNotBlank()) ": $detalle" else "")
    fun respuestaInesperada(motivo: String?) =
        t("Respuesta inesperada", "Unexpected response", "Resposta inesperada") + (motivo?.let { ": $it" }.orEmpty())
    fun noSeGuardoLibro(motivo: String?) = t(
        "No se pudo guardar el libro: $motivo",
        "Couldn't save the book: $motivo",
        "No s'ha pogut desar el llibre: $motivo",
    )
    val sinVersiculos get() = t("sin versículos", "no verses", "sense versicles")
    val libroIncompleto get() =
        t("el libro llegó incompleto", "the book arrived incomplete", "el llibre ha arribat incomplet")
    val noSeEscribio get() =
        t("no se pudo escribir el archivo", "the file couldn't be written", "no s'ha pogut escriure el fitxer")

    fun volverAlDiario(fecha: LocalDate, esHoy: Boolean): String = when {
        en && esHoy -> "Back to today's text"
        en -> "Back to the text for " + fecha.format(DateTimeFormatter.ofPattern("MMMM d", Locale.ENGLISH))
        ca && esHoy -> "Torna al text diari d'avui"
        // El mes catalán ya trae la preposición («de desembre», «d'octubre»).
        ca -> "Torna al text diari del " + fecha.format(DateTimeFormatter.ofPattern("d MMMM", LOCALE_CA))
        esHoy -> "Volver al texto diario de hoy"
        else -> "Volver al texto diario del " +
            fecha.format(DateTimeFormatter.ofPattern("d 'de' MMMM", Locale.forLanguageTag("es-ES")))
    }

    fun volverA(cita: String) = t("Volver a $cita", "Back to $cita", "Torna a $cita")

    fun fechaLarga(fecha: LocalDate): String {
        val texto = when {
            en -> fecha.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH))
            ca -> fecha.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", LOCALE_CA))
            else -> fecha.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale.forLanguageTag("es-ES")))
        }
        return texto.replaceFirstChar { it.uppercase() }
    }

    /** El nombre de un día de la semana: «Martes». */
    fun dia(dia: DayOfWeek): String = dia.getDisplayName(
        TextStyle.FULL,
        if (en) Locale.ENGLISH else if (ca) LOCALE_CA else Locale.forLanguageTag("es-ES"),
    ).replaceFirstChar { it.uppercase() }

    /**
     * Los días de reunión de una semana: «Martes 5 y domingo 10 de enero», o con los dos meses
     * si cae entre uno y otro. Con uno solo elegido, ese; sin ninguno, null. En [corta], para
     * una pantalla estrecha, los dos van abreviados: «Mar 5 y dom 10 ene».
     */
    fun diasDeReunion(fechas: List<LocalDate>, corta: Boolean = false): String? {
        val (primera, segunda) = fechas.distinct().sorted().let { (it.firstOrNull() ?: return null) to it.getOrNull(1) }
        if (segunda == null) return fechaLarga(primera)
        if (en) {
            val formato = DateTimeFormatter.ofPattern(if (corta) "EEE, MMM d" else "EEEE, MMMM d", Locale.ENGLISH)
            return "${primera.format(formato)} and ${segunda.format(formato)}"
        }
        val local = if (ca) LOCALE_CA else Locale.forLanguageTag("es-ES")
        val dia = if (corta) "EEE d" else "EEEE d"
        val mes = if (corta) " MMM" else if (ca) " MMMM" else " 'de' MMMM"
        val conMes = DateTimeFormatter.ofPattern(dia + mes, local)
        val inicio = if (primera.month == segunda.month) DateTimeFormatter.ofPattern(dia, local) else conMes
        return "${primera.format(inicio)} ${if (ca) "i" else "y"} ${segunda.format(conMes)}".replaceFirstChar { it.uppercase() }
    }

    // Biblia
    fun libroN(n: Int) = t("Libro $n", "Book $n", "Llibre $n")
    fun capituloN(n: Int) = t("Capítulo $n", "Chapter $n", "Capítol $n")
    fun nCapitulos(n: Int) =
        if (n == 1) t("1 capítulo", "1 chapter", "1 capítol")
        else t("$n capítulos", "$n chapters", "$n capítols")
    val leerLibro get() = t("Leer el libro", "Read the book", "Llegeix el llibre")
    val verLibros get() = t("Ver todos los libros", "See all the books", "Mostra tots els llibres")
    val verCapitulos get() = t("Ver los capítulos", "See the chapters", "Mostra els capítols")
    val capAnterior get() = t("Capítulo anterior", "Previous chapter", "Capítol anterior")
    val capSiguiente get() = t("Capítulo siguiente", "Next chapter", "Capítol següent")
    val copiado get() = t("Copiado", "Copied", "Copiat")
    val copiar get() = t("Copiar", "Copy", "Copia")
    val compartir get() = t("Compartir", "Share", "Comparteix")
    val guardarFavoritos get() = t("Guardar en favoritos", "Save to favorites", "Desa als preferits")
    val quitarFavoritos get() = t("Quitar de favoritos", "Remove from favorites", "Treu dels preferits")
    val notas get() = t("Notas", "Notes", "Notes")
    val cerrarSeleccion get() = t("Cerrar la selección", "Clear the selection", "Tanca la selecció")
    fun nVersiculos(n: Int) =
        if (n == 1) t("1 versículo", "1 verse", "1 versicle")
        else t("$n versículos", "$n verses", "$n versicles")
    val introEsquema get() = t("Introducción y esquema", "Introduction and outline", "Introducció i esquema")
    val anterior get() = t("‹  Anterior", "‹  Previous", "‹  Anterior")
    val siguiente get() = t("Siguiente  ›", "Next  ›", "Següent  ›")
    val noCarga get() = t("No se pudo cargar", "Couldn't load", "No s'ha pogut carregar")
    val todosLibros get() = t("Todos los libros", "All the books", "Tots els llibres")
    val librosBiblia get() = t("Libros de la Biblia", "Books of the Bible", "Llibres de la Bíblia")
    val idiomaBiblia get() = t("Idioma de la Biblia", "Bible language", "Idioma de la Bíblia")
    val idiomaBibliaExplica get() = t(
        "La Biblia se lee en este idioma. Descárgala entera para leerla sin conexión.",
        "The Bible is read in this language. Download it whole to read it offline.",
        "La Bíblia es llegeix en aquest idioma. Baixa-la sencera per llegir-la sense connexió.",
    )
    val porDefectoSufijo get() = t(" · por defecto", " · default", " · per defecte")
    fun bibliaEn(nombre: String) = t("Biblia ($nombre)", "Bible ($nombre)", "Bíblia ($nombre)")
    val descargar get() = t("Descargar", "Download", "Baixa")
    fun descargandoBiblia(hechos: Int, total: Int) = t(
        "Descargando… $hechos de $total libros",
        "Downloading… $hechos of $total books",
        "S'està baixant… $hechos de $total llibres",
    )
    fun noSeDescargaron(n: Int) = t(
        "No se pudieron descargar $n libros. Prueba otra vez.",
        "$n books could not be downloaded. Try again.",
        "No s'han pogut baixar $n llibres. Torna-ho a provar.",
    )
    val descargaTerminada get() = t("Biblia entera descargada.", "Whole Bible downloaded.", "Bíblia sencera baixada.")
    val cancelar get() = t("Cancelar", "Cancel", "Cancel·la")
    val libros get() = t("Libros", "Books", "Llibres")
    val anotaciones get() = t("Anotaciones", "Annotations", "Anotacions")
    val grupoLey get() = t("Ley", "Law", "Llei")
    val grupoHistoricos get() = t("Históricos", "Historical", "Històrics")
    val grupoPoeticos get() = t("Poéticos", "Poetic", "Poètics")
    val grupoProfeticos get() = t("Proféticos", "Prophetic", "Profètics")
    val grupoEvangelios get() = t("Evangelios", "Gospels", "Evangelis")
    val grupoHechos get() = t("Hechos", "Acts", "Fets")
    val grupoCartas get() = t("Cartas", "Letters", "Cartes")
    val grupoRevelacion get() = t("Apocalipsis", "Revelation", "Apocalipsi")
    val hebreas get() = t("Escrituras Hebreoarameas", "Hebrew-Aramaic Scriptures", "Escriptures Hebreoaramees")
    val griegas get() = t("Escrituras Griegas Cristianas", "Christian Greek Scriptures", "Escriptures Gregues Cristianes")
    fun escritoPor(quien: String) = t("Escrito por $quien", "Written by $quien", "Escrit per $quien")
    val ficha get() = t("Ficha", "Overview", "Fitxa")

    /** Las fechas de la ficha, sin siglas: «c. 41 e. c.» → «Hacia el año 41 de nuestra era». */
    fun era(valor: String, abarca: Boolean = false) = EraDeLibro.enPalabras(valor, simbolo, abarca)
    val ajustesLectura get() = t("Ajustes de lectura", "Reading settings", "Ajustos de lectura")
    val tamanoLetra get() = t("Tamaño de la letra", "Text size", "Mida de la lletra")
    val letraMasPequena get() = t("Letra más pequeña", "Smaller text", "Lletra més petita")
    val letraMasGrande get() = t("Letra más grande", "Larger text", "Lletra més gran")
    val letraExplica get() = t(
        "Vale para todo lo que se lee: el texto diario, la Biblia, la Biblioteca y las reuniones.",
        "Applies to everything you read: the daily text, the Bible, the Library and the meetings.",
        "Val per a tot el que es llegeix: el text diari, la Bíblia, la Biblioteca i les reunions.",
    )
    val letraMuestra get() = t("Así se verá el texto al leer.", "This is how the text will look.", "Així es veurà el text en llegir.")
    val lectura get() = t("Lectura", "Reading", "Lectura")
    val tema get() = t("Tema", "Theme", "Tema")
    fun tema(t: Tema) = when (t) {
        Tema.CLARO -> t("Claro", "Light", "Clar")
        Tema.OSCURO -> t("Oscuro", "Dark", "Fosc")
        Tema.SISTEMA -> t("Como el dispositivo", "Same as the device", "Com el dispositiu")
    }
    // Lo que dice el lector de pantalla de una sección que se pliega.
    val desplegado get() = t("Desplegado", "Expanded", "Desplegat")
    val plegado get() = t("Plegado", "Collapsed", "Plegat")
    val escritor get() = t("Escritor", "Writer", "Escriptor")
    val dondeEscribio get() = t("Dónde se escribió", "Where written", "On es va escriure")
    val seCompleto get() = t("Se completó", "Completed", "Es va completar")
    val tiempoAbarca get() = t("Tiempo que abarca", "Time covered", "Temps que abasta")
    fun sobre(nombre: String) = t("Sobre $nombre", "About $nombre", "Sobre $nombre")
    val datosInteresantes get() = t("Datos interesantes", "Interesting facts", "Dades interessants")
    val infoJw get() = t(
        "Información y vídeo en jw.org  →",
        "Info and video on jw.org  →",
        "Informació i vídeo a jw.org  →",
    )
    val introduccion get() = t("Introducción", "Introduction", "Introducció")
    val versiculo get() = t("Versículo", "Verse", "Versicle")
    fun versiculoN(n: Int) = t("Versículo $n", "Verse $n", "Versicle $n")
    val cerrarNotas get() = t("Cerrar notas", "Close the notes", "Tanca les notes")
    val sinNotas get() = t(
        "Este versículo no tiene notas ni referencias.",
        "This verse has no notes or references.",
        "Aquest versicle no té notes ni referències.",
    )
    val notasEstudio get() = t("Notas de estudio", "Study notes", "Notes d'estudi")
    val notasPie get() = t("Notas al pie", "Footnotes", "Notes a peu de pàgina")
    val referencias get() = t("Referencias", "References", "Referències")
    val multimedia get() = t("Multimedia", "Media", "Multimèdia")
    val esquema get() = t("Esquema", "Outline", "Esquema")
    val video get() = t("VÍDEO", "VIDEO", "VÍDEO")

    // Perfil
    val idiomaDeLaApp get() = t("Idioma de la aplicación", "App language", "Idioma de l'aplicació")
    val idiomaExplica get() = t(
        "Toda la aplicación se muestra en este idioma.",
        "The whole app is shown in this language.",
        "Tota l'aplicació es mostra en aquest idioma.",
    )
    val ajustes get() = t("Ajustes", "Settings", "Ajustos")
    val descargas get() = t("Descargas", "Downloads", "Baixades")
    fun textoDiarioNombre(anio: Int) = t("Texto Diario $anio", "Daily Text $anio", "Text Diari $anio")
    val eliminar get() = t("Eliminar", "Delete", "Elimina")
    val servidorPersonalizado get() = t("Servidor personalizado", "Custom server", "Servidor personalitzat")
    val servidorIntegrado get() = t("Integrado (sin servidor)", "Built-in (no server)", "Integrat (sense servidor)")
    val soloConServidor get() = t(
        "Solo disponible con un servidor personalizado",
        "Only available with a custom server",
        "Només disponible amb un servidor personalitzat",
    )
    fun sinDatosBiblia(simbolo: String) = t(
        "No se encontraron los datos de la Biblia en jw.org ($simbolo)",
        "Couldn't find the Bible data on jw.org ($simbolo)",
        "No s'han trobat les dades de la Bíblia a jw.org ($simbolo)",
    )
    fun sinLibroDelAnio(anio: Int) = t(
        "El libro del texto diario de $anio aún no está disponible",
        "The $anio daily text book isn't available yet",
        "El llibre del text diari de $anio encara no està disponible",
    )
    fun libroDelAnioNoCuadra(anio: Int, dias: Int) = t(
        "No se pudo leer el libro del texto diario de $anio ($dias días encontrados)",
        "The $anio daily text book couldn't be read ($dias days found)",
        "No s'ha pogut llegir el llibre del text diari de $anio ($dias dies trobats)",
    )
    fun libreDispositivo(libre: String) =
        t("Libre en el dispositivo: $libre", "Free on this device: $libre", "Lliure al dispositiu: $libre")
    val dondeGuardar get() = t("Dónde se guardan las descargas", "Where downloads are stored", "On es desen les baixades")
    val almacenInterno get() = t("Almacenamiento interno", "Internal storage", "Emmagatzematge intern")
    fun almacenAdicional(libre: String) = t(
        "Almacenamiento adicional ($libre libre)",
        "Additional storage ($libre free)",
        "Emmagatzematge addicional ($libre lliure)",
    )
    fun noSeMovieron(motivo: String?) = t(
        "No se pudieron mover las descargas: $motivo",
        "Couldn't move the downloads: $motivo",
        "No s'han pogut moure les baixades: $motivo",
    )
    val servidor get() = t("Servidor", "Server", "Servidor")
    val servidorExplica get() = t(
        "El modo integrado saca el contenido directamente de jw.org. Si tienes un servidor jw-api propio, elígelo aquí.",
        "Built-in mode reads the content straight from jw.org. If you run your own jw-api server, choose it here.",
        "El mode integrat obté el contingut directament de jw.org. Si tens un servidor jw-api propi, tria'l aquí.",
    )
    val guardar get() = t("Guardar", "Save", "Desa")
    val eliminarComentario get() = t("Eliminar comentario", "Delete comment", "Elimina el comentari")
    val comentarioEliminado get() = t("Comentario eliminado", "Comment deleted", "Comentari eliminat")
    val deshacer get() = t("Deshacer", "Undo", "Desfés")
    val textosYReferencias get() = t("Textos y referencias", "Scriptures and references", "Textos i referències")
    val lecturaDeLaSemana get() = t("Lectura de la semana", "Weekly Bible reading", "Lectura de la setmana")
    val textosBiblicos get() = t("Textos bíblicos", "Scriptures", "Textos bíblics")
    val abrirEnLaBiblia get() = t("Abrir en la Biblia", "Open in the Bible", "Obre a la Bíblia")
    val textoNoCargado get() = t(
        "No se ha podido traer este texto.",
        "This scripture couldn't be loaded.",
        "No s'ha pogut carregar aquest text.",
    )
    // El estudio del libro: «cap. 23» escrito entero.
    val capituloEntero get() = t("capítulo", "chapter", "capítol")
    val capitulosEntero get() = t("capítulos", "chapters", "capítols")
    // Los vídeos
    val reproducir get() = t("Reproducir", "Play", "Reprodueix")
    val pausar get() = t("Pausar", "Pause", "Posa en pausa")
    val atrasar10 get() = t("Atrasar 10 segundos", "Back 10 seconds", "Enrere 10 segons")
    val adelantar10 get() = t("Adelantar 10 segundos", "Forward 10 seconds", "Endavant 10 segons")
    val pantallaCompleta get() = t("Pantalla completa", "Full screen", "Pantalla completa")
    val salirPantallaCompleta get() = t("Salir de pantalla completa", "Exit full screen", "Surt de pantalla completa")
    fun faltaParaElVideo(pieza: String) = t(
        "Para ver vídeos aquí, a este equipo le falta $pieza.",
        "To play videos here, this computer needs $pieza.",
        "Per veure vídeos aquí, a aquest equip li falta $pieza.",
    )
    val abrirEnNavegador get() = t("Abrir en el navegador", "Open in browser", "Obre al navegador")
    val videoNoCargado get() = t(
        "No se ha podido cargar el vídeo. Comprueba la conexión.",
        "The video couldn't be loaded. Check your connection.",
        "No s'ha pogut carregar el vídeo. Comprova la connexió.",
    )

    val anadirComentario get() = t("Añadir comentario", "Add a comment", "Afegeix un comentari")
    val comentarioPista get() = t(
        "Escribe tu comentario de preparación",
        "Write your preparation note",
        "Escriu el teu comentari de preparació",
    )
    val libroNoGuardado get() = t(
        "Guárdalo para leer el texto diario sin conexión.",
        "Save it to read the daily text offline.",
        "Desa'l per llegir el text diari sense connexió.",
    )

    // Estudio
    val estudio get() = t("Estudio", "Study", "Estudi")

    /** El contador de la cabecera de una sección plegable: «5 entradas». */
    fun entradasN(n: Int) = t(
        if (n == 1) "1 entrada" else "$n entradas",
        if (n == 1) "1 entry" else "$n entries",
        if (n == 1) "1 entrada" else "$n entrades",
    )

    /** El de un apartado del artículo de La Atalaya: «6 preguntas». */
    fun preguntasN(n: Int) = t(
        if (n == 1) "1 pregunta" else "$n preguntas",
        if (n == 1) "1 question" else "$n questions",
        if (n == 1) "1 pregunta" else "$n preguntes",
    )

    // Actualizaciones
    val actualizaciones get() = t("Actualizaciones", "Updates", "Actualitzacions")
    val actualizacionesExplica get() = t(
        "La app comprueba en GitHub si hay una versión nueva al abrir Ajustes.",
        "The app checks GitHub for a new version when you open Settings.",
        "L'aplicació comprova a GitHub si hi ha una versió nova en obrir Ajustos.",
    )
    val buscarActualizacion get() = t("Buscar actualización", "Check for updates", "Cerca actualització")
    val comprobando get() = t("Comprobando…", "Checking…", "S'està comprovant…")
    val estasAlDia get() = t("Estás en la última versión.", "You are on the latest version.", "Ja tens l'última versió.")
    fun hayVersionNueva(version: String) = t(
        "Hay una versión nueva: v$version",
        "A new version is available: v$version",
        "Hi ha una versió nova: v$version",
    )
    val descargarEInstalar get() = t("Descargar e instalar", "Download and install", "Baixa i instal·la")
    val descargandoApk get() = t("Descargando…", "Downloading…", "S'està baixant…")
    fun actualizacionDisponible(version: String) = t(
        "Actualización disponible · $version",
        "Update available · $version",
        "Actualització disponible · $version",
    )

    private val LOCALE_CA: Locale = Locale.forLanguageTag("ca-ES")
}
