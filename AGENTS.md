# Instrucciones para agentes de IA

Este archivo es para ti, la IA que va a trabajar en este repositorio. Tu usuario puede
no ser programador: explica lo que haces en lenguaje llano y no des nada por sabido.

JW App es una plataforma: hoy la app de tablet (`android/`) y el servidor
(`servidor/`); más adelante, móvil y PC en sus propias carpetas.

## Antes de tocar nada

1. **Ponte al día con el repositorio**: `git pull` en `main` antes de empezar cualquier
   tarea, siempre. Otros colaboradores (y sus IAs) pueden haber cambiado cosas desde
   la última vez.
2. **Crea una rama nueva** para la tarea: `git checkout -b <nombre-corto-descriptivo>`.
   Nunca trabajes directamente en `main`.

## La documentación (`docs/`)

Toda la documentación está dividida por áreas e indexada aquí:

| Documento | Qué cuenta |
|---|---|
| [docs/app-android.md](docs/app-android.md) | Cómo está hecha la app: navegación, Inicio, Biblia, Ajustes, datos y caché, tests |
| [docs/estudio.md](docs/estudio.md) | La pestaña Estudio, su perfil y sus avisos |
| [docs/estilo-visual.md](docs/estilo-visual.md) | La paleta Alba, tipografía, tonos de los grupos de libros, movimiento |
| [docs/decisiones.md](docs/decisiones.md) | Las decisiones de peso y su porqué |
| [servidor/README.md](servidor/README.md) | El servidor jw-api de casa |

Reglas de la documentación, **obligatorias**:

1. **Antes de tocar un área, lee su documento.** Es más corto que descubrirlo
   por el código y evita deshacer decisiones tomadas.
2. **Si tu cambio altera algo que la documentación cuenta** (una pantalla, un
   flujo, un color, una caché, una decisión), **actualiza el apartado
   correspondiente en el mismo cambio**, no después.
3. Si creas un área nueva, crea su documento (o apartado) y añade su línea al
   índice de arriba. Una decisión de peso va también a `docs/decisiones.md`.

## Compilar y probar

```bash
cd android
./gradlew assembleRelease
```

- El APK sale en `android/app/build/outputs/apk/release/app-release.apk`.
- Si hay una tablet conectada por adb, instala con `adb install -r <apk>` y comprueba
  en pantalla lo que has cambiado antes de darlo por hecho. Si no la hay, dilo
  claramente: «compila, pero no lo he podido probar en pantalla».
- Tras instalar, arranque en frío: `adb shell am force-stop es.frank.jwtablet` y
  luego `adb shell am start -n es.frank.jwtablet/.MainActivity`.
- Mira si hay errores: `adb logcat -d -s AndroidRuntime:E`.

## ¿Core o fork?

El **core** de la plataforma es su funcionalidad básica: el texto diario, la lectura
de la Biblia con sus notas, las descargas y los ajustes, el rendimiento y los
arreglos de errores. Antes de ponerte a programar, decide con tu usuario dónde cae
la tarea:

- **Mejora del core** (arreglos, rendimiento, pulir UX de lo que ya existe): rama en
  este repositorio y *pull request*, como se describe abajo.
- **Algo sustancial que no es funcionalidad básica** (una función grande nueva, otra
  estética, experimentos): hazlo en el **fork** de tu usuario, no aquí. Mantén el
  fork al día (`git remote add upstream <este repositorio>` y fusiona `upstream/main`
  a menudo) y, si por el camino arreglas o mejoras algo del core, manda **ese**
  cambio como pull request al repositorio principal: así todos los forks se
  benefician y tu usuario sigue participando en el core.

Si no tienes claro dónde cae la tarea, pregúntaselo a tu usuario antes de empezar.

## Normas del proyecto

- **Todo en español**: código (nombres y comentarios), textos y conversación.
  La única excepción son los mensajes de commit, que van en inglés (ver «Al
  terminar»).
- **Textos de la interfaz**: siempre en `android/.../ui/Idioma.kt`, con versión en
  español y en inglés. Nada de cadenas sueltas en las pantallas.
- **Compatibilidad y rendimiento son las dos prioridades del proyecto.** Toda
  decisión técnica se mide primero contra ellas:
  - *Compatibilidad*: la app debe funcionar bien en dispositivos modestos y en
    cualquier tamaño de pantalla u orientación; nada de depender de hardware
    potente o de APIs por encima del mínimo soportado sin comprobación.
  - *Rendimiento*: nada de trabajo repetido —parsear, medir o componer lo mismo
    dos veces—; cachea resultados caros y evita recomposiciones innecesarias.
- **El core no lleva animaciones.** Los cambios de pantalla y los saltos van en
  seco: el movimiento es cosa de cada fork (ver `docs/decisiones.md`). No añadas
  animaciones al core. Si trabajas en un fork que las tenga, las reglas de oro:
  - Las animaciones continuas solo en fase de dibujo: `graphicsLayer`, `Animatable`
    leído en draw, `drawBehind`/`drawWithContent`. Nunca animar recomponiendo cada
    fotograma.
  - Recomposiciones puntuales de transición (one-shot) sí están bien.
  - Estados que cambian con el scroll se leen en draw o con `derivedStateOf`, no en
    composición directa.
- **No inventes funciones que nadie pidió.** Haz lo que pide la tarea y mejoras
  pequeñas de UX/UI relacionadas; cualquier idea mayor, proponla antes de hacerla.
- El contenido viene de jw.org: este proyecto no guarda ni redistribuye contenido en
  el repositorio, solo código.

## Al terminar

1. Revisa lo que cambiaste (`git diff`) y quita restos de pruebas.
   Si tocaste algo que la documentación cuenta, actualiza su apartado (ver
   «La documentación»).
2. Commit en tu rama siguiendo **Conventional Commits, en inglés**: la primera
   línea es `tipo(ámbito): resumen en imperativo` — tipos: `feat` (función
   nueva), `fix` (arreglo), `perf` (rendimiento), `refactor`, `style` (solo
   apariencia), `docs`, `test`, `chore` (mantenimiento). Ejemplo:
   `feat(inicio): highlight the selected scripture in the panel`. En el cuerpo
   explica el qué y el porqué (ahí puedes usar español).
3. Pasa los tests (`./gradlew testDebugUnitTest` dentro de `android/`) y añade
   tests unitarios si tu cambio toca lógica pura (parsers, formatos, textos).
4. `git push` de la rama y abre un **pull request** describiendo: qué se cambió,
   cómo se probó (en tablet o solo compilado) y capturas si es visual.
5. **Nunca** hagas push a `main` ni fusiones tu propio pull request: lo revisa otra
   persona.

## El servidor (`servidor/`)

No forma parte del build de la app; se despliega aparte con Docker sobre un clon de
[jw-api](https://github.com/mtdvlpr-org/jw-api). Si cambias algo ahí, dilo en el pull
request para que quien tenga servidor propio sepa que debe reconstruirlo.
