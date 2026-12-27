import { z } from 'zod'

defineRouteMeta({
  openAPI: {
    description:
      'Get the daily text (Examining the Scriptures Daily) of a single day. Scripture citations are links of the form bible://book/chapter/verse#n, where n is the index of the citation in `scriptures`, which carries the text of the cited verses.',
    operationId: 'getDailyText',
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
        description: 'The date in ISO format. Defaults to today (server time).',
        example: '2026-12-26',
        in: 'query',
        name: 'date',
        required: false,
        schema: { format: 'date', type: 'string' }
      }
    ],
    responses: {
      200: { description: 'Successful response.' },
      400: { $ref: '#/components/responses/400' },
      404: { $ref: '#/components/responses/404' }
    },
    summary: 'Get the daily text of a day.',
    tags: ['Daily text']
  }
})

const querySchema = z.object({
  date: isoDateSchema.optional(),
  langwritten: jwLangCodeSchema.optional().default('E')
})

export default defineLoggedEventHandler(async (event) => {
  const { date, langwritten } = parseQuery(event, querySchema)

  const now = new Date()
  const today = [
    now.getFullYear(),
    String(now.getMonth() + 1).padStart(2, '0'),
    String(now.getDate()).padStart(2, '0')
  ].join('-')

  return apiSuccess(await dailyTextService.getDay(langwritten, date ?? today))
})
