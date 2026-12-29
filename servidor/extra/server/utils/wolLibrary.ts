import { wolRepository } from '#server/repository/wol'

/**
 * La Biblioteca en línea (wol.jw.org) para la app: estanterías, capítulos y destino
 * de las citas. Mismo resultado que la app en modo integrado (`FuentesDirectas.kt` y
 * `BibliotecaWol.kt`): si se cambia allí, cambiarlo aquí y subir la versión de las
 * claves de caché.
 */

const DIA = 60 * 60 * 24
/** La clase con la que wol marca las canciones: su texto se pinta verso a verso. */
const CLASE_DE_CANCION = 'docClass-31'
const VERSICULO_DE_WOL = /#v=(\d+):(\d+):(\d+)/
const AGENTE = 'Mozilla/5.0 (compatible; JW-API/1.0)'

/** El servidor de wol, el idioma y la biblioteca que tocan a un código de idioma. */
const partesDeWol = async (langwritten: JwLangCode) => {
  const home = (await wolRepository.fetchHomepage(langwritten)).url
  const partes = /^(https:\/\/[^/]+)\/([^/]+)\/wol\/h\/([^?#]+?)\/?$/.exec(home)
  if (!partes) throw apiInternalError(`Unexpected WOL homepage '${home}'`)
  return { biblioteca: partes[3] ?? '', host: partes[1] ?? '', locale: partes[2] ?? '' }
}

const pedirJson = <T>(url: string) =>
  $fetch<T>(url, {
    headers: {
      Accept: 'application/json',
      'User-Agent': AGENTE,
      'X-Requested-With': 'XMLHttpRequest'
    }
  })

const primerDestino = async (url: string) =>
  (await pedirJson<{ items?: { url?: string }[] }>(url)).items?.[0]?.url ?? ''

/** Una estantería o el índice de una publicación. Un día: cada mes salen números nuevos. */
const fetchIndex = defineCachedFunction(
  async (langwritten: JwLangCode, path: string): Promise<WolIndex> => {
    try {
      const { biblioteca, host, locale } = await partesDeWol(langwritten)
      // `new URL` codifica las tildes de las secciones sin tocar lo ya codificado.
      const url = new URL(path || `/${locale}/wol/library/${biblioteca}`, host).href
      const pagina = await $fetch<string>(url, {
        headers: { 'User-Agent': AGENTE },
        responseType: 'text'
      })
      const indice = indiceDeBiblioteca(pagina, host)
      if (!indice.entries.length) throw apiNotFoundError(`Nothing found at '${path}'`)
      return indice
    } catch (error) {
      throw toFetchApiError(error, {
        notFoundMessage: `Nothing found at '${path}'`,
        serviceName: 'WOL'
      })
    }
  },
  {
    getKey: (langwritten: JwLangCode, path: string) => `v1-${langwritten}-${path}`,
    maxAge: DIA,
    name: 'wolLibraryService.fetchIndex'
  }
)

/** Un capítulo entero. Las entradas de los índices impresos (`/wol/tc/`) llevan al suyo. */
const fetchDocument = defineCachedFunction(
  async (
    langwritten: JwLangCode,
    path: string
  ): Promise<{ blocks: WolBlock[]; location: string; path: string; title: string }> => {
    try {
      const { host } = await partesDeWol(langwritten)
      const destino = path.startsWith('/wol/d/')
        ? path
        : ((await primerDestino(`${host}${path}`)).split('#')[0] ?? '')
      if (!destino.startsWith('/wol/d/')) throw apiNotFoundError(`No document found at '${path}'`)

      const doc = await pedirJson<{
        articleClasses?: string
        content?: string
        location?: string
        title?: string
      }>(`${host}${destino}`)
      const title = textoPlano(doc.title ?? '')
      const esCancion = (doc.articleClasses ?? '').split(' ').includes(CLASE_DE_CANCION)
      const blocks = capituloDeDocumento(doc.content ?? '', title, host, esCancion)
      if (!blocks.length) throw apiNotFoundError(`No document found at '${path}'`)
      return { blocks, location: textoPlano(doc.location ?? ''), path: destino, title }
    } catch (error) {
      throw toFetchApiError(error, {
        notFoundMessage: `No document found at '${path}'`,
        serviceName: 'WOL'
      })
    }
  },
  {
    getKey: (langwritten: JwLangCode, path: string) => `v1-${langwritten}-${path}`,
    maxAge: DIA * 30,
    name: 'wolLibraryService.fetchDocument'
  }
)

/** El libro, capítulo y versículo de una cita, aunque su texto sea solo «40, 41». */
const fetchCite = defineCachedFunction(
  async (
    langwritten: JwLangCode,
    path: string
  ): Promise<{ book: number; chapter: number; verse: number }> => {
    try {
      const { host } = await partesDeWol(langwritten)
      const cita = VERSICULO_DE_WOL.exec(await primerDestino(`${host}${path}`))
      if (!cita) throw apiNotFoundError(`No scripture found at '${path}'`)
      return { book: Number(cita[1]), chapter: Number(cita[2]), verse: Number(cita[3]) }
    } catch (error) {
      throw toFetchApiError(error, {
        notFoundMessage: `No scripture found at '${path}'`,
        serviceName: 'WOL'
      })
    }
  },
  {
    getKey: (langwritten: JwLangCode, path: string) => `v1-${langwritten}-${path}`,
    maxAge: DIA * 30,
    name: 'wolLibraryService.fetchCite'
  }
)

export const wolLibraryService = {
  getCite: (langwritten: JwLangCode, path: string) => fetchCite(langwritten, path),
  getDocument: (langwritten: JwLangCode, path: string) => fetchDocument(langwritten, path),
  getIndex: (langwritten: JwLangCode, path: string) => fetchIndex(langwritten, path)
}
