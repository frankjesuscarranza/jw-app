# Estilo visual

La identidad de la app: «sagrado pero moderno». Si cambias colores, tipografía
o componentes, actualiza este documento en el mismo cambio.

## Paleta: Alba (tema claro, el de serie)

Lino, tinta y lapislázuli con dorado. Definida en `ui/Theme.kt`:

| Papel | Color | Uso |
|---|---|---|
| `background` / `surface` | `#F7F2E9` | lino, fondo de todo |
| `onBackground` / `onSurface` | `#2B241D` | tinta, el texto |
| `primary` | `#3F5E8E` | lapislázuli: enlaces, citas, radios, resaltes, FICHA |
| `primaryContainer` | `#D9E2F2` | resaltes suaves (el salto por letra, lo descargado) |
| `azulDeBarra` | `#3F5E8E` | barras de arriba, títulos de paneles y burbujas, pestaña elegida |
| `secondary` | `#B98B4C` | dorado, acento secundario |
| `surfaceContainerLow…Highest` | `#FCF8F1…#E6DECF` | tarjetas y celdas |
| `onSurfaceVariant` | `#6B6258` | texto secundario y rótulos |
| `outlineVariant` | `#D8D2C6` | bordes finos y separadores |

## Paleta: Alba de noche (tema oscuro, opcional)

La misma identidad con la luz apagada: tinta cálida de fondo, nunca negro puro.

| Papel | Color | Uso |
|---|---|---|
| `background` / `surface` | `#171410` | tinta, fondo de todo |
| `onBackground` / `onSurface` | `#E7E0D4` | papel, el texto |
| `primary` | `#A9C2EC` | lapislázuli aclarado: enlaces, citas, resaltes |
| `primaryContainer` | `#30466B` | resaltes suaves |
| `azulDeBarra` | `#2B4168` | barras de arriba, títulos de paneles y burbujas, pestaña elegida |
| `secondary` | `#D9B27A` | dorado |
| `surfaceContainerLow…Highest` | `#201C17…#38332B` | tarjetas y celdas |
| `onSurfaceVariant` | `#B9B0A2` | texto secundario y rótulos |
| `outlineVariant` | `#453F36` | bordes finos y separadores |

- Los colores fijos de las secciones de Reuniones tienen su versión clara para el
  tema oscuro (`segunElTema` en `ReunionesScreen.kt`). Un color nuevo que no salga de
  la paleta necesita también sus dos versiones.
- El fondo de la ventana y los iconos de la barra del sistema de abajo siguen al tema de
  la app, no al del sistema; los de arriba (hora, batería) van siempre en blanco, porque
  tienen debajo el azul (`vestirVentana` en `MainActivity`).
- El visor de ilustraciones y el cine son negros en los dos temas.

## Barras en azul

Arriba, en todas las pantallas, una **barra azul con letras blancas** (`BarraAzul`, en
`ui/BarraAzul.kt`), que sube hasta la franja de la hora: así se sabe siempre cuál es la
barra de navegación. Llevan el mismo azul los títulos de los paneles («Textos citados»,
«Textos y referencias», «Anotaciones») y de las burbujas.

- **La barra de pestañas, abajo, se queda en el color del papel** y solo la pestaña
  elegida va en azul, con icono y texto blancos. Entera en azul pesaba demasiado.
- Lo que va dentro de `BarraAzul` usa los colores del tema de siempre, que ahí son otros.
  Un menú que se abra desde ella va en `EnPapel`, para recuperar los normales.
- Miden al menos `ALTO_DE_BARRA` (66 dp): dos que van juntas quedan a la par.
- La barra dice dónde se está aunque se haya bajado: el libro en la Biblia, la
  publicación en la Biblioteca, la reunión en Reuniones.

## Tipografía

- **Literata** (regular, medium, semibold e itálicas) para títulos y lectura.
- **Lo grande es el título; lo pequeño, la referencia.** «Hacer discípulos: una obra
  de amor» en grande y «lmd lección 3 punto 5» en pequeño, nunca al revés. Vale para
  toda la app: listas, barras, burbujas y diálogos (`citas/TituloYReferencia.kt`).
- **El nombre del libro, entero si cabe**: «Lucas 15:22-24» y no «Luc. 15:22-24» en los
  títulos de las citas (`TituloDeCita`, `TituloQueQuepa`); si no cabe en un renglón, el
  abreviado. Dentro de un texto se deja como lo escribe la publicación.
- La sans del sistema para rótulos pequeños (labels con `letterSpacing`).
- Rótulos de sección en mayúsculas con espaciado (p. ej. TEXTOS CITADOS,
  ESCRITURAS HEBREOARAMEAS); el rótulo FICHA va en `labelLarge` 13,5 sp Bold,
  y los del panel de Inicio (TEXTOS CITADOS, EXTRACTO DE) comparten ese mismo
  estilo en azul `primary`, con un iconito de 16 dp delante (`RotuloDePanel`).

## Colores de los grupos de libros

Cuatro colores, apagados al 20 % sobre `surfaceContainerHighest`, con su versión para el
tema oscuro (`GruposLibros.kt`):

| Color | Hebreas | Griegas |
|---|---|---|
| dorado | Ley | Cartas |
| verde azulado | Históricos | Hechos |
| azul | Poéticos | Evangelios |
| teja | Proféticos | Apocalipsis |

Antes eran tonos de un mismo azul y no se distinguía un grupo de otro ni se podía seguir
la leyenda. Ningún libro se resalta por ser el actual: inducía a confusión.

## Movimiento

Regla de oro (ver AGENTS.md): animación continua solo en fase de dibujo;
recomposiciones puntuales de transición sí. Las que existen:

- Cambio de sección: fundido de la entrante (170 ms), la saliente se suelta.
- Cambio de capítulo: fundido de salida 90 ms + entrada con empuje lateral.
- Panel de citas: despliegue con `expandHorizontally`/`expandVertically`;
  deslizamiento a la cita con `asentarEn` (un solo gesto, `FrenadaSuave`).
- Plegar y desplegar (textos citados, extractos, secciones de Reuniones,
  introducción y notas de la Biblia): siempre `Plegable` (`ui/Plegado.kt`),
  crecer/encoger desde arriba con un fundido ligero (260/220 ms), y la flecha
  gira a la vez con `giroAlPlegar`, en fase de dibujo. Lo desplegado se
  coloca a la vista con el mismo gesto (`Centrador`).
- Ampliar una ilustración: crece desde su miniatura (340 ms, sale con decisión
  y se posa despacio) y vuelve a ella al cerrar (260 ms); el fondo solo se
  oscurece, y el pie y la cruz entran en la segunda mitad.
- Burbuja de una cita: aparece y se recoge con un fundido corto, solo al dibujar.
- Salto por letra en la Biblioteca: sus entradas se realzan en `primaryContainer` y el
  realce se apaga en 600 ms, solo al dibujar.
- Pulso de cita: resalte que decae 2,4 s; la seleccionada conserva alfa 0,06.
- Velos de fundido (FICHA, panel de info): gradiente `DstIn` dibujado, activo
  solo al scrollear.
- Esqueletos de carga que laten (`rememberPulso`), y el remate suave de la
  portada del lector al soltar el scroll.

## Iconos de las publicaciones

Los de las estanterías (`ic_pub_*`) son vectores de trazo fino, todos en el mismo
lienzo (480) y con el mismo grosor (20), teñidos por la app: uno nuevo tiene que
seguir esa medida para no desentonar.
