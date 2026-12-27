import { z } from 'zod'

const routeSchema = z.strictObject({
  book: bibleBookNrSchema,
  symbol: jwLangSymbolSchema
})

defineRouteMeta({
  openAPI: {
    description:
      'Get a whole Bible book in one response: every chapter plus the book information. Made for bulk downloads, so clients do not need one request per chapter.',
    operationId: 'getBibleBookPack',
    parameters: [
      { $ref: '#/components/parameters/LangSymbol' },
      { $ref: '#/components/parameters/BibleBook' }
    ],
    responses: {
      200: { description: 'Successful response.' },
      400: { $ref: '#/components/responses/400' },
      404: { $ref: '#/components/responses/404' }
    },
    summary: 'Get a whole Bible book.',
    tags: ['Bible']
  }
})

// Paquete por libro: el upstream (jw.org) sirve por capítulo y el repositorio del
// clon ya cachea cada uno 30 días, así que empaquetar aquí no repite trabajo.
export default defineLoggedEventHandler(async (event) => {
  const { book, symbol } = parseRouteParams(event, routeSchema)

  const books = await bibleService.getBooks(symbol)
  const chapterCount = Number(books?.[book]?.chapterCount ?? 0)
  if (!chapterCount) {
    throw createError({
      statusCode: 404,
      statusMessage: `Book ${book} not found for locale '${symbol}'`
    })
  }

  const chapters: Record<string, unknown> = {}
  const lote = 5
  for (let inicio = 1; inicio <= chapterCount; inicio += lote) {
    const numeros: number[] = []
    for (let c = inicio; c < inicio + lote && c <= chapterCount; c++) numeros.push(c)
    const resultados = await Promise.all(
      numeros.map((chapter) => bibleService.getChapter({ book, chapter, locale: symbol }))
    )
    numeros.forEach((c, i) => {
      chapters[String(c)] = resultados[i]
    })
  }

  const info = await bibleInfoService.getBookInfo(symbol, book).catch(() => null)

  return apiSuccess({ chapters, info })
})
