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
| `primaryContainer` | `#D9E2F2` | píldora activa de la barra inferior |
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
| `primaryContainer` | `#30466B` | píldora activa de la barra inferior |
| `secondary` | `#D9B27A` | dorado |
| `surfaceContainerLow…Highest` | `#201C17…#38332B` | tarjetas y celdas |
| `onSurfaceVariant` | `#B9B0A2` | texto secundario y rótulos |
| `outlineVariant` | `#453F36` | bordes finos y separadores |

- Los colores fijos de las secciones de Reuniones tienen su versión clara para el
  tema oscuro (`segunElTema` en `ReunionesScreen.kt`). Un color nuevo que no salga de
  la paleta necesita también sus dos versiones.
- Los iconos de las barras del sistema y el fondo de la ventana siguen al tema de la
  app, no al del sistema (`vestirVentana` en `MainActivity`).
- El visor de ilustraciones y el cine son negros en los dos temas.

## Tipografía

- **Literata** (regular, medium, semibold e itálicas) para títulos y lectura.
- **Lo grande es el título; lo pequeño, la referencia.** «Hacer discípulos: una obra
  de amor» en grande y «lmd lección 3 punto 5» en pequeño, nunca al revés. Vale para
  toda la app: listas, barras, burbujas y diálogos (`citas/TituloYReferencia.kt`).
- La sans del sistema para rótulos pequeños (labels con `letterSpacing`).
- Rótulos de sección en mayúsculas con espaciado (p. ej. TEXTOS CITADOS,
  ESCRITURAS HEBREOARAMEAS); el rótulo FICHA va en `labelLarge` 13,5 sp Bold,
  y los del panel de Inicio (TEXTOS CITADOS, EXTRACTO DE) comparten ese mismo
  estilo en azul `primary`, con un iconito de 16 dp delante (`RotuloDePanel`).

## Tonos de los grupos de libros

Cada grupo clásico de libros se pinta mezclando `surfaceContainerHighest` con
`primary` (`lerp`), en `GruposLibros.kt`:

Ley 0,06 · Históricos 0,18 · Poéticos 0,34 · Proféticos 0,10 ·
Evangelios 0,18 · Hechos 0,34 · Cartas 0,06 · Revelación 0,26.

La leyenda de cada sección repite estos tonos con el nombre del grupo. Ningún
libro se resalta por ser el actual: inducía a confusión.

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
