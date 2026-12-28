# JW App — Port para Escritorio Linux (`linux-port/`)

Proyecto Gradle independiente para adaptar JW App a escritorio Linux (X11 / Wayland) con Kotlin y Compose Multiplatform Desktop, manteniendo `android/` 100 % intacto.

## Estructura

- `core/`: Capa de dominio, parsers HTML/EPUB/WOL, cliente HTTP/caché (`Api`, `FuentesDirectas`), gestión de descargas (`Almacen`, `Biblioteca`, `DescargadorBiblia`, `Actualizador`) e interfaces de plataforma con implementación Linux XDG (`RutasLinux`, `PreferenciasArchivoLinux`, `IntegracionLinux`). Cero dependencias de `android.*`.
- `desktop/`: Aplicación de escritorio Compose Multiplatform (`Main.kt`), tipografía `Literata`, paleta `Alba`, soporte Swing/Skiko para Wayland/X11 y empaquetado nativo (`jpackage` `.deb` y `.AppImage`).

## Rutas XDG en Linux

- Configuración: `$XDG_CONFIG_HOME/jw-app/ajustes.properties` (`~/.config/jw-app/`)
- Datos (Texto diario, PDFs Biblioteca): `$XDG_DATA_HOME/jw-app/` (`~/.local/share/jw-app/`)
- Caché (Biblia por idioma `api2/biblia-*`, imágenes): `$XDG_CACHE_HOME/jw-app/` (`~/.cache/jw-app/`)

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
