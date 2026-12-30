/**
 * El servidor y la app en modo integrado deben dar el mismo JSON. Aquí se ejecuta el
 * código del servidor, y `ParidadConElServidorTest` (Kotlin) hace lo mismo con el de la
 * app: los dos se comparan con los archivos de `esperado/`, sin salir a internet.
 *
 *   node --test servidor/pruebas/*.mjs            comprueba
 *   ACTUALIZAR=1 node --test servidor/pruebas/*.mjs   reescribe lo esperado (mirar el diff)
 */
import assert from 'node:assert/strict'
import { createHash } from 'node:crypto'
import { existsSync, readFileSync, writeFileSync } from 'node:fs'
import { registerHooks } from 'node:module'
import { test } from 'node:test'

const aqui = (ruta) => new URL(ruta, import.meta.url)
const leer = (ruta) => readFileSync(aqui(ruta), 'utf8')
const datos = JSON.parse(leer('casos.json'))
const actualizar = process.env.ACTUALIZAR === '1'

// ── Lo que Nitro pone a mano en el servidor de verdad ──

registerHooks({
  resolve: (nombre, contexto, seguir) =>
    nombre === '#server/repository/wol'
      ? {
          shortCircuit: true,
          url: 'data:text/javascript,export const wolRepository={fetchHomepage:async()=>({url:"https://wol.jw.org/es/wol/h/r4/lp-s"})}'
        }
      : seguir(nombre, contexto)
})

const responder = (url) => {
  const r = datos.red[url]
  if (!r) throw new Error(`sin red: ${url}`)
  if (r.html) return leer(r.html)
  const json = structuredClone(r.json)
  if (r.content) json.content = leer(r.content)
  if (r.contentDelItem) json.items[0].content = leer(r.contentDelItem)
  return json
}

Object.assign(globalThis, {
  $fetch: async (url) => responder(url),
  apiInternalError: (mensaje) => new Error(mensaje),
  apiNotFoundError: (mensaje) => new Error(mensaje),
  defineCachedFunction: (funcion) => funcion,
  toFetchApiError: (error) => error
})

const utiles = '../extra/server/utils/'
Object.assign(globalThis, await import(aqui(`${utiles}wolLibraryParser.ts`)))
const servicios = {
  ...(await import(aqui(`${utiles}wolLibrary.ts`))),
  ...(await import(aqui(`${utiles}wolExtract.ts`))),
  ...(await import(aqui(`${utiles}meetingsWol.ts`)))
}

// ── Comparación ──

/** Una línea por dato, sin lo vacío: la app no escribe los campos por defecto. */
const lineas = (valor, camino = '') => {
  if (valor === null || valor === undefined || valor === '' || valor === 0 || valor === false) return []
  if (typeof valor !== 'object') return [`${camino}=${valor}`]
  const partes = Array.isArray(valor)
    ? [`${camino}#=${valor.length}`, ...valor.flatMap((v, i) => lineas(v, `${camino}[${i}]`))]
    : Object.keys(valor).sort().flatMap((k) => lineas(valor[k], `${camino}.${k}`))
  return Array.isArray(valor) && valor.length === 0 ? [] : partes
}

for (const caso of datos.casos) {
  test(`el servidor da lo esperado: ${caso.nombre}`, async () => {
    const [servicio, metodo] = caso.servicio.split('.')
    const real = await servicios[servicio][metodo]('S', caso.ruta)
    const archivo = `esperado/${caso.igualQue ?? caso.nombre}.json`
    if (actualizar && !caso.igualQue) writeFileSync(aqui(archivo), `${JSON.stringify(real, null, 2)}\n`)
    assert.ok(existsSync(aqui(archivo)), `falta ${archivo}`)
    assert.deepEqual(lineas(real), lineas(JSON.parse(leer(archivo))))
  })
}

// De las reuniones solo se guarda una huella: así no se copia aquí su contenido.
test('el servidor da lo esperado: reuniones', async () => {
  const { anio, semana, huella } = datos.reuniones
  const semanaEntera = await servicios.meetingsWolService.getWeek('S', anio, semana)
  assert.ok(semanaEntera.vm.length > 10 && semanaEntera.wt.body.length > 10)
  const real = createHash('sha256').update(lineas(semanaEntera).join('\n')).digest('hex')
  if (actualizar) {
    writeFileSync(aqui('casos.json'), leer('casos.json').replace(/"huella": "[^"]*"/, `"huella": "${real}"`))
  } else assert.equal(real, huella)
})

// La ficha de los libros de la Biblia: cada idioma escribe a su manera las fechas y las listas.
test('el servidor da lo esperado: fichas de los libros en los tres idiomas', async () => {
  const lector = await import(aqui(`${utiles}bibleInfoParser.ts`))
  const real = Object.fromEntries(
    ['es', 'en', 'cat'].map((idioma) => {
      const html = leer(`muestras/libros-${idioma}.html`)
      return [
        idioma,
        {
          datos: lector.parseBibleBookFacts(html),
          grupos: lector.parseBibleBookGroups(html),
          tabla: lector.parseBibleBooksTable(html)
        }
      ]
    })
  )
  if (actualizar) writeFileSync(aqui('esperado/libros.json'), `${JSON.stringify(real, null, 2)}\n`)
  assert.deepEqual(lineas(real), lineas(JSON.parse(leer('esperado/libros.json'))))
})

test('lo que no existe da error, no una página vacía', async () => {
  await assert.rejects(servicios.wolLibraryService.getIndex('S', '/es/wol/publication/r4/lp-s/nada'))
  await assert.rejects(servicios.wolLibraryService.getDocument('S', '/wol/d/r4/lp-s/0'))
})
