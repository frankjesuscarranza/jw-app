<img src="icono-jw-tablet.png" width="88" align="right" alt="Icono de JW App">

# JW App

**Español** · [English](README.en.md)

[![Última versión](https://img.shields.io/github/v/release/frankjesuscarranza/jw-app?label=versi%C3%B3n&color=4a6da7)](https://github.com/frankjesuscarranza/jw-app/releases)
[![Licencia](https://img.shields.io/badge/licencia-MIT-green)](LICENSE)

Plataforma de aplicaciones no oficiales con el texto diario de «Examinemos las
Escrituras todos los días» y la Biblia (Traducción del Nuevo Mundo) con notas de
estudio, pensadas para leer cómodo y rápido. Hoy existe la app de **tablet**
(Android, Kotlin + Jetpack Compose); la idea es crecer hacia **móvil** y **PC**.

> **Proyecto no oficial.** No tiene ninguna afiliación con la organización de los
> testigos de Jehová ni con Watch Tower Bible and Tract Society. El **código** de este
> repositorio es libre (licencia MIT); el **contenido** que muestran las apps (textos,
> imágenes, publicaciones) viene de jw.org y wol.jw.org y pertenece a sus titulares.

## Estado del proyecto

Esto, hoy, es una app **para tablets Android**. Las demás plataformas están sin hacer:

| Plataforma | Progreso | Estado |
|---|---|---|
| **Tablet** (Android) | `████████░░` | En desarrollo activo: es lo que hay en *Releases* |
| **Móvil** (Android) | `█░░░░░░░░░` | **Sin hacer.** Es el mismo APK y la interfaz se adapta a pantallas estrechas, pero nadie la ha probado ni pulido en un móvil |
| **Escritorio** (PC — Linux) | `████████░░` | Funcional en Linux (X11/Wayland) con Compose Desktop y `.AppImage` en *Releases* |
| **Escritorio** (PC — Windows) | `███████░░░` | Portado en `windows-port/` (AppData + `.exe`/`.msi` vía GitHub Actions); pendiente de probar en Windows real |
| **Escritorio** (PC — macOS) | `░░░░░░░░░░` | **Sin hacer.** Aún no empezado |

Lo que ya hace la app de tablet (las casillas se van marcando):

- [x] Funciona sin montar nada: el contenido sale directamente de jw.org (servidor propio opcional)
- [x] Texto diario con sus citas, descargable por año
- [x] Biblia (TNM) con notas de estudio, referencias cruzadas y favoritos
- [x] Descarga de la Biblia entera por idioma, para leer sin conexión
- [x] Biblioteca: todo el catálogo de la Biblioteca en línea (libros, revistas, folletos, *Perspicacia*…), para leer dentro de la app, con búsqueda y salto por letra, y PDF para descargar
- [x] Ajustes: idiomas, servidor opcional, almacenamiento
- [x] Tamaño de letra para toda la lectura y tema claro u oscuro
- [x] En tres idiomas: español, inglés y catalán (interfaz y contenido)
- [ ] Estudio — sección libre: «Desarrolla tu propia versión»
- [x] Reuniones: la semana con su programa de Vida y Ministerio y el estudio de La Atalaya, con sus ilustraciones y tus comentarios de preparación en cada pregunta
- [x] El día de cada reunión, elegido en Ajustes: la pestaña dice «Martes 29 de diciembre» en vez de la semana
- [x] Vídeos de las reuniones, con vista previa y reproductor propio
- [x] Burbuja de las citas: al mantener pulsado un texto o una publicación (en el PC, con el puntero encima) se ve lo que dice, y se puede copiar o compartir
- [x] Actualizaciones: la app avisa si hay versión nueva y la instala desde las releases

## Qué hay en el repositorio

| Carpeta | Qué es |
|---|---|
| `android/` | La app de tablet. Se compila con Gradle y sale un APK instalable. |
| `linux-port/` | El port de escritorio para Linux (X11/Wayland) con Compose Multiplatform y paquete `.AppImage`. |
| `windows-port/` | El port de escritorio para Windows (x64) con Compose Multiplatform y empaquetado `.exe`/`.msi`. |
| `servidor/` | Opcional: cómo montar un servidor de datos propio (Docker) con la [jw-api](https://github.com/mtdvlpr-org/jw-api) más unas rutas propias para el texto diario. |

## Instalar la app de tablet

1. Descarga el APK más reciente (pestaña *Releases*) e instálalo en la tablet.
2. Ya está: la app saca el contenido directamente de jw.org. Si usas un
   servidor jw-api propio, en **Ajustes → Servidor** elige «Servidor
   personalizado» y pon su dirección.
3. En **Inicio**, guarda el libro del año para leer el texto diario sin conexión.

## Montar el servidor (opcional, una vez por casa)

Hace falta una máquina con Docker (un mini-PC o un servidor casero vale).

```bash
git clone https://github.com/mtdvlpr-org/jw-api src
cp -r servidor/Dockerfile servidor/compose.yaml servidor/extra .
docker compose up -d --build
```

Los detalles (rutas propias del texto diario, cómo actualizar) están en
[servidor/README.md](servidor/README.md). A medio plazo la idea es que las apps hagan
este trabajo por sí mismas y el servidor deje de ser necesario.

## Por qué está organizado así (y el plan multiplataforma)

El repositorio se divide **por tecnología**, no por dispositivo. En Android, tablet y
móvil son *la misma app*: la interfaz (Jetpack Compose) se adapta sola al tamaño de
pantalla, así que carpetas `tablet/` y `mobile/` separadas duplicarían todo el código.

- `android/` cubre tablet y móvil con el mismo APK.
- Cuando llegue el PC, tendrá su propia carpeta (`desktop/` o `web/`). Como la app ya
  es Kotlin + Compose, el camino natural es **Compose Multiplatform**, que permite
  compartir casi toda la interfaz y la lógica; ese será el momento de reorganizar en
  un módulo común más uno por plataforma, y no antes.

## Colaborar

Las dos prioridades del proyecto son la **compatibilidad** (que funcione bien en
dispositivos modestos y en cualquier pantalla) y el **rendimiento** (que vaya
fino siempre). Cualquier cambio se mide primero contra esas dos varas.

Hay un solo repositorio y una sola rama de verdad: `main`, que lo lleva todo.
Las mejoras (arreglos, rendimiento, funciones, UX) se hacen en una rama corta y
entran por *pull request*. Las pestañas **Estudio** y **Reuniones** están libres
a propósito: si quieres una versión muy tuya de algo, haz un fork de GitHub,
como con cualquier proyecto, y construye ahí.

Si trabajas con una IA (Claude Code u otra), las instrucciones que debe seguir están
en [AGENTS.md](AGENTS.md). Díselo al empezar si no las lee sola.

## Créditos y licencia

- El servidor se basa en [jw-api](https://github.com/mtdvlpr-org/jw-api) de
  **mtdvlpr-org**, publicada bajo licencia MIT.
- Este proyecto es MIT: ver [LICENSE](LICENSE).
