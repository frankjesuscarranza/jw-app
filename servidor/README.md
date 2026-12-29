# Servidor (opcional)

La app funciona sin esto: de serie usa el **modo integrado**, que saca el contenido
directamente de jw.org. Montar un servidor propio es opcional (Ajustes → Servidor →
Personalizado): sirve de caché compartida en casa y es la única fuente de la pantalla
de pruebas y de la ruta `bible-pack`.

Copia de lo que hay en `~/jw-api` del servidor de casa (`ssh frank-server`), menos `src/`,
que allí es el clon de <https://github.com/mtdvlpr-org/jw-api>.

- `Dockerfile`, `compose.yaml`: cómo se compila y arranca la API (`http://192.168.1.40:3000`).
- `extra/`: rutas propias que se copian encima del clon al compilar, sin modificarlo.
  - `GET /api/v1/daily-text?langwritten=S&date=AAAA-MM-DD`: texto diario de un día.
  - `GET /api/v1/daily-text/year?langwritten=S&year=AAAA`: todos los textos de un año.
  - `GET /api/v1/daily-text/source?langwritten=S&date=AAAA-MM-DD`: enlace al artículo de la
    Biblioteca en línea del que sale el comentario de ese día (se lo pregunta a wol.jw.org).
  - `GET /api/v1/bible-pack/:symbol/:book`: un libro de la Biblia entero —todos sus
    capítulos y su ficha— en una sola respuesta, para descargas masivas sin una
    petición por capítulo. El clon ya cachea cada capítulo 30 días, así que
    empaquetar no repite trabajo contra jw.org.
  - `GET /api/v1/meetings?langwritten=S&year=AAAA&week=NN`: el programa de
    reuniones de una semana ISO —Vida y Ministerio con sus puntos, duraciones,
    párrafos e ilustraciones, y el artículo de estudio de La Atalaya entero—
    parseado de la Biblioteca en línea (wol.jw.org) en el idioma pedido. Cada punto
    dice además cuáles de sus párrafos son preguntas y qué vídeos cita. Es el
    mismo JSON que la app construye sola en modo integrado (`ReunionesWol.kt`);
    el parser está portado en `extra/server/utils/meetingsWol.ts` y un cambio
    de formato exige tocar los dos y subir la versión de la clave de caché.
  - `GET /api/v1/wol-extract?langwritten=S&path=/wol/pc/…`: el extracto de una
    cita de publicación del programa (lmd, th, rr, w, it…): los párrafos
    citados, limpios, con el título de su publicación. El parser está portado
    de la app (`TextoDiarioWol.extracto`) en `extra/server/utils/wolExtract.ts`.
  - `GET /api/v1/wol-library?langwritten=S&path=`: una estantería de la
    Biblioteca en línea o el índice de una publicación; con `path` vacío, la
    primera pantalla. Cada entrada trae la ruta para pedir la siguiente. Caché
    de un día.
  - `GET /api/v1/wol-document?langwritten=S&path=/wol/d/…`: un capítulo entero,
    en bloques limpios (párrafos, títulos, listas, recuadros, tablas,
    ilustraciones). Caché de 30 días.
  - `GET /api/v1/wol-cite?langwritten=S&path=/wol/bc/…`: el libro, capítulo y
    versículo al que lleva una cita. Caché de 30 días.
    Estas tres dan el mismo JSON que la app en modo integrado. El lector
    (`extra/server/utils/wolLibraryParser.ts`) está portado de
    `BibliotecaWol.kt`: un cambio exige tocar los dos y subir la versión de las
    claves de caché en `wolLibrary.ts`. Si el servidor aún no las tiene, la app
    las resuelve sola.
  - `GET /api/v1/bible-all/:symbol`: **la Biblia entera en una petición**, como
    flujo NDJSON (un JSON por línea): primero una cabecera
    `{"books":{"1":50,…}}` con los capítulos de cada libro, luego una línea por
    capítulo (`{"book":1,"chapter":2,"data":{…}}`) y una con la ficha de cada
    libro (`{"book":1,"info":{…}}`). Las líneas salen según se construyen, así
    que el cliente las guarda una a una sin cargar toda la Biblia en memoria.
    La primera vez se construye contra jw.org (tarda unos minutos); después
    sale de la caché del clon a velocidad de red local. Es lo que usa la app
    para «Descargar la Biblia» cuando tiene servidor configurado; si la ruta
    no existe (servidor viejo), cae sola a `bible-pack`.

Los textos salen del EPUB oficial de «Examinemos las Escrituras todos los días» de ese año.
Las citas bíblicas llegan como enlaces `bible://libro/capítulo/versículo#n`; n es la posición
de la cita en `scriptures`, que trae también el texto de los versículos citados. La referencia
a la publicación de origen («w24.07 25 párrs. 18, 19») va aparte, en `sources`, con el título
del artículo y los párrafos citados.

## Tests

`node --test servidor/pruebas/*.mjs` (Node 24, desde la raíz del repositorio) comprueba
que estas rutas dan lo mismo que la app, sin salir a internet. Cómo funciona, en
[docs/app-android.md](../docs/app-android.md#tests).

## Desplegar desde cero (en cualquier máquina con Docker)

```bash
# 1. Llévate esta carpeta (servidor/) a la máquina, por ejemplo a ~/jw-api
# 2. Dentro, clona la API en src/ (es lo único que no va en el repositorio):
cd ~/jw-api
git clone https://github.com/mtdvlpr-org/jw-api src
# 3. Opcional: atender solo en una IP concreta (si no, atiende en todas):
echo "JW_API_BIND=192.168.1.40" > .env
# 4. Construir y arrancar:
docker compose up -d --build
# 5. Probar:
curl http://localhost:3000/api/v1/daily-text?langwritten=S
```

Actualizar la API más adelante: `cd src && git pull && cd .. && docker compose up -d --build`.
La caché vive en el volumen `datos`, así que reconstruir no la pierde.

## Mantenerlo al día solo

`actualizar.sh` compara lo desplegado con la rama `main` de este repositorio y, si
han cambiado las rutas o la forma de compilar, reconstruye. Un cambio que solo
afecta a la app no reinicia nada. Si no compila, sigue la versión que había; si la
nueva no responde, vuelve a la anterior.

```bash
# Un clon solo con esta carpeta, y la tarea cada 15 minutos:
git clone --depth 1 --filter=blob:none --sparse https://github.com/frankjesuscarranza/jw-app ~/jw-app
git -C ~/jw-app sparse-checkout set servidor
(crontab -l 2>/dev/null; echo '*/15 * * * * $HOME/jw-app/servidor/actualizar.sh >> $HOME/jw-api/actualizar.log 2>&1') | crontab -
```

El servidor de casa (`ssh frank-server`) está así. Para no esperar:
`~/jw-app/servidor/actualizar.sh`. Lo que ha ido haciendo queda en
`~/jw-api/actualizar.log`. Ojo: lo que entra en `main` se despliega solo, así que ahí
solo debe entrar código revisado. `src/` (jw-api, código de otros) se sigue
actualizando a mano.
