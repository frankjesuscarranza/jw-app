import { z } from 'zod'

defineRouteMeta({
  openAPI: {
    description:
      'Get the book, chapter and verse a scripture citation of the Watchtower Online Library points to, even when its text is just a verse number.',
    operationId: 'getWolCite',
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
        description: 'The /wol/bc/… citation path, as found in the text of a document.',
        example: '/wol/bc/r4/lp-s/1101989206/1/0',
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
    summary: 'Resolve a scripture citation of the online library.',
    tags: ['Library']
  }
})

const querySchema = z.object({
  langwritten: jwLangCodeSchema.optional().default('E'),
  // Solo citas bíblicas.
  path: z
    .string()
    .regex(/^\/wol\/bc\/[\w/-]+$/)
    .max(200)
})

export default defineLoggedEventHandler(async (event) => {
  const { langwritten, path } = parseQuery(event, querySchema)

  return apiSuccess(await wolLibraryService.getCite(langwritten, path))
})
