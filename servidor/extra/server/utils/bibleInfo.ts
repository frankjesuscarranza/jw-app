export interface BibleBookInfo {
  book: number
  /** Cuándo se completó, con la era: «1513 a. e. c.». */
  completed: null | string
  /** «Datos interesantes» de la Biblia de estudio; solo los tienen algunos libros. */
  facts: string[]
  /** Grupo al que pertenece: «El pentateuco», «Las cartas»… */
  group: null | string
  /** De qué tratan los libros de ese grupo. */
  groupSummary: null | string
  /** Página «Información sobre…» del libro en jw.org. */
  infoUrl: null | string
  name: string
  place: null | string
  timeCovered: null | string
  writer: null | string
}

/**
 * Páginas de la Biblia (edición normal) que tienen la tabla de los libros y su agrupación.
 * Sus direcciones cambian con el idioma: están las de los tres de la app. Para los demás se
 * devuelven solo los datos de la página «Información sobre…» de cada libro.
 */
const OVERVIEW_PAGES: Partial<Record<string, { groups: string; table: string }>> = {
  cat: {
    groups: 'https://www.jw.org/cat/biblioteca/b%C3%ADblia/nwt/introducci%C3%B3/66-llibres-de-la-biblia/',
    table: 'https://www.jw.org/cat/biblioteca/b%C3%ADblia/nwt/taula-dels-llibres-de-la-biblia/'
  },
  en: {
    groups: 'https://www.jw.org/en/library/bible/nwt/introduction/66-books-of-the-bible/',
    table: 'https://www.jw.org/en/library/bible/nwt/books-of-the-bible-list/'
  },
  es: {
    groups: 'https://www.jw.org/es/biblioteca/biblia/nwt/introduccion/libros-de-la-biblia/',
    table: 'https://www.jw.org/es/biblioteca/biblia/nwt/lista-de-los-libros-de-la-biblia/'
  }
}

const pageOptions = {
  headers: { 'User-Agent': 'Mozilla/5.0 (compatible; JW-API/1.0)' },
  responseType: 'text' as const
}

const fetchPage = async (url: string) => {
  try {
    return await $fetch<string>(url, pageOptions)
  } catch (error) {
    throw toFetchApiError(error, { notFoundMessage: `Page '${url}' not found`, serviceName: 'jw.org' })
  }
}

/** La tabla y los grupos de todos los libros de un idioma. La Biblia no cambia: 30 días. */
const fetchOverview = defineCachedFunction(
  async (symbol: JwLangSymbol) => {
    const pages = OVERVIEW_PAGES[symbol]
    if (!pages) return { groups: [], table: [] }
    const [table, groups] = await Promise.all([fetchPage(pages.table), fetchPage(pages.groups)])
    return { groups: parseBibleBookGroups(groups), table: parseBibleBooksTable(table) }
  },
  {
    getKey: (symbol: JwLangSymbol) => `v2-${symbol}`,
    maxAge: 60 * 60 * 24 * 30,
    name: 'bibleInfoService.fetchOverview'
  }
)

/** Los «Datos interesantes» de la página de un libro. */
const fetchFacts = defineCachedFunction(async (url: string) => parseBibleBookFacts(await fetchPage(url)), {
  getKey: (url: string) => `v2-${url}`,
  maxAge: 60 * 60 * 24 * 30,
  name: 'bibleInfoService.fetchFacts'
})

const getBookInfo = async (symbol: JwLangSymbol, book: number): Promise<BibleBookInfo> => {
  const books = await bibleService.getBooks(symbol)
  const entry = Object.entries(books).find(([number]) => Number(number) === book)?.[1]
  if (!entry) throw apiNotFoundError(`Bible book '${book}' not found`)

  const name = normalizeBookName(entry.standardName)
  const infoUrl = entry.additionalPages.find((page) => page.type === 'introduction')?.url ?? null
  const [overview, facts] = await Promise.all([fetchOverview(symbol), infoUrl ? fetchFacts(infoUrl) : []])

  const row = overview.table.find((r) => normalizeBookName(r.name) === name)
  // «Hechos de los apóstoles» es a la vez el grupo y el libro «Hechos».
  const group = overview.groups.find((g) =>
    g.names.some((n) => normalizeBookName(n) === name || normalizeBookName(n).startsWith(`${name} `))
  )

  return {
    book,
    completed: row?.completed ?? null,
    facts,
    group: group?.group ?? null,
    groupSummary: group?.summary ?? null,
    infoUrl,
    name: entry.standardName,
    place: row?.place ?? null,
    timeCovered: row?.timeCovered ?? null,
    writer: row?.writer ?? null
  }
}

export const bibleInfoService = { getBookInfo }
