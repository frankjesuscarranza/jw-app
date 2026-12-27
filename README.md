# JW Tablet

Aplicación Android nativa (Kotlin + Jetpack Compose) pensada para tablet, con el
texto diario de «Examinemos las Escrituras todos los días» y la Biblia (Traducción
del Nuevo Mundo) con notas de estudio, pensada para leer cómodo y rápido.

> **Proyecto no oficial.** No tiene ninguna afiliación con la organización de los
> testigos de Jehová ni con Watch Tower Bible and Tract Society. El **código** de este
> repositorio es libre (licencia MIT); el **contenido** que muestra la app (textos,
> imágenes, publicaciones) viene de jw.org y wol.jw.org y pertenece a sus titulares.

## Qué hay en el repositorio

| Carpeta | Qué es |
|---|---|
| `android/` | La app. Se compila con Gradle y sale un APK instalable. |
| `servidor/` | Cómo montar el servidor de datos (Docker) con la [jw-api](https://github.com/mtdvlpr-org/jw-api) más unas rutas propias para el texto diario. |

## Instalar la app

1. Descarga el APK más reciente (pestaña *Releases* de GitHub) e instálalo en la tablet.
2. La app saca los datos de un servidor jw-api. En **Perfil → Servidor** se pone la
   dirección del servidor que vayas a usar (por ejemplo `http://192.168.1.40:3000` si
   está en tu propia casa).
3. En **Inicio**, guarda el libro del año para leer el texto diario sin conexión.

## Montar el servidor (opcional, una vez por casa)

Hace falta una máquina con Docker (un mini-PC o un servidor casero vale).

```bash
git clone https://github.com/mtdvlpr-org/jw-api src
cp -r servidor/Dockerfile servidor/compose.yaml servidor/extra .
docker compose up -d --build
```

Los detalles (rutas propias del texto diario, cómo actualizar) están en
[servidor/README.md](servidor/README.md). A medio plazo la idea es que la app haga
este trabajo por sí misma y el servidor deje de ser necesario.

## Colaborar

- Los cambios se hacen **siempre en una rama** y entran por *pull request*; nunca
  directo a `main`.
- Si trabajas con una IA (Claude Code u otra), las instrucciones que debe seguir
  están en [AGENTS.md](AGENTS.md). Díselo al empezar si no las lee sola.
- La app está en español e inglés: cualquier texto nuevo de la interfaz va en
  `android/.../ui/Idioma.kt` con las dos versiones.

## Créditos y licencia

- El servidor se basa en [jw-api](https://github.com/mtdvlpr-org/jw-api) de
  **mtdvlpr-org**, publicada bajo licencia MIT.
- Este proyecto es MIT: ver [LICENSE](LICENSE).
