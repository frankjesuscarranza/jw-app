# La pestaña Estudio (`android/.../estudio/`)

Un organizador para mantener un estudio personal cada semana. No depende del
servidor ni del resto de la app. Si cambias algo de lo que se cuenta aquí, actualiza este
documento en el mismo cambio.

## Vistas (`EstudioScreen.kt`)

- **Semana**: el tema de esta semana, sus cuatro pasos (elegir, preparar,
  estudiar, aplicar), las próximas semanas y las tareas de «También esta semana».
  Si el día de estudio ya pasó y no había tema, enseña la semana siguiente.
- **Plan**: un tema por semana, y las ideas guardadas sin fecha.
- **Temas**: todos los estudios, con búsqueda y filtro por tipo (Investigación,
  Discurso, Noticias).
- **Constancia**: semanas estudiadas, propósitos y temas por tipo. Un estudio
  terminado antes de su semana ya cuenta.

La ficha (`DetalleEstudio.kt`) guarda enlace, preguntas, textos bíblicos, notas y
«¿Qué voy a hacer con esto?». Para que el título viaje, su `Text` necesita
`Modifier.tituloViajero(id, vista)` y ocupar solo su ancho, sin `weight`.

## Datos

- `Estudios.kt`: el modelo y toda la lógica, sin Android, para poder probarla.
  `Cuaderno` es inmutable: cada cambio devuelve una copia.
- `AlmacenEstudios.kt`: lo guarda en `filesDir/estudios.json`. Escribe aparte y
  renombra; si no puede leer el archivo lo aparta como `.ilegible` en vez de
  pisarlo.
- Los campos nuevos de `Cuaderno` van **al final y con valor por defecto**, para
  que los archivos de versiones anteriores se sigan abriendo.
- Nada de esto está en la caché: las descargas y sus borrados no lo tocan.

## Perfil (`AjustesPerfil.kt`, en Ajustes)

Nombre, foto opcional y día de estudio. La foto se elige con el selector del
sistema, que no pide permisos, y se guarda reducida en `filesDir`. Cambiar el día
no mueve los estudios de su semana, solo cambia fechas, textos y avisos.

## Avisos (`Avisos.kt`, `Avisador.kt`, `AjustesAvisos.kt`)

Tres, apagados de serie y cada uno con su hora:

| Aviso | Cuándo | Solo si |
|---|---|---|
| Elegir el tema | la víspera, 19:00 | la semana no tiene tema |
| Día de estudio | ese día, 17:00 | no está terminado |
| Estudio pendiente | al día siguiente, 19:00 | sigue sin terminar y es la misma semana |

- Hay una sola alarma, la del próximo aviso (`proximoAviso`). Se recalcula al
  cambiar el cuaderno, al sonar, al reiniciar, al actualizar la app y al cambiar
  la hora.
- El permiso de notificaciones se pide al encender el primero. Si está denegado,
  Ajustes lo dice y ofrece activarlo.
- En móviles con HyperOS o MIUI puede hacer falta activar «Inicio automático» y
  quitar las restricciones de batería.
- Al pulsar un aviso se abre la pestaña Estudio.
