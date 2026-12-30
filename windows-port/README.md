# JW App — Port para Escritorio Windows (`windows-port/`)

Proyecto Gradle independiente para ejecutar JW App en **Windows (x64)** con Kotlin y Compose Multiplatform Desktop, manteniendo `android/` y `linux-port/` intactos.

## Estructura

- `core/`: Capa de dominio, parsers HTML/EPUB/WOL, cliente HTTP/caché (`Api`, `FuentesDirectas`), gestión de descargas (`Almacen`, `Biblioteca`, `DescargadorBiblia`, `Actualizador`) e implementaciones Windows (`RutasWindows`, `PreferenciasArchivoWindows`, `IntegracionWindows`). Cero dependencias de `android.*`.
- `desktop/`: Aplicación de escritorio Compose Multiplatform (`Main.kt`), tipografía `Literata`, paleta `Alba`, icono multi-resolución `.ico` y empaquetado nativo (`jpackage` `.exe` / `.msi`).

## Rutas en Windows

- Configuración: `%APPDATA%\jw-app\ajustes.properties`
- Datos (Texto diario, PDFs Biblioteca): `%LOCALAPPDATA%\jw-app\data\`
- Caché (Biblia por idioma `api2\biblia-*`, imágenes): `%LOCALAPPDATA%\jw-app\cache\`

## Comandos principales (en Windows / PowerShell)

```powershell
cd windows-port

# Ejecutar los 90 tests unitarios JVM
.\gradlew.bat :core:test

# Arrancar la aplicación en Windows
.\gradlew.bat :desktop:run

# Generar instalador .exe y .msi para Windows (en un host Windows)
.\gradlew.bat :desktop:packageReleaseExe :desktop:packageReleaseMsi
```

## Probar lo que se publica

`:desktop:run` usa el Java completo del equipo; la app publicada lleva uno recortado. Lo que
dependa de módulos de Java (idiomas, red) hay que mirarlo en el paquete:

```bash
./gradlew :desktop:createReleaseDistributable
```

Queda en `desktop/build/compose/binaries/main-release/app/`.
