package es.frank.jwtablet.video

import java.io.File

/** Windows ya trae Media Foundation, salvo las ediciones «N», que lo descargan aparte. */
internal object PiezasDeVideo {
    fun queFalta(): String? {
        val sistema = File(System.getenv("SystemRoot") ?: return null, "System32")
        return if (!sistema.isDirectory || File(sistema, "mfplat.dll").exists()) null else "«Media Feature Pack»"
    }
}
