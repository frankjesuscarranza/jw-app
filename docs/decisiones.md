# Decisiones del proyecto

Por qué las cosas son como son. Añade aquí cada decisión de peso (una sección
corta: qué se decidió y por qué) para que nadie la deshaga sin saberlo.

## El repo se divide por tecnología, no por dispositivo (dic 2026)

Tablet y móvil Android son la misma app: Compose se adapta al tamaño de
pantalla. Carpetas `tablet/` y `mobile/` duplicarían todo. Cuando llegue el PC
tendrá su carpeta, idealmente con Compose Multiplatform, y ese será el momento
de reorganizar en módulo común + uno por plataforma.

## Compatibilidad y rendimiento son las dos prioridades (dic 2026)

Toda decisión técnica se mide primero contra ellas. Nada de trabajo repetido:
los parseos caros se guardan (bloques de capítulo, HTML del texto diario) y las
animaciones continuas van en fase de dibujo.

## Commits: Conventional Commits en inglés (dic 2026)

`tipo(ámbito): resumen` (`feat`, `fix`, `perf`, `refactor`, `style`, `docs`,
`test`, `chore`); el cuerpo puede ir en español. El resto del proyecto, código
y textos incluidos, sigue en español.

## La app es una plataforma privada con colaboradores de solo lectura (dic 2026)

El repo vive en la organización gratuita `jw-app-platform` para poder invitar
lectores que abren pull requests desde forks privados pero no pueden pushear.
Desde la 0.5.1, cada versión tiene su **release propia con notas** (durante la
0.5 el APK se reemplazaba con `--clobber` en la misma release). El número de
versión va en `android/app/build.gradle.kts` (versionName y versionCode) y se
muestra en Ajustes, arriba a la derecha.

## La Biblia se descarga por idioma, sustituyendo lo suelto (dic 2026)

La caché va en `cacheDir/api2/biblia-<idioma>` para medirla y borrarla por
idioma desde Descargas. «Descargar la Biblia entera» borra antes la carpeta del
idioma: la copia completa sustituye a los capítulos sueltos. La descarga pide
libros empaquetados (ruta propia `bible-pack` del servidor) en vez de capítulo
a capítulo: 67 peticiones en lugar de 1255, que además chocaban con el límite
de peticiones del servidor (150 por ventana, el motivo de la primera descarga
fallida). El servidor por
defecto es el de casa; la URL es configurable y a medio plazo las apps harán
ese trabajo solas.

## Tema: Alba, claro de serie y oscuro a elección (dic 2026)

Se eligió la paleta «Alba» (lino/tinta/lapislázuli/dorado) para toda la app. Al
principio era el único tema; ahora hay también «Alba de noche», para leer con poca
luz, que se elige en Ajustes. De serie sigue el claro, y no «como el dispositivo»:
quien ya usa la app no tiene por qué encontrársela cambiada al actualizar.

## Un solo tamaño de letra para toda la app (dic 2026)

Antes solo cambiaba la letra de la Biblia. Ahora un único valor vale para todo lo que
se lee, en vez de uno por pantalla: quien necesita la letra grande la necesita en todas
partes. Los menús y botones no crecen con él; para eso está el ajuste del sistema.

## La burbuja de una cita se queda hasta que se cierra (dic 2026)

Al principio se iba al levantar el dedo. Con un texto de varias líneas eso obligaba a
leer con la mano puesta en la pantalla, y no dejaba copiarlo. Con ratón sí se va sola,
porque ahí apartar el puntero no cuesta nada.

## En pantalla estrecha, tocar un versículo solo lo marca (dic 2026)

Las notas se abren con su botón. Que salieran solas al primer toque tapaba el
capítulo y hacía imposible marcar un segundo versículo.

## El estudio personal vive solo en el dispositivo (dic 2026)

Las notas de estudio son privadas. No hay cuentas ni servidor: un perfil por
dispositivo. De jw.org solo se guardan enlaces, nunca su contenido.

## La constancia cuenta semanas, no días (dic 2026)

El objetivo es estudiar una vez por semana. Una semana perdida es una pausa y la
cuenta solo vuelve a empezar tras tres seguidas, para que un tropiezo no
desanime. Por eso los estudios se guardan por semana y no por fecha: cambiar el
día de estudio no mueve ninguno.

## Los avisos usan una sola alarma, no exacta (dic 2026)

Las alarmas exactas piden un permiso especial y gastan más batería, y aquí unos
minutos de retraso no importan. Solo se programa el próximo aviso.

## El core no lleva animaciones; el movimiento es de cada fork (dic 2026)

El core pone la función: pantallas, datos, descargas y rendimiento. Todo
movimiento (fundidos, empujes, pulsos, scroll suave, iconos que crecen,
títulos que viajan, desenfoques) se quitó del core para que cada fork le dé
su propia personalidad sin pelearse con la del repositorio. Las animaciones
clásicas del proyecto siguen vivas en el fork personal de Frank
(`frankjesuscarranza/jw-app`), restauradas con un revert del commit
`refactor(ui): strip the classic motion from the core`. Los velos de
legibilidad (gradientes ligados al scroll) no se consideran animación y se
quedan en el core.

## Reuniones entra en el core con el programa semanal de wol (dic 2026)

Reuniones deja de ser sección libre (revisa la decisión de abajo): la pestaña
enseña la semana de lunes a domingo con sus dos apartados, Vida y Ministerio
y el estudio de La Atalaya. El contenido sale de la Biblioteca en línea
(wol.jw.org), el mismo camino que ya usa el texto diario catalán, así que no
añade dependencias nuevas: la página semanal da los dos documentos con los
títulos en el idioma de la app, y cada uno se baja como JSON y se parsea con
regex constantes y tests sobre HTML real. Estudio sigue siendo lienzo libre.

## Estudio y Reuniones son secciones libres: el core no las desarrolla (dic 2026, revisada)

El core trae las cinco pestañas, pero Estudio y Reuniones muestran solo
«Desarrolla tu propia versión» (`ui/PorDesarrollar.kt`): son lienzos para que
cada fork construya ahí lo suyo. La pestaña Estudio que llegó con el PR #1
(organizador semanal, perfil, avisos) salió del core junto con sus permisos
de notificaciones, su receiver y sus textos; quien la quiera, que la
desarrolle en su fork. Así el core se mantiene pequeño: texto diario,
Biblia, descargas y ajustes.

## La Biblioteca es la de wol, leída dentro de la app (dic 2026)

Sustituye al catálogo curado de abajo, que se quedaba en quince PDF. Muchas
publicaciones no tienen PDF (*Razonamiento*, *Proclamadores*…) y solo están en
la Biblioteca en línea, así que la app navega su catálogo y pinta los capítulos
con sus propias pantallas, sin páginas web incrustadas: mismo aspecto, citas
que abren la Biblia de la app y buen rendimiento en tabletas modestas. No hace
falta el `catalog.db` de JW Library: se leen las mismas páginas que ve
cualquiera, una a una y según se abren, y se guardan en la caché del
dispositivo. No hay descarga masiva a propósito (wol pide ir despacio) y ni el
repositorio ni el servidor redistribuyen contenido. Los PDF se conservan en su
propio recuadro.

Con servidor propio, manda el servidor; si no conoce todavía estas rutas, la app
las resuelve sola. Así una versión nueva de la app no obliga a actualizar el
servidor el mismo día.

## La Biblioteca va en el core, con catálogo curado (dic 2026, revisada)

La pestaña Biblioteca (publicaciones con portada y PDF descargable) es
funcionalidad básica, así que vive en el core. El catálogo es una lista fija
de símbolos en el código, no un catálogo navegable de jw.org: lo segundo
exigiría el catalog.db de JW Library y se descartó por peso y complejidad.
Los datos de cada símbolo vienen del servidor (`pub-media/publication`), y
el PDF se descarga directo de jw.org: el repositorio y el servidor siguen
sin redistribuir contenido.

## Un solo repositorio público, con las animaciones en main (dic 2026)

Se deshace el modelo «core sin animaciones + forks»: era más burocracia que
beneficio. Queda un único repositorio, público, en la cuenta de Frank
(`frankjesuscarranza/jw-app`), con una sola rama de verdad (`main`) que lleva
las animaciones clásicas de la app. La organización `jw-app-platform` y el
fork personal desaparecen. Estudio y Reuniones siguen siendo secciones libres
(«Desarrolla tu propia versión»): quien quiera algo muy suyo, que forkee en
GitHub como en cualquier proyecto.

## La app no depende de ningún servidor: modo integrado por defecto (dic 2026)

La app saca el contenido directamente de jw.org (`FuentesDirectas`): el mismo
trabajo que hace la jw-api, portado a Kotlin, produciendo el mismo JSON. Así
cualquiera instala la app y funciona, sin montar nada. El servidor propio pasa
a ser opcional (Ajustes → Servidor → Personalizado): aporta caché compartida,
la pantalla de pruebas y la ruta `bible-pack` (descarga en paquetes por libro;
en modo integrado la descarga completa va capítulo a capítulo, con calma). La
caché guarda las rutas de la API con una clave común a ambos modos (`api:<ruta>`),
porque el JSON es el mismo salga de donde salga: cambiar de modo no pierde lo
descargado.

## La Biblia se descarga en bloque, no capítulo a capítulo (dic 2026)

Descargar la Biblia pidiendo cada capítulo eran más de 1200 peticiones a
jw.org y varios minutos. Ahora: con servidor propio, la ruta `bible-all`
sirve la Biblia entera en UNA petición (flujo NDJSON línea a línea, sin
cargarla en memoria), con `bible-pack` (67 peticiones) de repuesto; en modo
integrado, una cola de trozos de hasta 12 capítulos aprovecha el máximo que
da la API de datos de jw.org (12 rangos por petición, ~1,2 MB por
respuesta: unas 50 peticiones). El JSON de cada capítulo sembrado es
idéntico al de pedirlo suelto, así que el lector no distingue de dónde
vino. Todo-o-nada se mantiene: sin los 66 libros completos no hay marca de
descarga.

## Los vídeos los reproduce el sistema, no una biblioteca propia (dic 2026)

Un reproductor empaquetado (ExoPlayer, VLC, FFmpeg) suma entre 2 y más de 50 MB para
algo que cada sistema ya sabe hacer, y con el descodificador del propio aparato, que en
los modestos es lo que va fino. Así que: `VideoView` en Android, sin añadir nada; y en el
PC, `composemediaplayer` (0,8 MB), que usa GStreamer en Linux y Media Foundation en
Windows. El precio está en Linux: hay distribuciones que no traen `gst-plugins-good` o
`gst-libav`. La app lo comprueba antes de empezar, dice cuál falta y ofrece el navegador.

## La barra de arriba en azul, la de abajo no (dic 2026)

Con todo en color papel no se veía de un vistazo qué era barra y qué era contenido. Ahora
la de arriba y los títulos de paneles y burbujas van en lapislázuli con letras blancas. Se
probó también la de pestañas entera en azul y se descartó: dos franjas azules pesan
demasiado. Abajo solo va en azul la pestaña elegida.

## Las portadas que faltan las busca la app, no el servidor (dic 2026)

La Biblioteca en línea no enseña la portada de muchas publicaciones que sí la tienen en
jw.org. Se podían haber añadido a la respuesta del servidor, pero entonces quien tuviera
uno sin actualizar seguiría sin verlas, y el servidor tendría que comprobar cada imagen
antes de darla. La dirección se deduce del símbolo, así que la app la prueba al pintar la
fila y, si no llega, pone el icono.

## El APK se publica optimizado, pero sin cambiar nombres (dic 2026)

R8 quita lo que no se usa y deja el APK en 2,8 MB en vez de 11,3; con el perfil
(`baseline-prof.txt`) Android compila nuestro código al instalar en lugar de ir
aprendiéndolo. Los nombres no se ofuscan (`-dontobfuscate`): el código es público, los
errores se siguen leyendo y hay nombres de enumerados guardados en los ajustes de la gente,
que con otro nombre se perderían.

## La app de Linux espera un momento antes de apagarse (dic 2026)

Unas 5 de cada 100 veces, al cerrar la ventana el proceso se quedaba vivo, sin ventana y con
unos 440 MB. Java se apagaba mientras atendía un aviso tardío de X11 y libGLX esperaba para
siempre su candado. Ni `exitProcess` ni `halt` lo evitan, porque los dos pasan por ahí; lo
que funciona es recoger los avisos pendientes antes de salir (`vaciarAvisosDeVentana`, en
`Main.kt`): 0 de 100. Cuesta una décima, ya sin ventana. En Windows no hay X11 y no hace falta.

## El Java que va dentro de la app de PC lleva sus idiomas (dic 2026)

El paquete solo incluye los módulos de Java que se le piden. Sin `jdk.localedata`, los días y
los meses salen en inglés («Tue 29 de Dec»), y solo en la app publicada: con
`:desktop:run` se usa el Java completo y no se ve. Se añade con solo español, catalán e
inglés, que es 1 MB. También en Linux, `-XX:TrimNativeHeapInterval` devuelve al sistema la
memoria nativa que ya no se usa: tras un rato de uso, unos 410 MB en vez de 570.

Un archivo de clases precargadas (CDS) se probó y se descartó: ahorra 40 ms de 1.200.
