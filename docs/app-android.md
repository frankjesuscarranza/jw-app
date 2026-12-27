# La app Android (`android/`)

Cómo está hecha la app, área por área. Si cambias algo de lo que se cuenta aquí,
actualiza este documento en el mismo cambio.

## Navegación (`MainActivity.kt`)

- Barra inferior con cinco secciones: **Inicio · Biblia · Estudio · Reuniones ·
  Ajustes**. Por debajo de 680 dp de ancho (móvil) el nombre va debajo del
  icono, porque las cinco no caben con el nombre al lado.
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
  cada sección lleva su leyenda. Ni el libro actual ni el último capítulo
  visitado se resaltan: confundía. La ficha lleva su rótulo dentro del recuadro.
- Lector (`ChapterText` + `VerseHtml.kt`): el HTML del capítulo se trocea en
  bloques una vez y se guarda en `BLOQUES_GUARDADOS` (LRU por identidad del
  capítulo): volver a la pestaña no re-parsea. Números de versículo a 0,68 em,
  todos del mismo color (`onSurfaceVariant`).
- Barra del lector: dos desplegables, «Libros» (los 66 nombres, el actual en
  píldora azul, separados por líneas sutiles) y «Capítulo N» (números en
  columna con scroll, el actual en círculo azul); nada de volver a la lista
  para cambiar de sitio. Saltar desde un desplegable despide el texto con un
  fundido sin dirección (las flechas y el deslizar sí empujan hacia su lado).
- Panel de anotaciones (pantalla ancha, `PanelAnotaciones`): a la derecha,
  plegado al entrar en cada libro; se abre con el botón de la barra (ic_lista),
  al tocar un versículo o al pedir la introducción, con la entrada/salida del
  panel de Inicio. Mientras carga otro capítulo conserva el último (nada de
  desaparecer y volver, que parpadeaba). Lleva la introducción del capítulo
  plegada al principio (se abre a mano o con «Introducción y esquema» de la
  portada) y debajo las anotaciones de todos los versículos de golpe. Bidireccional: tocar un versículo en la lectura desliza
  el panel hasta las suyas (pulso como en Inicio); tocar una cabecera
  «Versículo N» lleva la lectura allí y la realza ~1,2 s (`destacar`). En
  pantalla estrecha, hoja inferior con las notas del versículo tocado.
- El título flotante del panel de información espera a que el velo borre el
  título de la lista (umbral `fundido * 0.1`): nunca se ven los dos a la vez.

## Biblioteca (`biblioteca/`, `data/Biblioteca.kt`)

En dos pasos: primero las categorías en recuadros (libros, revistas,
folletos, cancionero), con su icono y cuántas publicaciones tienen; al
entrar en una, sus publicaciones con portada, título oficial y tamaño del
PDF. La flecha de la cabecera (o el botón atrás) vuelve a los recuadros.

- El catálogo es una lista de símbolos en `data/Biblioteca.kt`; los datos
  reales (título oficial, portada, enlace del PDF) vienen del servidor por
  `pub-media/publication` (la Atalaya, por `pub-media/watchtower`, que
  resuelve el número actual), con caché de una semana. Lo que falla no se
  muestra: un símbolo muerto no rompe nada.
- Tocar una publicación descarga su PDF (directo de jw.org) a
  `files/biblioteca/` y, si ya está, lo abre con el visor de la tablet vía
  FileProvider (`@xml/rutas_compartidas`). Mantenerla pulsada permite
  eliminar la descarga.
- Mientras llega el catálogo se pintan esqueletos; sin servidor, un aviso.

## Volver de las citas (`navegacion/Historial.kt`)

Saltar a una cita o referencia apila el sitio de partida y enseña «Volver
a…» (el botón atrás también vuelve). Cada sitio se guarda una sola vez, y
saltar justo adonde se iba a volver cuenta como volver: un ping-pong de
referencias (Mateo 5:25 ↔ Lucas 12:58) no acumula vueltas pendientes.

## Estudio y Reuniones: secciones libres

Las pestañas Estudio y Reuniones existen en la barra pero el core no las
desarrolla: muestran `ui/PorDesarrollar.kt` («Desarrolla tu propia versión»).
Son lienzos para los forks (ver `docs/decisiones.md`).

## Ajustes (`perfil/PerfilScreen.kt`)

Arriba a la derecha, junto al título, la versión instalada («v0.5.1», leída del
PackageManager). Tarjetas: Idioma de la aplicación · Idioma de la Biblia ·
Descargas · Servidor.

- **Idioma de la aplicación** (es/en): cambia textos y contenido; aplica con
  `viewModelStore.clear()` + `recreate()`.
- **Idioma de la Biblia**: por defecto el de la app; desplegable con es, en,
  pt, fr, it, de (`Api.IDIOMAS_BIBLIA`) y, al lado, un botón según el estado:
  «Descargar» si ese idioma no está descargado entero, «Eliminar» si lo está.
  La Biblia se descarga **entera o nada** (`DescargadorBiblia`): se borra lo
  suelto de ese idioma y se pide cada libro EMPAQUETADO al servidor (ruta
  `bible-pack`: capítulos y ficha en una respuesta; 67 peticiones en total,
  2 a la vez, esperando si el servidor pide calma con un 429), se reparte el
  paquete en la caché como si cada pieza se hubiera pedido suelta y al acabar
  queda la marca `.completa`. Durante la descarga: barra de progreso por
  libros y Cancelar.
- **Descargas**: fila del Texto Diario del año y una fila por cada Biblia
  descargada ENTERA («Biblia (Español) — 62 MB») con Eliminar; los capítulos
  sueltos que se leen online son caché interna y no se listan. Espacio libre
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

## Tests (`app/src/test/`)

Unitarios de lógica pura: formatos de era, descripciones de publicaciones,
pesos humanos, grupos de libros y subcarpetas de caché. En la JVM
de tests la app está en español (`Api` sin instancia). Correr con
`./gradlew testDebugUnitTest`.
