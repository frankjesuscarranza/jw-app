import { z } from 'zod'

defineRouteMeta({
  openAPI: {
    description:
      'Get the quoted extract of a publication citation from the Watchtower Online Library: the cited paragraphs of lmd, th, rr, w, it…, cleaned of review questions, answer fields, paragraph numbers and links. Same JSON the JW App builds on-device in integrated mode.',
    operationId: 'getWolExtract',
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
        description: 'The /wol/pc/… citation path, as found in the meetings program links.',
        example: '/wol/pc/r4/lp-s/202026408/5/0',
        in: 'query',
        name: 'path',
        required: true,
        schema: { type: 'string' }
      }
    ],
    responses: {
      200: { description: 'Successful response.' },
      400: { $ref: '#/components/responses/400' },
      404: { $ref: '#/components/responses/404' }
    },
    summary: 'Get the extract of a publication citation.',
    tags: ['Meetings']
  }
})

const querySchema = z.object({
  langwritten: jwLangCodeSchema.optional().default('E'),
  // Solo citas de publicación: ni documentos enteros ni otras rutas de wol.
  path: z.string().startsWith('/wol/pc/').max(200)
})

export default defineLoggedEventHandler(async (event) => {
  const { langwritten, path } = parseQuery(event, querySchema)

  return apiSuccess(await wolExtractService.getExtract(langwritten, path))
})
