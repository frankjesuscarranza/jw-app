# La app Android (`android/`)

Cómo está hecha la app, área por área. Si cambias algo de lo que se cuenta aquí,
actualiza este documento en el mismo cambio.

## Navegación (`MainActivity.kt`)

- Barra inferior con cuatro secciones: **Inicio · Biblia · Reuniones · Ajustes**.
  La pantalla de **Pruebas** no está en la barra: se abre desde Ajustes → Servidor
  personalizado → «Pruebas de la API» (el botón atrás vuelve a Ajustes).
- El cambio de sección usa `AnimatedContent` con fundido solo de la pantalla
  entrante (`ExitTransition.None`): la saliente no se pinta en paralelo.
- Entrar a la pestaña Biblia siempre abre la lista de libros (`requestBooks`).

## Inicio (`inicio/`)

- `InicioScreen`: el texto diario del día con el panel «TEXTOS CITADOS» al lado
  (horizontal, 420 dp) o debajo (vertical, 400 dp). El panel se puede recoger y
  reabrir desde la cabecera («Textos citados y fuentes»).
- La cita del tema se presenta como «Basado en 1 Cor. 6:18», en una línea.
- Tocar una cita del texto desliza el panel hasta ella (`asentarEn`), le da un
  pulso y la deja con un resalte suave persistente; entre textos hay separadores
  finos (`SeparadorDeTextos`).
- `TextoHtml` parsea el HTML una sola vez por cadena y lo guarda en
  `HTML_GUARDADO` (LRU global); cada pantalla solo engancha su oyente de enlaces
  con `mapAnnotations` (barato). Los enlaces de cita usan `bible://libro/cap/vers#índice`.
- El texto diario descargado por año vive en `Almacen.carpetaTextoDiario`
  (interno o almacenamiento adicional).

## Biblia (`bible/`)

- `BibleScreen`: lista de libros → pantalla de libro (portada, rejilla de
  capítulos, FICHA, «Sobre…», datos) → lector. La X del libro vuelve a la lista;
  el selector abierto desde el lector conserva su X.
- Lista de libros: en vertical, rejilla adaptativa con nombres completos; en
  horizontal, `LibrosDeUnVistazo` (9 columnas fijas, todo en pantalla sin
  scroll). Los libros se tintan por grupo clásico (`GruposLibros.kt`: Ley,
  Históricos, Poéticos, Proféticos, Evangelios, Hechos, Cartas, Revelación) y
  cada sección lleva su leyenda. Las abreviaturas oficiales están ahí también.
- Lector (`ChapterText` + `VerseHtml.kt`): el HTML del capítulo se trocea en
  bloques una vez y se guarda en `BLOQUES_GUARDADOS` (LRU por identidad del
  capítulo): volver a la pestaña no re-parsea. Números de versículo a 0,68 em,
  todos del mismo color (`onSurfaceVariant`).
- El título flotante del panel de información espera a que el fundido borre el
  título de la lista (umbral `fundido * 0.1`): nunca se ven los dos a la vez.
- Transiciones: capítulo anterior/siguiente con fundido de salida de 90 ms y
  entrada con empuje; libros ↔ libro con deslizamiento direccional suave.

## Ajustes (`perfil/PerfilScreen.kt`)

Tarjetas: Idioma de la aplicación · Idioma de la Biblia · Descargas · Servidor.

- **Idioma de la aplicación** (es/en): cambia textos y contenido; aplica con
  `viewModelStore.clear()` + `recreate()`.
- **Idioma de la Biblia**: por defecto el de la app; se puede leer en es, en,
  pt, fr, it, de (`Api.IDIOMAS_BIBLIA`). Debajo, «Descargar la Biblia entera»
  (`DescargadorBiblia`): borra lo suelto de ese idioma y baja los 66 libros
  (fichas y capítulos, 3 peticiones a la vez) con barra de progreso y Cancelar;
  al acabar deja la marca `.completa`.
- **Descargas**: fila del Texto Diario del año y una fila por cada Biblia
  descargada («Biblia (Español) · completa — 12 MB») con Eliminar; espacio libre
  y, si hay tarjeta SD/USB, dónde guardar (`Almacen.mover`).
- **Servidor**: radios por defecto/personalizado; el personalizado muestra URL,
  Guardar y el enlace a las pruebas de la API.

## Datos y caché (`data/`)

- `Api`: cliente del servidor jw-api (`URL_POR_DEFECTO`, configurable).
  `getCached(path, maxEdad)` guarda respuestas en `cacheDir/api2/<subcarpeta>/<sha1>`:
  la Biblia va en `biblia-<idioma>` (así se mide y borra por idioma) y el resto
  en `comun` (`Api.carpetaDeCache`). La caché antigua plana (`cacheDir/api`) se
  borra sola al arrancar.
- `Almacen`: pesos y borrado de descargas (`bibliasDescargadas`, `borrarBiblia`,
  `pesoTextoDiario`, `mover`, `humano`).
- `DescargadorBiblia`: objeto con su propio scope; la descarga sigue aunque se
  cambie de pestaña. Solo una a la vez.

## Interfaz común (`ui/`)

- `Idioma.kt` (`T`): **todos** los textos de la interfaz, en español e inglés.
  Nada de cadenas sueltas en las pantallas.
- `Theme.kt`: paleta **Alba** (ver [estilo-visual.md](estilo-visual.md)); el
  tema oscuro anterior queda definido sin usar.
- `Desplazamiento.kt`: `asentarEn` (scroll suave en un gesto) y `FrenadaSuave`.

## Tests (`app/src/test/`)

Unitarios de lógica pura: formatos de era, descripciones de publicaciones,
pesos humanos, grupos y abreviaturas de libros, subcarpetas de caché. En la JVM
de tests la app está en español (`Api` sin instancia). Correr con
`./gradlew testDebugUnitTest`.
