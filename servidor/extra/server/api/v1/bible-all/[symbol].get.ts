import { Readable } from 'node:stream'
import { z } from 'zod'

const routeSchema = z.strictObject({
  symbol: jwLangSymbolSchema
})

defineRouteMeta({
  openAPI: {
    description:
      'Download the whole Bible of a language in ONE request. The response is NDJSON (one JSON per line): first a header line {"books":{"1":50,...}} with the chapter count per book, then one line per chapter {"book":1,"chapter":2,"data":{...}} and one line per book {"book":1,"info":{...}} with its book information. Lines are streamed as they are built, so the client can store them one by one without holding the whole Bible in memory.',
    operationId: 'getBibleAll',
    parameters: [{ $ref: '#/components/parameters/LangSymbol' }],
    responses: {
      200: { description: 'NDJSON stream with the whole Bible.' },
      400: { $ref: '#/components/responses/400' },
      404: { $ref: '#/components/responses/404' }
    },
    summary: 'Get the whole Bible as an NDJSON stream.',
    tags: ['Bible']
  }
})

// La Biblia entera en una petición: el clon cachea cada capítulo 30 días, así que
// la primera vez se construye contra jw.org y las siguientes salen de la caché.
// Se emite línea a línea para que el cliente nunca espere en silencio ni tenga
// que cargar toda la respuesta en memoria.
export default defineLoggedEventHandler(async (event) => {
  const { symbol } = parseRouteParams(event, routeSchema)

  const books = await bibleService.getBooks(symbol)
  const entradas = Object.entries(books ?? {})
  if (!entradas.length) {
    throw createError({
      statusCode: 404,
      statusMessage: `No Bible found for locale '${symbol}'`
    })
  }

  setResponseHeader(event, 'content-type', 'application/x-ndjson; charset=utf-8')

  async function* lineas() {
    const cabecera: Record<string, number> = {}
    for (const [n, libro] of entradas) {
      cabecera[n] = Number((libro as { chapterCount?: unknown }).chapterCount ?? 0)
    }
    yield JSON.stringify({ books: cabecera }) + '\n'

    const lote = 5
    for (const [n] of entradas) {
      const book = Number(n)
      const total = cabecera[n]
      for (let inicio = 1; inicio <= total; inicio += lote) {
        const numeros: number[] = []
        for (let c = inicio; c < inicio + lote && c <= total; c++) numeros.push(c)
        const resultados = await Promise.all(
          numeros.map((chapter) => bibleService.getChapter({ book, chapter, locale: symbol }))
        )
        for (let i = 0; i < numeros.length; i++) {
          yield JSON.stringify({ book, chapter: numeros[i], data: resultados[i] }) + '\n'
        }
      }
      const info = await bibleInfoService.getBookInfo(symbol, book).catch(() => null)
      yield JSON.stringify({ book, info }) + '\n'
    }
  }

  return Readable.from(lineas())
})
