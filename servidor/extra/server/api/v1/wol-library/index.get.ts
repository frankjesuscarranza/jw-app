import { z } from 'zod'

defineRouteMeta({
  openAPI: {
    description:
      'List a shelf of the Watchtower Online Library or the table of contents of a publication. With an empty path, the root of the library. Same JSON the JW App builds on-device in integrated mode.',
    operationId: 'getWolLibrary',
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
        description: 'The /xx/wol/(library|publication)/… path of an entry; empty for the root.',
        example: '/es/wol/library/r4/lp-s/biblioteca/libros/razonamiento-rs',
        in: 'query',
        name: 'path',
        required: false,
        schema: { type: 'string' }
      }
    ],
    responses: {
      200: { description: 'Successful response.' },
      400: { $ref: '#/components/responses/400' },
      404: { $ref: '#/components/responses/404' }
    },
    summary: 'List a shelf of the online library.',
    tags: ['Library']
  }
})

const querySchema = z.object({
  langwritten: jwLangCodeSchema.optional().default('E'),
  // Solo estanterías e índices de publicaciones, y sin salirse de su ruta.
  path: z
    .string()
    .max(400)
    .refine((p) => !p || (RUTA_DE_INDICE.test(p) && !/\.\.|%2e/i.test(p)), 'Invalid library path')
    .optional()
    .default('')
})

export default defineLoggedEventHandler(async (event) => {
  const { langwritten, path } = parseQuery(event, querySchema)

  return apiSuccess(await wolLibraryService.getIndex(langwritten, path))
})
