/*
 * Texto diario: lectura del EPUB de «Examinemos las Escrituras todos los días».
 *
 * El EPUB trae una página XHTML por día, en orden, con esta forma:
 *   <h2>Sábado 26 de diciembre</h2>
 *   <p class="themeScrp">…(<a epub:type="noteref" href="#citation1">Mat. 6:33</a>)…</p>
 *   <div class="bodyTxt"><p>…comentario… <a href="X-extractedN.xhtml#pcitation1">w24.07 25 párrs. 18, 19</a></p></div>
 *   <div class="groupExt">… notas con el texto de cada cita: «^ (Mat. 6:33) …» …</div>
 *
 * La referencia del final apunta a otra página del EPUB («X-extractedN.xhtml») que trae el
 * título del artículo y los párrafos de los que sale el comentario.
 *
 * Este archivo solo tiene funciones puras (sin red ni Nitro) para poder probarlas sueltas.
 */

export interface DailyTextScripture {
  book: number
  chapter: number
  citation: string
  /** Texto de los versículos citados, en HTML, tal como lo trae el libro. */
  text: string
  verse: number
}

/** Publicación de la que sale el comentario del día. */
export interface DailyTextSource {
  /** Referencia tal como viene impresa, p. ej. «w24.07 25 párrs. 18, 19». */
  reference: string
  /** Párrafos citados, en HTML. */
  text: string
  /** Título del artículo citado. */
  title: string
}

export interface DailyTextPage {
  /**
   * Comentario del día en HTML. Las citas son enlaces `bible://libro/capítulo/versículo#n`,
   * donde n es la posición de la cita en `scriptures`.
   */
  body: string
  scriptures: DailyTextScripture[]
  /** De dónde sale el comentario. Ya no aparece al final de `body`. */
  sources: DailyTextSource[]
  /** Texto bíblico del día en HTML, con su cita enlazada. */
  theme: string
  /** P. ej. «Sábado 26 de diciembre». */
  title: string
}

export interface DailyTextDay extends DailyTextPage {
  /** Fecha en formato AAAA-MM-DD. */
  date: string
}

export interface DailyTextBook {
  chapters: number
  names: string[]
  number: number
}

export type DailyTextBookIndex = Map<string, { chapters: number; number: number }>

const decodeEntities = (text: string) =>
  text
    .replace(/&nbsp;|&#160;|&#xa0;/gi, ' ')
    .replace(/ /g, ' ')
    .replace(/&amp;/g, '&')
    .replace(/&quot;/g, '"')
    .replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>')

const stripTags = (html: string) =>
  decodeEntities(html.replace(/<[^>]+>/g, ''))
    .replace(/\s+/g, ' ')
    .trim()

const normalizeBookName = (name: string) =>
  decodeEntities(name).replace(/\./g, '').replace(/\s+/g, ' ').trim().toLowerCase()

/** Índice de nombres y abreviaturas de los libros («mat», «1 cor», «salmos»…) a su número. */
export const buildDailyTextBookIndex = (books: DailyTextBook[]): DailyTextBookIndex => {
  const index: DailyTextBookIndex = new Map()
  for (const book of books) {
    for (const name of book.names) {
      const key = normalizeBookName(name)
      if (key && !index.has(key)) index.set(key, { chapters: book.chapters, number: book.number })
    }
  }
  return index
}

/**
 * Convierte una cita escrita («Mat. 6:33», «Luc. 9:44, 45», «Jud. 20», «Hech. 7:58-8:3»)
 * en libro, capítulo y primer versículo.
 */
export const parseDailyTextCitation = (
  label: string,
  index: DailyTextBookIndex
): null | Omit<DailyTextScripture, 'text'> => {
  const citation = stripTags(label)
  const match = /^(\d?\s?\D+?)\s+(\d+)(?::(\d+))?/.exec(citation.replace(/\./g, ''))
  if (!match) return null

  const book = index.get(normalizeBookName(match[1]!))
  if (!book) return null

  const first = Number(match[2])
  if (match[3] !== undefined) {
    return { book: book.number, chapter: first, citation, verse: Number(match[3]) }
  }
  // Sin «capítulo:versículo»: en los libros de un solo capítulo el número es el versículo.
  return book.chapters === 1
    ? { book: book.number, chapter: 1, citation, verse: first }
    : { book: book.number, chapter: first, citation, verse: 1 }
}

/** Devuelve las páginas del EPUB en el orden de lectura (el «spine» del content.opf). */
export const listEpubSpineFiles = (opf: string): string[] => {
  const manifest = new Map<string, string>()
  for (const item of opf.matchAll(/<item\b[^>]*>/g)) {
    const id = /\bid="([^"]+)"/.exec(item[0])?.[1]
    const href = /\bhref="([^"]+)"/.exec(item[0])?.[1]
    if (id && href) manifest.set(id, href)
  }
  const files: string[] = []
  for (const ref of opf.matchAll(/<itemref\b[^>]*\bidref="([^"]+)"/g)) {
    const href = manifest.get(ref[1]!)
    if (href) files.push(href)
  }
  return files
}

/** Páginas de «texto extraído» a las que apunta la página de un día. */
export const listDailyTextExtractFiles = (xhtml: string): string[] => [
  ...new Set([...xhtml.matchAll(/href="([^"#]+)#pcitation\d+"/g)].map((m) => m[1]!))
]

const SOURCE_ANCHOR = '<span id="pcitationsource\\d+"><\\/span><a href="[^"#]+#pcitation\\d+">(?:(?!<\\/a>)[\\s\\S])*<\\/a>'

/** Deja un trozo de HTML del EPUB solo con párrafos, cursivas y números de párrafo. */
const cleanParagraphs = (html: string): string[] =>
  html
    .split(/<\/p>/)
    .map((p) =>
      p
        .replace(/<(?!\/?(?:strong|sup|em)>)[^>]+>/g, '')
        .replace(/\s+/g, ' ')
        .trim()
    )
    .filter(Boolean)

/**
 * Lee la página de un día. Devuelve null si la página no es un texto diario.
 * @param xhtml La página del día.
 * @param index Los libros de la Biblia, para entender las citas.
 * @param extracts Las páginas de «texto extraído» del EPUB, por nombre de archivo.
 */
export const parseDailyTextPage = (
  xhtml: string,
  index: DailyTextBookIndex,
  extracts: Map<string, string> = new Map()
): DailyTextPage | null => {
  const themeMatch = /<p\b[^>]*class="themeScrp"[^>]*>([\s\S]*?)<\/p>/.exec(xhtml)
  if (!themeMatch) return null

  // Con varios encabezados (el día 1 lleva también el del mes), el del día es el último.
  const headings = [...xhtml.matchAll(/<h2\b[^>]*>([\s\S]*?)<\/h2>/g)]
  const title = stripTags(headings.at(-1)?.[1] ?? '')

  const afterBody = xhtml.split(/<div class="bodyTxt">/)[1] ?? ''
  let bodyRaw = afterBody.split(/<div class="groupExt">|<\/body>/)[0] ?? ''

  // La referencia a la publicación: las anclas con las que acaba el párrafo del comentario.
  const sources: DailyTextSource[] = []
  const sourceRun = new RegExp(`(?:${SOURCE_ANCHOR}\\s*)+(?=<\\/p>)`).exec(bodyRaw)
  if (sourceRun) {
    const paragraphs: string[] = []
    let title = ''
    for (const anchor of sourceRun[0].matchAll(/href="([^"#]+)#pcitation(\d+)"/g)) {
      const extract = new RegExp(
        `<span id="pcitation${anchor[2]}"><\\/span><strong>\\*\\*\\*([\\s\\S]*?)\\*\\*\\*<\\/strong><\\/a>([\\s\\S]*?)<\\/div>`
      ).exec(extracts.get(anchor[1]!) ?? '')
      if (!extract) continue
      // Encabezado: «w24 julio pág. 25 Lecciones que aprendemos de los reyes de Israel».
      const heading = stripTags(extract[1]!)
      title ||= /\spágs?\.\s[\d,\s-]+\s(.+)$/.exec(heading)?.[1] ?? heading
      for (const paragraph of cleanParagraphs(extract[2]!)) {
        if (!paragraphs.includes(paragraph)) paragraphs.push(paragraph)
      }
    }
    sources.push({
      reference: stripTags(sourceRun[0]),
      text: paragraphs.map((p) => `<p>${p}</p>`).join(''),
      title
    })
    bodyRaw = bodyRaw.replace(sourceRun[0], '')
  }

  // Notas del final: número de cita → cita completa (que siempre incluye el libro) y su texto.
  const notes = new Map<string, DailyTextScripture>()
  const noteRegex =
    /id="citation(\d+)">\s*<p class="extScrpCiteTxt">\s*<a href="#citationsource\d+">\^\s*<strong>\(([\s\S]*?)\)<\/strong><\/a>([\s\S]*?)<\/div>/g
  for (const note of xhtml.matchAll(noteRegex)) {
    const scripture = parseDailyTextCitation(note[2]!, index)
    if (!scripture) continue
    // El texto bíblico va hasta el primer párrafo vacío; lo de después son sus notas al pie.
    const paragraphs = (note[3]!.split(/<p>\s*<\/p>/)[0] ?? '')
      .split(/<\/p>/)
      .map((p) =>
        p
          .replace(/<p\b[^>]*>/g, '')
          .replace(/\*/g, '')
          .replace(/\s+/g, ' ')
          .trim()
      )
      .filter(Boolean)
    notes.set(note[1]!, { ...scripture, text: paragraphs.map((p) => `<p>${p}</p>`).join('') })
  }

  const scriptures: DailyTextScripture[] = []
  const rewrite = (html: string) =>
    html
      .replace(/<span id="p?citationsource\d+"><\/span>/g, '')
      .replace(/<a\b([^>]*)>([\s\S]*?)<\/a>/g, (_all, attrs: string, inner: string) => {
        const href = /\bhref="([^"]*)"/.exec(attrs)?.[1] ?? ''
        const citation = /^#citation(\d+)$/.exec(href)
        if (citation) {
          const scripture = notes.get(citation[1]!)
          if (!scripture) return inner
          let position = scriptures.findIndex((s) => s.citation === scripture.citation)
          if (position < 0) position = scriptures.push(scripture) - 1
          return `<a href="bible://${scripture.book}/${scripture.chapter}/${scripture.verse}#${position}">${inner}</a>`
        }
        if (/^https?:/.test(href)) return `<a href="${href}">${inner}</a>`
        // Enlace interno del EPUB a otra publicación: se deja como texto.
        return inner
      })
      .replace(/\s(?:id|data-pid|class)="[^"]*"/g, '')
      .replace(/<\/?div>/g, '')
      .replace(/\s+/g, ' ')
      .replace(/\s+<\/p>/g, '</p>')
      .replace(/<p><\/p>/g, '')
      .trim()

  const theme = rewrite(themeMatch[1]!)
  const body = rewrite(bodyRaw)

  return { body, scriptures, sources, theme, title }
}

/** Fecha (AAAA-MM-DD) del día número `index` del año, empezando en 0. */
export const dailyTextDateForIndex = (year: number, index: number): string =>
  new Date(Date.UTC(year, 0, 1 + index)).toISOString().slice(0, 10)

export const daysInYear = (year: number): number =>
  (year % 4 === 0 && year % 100 !== 0) || year % 400 === 0 ? 366 : 365
