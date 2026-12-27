import { z } from 'zod'

defineRouteMeta({
  openAPI: {
    description:
      'Get every daily text of a year in one response, for offline use. Scripture citations are links of the form bible://book/chapter/verse#n, where n is the index of the citation in `scriptures`, which carries the text of the cited verses.',
    operationId: 'getDailyTextYear',
    parameters: [
      {
        description: 'A JW language code.',
        example: 'S',
        in: 'query',
        name: 'langwritten',
        required: false,
        schema: { default: 'E', type: 'string' }
      },
      {
        description: 'The year. Defaults to the current year.',
        example: 2026,
        in: 'query',
        name: 'year',
        required: false,
        schema: { type: 'integer' }
      }
    ],
    responses: {
      200: { description: 'Successful response.' },
      400: { $ref: '#/components/responses/400' },
      404: { $ref: '#/components/responses/404' }
    },
    summary: 'Get the daily texts of a whole year.',
    tags: ['Daily text']
  }
})

export default defineLoggedEventHandler(async (event) => {
  const currentYear = new Date().getFullYear()

  const querySchema = z.object({
    langwritten: jwLangCodeSchema.optional().default('E'),
    year: yearSchema
      .min(2020)
      .max(currentYear + 1)
      .optional()
      .default(currentYear)
  })

  const { langwritten, year } = parseQuery(event, querySchema)

  return apiSuccess(await dailyTextService.getYear(langwritten, year))
})
