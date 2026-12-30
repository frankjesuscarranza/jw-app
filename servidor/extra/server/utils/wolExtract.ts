import { wolRepository } from '#server/repository/wol'

/**
 * El extracto de una cita de publicación (`/wol/pc/…`): los párrafos citados
 * de lmd, th, rr, w, it…, limpios de preguntas, campos de respuesta, números
 * de párrafo y enlaces. Mismo resultado que la app en modo integrado
 * (`TextoDiarioWol.extracto` en Kotlin): si se cambia allí, cambiarlo aquí.
 */

const CUERPO = /<div class="bodyTxt">([\s\S]*)<\/div>/
const CAMPO_DE_FORMULARIO =
  /<(div|label|textarea)[^>]*class="[^"]*(gen-field|screenReaderText)[^"]*"[\s\S]*?<\/\1>/g
const PARRAFO = /<p [^>]*>([\s\S]*?)<\/p>/g
const CLASE_DE_PARRAFO = /<p [^>]*class="([^"]*)"/
const NUMERO_DE_PARRAFO = /<span[^>]*class="parNum"[^>]*>[\s\S]*?<\/sup><\/strong><\/span>\s*/g
const ENLACE = /<a ([^>]*)>([\s\S]*?)<\/a>/g
// «9» en «los versículos 6 y 9»: corto, pero es una cita y no una llamada de nota.
const CITA_CORTA = /href="\/wol\/(?:bc|pc)\//
const SOLO_CIFRAS = /^\d+$/
const ETIQUETAS = /<[^>]+>/g
const ESPACIOS = /[\s ]+/g

const decodeEntities = (text: string) =>
  text
    .replace(/&nbsp;/g, ' ')
    .replace(/ /g, ' ')
    .replace(/&amp;/g, '&')
    .replace(/&quot;/g, '"')
    .replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>')

const stripTags = (html: string) =>
  decodeEntities(html.replace(ETIQUETAS, '')).replace(ESPACIOS, ' ').trim()

/** Los párrafos citados, limpios y sin repetir, en orden. */
export const parrafosDeExtracto = (pcContent: string): string[] => {
  const cuerpo = CUERPO.exec(pcContent)?.[1] ?? pcContent
  const limpio = cuerpo.replace(CAMPO_DE_FORMULARIO, '')
  const parrafos: string[] = []
  for (const p of limpio.matchAll(PARRAFO)) {
    const clase = CLASE_DE_PARRAFO.exec(p[0])?.[1] ?? ''
    if (clase.split(' ').includes('qu')) continue
    const texto = stripTags(
      p[1]
        .replace(NUMERO_DE_PARRAFO, '')
        .replace(ENLACE, (_, attrs: string, inner: string) => {
          const esCita = SOLO_CIFRAS.test(inner) && CITA_CORTA.test(attrs)
          return inner.length <= 2 && !esCita ? '' : inner
        })
    )
      .replace(/\*/g, '')
      .trim()
    if (texto && !parrafos.includes(texto)) parrafos.push(texto)
  }
  return parrafos
}

/** Baja y limpia un extracto; cacheado 30 días: las publicaciones no cambian. */
const fetchExtract = defineCachedFunction(
  async (
    langwritten: JwLangCode,
    path: string
  ): Promise<{ title: string; paragraphs: string[]; pub: string }> => {
    try {
      const home = (await wolRepository.fetchHomepage(langwritten)).url
      const host = /^(https:\/\/[^/]+)\//.exec(home)?.[1]
      if (!host) throw apiInternalError(`Unexpected WOL homepage '${home}'`)

      const doc = await $fetch<{
        items: { title?: string; content?: string; publicationTitle?: string }[]
      }>(
        `${host}${path}`,
        {
          headers: {
            Accept: 'application/json',
            'User-Agent': 'Mozilla/5.0 (compatible; JW-API/1.0)',
            'X-Requested-With': 'XMLHttpRequest'
          }
        }
      )
      const item = doc.items?.[0]
      if (!item?.content) throw apiNotFoundError(`No extract found at '${path}'`)
      return {
        title: item.title ?? '',
        paragraphs: parrafosDeExtracto(item.content),
        pub: item.publicationTitle ?? ''
      }
    } catch (error) {
      throw toFetchApiError(error, {
        notFoundMessage: `No extract found at '${path}'`,
        serviceName: 'WOL'
      })
    }
  },
  {
    getKey: (langwritten: JwLangCode, path: string) => `v3-${langwritten}-${path}`,
    maxAge: 60 * 60 * 24 * 30,
    name: 'wolExtractService.fetchExtract'
  }
)

/** El extracto de una cita de publicación, como lo espera la app. */
export const wolExtractService = {
  getExtract: (langwritten: JwLangCode, path: string) => fetchExtract(langwritten, path)
}
