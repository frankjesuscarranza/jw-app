package es.frank.jwtablet.plataforma

import kotlinx.coroutines.flow.StateFlow
import java.io.File

/** Rutas de almacenamiento y espacio en disco desacopladas del sistema operativo. */
interface RutasPlataforma {
    /** Datos persistentes de usuario (p. ej. ~/.local/share/jw-app: texto-diario/, biblioteca/). */
    val carpetaDatos: File
    /** Caché regenerable (p. ej. ~/.cache/jw-app: api2/biblia-*, api2/comun, imagenes/). */
    val carpetaCache: File
    /** Almacenamiento secundario opcional (SD/USB en Android; null en Linux por defecto). */
    val carpetaAdicional: File?
    /** Bytes disponibles para el usuario en el sistema de archivos de [ruta]. */
    fun espacioLibreBytes(ruta: File): Long
}

/** Almacén clave-valor reactivo que sustituye a SharedPreferences sin acoplar Android. */
interface Preferencias {
    /** Flujo reactivo con el símbolo de idioma activo ("es", "en", "cat") para recomponer en vivo sin Activity.recreate(). */
    val idiomaObservado: StateFlow<String>
    fun leerTexto(clave: String, porDefecto: String? = null): String?
    fun guardarTexto(clave: String, valor: String?)
    fun leerBooleano(clave: String, porDefecto: Boolean = false): Boolean
    fun guardarBooleano(clave: String, valor: Boolean)
    fun leerEnteroLargo(clave: String, porDefecto: Long = 0L): Long
    fun guardarEnteroLargo(clave: String, valor: Long)
    fun leerFlotante(clave: String, porDefecto: Float): Float
    fun guardarFlotante(clave: String, valor: Float)
    fun leerConjunto(clave: String): Set<String>
    fun guardarConjunto(clave: String, valores: Set<String>)
}

/** Operaciones de integración con el escritorio o sistema operativo anfitrión. */
interface IntegracionSistema {
    val versionInstalada: String
    val soportaCompartirNativo: Boolean
    fun abrirPdf(archivo: File): Boolean
    fun abrirEnlace(url: String): Boolean
    fun copiarTexto(texto: String)
    fun compartirTexto(texto: String)
}

/** Contenedor de plataforma inyectable en Api, servicios y ViewModels. */
data class EntornoPlataforma(
    val rutas: RutasPlataforma,
    val preferencias: Preferencias,
    val sistema: IntegracionSistema,
)
