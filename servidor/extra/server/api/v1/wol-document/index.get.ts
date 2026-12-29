import { z } from 'zod'

defineRouteMeta({
  openAPI: {
    description:
      'Get a whole chapter or article of the Watchtower Online Library as clean blocks (paragraphs, headings, lists, boxes, tables, pictures). Same JSON the JW App builds on-device in integrated mode.',
    operationId: 'getWolDocument',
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
        description: 'The /wol/d/… or /wol/tc/… path of the document.',
        example: '/wol/d/r4/lp-s/1101989206',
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
    summary: 'Get a document of the online library.',
    tags: ['Library']
  }
})

const querySchema = z.object({
  langwritten: jwLangCodeSchema.optional().default('E'),
  // Solo documentos y entradas de los índices impresos.
  path: z
    .string()
    .regex(/^\/wol\/(?:d|tc)\/[\w/-]+$/)
    .max(200)
})

export default defineLoggedEventHandler(async (event) => {
  const { langwritten, path } = parseQuery(event, querySchema)

  return apiSuccess(await wolLibraryService.getDocument(langwritten, path))
})
