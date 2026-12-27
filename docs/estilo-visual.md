# Estilo visual

La identidad de la app: «sagrado pero moderno». Si cambias colores, tipografía
o componentes, actualiza este documento en el mismo cambio.

## Paleta: Alba (tema claro, el único activo)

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

- Las barras del sistema llevan iconos oscuros siempre (`SystemBarStyle.light`
  en `MainActivity`), aunque el sistema esté en modo oscuro.
- El tema oscuro anterior («Piedra y vela») sigue definido en `Theme.kt` sin
  usarse, por si se ofrece alternar en el futuro.

## Tipografía

- **Literata** (regular, medium, semibold e itálicas) para títulos y lectura.
- La sans del sistema para rótulos pequeños (labels con `letterSpacing`).
- Rótulos de sección en mayúsculas con espaciado (p. ej. TEXTOS CITADOS,
  ESCRITURAS HEBREOARAMEAS); el rótulo FICHA va en `labelLarge` 13,5 sp Bold.

## Tonos de los grupos de libros

Cada grupo clásico de libros se pinta mezclando `surfaceContainerHighest` con
`primary` (`lerp`), en `GruposLibros.kt`:

Ley 0,06 · Históricos 0,18 · Poéticos 0,34 · Proféticos 0,10 ·
Evangelios 0,18 · Hechos 0,34 · Cartas 0,06 · Revelación 0,26.

La leyenda de cada sección repite estos tonos con el nombre del grupo. Ningún
libro se resalta por ser el actual: inducía a confusión.

## Movimiento

**El core no lleva animaciones**: los cambios de sección, capítulo, día y vista
van en seco, los saltos de scroll son directos y nada late ni crece. Es una
decisión (ver `docs/decisiones.md`): el core pone la función y cada fork le da
su propio movimiento.

Los velos de legibilidad se quedan: no son animación sino dibujo ligado al
scroll (el fundido `DstIn` de la FICHA y el panel de información, el velo de
la portada, el alfa del título del lector al cruzar la barra).

Para un fork que añada movimiento, las reglas de oro de AGENTS.md: animación
continua solo en fase de dibujo (`graphicsLayer`, `Animatable` leído en draw,
`drawBehind`); recomposiciones puntuales de transición sí; estados que cambian
con el scroll se leen en draw o con `derivedStateOf`. Las animaciones clásicas
del proyecto viven en el fork personal de Frank, restauradas con un revert del
commit que las quitó del core.
