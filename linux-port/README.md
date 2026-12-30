# JW App — Port para Escritorio Linux (`linux-port/`)

Proyecto Gradle independiente para adaptar JW App a escritorio Linux (X11 / Wayland) con Kotlin y Compose Multiplatform Desktop, manteniendo `android/` 100 % intacto.

## Estructura

- `core/`: Capa de dominio, parsers HTML/EPUB/WOL, cliente HTTP/caché (`Api`, `FuentesDirectas`), gestión de descargas (`Almacen`, `Biblioteca`, `DescargadorBiblia`, `Actualizador`) e interfaces de plataforma con implementación Linux XDG (`RutasLinux`, `PreferenciasArchivoLinux`, `IntegracionLinux`). Cero dependencias de `android.*`.
- `desktop/`: Aplicación de escritorio Compose Multiplatform (`Main.kt`), tipografía `Literata`, paleta `Alba`, soporte Swing/Skiko para Wayland/X11 y empaquetado nativo (`jpackage` `.deb` y `.AppImage`).

## Rutas XDG en Linux

- Configuración: `$XDG_CONFIG_HOME/jw-app/ajustes.properties` (`~/.config/jw-app/`)
- Datos (Texto diario, PDFs Biblioteca): `$XDG_DATA_HOME/jw-app/` (`~/.local/share/jw-app/`)
- Caché (Biblia por idioma `api2/biblia-*`, imágenes): `$XDG_CACHE_HOME/jw-app/` (`~/.cache/jw-app/`)

## Vídeos

Los reproduce GStreamer, el del sistema. Hacen falta dos paquetes que no todas las
distribuciones instalan de serie; si falta alguno, la app dice cuál y abre el vídeo en el
navegador:

- Arch y derivadas: `sudo pacman -S gst-plugins-good gst-libav`
- Debian, Ubuntu, Mint: `sudo apt install gstreamer1.0-plugins-good gstreamer1.0-libav`

## Comandos principales

```bash
cd linux-port

# Ejecutar toda la suite de tests unitarios JVM
./gradlew :core:test

# Arrancar la aplicación de escritorio en Linux (Wayland / X11)
./gradlew :desktop:run

# Generar AppImage portable para Linux (x86_64) -> desktop/build/compose/binaries/main-release/appimage/
./gradlew :desktop:packageReleaseLinuxAppImage

# Generar paquetes nativos con jpackage (.deb / distribución)
./gradlew :desktop:packageReleaseDistributionForCurrentOS
```

## Probar lo que se publica

`:desktop:run` usa el Java completo del equipo; la app publicada lleva uno recortado. Lo que
dependa de módulos de Java (idiomas, red) hay que mirarlo en el paquete:

```bash
./gradlew :desktop:createReleaseDistributable
```

Queda en `desktop/build/compose/binaries/main-release/app/`.
