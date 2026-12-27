import { z } from 'zod'

defineRouteMeta({
  openAPI: {
    description:
      'Get the link to the article in the Watchtower Online Library that the daily text comment of a day is taken from.',
    operationId: 'getDailyTextSource',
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
        description: 'The date in ISO format.',
        example: '2026-12-26',
        in: 'query',
        name: 'date',
        required: true,
        schema: { format: 'date', type: 'string' }
      }
    ],
    responses: {
      200: { description: 'Successful response.' },
      400: { $ref: '#/components/responses/400' },
      404: { $ref: '#/components/responses/404' }
    },
    summary: 'Get the source article of a daily text.',
    tags: ['Daily text']
  }
})

const querySchema = z.object({
  date: isoDateSchema,
  langwritten: jwLangCodeSchema.optional().default('E')
})

export default defineLoggedEventHandler(async (event) => {
  const { date, langwritten } = parseQuery(event, querySchema)

  return apiSuccess(await dailyTextService.getSourceLink(langwritten, date))
})
