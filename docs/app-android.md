# La app Android (`android/`)

Cómo está hecha la app, área por área. Si cambias algo de lo que se cuenta aquí,
actualiza este documento en el mismo cambio.

## Navegación (`MainActivity.kt`)

- Barra inferior con seis secciones: **Inicio · Biblia · Biblioteca · Estudio ·
  Reuniones · Ajustes**. Por debajo de 680 dp de ancho (móvil) el nombre va debajo del
  icono, porque no caben con el nombre al lado. La elegida va en azul.
- Arriba, cada pantalla lleva su barra azul fija, `BarraAzul` (ver
  [estilo-visual.md](estilo-visual.md#barras-en-azul)); la franja de la hora la pinta
  `MainActivity` del mismo color.
  La pantalla de **Pruebas** no está en la barra: se abre desde Ajustes → Servidor
  personalizado → «Pruebas de la API» (el botón atrás vuelve a Ajustes).
- El cambio de sección usa `AnimatedContent` con fundido solo de la pantalla
  entrante (`ExitTransition.None`): la saliente no se pinta en paralelo.
- Entrar a la pestaña Biblia siempre abre la lista de libros (`requestBooks`).

## Inicio (`inicio/`)

- `InicioScreen`: el texto diario del día con el panel «TEXTOS CITADOS» al lado
  (horizontal, 420 dp) o debajo (vertical, 400 dp, y nunca más del 42 % del alto:
  en un móvil taparía el texto). La fecha va en la barra azul, fija. Los rótulos «TEXTOS
  CITADOS» y «EXTRACTO DE» comparten estilo (`RotuloDePanel`: azul primario,
  negrita, 13,5 sp espaciado, como el FICHA de la Biblia) y llevan delante un
  iconito: la Biblia de la pestaña y una revista; el primero
  pliega/despliega con `Plegable` las citas (desplegadas por defecto; «EXTRACTO DE» queda
  siempre), y del artículo van el título en grande y su referencia debajo, en
  pequeño (`TituloYReferencia`). El panel se puede recoger y
  reabrir desde la cabecera («Textos citados y fuentes»; en un móvil, solo el icono). Al desplegar el extracto, el
  panel sube solo hasta él (`Centrador`, en [Interfaz común](#interfaz-común-ui)).
- La cita del tema se presenta como «Basado en 1 Cor. 6:18», en una línea.
- Tocar una cita del texto desliza el panel hasta ella (`asentarEn`), le da un
  pulso y la deja con un resalte suave persistente; entre textos hay separadores
  finos (`SeparadorDeTextos`).
- `TextoHtml` parsea el HTML una sola vez por cadena y lo guarda en
  `HTML_GUARDADO` (LRU global); cada pantalla solo engancha su oyente de enlaces
  con `mapAnnotations` (barato). Los números de versículo de los textos citados se
  dejan pequeños y tenues con `conNumerosDiscretos` (`citas/Burbuja.kt`), que también
  usa la burbuja. Los enlaces de cita usan `bible://libro/cap/vers#índice`.
- El texto diario descargado por año vive en `Almacen.carpetaTextoDiario`
  (interno o almacenamiento adicional).

## Biblia (`bible/`)

- `BibleScreen`: lista de libros → pantalla de libro (portada, rejilla de
  capítulos, FICHA, «Sobre…», datos) → lector. La X del libro vuelve a la lista;
  el selector abierto desde el lector conserva su X. La portada empieza donde acaba
  la barra azul y, al bajar, se encoge del todo: el nombre del libro pasa a la barra,
  en el sitio de «Todos los libros».
- Lista de libros: en vertical, rejilla adaptativa con nombres completos; en
  horizontal, `LibrosDeUnVistazo` (9 columnas fijas, todo en pantalla sin
  scroll). Los libros se tintan por grupo clásico (`GruposLibros.kt`: Ley,
  Históricos, Poéticos, Proféticos, Evangelios, Hechos, Cartas, Revelación) y
  cada sección lleva su leyenda. Ni el libro actual ni el último capítulo
  visitado se resaltan: confundía. La ficha lleva su rótulo dentro del recuadro.
- **La ficha de cada libro, en los tres idiomas** (`InfoLibros`, y su gemelo del
  servidor `bibleInfoParser.ts`): escritor, lugar, fechas y tiempo que abarca salen de
  la «Tabla de los libros de la Biblia» de jw.org, y el grupo con su frase, de «¿De qué
  tratan los libros de la Biblia?»; la dirección de esas dos páginas es distinta en cada
  idioma (`PAGINAS_RESUMEN`). Los «Datos interesantes» son de la Biblia de estudio: los
  tienen 19 libros, y **en catalán ninguno**, porque jw.org no la tiene en ese idioma.
- Las fechas se dicen en palabras (`EraDeLibro`): «c. 41 e. c.» → «Hacia el año 41 de
  nuestra era». Primero se mira de qué idioma son las siglas: «a. 443» es *antes* en
  español y *después* en inglés. Con la Biblia en otro idioma, una fecha sola va en el
  de la aplicación; si lleva texto, en el suyo.
- Una ficha guardada sin escritor es de una versión que solo la tenía en español:
  `loadInfo` la pide de nuevo.
- Lector (`ChapterText` + `VerseHtml.kt`): el HTML del capítulo se trocea en
  bloques una vez y se guarda en `BLOQUES_GUARDADOS` (LRU por identidad del
  capítulo): volver a la pestaña no re-parsea. El troceo del capítulo que llega
  se hace en un hilo aparte **antes** del relevo, así el fotograma del cambio no
  carga con él. El ViewModel precarga además los capítulos vecinos (anterior y
  siguiente, cruzando de libro) en cuanto se asienta uno. Números de versículo
  a 0,68 em, todos del mismo color (`onSurfaceVariant`). En los ports van en `sp`
  y no en `em`: allí, a mitad de párrafo, un tamaño relativo se aplica dos veces.
- El engranaje del lector cambia el tamaño de la letra y el tema: los mismos
  valores que Ajustes → Lectura, para toda la app (ver [Interfaz común](#interfaz-común-ui)).
- En la cabecera de «Libros de la Biblia», a la derecha, el botón de la
  Biblia en uso (`SelectorBiblia`, contorno con el iconito del libro):
  despliega las disponibles (es/en/cat) con el mismo ancho que el botón,
  marca la elegida y cada una lleva su botoncito de descargar o eliminar
  (papelera). Elegir otra cambia la Biblia **sin reiniciar la app**
  (`BibleViewModel.cambiarBiblia`): la lista vieja queda en pantalla y los
  nombres funden suavemente a los nuevos (`Crossfade`).
- Barra del lector: dos desplegables, el libro que se lee (los 66 nombres, el actual en
  píldora azul, separados por líneas sutiles) y «Capítulo N» (números en
  columna con scroll, separados por las mismas líneas y el actual en círculo
  azul; la lista mide lo que sus capítulos, hasta siete); nada de volver a la lista
  para cambiar de sitio. En libros de un solo capítulo (Abdías, Filemón,
  Judas…) el desplegable de capítulo no se pinta, y la pantalla del libro
  muestra «Leer el libro» en vez de la rejilla de capítulos. Saltar desde un desplegable despide el texto con un
  fundido sin dirección (las flechas y el deslizar sí empujan hacia su lado).
- Relevo sin blancos (`VistaLector`): el lector guarda lo último mostrado
  (libro, ficha y capítulo a la par) y nunca queda un fotograma vacío. Lo
  leído se atenúa mientras carga lo nuevo (a 0,35; a 0 con flechas), el
  intercambio y la recolocación del scroll ocurren con el alfa a cero, y el
  texto nuevo entra fundiéndose. La imagen de la portada nunca parpadea: la
  anterior se queda de placeholder y la nueva se funde encima (Coil,
  `placeholderMemoryCacheKey`); al cambiar de libro solo los textos de la
  cabecera acompañan al fundido del relevo. El esqueleto (con 220 ms de
  retardo) solo aparece en la primera carga, cuando aún no hay nada detrás.
  Al abrir una cita (desde Inicio o una referencia) la colocación en el
  versículo es instantánea y ocurre con el alfa a cero: se aterriza ya
  colocado y el texto entra fundiéndose, sin viaje de scroll a la vista. Si el
  selector de libros estaba delante, se cierra solo (`verLector` en el
  ViewModel avisa de cada apertura). El capítulo y su posición se publican en
  el mismo fotograma (`requestScrollToItem`): por separado, la lista aún no
  tenía los versículos y se quedaba arriba del todo.
- El salto a la Biblia no puede dar tirones. Tres reglas: las anotaciones se
  reparten por versículo una sola vez, al cargar y en segundo plano
  (`Chapter.indice`, `data/IndiceDeNotas.kt`; nunca filtrar el capítulo entero
  por cada versículo); el panel nace ya abierto y colocado en las notas del
  versículo, sin componer las del camino; y el ancho del texto (`anchoTexto`)
  es fijo mientras el panel se abre, porque volver a justificarlo en cada
  fotograma es lo más caro de la pantalla.
- Panel de anotaciones (pantalla ancha, `PanelAnotaciones`): a la derecha,
  plegado al abrir un libro desde el selector; se abre con el botón de la barra
  (ic_lista), al tocar un versículo o al pedir la introducción, con la
  entrada/salida del panel de Inicio. Al cambiar de libro o de capítulo desde
  la barra conserva su estado: si estaba abierto sigue abierto y quieto,
  mostrando el último capítulo hasta que llega el siguiente (nada de
  desaparecer y volver, que parpadeaba). Lleva la introducción del capítulo
  plegada al principio (se abre a mano o con «Introducción y esquema» de la
  portada) y debajo las anotaciones de todos los versículos de golpe. Bidireccional: tocar un versículo en la lectura desliza
  el panel hasta las suyas (pulso como en Inicio); tocar una cabecera
  «Versículo N» lleva la lectura allí y la realza ~1,2 s (`destacar`).
- Varios versículos: cada toque marca o desmarca uno, y abajo sale la barra
  (`BarraSeleccion`) con copiar, compartir y favoritos; si está la píldora «Volver
  a…», la barra va encima de ella. En pantalla estrecha (y con la tablet en
  vertical) tocar **solo marca**: las notas salen en una hoja inferior con el botón
  «Notas» de esa barra, y al cerrarla los versículos siguen marcados. Atrás (o Escape)
  los desmarca antes de salir de la pantalla. Antes la hoja
  salía con el primer toque, tapaba la lectura y no había manera de marcar otro.
- El título flotante del panel de información espera a que el velo borre el
  título de la lista (umbral `fundido * 0.1`): nunca se ven los dos a la vez.

## Biblioteca (`biblioteca/`, `data/BibliotecaWol.kt`, `data/Biblioteca.kt`)

Todo el catálogo de la Biblioteca en línea (wol.jw.org), **leído dentro de la
app**: libros (también los que no tienen PDF, como *Razonamiento* o
*Proclamadores*), revistas por años, folletos, tratados, *Perspicacia*,
índices, cancioneros… La primera pantalla son sus secciones en recuadros; al
final, «PDF para descargar».

**Estanterías e índices** (`BibliotecaScreen.kt`). Una sola pantalla sirve para
todos los niveles: recuadros para las secciones, filas con portada para las
publicaciones y los capítulos, casillas pequeñas para las canciones por número,
rótulos entre grupos y, arriba, las otras vistas del índice si las hay
(«Sección 2», «Título», «Temas»). Las Biblias no salen: tienen su pestaña.

Cada estantería lleva su icono (`icono(entrada)`, vectores `ic_pub_*`), que
también hace de portada cuando una publicación no la tiene.

**Portadas** (`Portadas.direcciones(entrada, idioma)`). La página de wol solo trae la de
las publicaciones nuevas, pero jw.org guarda casi todas con una dirección fija por
símbolo, y muchas antiguas solo en la versión para todos los idiomas (`univ`): son las
lisas de color, como en JW Library. Se prueba por orden la de la página, la `univ` y la
del idioma; el símbolo sale del enlace o del título («Razonamiento (rs)») y el número de
una revista, de su fecha. No existen, y ni se piden, las de las revistas de antes de 2011,
los anuarios de antes de 2010 y las *Noticias del Reino*: esas llevan el icono. Lo pide la
app directamente, también con servidor propio.

**Buscar y ordenar** (`FiltroDeIndice.kt`, `data/FiltroDeBiblioteca.kt`,
`data/FechaDeEntrada.kt`). Salen en la cabecera de los índices con 8 entradas o
más (en pantalla estrecha, debajo). «Buscar» filtra la lista al escribir, por principio
de palabra, sin tildes, en el título, el símbolo y el año («jehova», «rs», «1989»);
no mira dentro de los textos ni en otras estanterías. El orden y los grupos que
se ofrecen dependen de la lista, y solo salen los que sirven de algo:

- revistas, Ministerio del Reino, Guía de actividades y Anuarios se llaman todos
  igual: solo por fecha, de más recientes a más antiguos o al revés;
- libros y demás publicaciones: alfabético (sin contar comillas ni signos, con
  la «ñ» en su sitio), más recientes o más antiguos;
- los capítulos de un libro siguen en el orden del libro;
- las listas largas que abarcan tres décadas o más llevan una pastilla por
  década; las de artículos, una por tipo, salvo que casi todos sean del mismo.

Cada pantalla recuerda lo elegido mientras está abierta, y atrás borra primero
lo buscado. Anterior y siguiente siguen siempre el orden de la publicación. La
lista se prepara una vez, fuera del hilo de la pantalla.

**Índice de letras** (`IndiceDeLetras.kt`, `FiltroDeBiblioteca.letras`). Cuando la
lista se ve por orden alfabético y es larga (16 entradas y 5 letras), a la derecha
sale una columna con las letras que hay: tocar una, o deslizar por ellas, salta a sus
entradas y las realza un momento. La letra que se está viendo va marcada. Las páginas
de delante de un libro (portada, introducción) no cuentan: manda el tramo más largo de
cada letra.

**Seguir leyendo.** Al volver al índice de una publicación, arriba sale el último
capítulo abierto. Se guarda en las preferencias, uno por publicación.

En el PC, además, con el teclado: Ctrl+F lleva a «Buscar» (`AtajoDeBuscar`),
Escape lo borra, Intro abre la primera entrada y las flechas recorren la lista,
con un borde en la que está marcada.

**Lectura de un capítulo** (`LecturaDeCapitulo.kt`). Una `LazyColumn` de bloques
(párrafo, título, pregunta, punto de lista, cita, nota, verso de canción, tabla,
ilustración…), a un ancho cómodo de leer. Los recuadros comparten fondo, las
tablas anchas se deslizan de lado y las ilustraciones abren el visor. La
cabecera lleva el nombre de la publicación en grande, dónde se está encima, en pequeño
(«rs págs. 29-32»), y las flechas de capítulo anterior y siguiente. Los enlaces del texto:

- al mantener pulsado cualquiera, sale su burbuja (ver «Burbuja de las citas»);
- una cita bíblica abre la Biblia, con «Volver a…»; si su texto no basta para
  saber adónde va («40, 41»), se pregunta con `wol-cite`;
- una cita de publicación abre el mismo diálogo que en Reuniones;
- un enlace a otro capítulo lo abre encima, y atrás vuelve al de antes.

**Estado** (`BibliotecaViewModel.kt`). Una pila de páginas con su contenido, su
posición y sus textos ya convertidos: volver atrás o cambiar de pestaña deja
todo donde estaba sin parsear nada otra vez. Pulsar «Biblioteca» estando ya en
ella lleva a la primera pantalla.

**De dónde sale.** Rutas propias `/api/v1/wol-library`, `/api/v1/wol-document` y
`/api/v1/wol-cite`, resueltas en modo integrado por `FuentesDirectas` con el
lector puro `BibliotecaWol`, que recorre el HTML etiqueta a etiqueta. En modo
personalizado se piden al servidor y, si este aún no las conoce (404), la app
las resuelve ella misma (`Api.get`). El mismo lector está en
`servidor/extra/server/utils/wolLibraryParser.ts`: **lo que cambie en uno hay
que cambiarlo en el otro**. Se guardan 7 días los índices y 60 los capítulos: lo
ya leído sigue abriéndose sin conexión.

### PDF para descargar (`EstanteriaPdf.kt`, `data/Biblioteca.kt`)

Una rejilla con las publicaciones que tienen PDF, por categorías, con la portada entera
(a la medida de un libro), título oficial y tamaño.

- El catálogo es una lista de símbolos en `data/Biblioteca.kt`; los datos
  reales (título oficial, portada, enlace del PDF) vienen del servidor por
  `pub-media/publication` (la Atalaya, por `pub-media/watchtower`, que
  resuelve el número actual), con caché de una semana. Lo que falla no se
  muestra: un símbolo muerto no rompe nada.
- Tocar una publicación descarga su PDF (directo de jw.org) a
  `files/biblioteca/` y, si ya está, lo abre con el visor de la tablet vía
  FileProvider (`@xml/rutas_compartidas`). Mantenerla pulsada permite
  eliminar la descarga.
- Mientras llega el catálogo se pintan esqueletos; sin servidor, un aviso. El
  catálogo parseado queda memorizado en RAM (`Biblioteca.enMemoria`): entrar y
  salir de la pestaña no re-parsea ni re-pide nada. Si alguna ficha falló (red
  floja a medio cargar), en la siguiente entrada se reintentan solo las que
  faltan, con lo ya cargado a la vista (`yaCargadas`): hay publicaciones que no
  existen en un idioma y no deben volver a sacar los esqueletos cada vez.
- Las portadas muestran un esqueleto pulsante hasta que la imagen llega y se
  funde encima (el fundido de 240 ms es global, del `ImageLoader` de Coil en
  `MainActivity`; de la caché de memoria sale al instante, sin fundido). Qué
  publicaciones están descargadas se mira con **una** lectura del directorio
  por rejilla (`Biblioteca.descargadas`), no un acceso a disco por tarjeta.

## Burbuja de las citas (`citas/`)

En toda la app, **mantener pulsada una cita** —un texto bíblico, una publicación
o una canción— enseña una burbuja con lo que dice, y **se queda fija** al soltar y
al desplazar la lectura. Se cierra con su X, con atrás o tocando fuera. El toque
normal sigue haciendo lo de siempre. En el PC basta con dejar el puntero un momento
encima, y entonces se va al apartarlo (se puede entrar en ella para usar sus botones);
manteniendo pulsado el botón se queda fija, como con el dedo.

Los textos bíblicos llevan debajo **Copiar** y **Compartir** (`ui/SalidaDeTexto.kt`; en
el PC, solo copiar): sale el texto sin los números de versículo y su cita al final. Si
el pasaje no cabe, se desliza, y el borde de abajo se funde para que se note.

- `Burbuja.kt`: `ConBurbuja` está en la raíz, y otra vez dentro de los diálogos,
  que son otra ventana. Los textos con citas usan `TextoConBurbuja` y las fichas
  sueltas `Modifier.burbujaDe`. Sale encima de la cita, para que no la tape la
  mano, o debajo si no cabe. Mientras el dedo está en una cita no se activa la
  selección de texto; en el resto del párrafo sí.
- El dedo y el ratón van en dos `pointerInput` separados: lanzados dentro de uno
  solo se perdía el primer toque. Y el enlace se queda con el toque inicial, así
  que solo cuenta como cancelado el que se consume después.
- `LectorDeCitas.kt`: trae el texto y lo recuerda; es el mismo que usa la barra
  de Reuniones, de modo que nada se pide ni se convierte dos veces.
- `Portada.kt` y `data/Portadas.kt`: la portada pequeña de la publicación, en la
  burbuja, en la barra de Reuniones y en «Extracto de» de Inicio. La dirección
  sale de la abreviatura («rr», «w25.08») y la imagen viene de jw.org; si no
  existe (revistas antiguas) queda el icono. La Biblia no lleva portada. Las de la
  Biblioteca salen de aquí también (ver [Biblioteca](#biblioteca-biblioteca-databibliotecawolkt-databibliotecakt)).
- `TituloYReferencia.kt`: el nombre de la publicación en grande y su referencia
  debajo, en pequeño. Es la regla de toda la app (ver
  [estilo-visual.md](estilo-visual.md#tipografía)).

## Vídeos (`video/`, `data/Videos.kt`)

- `TarjetaDeVideo`: la vista previa, con la foto del vídeo, su título y lo que dura.
  Reserva su sitio antes de llegar los datos, así que nada se mueve. Un toque lo pone.
- `Cine.kt`: el reproductor, por encima de toda la app (`ConCine`, en la raíz). Los
  mandos se esconden a los 3 s. Con el dedo, un toque los enseña; con ratón, salen al
  moverlo y un clic pausa. Espacio y flechas también valen. En el PC, además, F o doble
  clic ponen la pantalla completa, que es **otra ventana**: Cinnamon no devuelve a su
  medida la que ya la ha llenado.
- `Pelicula.kt` es lo único distinto en cada plataforma: `VideoView` en Android,
  GStreamer en Linux y Media Foundation en Windows (el porqué, en
  [decisiones.md](decisiones.md)). En Android, al salir de la app se pausa y se apunta
  por dónde iba, porque el sistema se lleva el motor. En Linux, para saltar estando en
  pausa hay que dejarlo andar un instante en silencio: si no, no entrega la imagen.
- `PiezasDeVideo.kt` (PC): si al sistema le falta un paquete, se dice cuál y se ofrece
  abrir el vídeo en el navegador.
- Los datos salen de `/api/v1/mediator/media-items/{idioma}/{clave}`, que la jw-api ya
  tenía; en modo integrado se piden al CDN de jw.org. Se guardan 7 días y se elige el MP4
  de hasta 720p (480p en pantallas pequeñas).

## Volver de las citas (`navegacion/Historial.kt`)

Saltar a una cita o referencia apila el sitio de partida y enseña «Volver
a…» (el botón atrás también vuelve). Cada sitio se guarda una sola vez, y
saltar justo adonde se iba a volver cuenta como volver: un ping-pong de
referencias (Mateo 5:25 ↔ Lucas 12:58) no acumula vueltas pendientes. Desde
un capítulo de la Biblioteca la vuelta lleva su título («Volver a Adoración de
antepasados») y lo deja por donde se iba leyendo.

## Reuniones (`reuniones/`)

Arriba, en la barra azul fija, la semana de lunes a domingo («21-27 de diciembre», sin el
año, que wol añade cuando la semana cae entre dos: `FechaDeEntrada.sinAnio`), con flechas
para cambiar de semana y «Esta semana» para volver. Dentro de una reunión, la barra lleva
su nombre en grande y la semana encima, en pequeño.

Si en Ajustes → Reuniones se ha elegido el **día de cada reunión**, en lugar de la semana sale
la fecha: «Martes 29 de diciembre y domingo 3 de enero» en la barra, la suya en cada tarjeta y,
dentro de una reunión, solo la de esa. Por debajo de 600 dp la barra las abrevia («Mar 29 dic y
dom 3 ene»). Los días viven en `DiasDeReunion` (estado de Compose sobre las preferencias
`dia_vida_ministerio` y `dia_atalaya`), así que el cambio se ve al momento; los textos los hace
`T.diasDeReunion`. Con uno solo elegido, la barra dice solo ese; sin ninguno, la semana.

Debajo de la barra, la portada: dos
tarjetas con imagen, **Vida y Ministerio** (lectura bíblica y canción) y **Estudio de
La Atalaya** (título del artículo y su texto base). En horizontal van lado a lado y
en vertical una sobre otra, y la imagen crece con la pantalla para no dejar hueco
(`TarjetasDePortada`). Las imágenes son de esa semana: la primera del programa y la
primera del artículo; si alguna falta, la tarjeta se queda en el texto. Cada una abre
su propia pantalla:

- **Vida y Ministerio**: el programa con la maqueta de la Guía de
  actividades impresa: cada bloque es una **sección plegable** cuya cabecera
  lleva el icono cuadrado del color del bloque (gema, espiga, ovejas:
  vectores en `res/drawable/`; Tesoros en verde azulado, Maestros en dorado,
  Nuestra Vida Cristiana en rojo), el título en mayúsculas, el contador de
  entradas, el chevron y una regla del color debajo. Cada punto va a la
  izquierda como el impreso —«1. Título (10 mins.)», con la duración al
  final de la línea en tenue—, sus párrafos alineados, su
  ilustración con pie encima del título, como el impreso (`AsyncImage` de
  Coil, al ancho de la columna de lectura; si la figura viene pegada a la
  cabecera del bloque, la hereda su primer punto; en pantalla ancha —columna
  de 640 dp o más: tablet horizontal y escritorio— la ilustración se pone a
  la derecha del texto, como en una revista, para no comerse media pantalla
  de alto; y al tocar cualquier ilustración crece desde su sitio hasta llenar
  la pantalla, con fondo oscuro, y al cerrar —tocando en cualquier parte, con
  la cruz o con atrás/Escape— vuelve a él. El visor es `ui/Visor.kt`: vive en
  la raíz de la app (`ConVisor`), mueve la misma imagen ya pintada solo en
  fase de dibujo y pide la versión grande al llegar, no a mitad de camino). Cada sección (Tesoros, Maestros, Vida Cristiana,
  y las de la Atalaya) va **encapsulada en una tarjeta** con un velo de su
  color y esquinas redondeadas; dentro, el cuerpo de cada punto queda
  recogido, desde el primer párrafo hasta la última referencia, con una
  barrita lateral del color del bloque (`barraLateral`, pintada en fase de
  dibujo). **Al desplegar una sección se centra** (`Centrador`): si cabe, queda en
  medio de la pantalla; si no, con su cabecera arriba. **Las preguntas**, en
  cualquier punto, van en seminegrita con un punto del color del bloque; se sabe
  cuáles son porque wol les pone debajo un campo de respuesta (`gen-field`), no
  por el signo de interrogación. Cada una lleva debajo un **comentario de
  preparación** propio: un
  «Añadir comentario» discreto abre el campo de texto (con el «Guardar»
  dentro, para que no lo tape el teclado) y lo guardado queda
  como un apunte en su tarjeta con contorno: al tocarlo se edita y la papelera
  lo elimina, con unos segundos para «Deshacer». Lo que se esté escribiendo se
  guarda solo al cambiar de pestaña, de semana o plegar la sección (`AlSalir`). Se
  guarda en preferencias por semana y pregunta. En el PC, Ctrl+Intro guarda y Escape guarda y cierra. La
  última pregunta, «¿Qué perlas espirituales has encontrado…?», admite
  **varios comentarios independientes** con un «+» (`NotasDePerlas`), que se
  guardan como lista JSON (`data/ListaDeNotas.kt`, que también recoge el
  comentario único de la 0.6.24 y la 0.6.25). Cada punto
  lleva también
  sus **citas
  de publicación tocables** (lmd, th, rr, w, it…) al pie de los párrafos,
  escritas como texto y no como botones (`Referencia`): el nombre real de la
  publicación («La Atalaya (estudio)…», «Seamos mejores lectores y maestros») y
  detrás, en pequeño y azul, la abreviatura —el nombre sale del
  `publicationTitle` que da wol al construir la semana, nada de mapas a
  mano—, y que abren la barra «Textos y referencias» en su extracto. La misma
  abreviatura escrita dentro de un párrafo también es enlace
  (`TextosDeReunion.nombradas`). El **Estudio bíblico de la congregación** no
  repite la cita: es una sola tarjeta con la portada, el título del libro y
  «Capítulo 23» (`data/LibroDeEstudio.kt`), que abre ese capítulo en la Biblioteca;
  atrás devuelve a Reuniones y deja la Biblioteca como estaba
  (`BibliotecaViewModel.visitar`). Los **vídeos** que cita un punto salen en su sitio
  del texto, con su vista previa (ver [Vídeos](#vídeos-video-datavideoskt)). Una cita
  partida en varios enlaces seguidos del mismo pasaje se fusiona en una sola referencia;
  sus rutas van separadas por comas y sus extractos se encadenan. Las
  canciones son enlaces («Canción 119» en el color primario, sin subrayar)
  que abren la letra del cántico con la maqueta del cancionero: número en
  color junto al título, el nombre del cancionero en mayúsculas pequeñas,
  un filete y la letra centrada verso a verso, con el estribillo marcado: Si
  el extracto no llega, el diálogo enseña un mensaje claro y traducido con un
  botón «Reintentar» (nada de errores técnicos en pantalla).
- **Barra «Textos y referencias»** (`BarraDerecha.kt`,
  `data/TextosDeReunion.kt`): tocar un texto o una publicación en Vida y
  Ministerio no se va de la pantalla, abre a la derecha una barra colocada en
  esa cita. Con menos de 920 dp de ancho (móvil, tablet en vertical) sale por abajo, como
  en Inicio: al lado, el programa se quedaba con media pantalla. Cuando va al lado no
  lleva título propio: lo es el botón «Textos y referencias» de la barra de arriba, que
  la abre y, con una ✕, la cierra; por abajo sí lo lleva, porque arriba solo cabe el icono. Está dividida en las mismas
  secciones que el programa, que se pliegan y despliegan; en cada una, los textos
  bíblicos con sus versículos y las publicaciones con su portada, cuyo extracto se
  abre al tocarlas. Las secciones salen de los datos una sola vez por semana y los
  textos se piden según se ven. Atrás o Escape cierran antes el campo de
  comentario, luego la barra y luego la pantalla.
- **Citas bíblicas tocables en cualquier texto**: `data/CitasEnTexto.kt` detecta
  las citas escritas («Eze 9:4», «HECH. 17:11») en texto plano con un patrón
  construido a partir de los nombres y abreviaturas reales de los libros
  (`/bible/{símbolo}/books`, cacheado 30 días) y las interpreta con el
  `parseCita` del texto diario: vale para cualquier idioma y publicación sin
  mapas a mano. En Reuniones (`TextoConCitas`, repartido por un
  `CompositionLocal`) salen en el color primario. En Vida y Ministerio abren la
  barra; en La Atalaya y en los diálogos, el
  pasaje en la pestaña Biblia, apilando «Volver a Reuniones» en el
  `Historial` (`EnReuniones`); el scroll de la pestaña vive en el ViewModel
  para sobrevivir al salto. Se aplica a los párrafos del programa, la
  lectura semanal, el artículo de La Atalaya y los extractos de los
  diálogos. La detección es local: el servidor no interviene. su enlace /wol/pc/ viene
  en el propio título, y en la Atalaya en la cabecera (campo `songRef`).
- **Estudio de La Atalaya**: título, tema y canción centrados; los
  subtítulos son secciones plegables (granate, con contador) y dentro van
  cada pregunta sobre su párrafo, con su **comentario de preparación** debajo
  (también las del repaso final), y las ilustraciones con su pie en el punto
  del texto que las cita. El contador dice cuántas preguntas tiene la sección.
  Los recuadros del artículo van en su propia tarjeta, dentro de su sección, y las
  notas al pie al final, en pequeño, tras una raya. Las llamadas de nota («a»,
  «b») se quitan del texto corrido.

El botón atrás (y la flecha de la barra) vuelve a la portada.

Los datos salen de la Biblioteca en línea con la ruta propia
`/api/v1/meetings` (`FuentesDirectas.reuniones` + parser puro
`data/ReunionesWol.kt`, con tests sobre HTML real): la página semanal de wol
da los dos documentos y los títulos de sección ya en el idioma de la app, y
cada documento se baja como JSON. Tres peticiones por semana, con caché de
30 días y memoria LRU de semanas vistas en el ViewModel. Con servidor
configurado, la misma ruta la sirve el servidor (ver `servidor/README.md`),
que devuelve un JSON idéntico: el parser vive portado en los dos sitios, y
un cambio de formato exige tocar ambos y subir la `v` de la petición
(`ReunionesViewModel`) y de la clave de caché del servidor. Los extractos de
las citas van por la ruta propia `/api/v1/wol-extract?langwritten&path`
(integrada en `FuentesDirectas` reutilizando `TextoDiarioWol.extracto`, y en
el servidor en `wolExtract.ts`), con caché de 30 días: las publicaciones no
cambian.

## Estudio: sección libre

La pestaña Estudio existe en la barra pero el core no la desarrolla: muestra
`ui/PorDesarrollar.kt` («Desarrolla tu propia versión»). Es un lienzo para
los forks (ver `docs/decisiones.md`).

## Ajustes (`perfil/PerfilScreen.kt`)

Arriba a la derecha, junto al título, la versión instalada («v0.5.1», leída del
PackageManager). Tarjetas: Lectura · Reuniones (el día de cada una) · Idioma de la aplicación · Idioma de la Biblia ·
Descargas · Servidor · Actualizaciones.

La tarjeta **Actualizaciones** (`data/Actualizador.kt`) compara la versión
instalada con la última release de GitHub (API pública, sin credenciales) al
abrir Ajustes —como mucho una vez cada seis horas— o al pulsar «Buscar
actualización». Si hay una más nueva (comparación numérica, nunca avisa de
versiones viejas), descarga el APK de la release a la caché y abre el
instalador del sistema (FileProvider + `REQUEST_INSTALL_PACKAGES`; Android
pide una vez el permiso de instalar desde esta app).

Además, al arrancar la app se hace la misma comprobación y, si hay versión
nueva, aparece un avisito en forma de píldora arriba a la derecha
(«Actualización disponible · 0.6.x», `AvisoActualizacion` en
`MainActivity.kt`), que se queda hasta cerrarlo con su cruz; tocarlo descarga
e instala directamente. La última respuesta de GitHub se guarda en
preferencias para que el aviso salga en cada arranque sin esperar a que pase
la tregua de seis horas entre comprobaciones. Los ports de escritorio llevan
el mismo aviso en su `Main.kt`, que al pulsarlo abre la descarga de la
versión nueva en el navegador.

- **Lectura**: el tamaño de la letra (de 14 a 34, con una muestra) y el tema
  (Claro, de serie · Oscuro · Como el dispositivo). Cambian al momento. En el PC,
  además, Ctrl y `+`, `−` o `0` cambian la letra desde cualquier pantalla.
- **Idioma de la aplicación** (es/en/cat): cambia textos y contenido; aplica con
  `viewModelStore.clear()` + `recreate()`. Los textos viven en `ui/Idioma.kt`
  (`T`), cada uno declarado con `t(español, inglés, catalán)`; las referencias
  de publicaciones (`data/Publicaciones.kt`) también hablan los tres idiomas.
  El catalán usa el símbolo `cat` de jw.org y el código MEPS `AN`.
- **Idioma de la Biblia**: por defecto el de la app; desplegable con es, en
  y cat (`Api.IDIOMAS_BIBLIA`) y, al lado, un botón según el estado:
  «Descargar» si ese idioma no está descargado entero, «Eliminar» si lo está.
  La Biblia se descarga **entera o nada** (`DescargadorBiblia`): se borra lo
  suelto de ese idioma y se baja libro a libro (3 a la vez, esperando si la
  fuente pide calma con un 429). Con servidor propio baja **de golpe**: la
  ruta `bible-all` da toda la Biblia en UNA petición como flujo NDJSON y cada
  línea (un capítulo, o la ficha de un libro) se siembra al llegar
  (`descargarDeGolpe` + `Api.porLineas`), sin cargarla entera en memoria; si
  el servidor no tiene la ruta se cae al camino clásico de un paquete por
  libro (`bible-pack`, 67 peticiones). En modo integrado la API de datos de
  jw.org sirve hasta 12 rangos por petición y recorta cada respuesta a algo
  más de un mega, así que el texto baja con una cola de trozos de hasta 12
  capítulos que continúa donde cada respuesta se quedó
  (`FuentesDirectas.sembrarTrozos` + `repartirLibro`, unas 50 peticiones en
  vez de las más de 1200 de pedir capítulo a capítulo; la ficha de cada
  libro sigue siendo una página por libro). Cada pieza se siembra en la
  caché como si se hubiera pedido suelta y al acabar queda la marca
  `.completa`. Durante la descarga: barra de progreso por libros y Cancelar.
- **Descargas**: fila del Texto Diario del año (si no está guardado, se descarga
  desde ahí mismo) y una fila por cada Biblia
  descargada ENTERA («Biblia (Español) — 62 MB») con Eliminar; los capítulos
  sueltos que se leen online son caché interna y no se listan. Espacio libre
  y, si hay tarjeta SD/USB, dónde guardar (`Almacen.mover`). Eliminar una Biblia o
  el Texto Diario pide confirmación.
- **Servidor**: radios Integrado (sin servidor, el de serie) / personalizado;
  el personalizado muestra URL, Guardar y el enlace a las pruebas de la API.

## Datos y caché (`data/`)

- `Api`: el cliente de contenido. En el **modo integrado** (el de serie,
  `modoIntegrado`) las rutas `/api/v1/…` no van a ningún servidor: las resuelve
  `FuentesDirectas` contra jw.org produciendo el mismo JSON que la jw-api, así
  que ViewModels y parsers no notan la diferencia. En el modo personalizado se
  piden al servidor jw-api de `baseUrl` (`URL_POR_DEFECTO` es el placeholder).
  `getCached(path, maxEdad)` guarda respuestas en `cacheDir/api2/<subcarpeta>/<sha1>`:
  la Biblia va en `biblia-<idioma>` (así se mide y borra por idioma) y el resto
  en `comun` (`Api.carpetaDeCache`). Las rutas de la API se guardan con la clave
  `api:<ruta>`, igual en ambos modos: lo descargado vale aunque se cambie de
  modo o de servidor. Al arrancar por primera vez tras actualizar, una
  migración renombra lo descargado con las claves antiguas (que llevaban la
  dirección del servidor) a la clave común, para no perder la Biblia ni el
  texto diario ya guardados (`Api.migrarClaves`). La caché antigua plana (`cacheDir/api`) se borra sola al
  arrancar.
- `FuentesDirectas`: el modo integrado. Biblia por el servicio JSON de la Biblia
  de estudio (su dirección sale de la portada de jw.org, `data-bible_data_api`,
  y se guarda un mes en prefs); publicaciones por el CDN `GETPUBMEDIALINKS`;
  texto diario leyendo el EPUB del año (`TextoDiarioEpub`, puerto del parser del
  servidor); ficha de los libros leyendo las páginas de jw.org (`InfoLibros`);
  fuente del comentario preguntando a wol.jw.org. Las rutas que la app no usa
  (pantalla de pruebas) responden 404 con aviso de que piden servidor propio.
  Lo caro ya parseado se memoriza en RAM con candado: el resumen de libros
  (tabla + grupos) y el JSON del año del texto diario se parsean una vez por
  proceso, y el EPUB del año se guarda en disco 365 días (el año publicado no
  cambia). Todos los regex de los parsers (`TextoDiarioEpub`, `InfoLibros`,
  `TextoDiarioWol`, `ReunionesWol`, los de `FuentesDirectas`) son constantes
  compiladas una vez, no por llamada.
- **Texto diario sin EPUB** (`TextoDiarioWol`): algunos idiomas (el catalán)
  no publican el libro del año en EPUB. Al detectarlo (y solo entonces), el
  día se pide a la Biblioteca en línea: `wol/dt` da el día, `wol/bc` cada cita
  con su texto (prosa con `<a class="vl">` y poéticos con `<span class="vl">`)
  y `wol/pc` el extracto de la fuente; se monta el mismo JSON que produce el
  EPUB y la caché de la ruta del día evita repetir las peticiones. «Guardar el
  libro del año» no existe en esos idiomas y el botón lo dice con su aviso.
- `Almacen`: pesos y borrado de descargas (`bibliasDescargadas`, `borrarBiblia`,
  `pesoTextoDiario`, `mover`, `humano`).
- `DescargadorBiblia`: objeto con su propio scope; la descarga sigue aunque se
  cambie de pestaña. Solo una a la vez.

## Interfaz común (`ui/`)

- `Idioma.kt` (`T`): **todos** los textos de la interfaz, en español, inglés y catalán.
  Nada de cadenas sueltas en las pantallas.
- `Theme.kt`: las paletas **Alba** y **Alba de noche** (ver
  [estilo-visual.md](estilo-visual.md)).
- `Apariencia.kt`: el tamaño de la letra y el tema, guardados en preferencias
  (`letra`, `tema`). La letra se aplica con `ConLetraElegida`, que sube la escala de
  fuente solo de lo que envuelve: va alrededor del texto que se lee (texto diario y
  citas, notas de la Biblia, capítulos de la Biblioteca, Reuniones, burbuja) y no de
  los menús. El texto de la Biblia ya usa el tamaño directamente: no se envuelve,
  que crecería dos veces. Los diálogos y ventanas emergentes son otra ventana y hay
  que envolverlos por dentro.
- `Plegado.kt`: `Plegable`, la flecha que gira y `anunciaPlegado`, para que el lector
  de pantalla diga si una sección está desplegada. **Lo que se despliega se trae
  siempre a la vista**: con un `Centrador` por lista y una `Seccion` por pieza, lo que
  cabe queda centrado y lo que no, con su título arriba (`sitioAlDesplegar`). Quien
  añada algo desplegable tiene que darle los dos. Si el contenido aún está por
  llegar (un extracto que se pide al abrirlo), se vuelve a colocar cuando llega.

## Rendimiento

Medido en una Xiaomi Pad 5 (120 Hz). Desplazarse no pierde fotogramas; lo que se nota es
**abrir** una pantalla larga, porque se compone entera en un solo fotograma. Tres medidas:

- **`porTramos`** (`ui/PorTramos.kt`): compone primero lo que cabe a la vista y el resto en
  los fotogramas siguientes. Lo usan La Atalaya, Vida y Ministerio, los libros de la Biblia y
  los capítulos. Si se vuelve a una página ya desplazada, sale entera de golpe (`deGolpe`),
  o el scroll no tendría adónde ir. `deGolpe` se consulta una vez, sin observarlo.
- **Casillas ligeras** (`Casilla`, en `BibleScreen`): los libros y los 150 salmos son una
  caja con texto, no un `Surface` de Material cada uno.
- **R8 y perfil de arranque** (`proguard-rules.pro`, `baseline-prof.txt`): ver
  [decisiones](decisiones.md#el-apk-se-publica-optimizado-pero-sin-cambiar-nombres-dic-2026).

**Fugas**: un ViewModel sobrevive al girar la pantalla, así que no puede quedarse con el
estado de una lista (`LazyListState`, `LazyGridState`): por dentro apunta a la pantalla
anterior y la retiene entera. Quien lo guarde lo suelta al salir y conserva solo la posición
(`Pagina.soltar`, `ReunionesViewModel.soltarPanel`).

## Tests

```bash
cd android && ./gradlew testDebugUnitTest
cd linux-port && ./gradlew :core:test :desktop:test     # y lo mismo en windows-port
node --test servidor/pruebas/*.mjs                       # Node 24
```

Los tres árboles llevan los mismos tests, archivo por archivo (salvo los de cada
plataforma): lo que se cambie en `android/` se copia a los otros dos. Ninguno sale a
internet, y GitHub los pasa en cada subida a `main` y en cada *pull request*.

- **Unitarios**, de lógica pura: formatos, parsers de jw.org y wol, filtro de la
  Biblioteca y su índice de letras, citas, textos de las reuniones, historial, lo que
  copia la burbuja y dónde queda lo que se despliega. Sin instancia de `Api` la app
  está en español.
- **De integración** (`integracion/`): la app de verdad, de la petición a lo que se
  enseña, con una red simulada (`RedDeMentira`) y una instalación recién hecha
  (`EntornoDePrueba`; en Android, un `Context` hecho a mano, sin emulador). Cubren la
  caché, los cortes de red, el cambio de modo, las citas y la descarga de la Biblia.
- **De paridad**: la app en modo integrado y el servidor tienen que dar el mismo JSON.
  `ParidadConElServidorTest` y `servidor/pruebas/paridad.test.mjs` leen las mismas
  muestras y se comparan con `servidor/pruebas/esperado/`. Si se cambia un parser a
  propósito: `ACTUALIZAR=1 node --test servidor/pruebas/*.mjs`, revisar el diff y
  dejar el de Kotlin igual. Las muestras nuevas son HTML inventado; de las reuniones
  solo se guarda una huella.
- **De pantalla** (`desktop/src/test/`): la burbuja, con el puntero y con el dedo.
