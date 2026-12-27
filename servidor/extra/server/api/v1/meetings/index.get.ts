import { z } from 'zod'

defineRouteMeta({
  openAPI: {
    description:
      'Get the meetings program of an ISO week: the Life and Ministry program (sections, numbered points with their duration, paragraphs and illustration, and songs) and the Watchtower study article (theme, song and full body), parsed from the Watchtower Online Library in the requested language. Same JSON the JW App builds on-device in integrated mode.',
    operationId: 'getMeetingsWeek',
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
        description: 'The ISO week-based year.',
        example: 2026,
        in: 'query',
        name: 'year',
        required: true,
        schema: { type: 'integer' }
      },
      {
        description: 'The ISO week number (1-53).',
        example: 52,
        in: 'query',
        name: 'week',
        required: true,
        schema: { type: 'integer' }
      },
      {
        description: 'Client format version marker; ignored by the server.',
        in: 'query',
        name: 'v',
        required: false,
        schema: { type: 'integer' }
      }
    ],
    responses: {
      200: { description: 'Successful response.' },
      400: { $ref: '#/components/responses/400' },
      404: { $ref: '#/components/responses/404' }
    },
    summary: 'Get the meetings program of a week.',
    tags: ['Meetings']
  }
})

const querySchema = z.object({
  langwritten: jwLangCodeSchema.optional().default('E'),
  v: z.coerce.number().optional(),
  week: z.coerce.number().int().min(1).max(53),
  year: z.coerce.number().int().min(2000).max(2100)
})

export default defineLoggedEventHandler(async (event) => {
  const { langwritten, year, week } = parseQuery(event, querySchema)

  return apiSuccess(await meetingsWolService.getWeek(langwritten, year, week))
})
