import { z } from 'zod'

const routeSchema = z.strictObject({
  book: bibleBookNrSchema,
  symbol: jwLangSymbolSchema
})

defineRouteMeta({
  openAPI: {
    description:
      'Get information about a Bible book: its group, writer, where and when it was written, the time it covers and, for some books, interesting facts from the Study Bible.',
    operationId: 'getBibleBookInfo',
    parameters: [
      { $ref: '#/components/parameters/LangSymbol' },
      { $ref: '#/components/parameters/BibleBook' }
    ],
    responses: {
      200: { description: 'Successful response.' },
      400: { $ref: '#/components/responses/400' },
      404: { $ref: '#/components/responses/404' }
    },
    summary: 'Get Bible book information.',
    tags: ['Bible']
  }
})

export default defineLoggedEventHandler(async (event) => {
  const { book, symbol } = parseRouteParams(event, routeSchema)

  return apiSuccess(await bibleInfoService.getBookInfo(symbol, book))
})
