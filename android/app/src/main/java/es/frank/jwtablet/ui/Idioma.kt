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
    val pruebas get() = if (en) "Tests" else "Pruebas"
    val reuniones get() = if (en) "Meetings" else "Reuniones"
    val pendienteDesarrollo get() = if (en) "Under development" else "Pendiente de desarrollo"
    val pruebasDeLaApi get() = if (en) "API tests" else "Pruebas de la API"
    val perfil get() = if (en) "Profile" else "Perfil"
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
    val extracto get() = if (en) "Excerpt" else "Extracto"
    val verArticulo get() = if (en) "See the article" else "Ver el artículo"
    val abriendo get() = if (en) "Opening…" else "Abriendo…"
    val abrirEnBiblia get() = if (en) "Open in the Bible" else "Abrir en la Biblia"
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
        "The Bible is read in this language. Chapters download as you open them and show up under Downloads."
    } else {
        "La Biblia se lee en este idioma. Los capítulos se descargan al abrirlos y aparecen en Descargas."
    }
    val porDefectoSufijo get() = if (en) " · default" else " · por defecto"
    fun bibliaEn(nombre: String) = if (en) "Bible ($nombre)" else "Biblia ($nombre)"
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
    val libroDelAnio get() = if (en) "Yearly book" else "Libro del año"
    val ajustes get() = if (en) "Settings" else "Ajustes"
    val descargas get() = if (en) "Downloads" else "Descargas"
    fun textoDiarioNombre(anio: Int) = if (en) "Daily Text $anio" else "Texto Diario $anio"
    val eliminar get() = if (en) "Delete" else "Eliminar"
    val servidorPorDefecto get() = if (en) "Default server" else "Servidor por defecto"
    val servidorPersonalizado get() = if (en) "Custom server" else "Servidor personalizado"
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
        if (en) "The jw-api server the app reads its content from."
        else "El servidor jw-api del que la aplicación saca el contenido."
    val guardar get() = if (en) "Save" else "Guardar"
    fun libroGuardado(anio: Int) =
        if (en) "The $anio book is saved: the daily text can be read offline."
        else "Libro de $anio guardado: el texto diario se lee sin conexión."
    val quitar get() = if (en) "Remove" else "Quitar"
    fun libroNoGuardado(anio: Int) =
        if (en) "The $anio book isn't saved on the tablet. It can be downloaded from Home."
        else "El libro de $anio no está guardado en la tablet. Se descarga desde Inicio."

    // Estudio
    val estudio get() = if (en) "Study" else "Estudio"
    val semana get() = if (en) "Week" else "Semana"
    val plan get() = if (en) "Plan" else "Plan"
    val temas get() = if (en) "Topics" else "Temas"
    val constancia get() = if (en) "Progress" else "Constancia"
    val investigacion get() = if (en) "Research" else "Investigación"
    val discurso get() = if (en) "Talk" else "Discurso"
    val noticias get() = if (en) "News" else "Noticias"
    private val idioma: Locale get() = if (en) Locale.ENGLISH else Locale.forLanguageTag("es-ES")
    fun diaSemana(dia: Int): String = DayOfWeek.of(dia).getDisplayName(TextStyle.FULL, idioma)
    /** «sábado» → «sábados»; de lunes a viernes no cambia en español. */
    fun diasSemana(dia: Int) = diaSemana(dia) + if (en || dia > 5) "s" else ""
    fun fechaSinAnio(fecha: LocalDate): String =
        fecha.format(DateTimeFormatter.ofPattern(if (en) "MMMM d" else "d 'de' MMMM", idioma))
    fun fechaCorta(fecha: LocalDate): String =
        fecha.format(DateTimeFormatter.ofPattern(if (en) "MMM d" else "d MMM", idioma)).removeSuffix(".")
    fun miEstudioDel(fecha: LocalDate) = diaSemana(fecha.dayOfWeek.value).let {
        if (en) "My study for $it, ${fechaSinAnio(fecha)}" else "Mi estudio del $it ${fechaSinAnio(fecha)}"
    }
    val miDiaDeEstudio get() = if (en) "My study day" else "Mi día de estudio"
    fun empezarEstudio(conNotas: Boolean) = when {
        en -> if (conNotas) "Keep studying" else "Start studying"
        conNotas -> "Seguir estudiando"
        else -> "Empezar a estudiar"
    }
    val verEstudio get() = if (en) "See the study" else "Ver estudio"
    val pasoElegir get() = if (en) "Choose" else "Elegir"
    val pasoElegirSub get() = if (en) "One single topic for the week" else "Un solo tema para la semana"
    val pasoPreparar get() = if (en) "Prepare" else "Preparar"
    val pasoPrepararSub get() = if (en) "The source and a question to answer" else "La fuente y una pregunta que responder"
    val pasoEstudiar get() = if (en) "Study" else "Estudiar"
    val pasoEstudiarSub get() = if (en) "Read and take notes in my own words" else "Leer y anotar con mis palabras"
    val pasoAplicar get() = if (en) "Apply" else "Aplicar"
    val pasoAplicarSub get() = if (en) "Decide what I will do with this" else "Decidir qué voy a hacer con esto"
    val hecho get() = if (en) "Done" else "Hecho"
    fun hoyNoPuedo(dia: Int) = if (en) "I can't: move to ${diaSemana(dia)}" else "No puedo: pasar al ${diaSemana(dia)}"
    fun volverAlDia(dia: Int) = if (en) "Back to ${diaSemana(dia)}" else "Volver al ${diaSemana(dia)}"
    val moverExplica get() =
        if (en) "Moving it within the week still counts." else "Si cambias de día dentro de la semana, sigue contando."
    val cambiarTema get() = if (en) "Change topic" else "Cambiar de tema"
    val semanaSinOrganizar get() = if (en) "No topic chosen yet" else "Sin organizar todavía"
    val elegirTema get() = if (en) "Choose a topic" else "Elegir tema"
    fun proximos(dia: Int) = if (en) "Next ${diasSemana(dia)}" else "Próximos ${diasSemana(dia)}"
    val sinOrganizar get() = if (en) "No topic yet" else "Sin organizar"
    val tambienEstaSemana get() = if (en) "Also this week" else "También esta semana"
    /** Tareas de la semana y su duración. Se marcan por posición: añadir solo al final. */
    val tareasSemana get() = if (en) listOf(
        "Daily text" to "5 min a day",
        "Prepare for the midweek meeting" to "1 hour",
        "The Watchtower, part 1" to "15 to 20 min",
        "The Watchtower, part 2" to "15 to 20 min",
        "A JW video and article" to "15 min",
    ) else listOf(
        "Texto diario" to "5 min al día",
        "Preparar la reunión entre semana" to "1 hora",
        "La Atalaya, parte 1" to "15 a 20 min",
        "La Atalaya, parte 2" to "15 a 20 min",
        "Un vídeo y un artículo de JW" to "15 min",
    )
    fun temaParaEl(fecha: LocalDate) = diaSemana(fecha.dayOfWeek.value).let {
        if (en) "Topic for $it, ${fechaSinAnio(fecha)}" else "Tema para el $it ${fechaSinAnio(fecha)}"
    }
    val guardarIdea get() = if (en) "Save an idea" else "Guardar una idea"
    val eligeIdea get() = if (en) "Choose one of your ideas" else "Elige una de tus ideas"
    val oEscribeNuevo get() = if (en) "Or write a new one" else "O escribe uno nuevo"
    val tema get() = if (en) "Topic" else "Tema"
    val temaPista get() = if (en) "What I want to study" else "Qué quiero estudiar"
    val enlace get() = if (en) "Link (optional)" else "Enlace (opcional)"
    val enlacePista get() = if (en) "Paste the jw.org or wol.jw.org link" else "Pega el enlace de jw.org o wol.jw.org"
    val enlaceNoValido get() = if (en) "This doesn't look like a web link." else "Esto no parece un enlace web."
    val cancelar get() = if (en) "Cancel" else "Cancelar"
    val ponerTema get() = if (en) "Use this topic" else "Poner este tema"
    val volver get() = if (en) "Back" else "Volver"
    fun abrirEn(sitio: String?) = when {
        en -> "Open " + (sitio ?: "the source")
        else -> "Abrir " + (sitio?.let { "en $it" } ?: "la fuente")
    }
    val preguntasPorInvestigar get() = if (en) "Questions to research" else "Preguntas por investigar"
    val preguntaPista get() = if (en) "Something I didn't quite understand" else "Algo que no me quedó claro"
    val resuelta get() = if (en) "Answered" else "Resuelta"
    val abierta get() = if (en) "Open" else "Abierta"
    val anadir get() = if (en) "Add" else "Añadir"
    val misNotas get() = if (en) "My notes" else "Mis notas"
    val notasPista get() = if (en) "Key ideas, in my own words" else "Ideas clave, con mis palabras"
    val queVoyAHacer get() = if (en) "What will I do with this?" else "¿Qué voy a hacer con esto?"
    val aplicarPista get() =
        if (en) "Something specific I can do this week" else "Algo concreto que pueda hacer esta semana"
    val textosBiblicos get() = if (en) "Bible texts" else "Textos bíblicos"
    val textoPista get() = if (en) "John 13:34" else "Juan 13:34"
    val terminarEstudio get() = if (en) "Finish the study" else "Terminar estudio"
    val reabrirEstudio get() = if (en) "Reopen this study" else "Volver a abrir este estudio"
    val eliminarEstudio get() = if (en) "Delete this study" else "Eliminar este estudio"
    val eliminarEstudioAviso get() =
        if (en) "Its notes and questions will be deleted too. This can't be undone."
        else "También se borrarán sus notas y preguntas. No se puede deshacer."
    fun temaCadaSemana(dia: Int) =
        if (en) "One topic for each ${diaSemana(dia)}" else "Un tema para cada ${diaSemana(dia)}"
    val ideasGuardadas get() = if (en) "Saved ideas" else "Ideas guardadas"
    val ideasExplica get() =
        if (en) "Topics waiting for a date. Tap one to put it in the first free week."
        else "Temas a la espera de fecha. Pulsa uno para ponerlo en la primera semana libre."
    val sinIdeas get() = if (en) "No saved ideas yet." else "Aún no hay ideas guardadas."
    val ideaSinFecha get() = if (en) "Idea without a date" else "Idea sin fecha"
    val todosLosEstudios get() = if (en) "All my studies" else "Todos los estudios"
    val buscarEstudios get() = if (en) "Search topics, notes and texts" else "Buscar en temas, notas y textos"
    val todos get() = if (en) "All" else "Todos"
    val conPreguntasAbiertas get() = if (en) "With open questions" else "Con preguntas abiertas"
    fun nPreguntasAbiertas(n: Int) = when {
        en -> if (n == 1) "1 open question" else "$n open questions"
        n == 1 -> "1 pregunta abierta"
        else -> "$n preguntas abiertas"
    }
    val estadoTerminado get() = if (en) "Finished" else "Terminado"
    val estadoEnCurso get() = if (en) "In progress" else "En curso"
    val estadoPorEmpezar get() = if (en) "Not started" else "Por empezar"
    val ningunEstudio get() =
        if (en) "No study matches. Try another word or remove the filter."
        else "Ningún estudio coincide. Prueba con otra palabra o quita el filtro."
    val aunSinEstudios get() =
        if (en) "Your studies will appear here once you add a topic."
        else "Aquí aparecerán tus estudios cuando añadas un tema."
    fun semanasDeEstudio(n: Int) = when {
        en -> if (n == 1) "1 week of study" else "$n weeks of study"
        n == 1 -> "1 semana de estudio"
        else -> "$n semanas de estudio"
    }
    val constanciaExplica get() =
        if (en) "A missed week is a pause and doesn't erase your progress. The count only starts over after three weeks in a row without studying."
        else "Una semana perdida queda en pausa y no borra lo avanzado. La cuenta solo vuelve a empezar tras tres semanas seguidas sin estudiar."
    val semanaEstudiada get() = if (en) "Studied" else "Estudiado"
    val semanaActual get() = if (en) "This week" else "Esta semana"
    val semanaEnPausa get() = if (en) "Paused" else "En pausa"
    val loQueMePropuse get() = if (en) "What I set out to do" else "Lo que me propuse"
    val nadaPropuesto get() =
        if (en) "What you decide to do at the end of each study will appear here."
        else "Aquí aparecerá lo que decidas hacer al final de cada estudio."
    fun delEstudio(tema: String) = if (en) "From: $tema" else "De: $tema"
    val temasPorTipo get() = if (en) "Topics by type, ideas included" else "Temas por tipo, incluidas las ideas"
    val estudiosNoGuardados get() =
        if (en) "The latest changes couldn't be saved. Check the free space on the device."
        else "No se han podido guardar los últimos cambios. Mira si queda espacio en el dispositivo."

    // Avisos del estudio
    val notificaciones get() = if (en) "Notifications" else "Notificaciones"
    val ajusteElegir get() = if (en) "Choose the topic" else "Elegir el tema"
    val ajusteElegirExplica get() =
        if (en) "The day before, only if the week has no topic yet." else "La víspera, solo si la semana aún no tiene tema."
    val ajusteDia get() = if (en) "Study day" else "Día de estudio"
    fun ajusteDiaExplica(dia: Int) =
        if (en) "On ${diaSemana(dia)}, or on the day you move it to." else "El ${diaSemana(dia)}, o el día al que lo pases."
    val ajustePendiente get() = if (en) "Unfinished study" else "Estudio pendiente"
    val ajustePendienteExplica get() =
        if (en) "The day after, if you haven't finished it and the week isn't over."
        else "Al día siguiente, si no lo has terminado y aún queda semana."
    fun aLas(hora: String) = if (en) "At $hora · Change" else "Hora: $hora · Cambiar"
    val horaDelAviso get() = if (en) "Reminder time" else "Hora del aviso"
    val avisosBloqueados get() =
        if (en) "Android is blocking this app's notifications, so reminders won't appear."
        else "Android tiene bloqueadas las notificaciones de esta app, así que los avisos no saldrán."
    val abrirPermisos get() = if (en) "Allow notifications" else "Permitir notificaciones"
    val canalAvisos get() = if (en) "Study reminders" else "Avisos del estudio"
    val avisoElegirTitulo get() = if (en) "Tomorrow is your study day" else "Mañana toca estudio personal"
    val avisoElegirTexto get() = if (en) "Choose the topic so you're ready." else "Elige el tema para llegar con todo preparado."
    val avisoDiaTitulo get() = if (en) "Today is your study day" else "Hoy toca estudio personal"
    val avisoPendienteTitulo get() = if (en) "You can still study this week" else "Aún estás a tiempo de estudiar esta semana"
    val avisoSinTema get() = if (en) "You haven't chosen a topic yet." else "Todavía no has elegido el tema."

    // Perfil de quien estudia
    val nombre get() = if (en) "Name" else "Nombre"
    val elegirFoto get() = if (en) "Choose a photo" else "Elegir foto"
    val cambiarFoto get() = if (en) "Change photo" else "Cambiar foto"
    val quitarFoto get() = if (en) "Remove photo" else "Quitar foto"
    val fotoNoValida get() = if (en) "That image couldn't be opened." else "No se ha podido abrir esa imagen."
}
