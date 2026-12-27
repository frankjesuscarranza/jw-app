import { downloadRepository } from '#server/repository/download'
import { wolRepository } from '#server/repository/wol'

export interface DailyTextYear {
  days: DailyTextDay[]
  langwritten: JwLangCode
  /** Símbolo de la publicación, p. ej. «es26». */
  pub: string
  pubName: string
  year: number
}

/**
 * Descarga el EPUB de «Examinemos las Escrituras todos los días» de un año y saca los
 * textos de todos sus días. Se guarda en caché un día entero: el libro no cambia.
 */
const fetchYear = defineCachedFunction(
  async (langwritten: JwLangCode, year: number): Promise<DailyTextYear> => {
    const pub = `es${String(year).slice(-2)}`
    const publication = await pubMediaService.getPublication({ langwritten, pub })

    const epubUrl = publication.files[langwritten]?.EPUB?.[0]?.file.url
    if (!epubUrl) {
      throw apiNotFoundError(`Daily text book '${pub}' has no EPUB for language '${langwritten}'`)
    }

    // Los nombres y abreviaturas de los libros, para entender las citas («Mat. 6:33»).
    const locale = publication.languages[langwritten]?.locale ?? 'en'
    const books = await bibleService.getBooks(locale)
    const index = buildDailyTextBookIndex(
      Object.entries(books).map(([number, book]) => ({
        chapters: Number(book.chapterCount),
        names: [
          book.standardAbbreviation,
          book.officialAbbreviation,
          book.standardName,
          book.standardSingularBookName,
          book.standardSingularAbbreviation,
          book.standardPluralBookName,
          book.standardPluralAbbreviation
        ],
        number: Number(number)
      }))
    )

    const zip = await extractZipFiles(await downloadRepository.arrayBuffer(epubUrl))

    const container = await zip.file('META-INF/container.xml')?.async('string')
    const opfPath = /full-path="([^"]+)"/.exec(container ?? '')?.[1] ?? 'OEBPS/content.opf'
    const opf = await zip.file(opfPath)?.async('string')
    if (!opf) throw apiInternalError(`Daily text book '${pub}' has no content.opf`)
    const folder = opfPath.includes('/') ? opfPath.slice(0, opfPath.lastIndexOf('/') + 1) : ''

    const days: DailyTextDay[] = []
    const extracts = new Map<string, string>()
    for (const href of listEpubSpineFiles(opf)) {
      const xhtml = await zip.file(folder + href)?.async('string')
      if (!xhtml) continue
      for (const file of listDailyTextExtractFiles(xhtml)) {
        if (extracts.has(file)) continue
        extracts.set(file, (await zip.file(folder + file)?.async('string')) ?? '')
      }
      const page = parseDailyTextPage(xhtml, index, extracts)
      if (!page) continue
      days.push({ date: dailyTextDateForIndex(year, days.length), ...page })
    }

    // Las fechas salen del orden de las páginas: si algo no cuadra, mejor fallar que
    // servir el texto de otro día.
    const misplaced = days.find((d) => Number(/\d+/.exec(d.title)?.[0]) !== Number(d.date.slice(8)))
    if (days.length !== daysInYear(year) || misplaced) {
      throw apiInternalError(
        `Daily text book '${pub}' could not be mapped to dates (${days.length} days found)`
      )
    }

    logger.info(`Daily text book '${pub}' (${langwritten}) loaded: ${days.length} days`)
    return { days, langwritten, pub, pubName: publication.pubName, year }
  },
  {
    // El «v3» evita que se sirva lo guardado en caché con un formato anterior.
    getKey: (langwritten: JwLangCode, year: number) => `v3-${langwritten}-${year}`,
    maxAge: 60 * 60 * 24,
    name: 'dailyTextService.fetchYear'
  }
)

/**
 * Gets the daily text of a single day.
 * @param langwritten The language of the daily text.
 * @param date The date in ISO format (YYYY-MM-DD).
 * @returns The daily text of that day.
 */
const getDay = async (langwritten: JwLangCode, date: string) => {
  const year = await fetchYear(langwritten, Number(date.slice(0, 4)))
  const day = year.days.find((d) => d.date === date)
  if (!day) throw apiNotFoundError(`No daily text found for '${date}'`)
  return { ...day, langwritten, pub: year.pub, pubName: year.pubName }
}

/**
 * Gets the daily texts of a whole year.
 * @param langwritten The language of the daily texts.
 * @param year The year.
 * @returns Every daily text of that year.
 */
const getYear = async (langwritten: JwLangCode, year: number) => {
  return await fetchYear(langwritten, year)
}

const wolOptions = {
  headers: {
    Accept: 'application/json',
    'User-Agent': 'Mozilla/5.0 (compatible; JW-API/1.0)',
    'X-Requested-With': 'XMLHttpRequest'
  }
}

/**
 * Busca en la Biblioteca en línea el artículo del que sale el comentario de un día.
 * El EPUB no trae esa dirección, así que se pregunta a WOL solo cuando alguien la pide.
 */
const fetchSourceLink = defineCachedFunction(
  async (langwritten: JwLangCode, date: string) => {
    try {
      // P. ej. https://wol.jw.org/es/wol/h/r4/lp-s
      const home = (await wolRepository.fetchHomepage(langwritten)).url
      const parts = /^(https:\/\/[^/]+)\/([^/]+)\/wol\/h\/(.+)$/.exec(home)
      if (!parts) return null
      const [, host, locale, library] = parts

      const [year, month, day] = date.split('-').map(Number)
      const text = await $fetch<{ items: { content: string }[] }>(
        // Sin el idioma en la ruta WOL responde en JSON; con él devuelve la página entera.
        `${host}/wol/dt/${library}/${year}/${month}/${day}`,
        wolOptions
      )
      // Las citas de publicaciones son /wol/pc/…/grupo/parte; la del final es la fuente.
      const citations = [...(text.items[0]?.content ?? '').matchAll(/href="(\/wol\/pc\/[^"]+)"/g)]
      const last = citations.at(-1)?.[1]
      if (!last) return null
      const first = last.replace(/\/\d+$/, '/0')

      const article = await $fetch<{ items: { title: string; url: string }[] }>(
        `${host}${first}`,
        wolOptions
      )
      const item = article.items[0]
      return item?.url ? { title: item.title, url: `${host}/${locale}${item.url}` } : null
    } catch (error) {
      throw toFetchApiError(error, {
        notFoundMessage: `No source found for the daily text of '${date}'`,
        serviceName: 'WOL'
      })
    }
  },
  {
    getKey: (langwritten: JwLangCode, date: string) => `${langwritten}-${date}`,
    maxAge: 60 * 60 * 24 * 30,
    name: 'dailyTextService.fetchSourceLink'
  }
)

/**
 * Gets the link to the article a daily text comment is taken from.
 * @param langwritten The language of the daily text.
 * @param date The date in ISO format (YYYY-MM-DD).
 * @returns The title and URL of the article in the Watchtower Online Library.
 */
const getSourceLink = async (langwritten: JwLangCode, date: string) => {
  const link = await fetchSourceLink(langwritten, date)
  if (!link) throw apiNotFoundError(`No source found for the daily text of '${date}'`)
  return link
}

/**
 * A service for the daily text (Examining the Scriptures Daily).
 */
export const dailyTextService = { getDay, getSourceLink, getYear }
