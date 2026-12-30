/**
 * Lectura de las páginas de jw.org con información sobre los libros de la Biblia:
 * la «Tabla de los libros de la Biblia», la página que los agrupa («¿De qué tratan los libros
 * de la Biblia?») y la página «Información sobre…» de cada libro de la Biblia de estudio.
 * Son funciones puras para poder probarlas sin red.
 */

export interface BibleTableRow {
  completed: null | string
  name: string
  place: null | string
  timeCovered: null | string
  writer: null | string
}

export interface BibleBookGroup {
  /** Nombre del grupo, p. ej. «El pentateuco». */
  group: string
  /** Nombres de los libros tal como los escribe la página, ya separados. */
  names: string[]
  /** Frase que resume de qué tratan esos libros. */
  summary: string
}

const ENTITIES: Record<string, string> = {
  '&#39;': "'",
  '&amp;': '&',
  '&gt;': '>',
  '&lt;': '<',
  '&nbsp;': ' ',
  '&quot;': '"'
}

/** Quita las etiquetas y deja el texto limpio, con los espacios normalizados. */
export function htmlToText(html: string): string {
  return html
    .replace(/<[^>]+>/g, '')
    .replace(/&(?:#39|amp|gt|lt|nbsp|quot);/g, (entity) => ENTITIES[entity] ?? entity)
    .replace(/&#(\d+);/g, (_, code: string) => String.fromCodePoint(Number(code)))
    .replace(/\s+/g, ' ')
    .trim()
}

/** Para comparar nombres: minúsculas y sin tildes. */
export function normalizeBookName(name: string): string {
  return name
    .normalize('NFD')
    .replace(/\p{Diacritic}/gu, '')
    .toLowerCase()
    .replace(/\s+/g, ' ')
    .trim()
}

/** «a.e.c.» → «a. e. c.», como lo escribe la propia Biblia en el texto corrido. */
function spaceEra(text: string): string {
  return text.replace(/\ba\.\s?e\.\s?c\./g, 'a. e. c.').replace(/(^|[^.\s])\s?\be\.\s?c\./g, '$1 e. c.').trim()
}

/** Las eras tal como las escribe cada idioma: español, inglés y catalán. */
const ERA = /a\. e\. c\.|e\. c\.|B\.C\.E\.|C\.E\.|a\. n\. e\.|n\. e\./

/**
 * Añade la era a una fecha de la tabla si la columna la da por supuesta y la celda acaba en año,
 * con o sin duda: «c. 820 (?)» → «c. 820 a. e. c. (?)».
 */
function withEra(cell: null | string, era: null | string): null | string {
  if (!cell) return null
  const text = spaceEra(cell)
  if (!era || ERA.test(text)) return text
  return text.replace(/(\d)( \(\?\))?$/, (_, digit: string, doubt?: string) => `${digit} ${era}${doubt ?? ''}`)
}

/**
 * Lee las tablas de la «Tabla de los libros de la Biblia». Cada tabla dice en su cabecera en
 * qué era están sus fechas («CUÁNDO SE COMPLETÓ (a.e.c.)»); se añade a cada fecha que acaba en
 * un año para que se entienda sola. Las columnas van en el mismo orden en todos los idiomas:
 * libro, escritor, lugar, cuándo se completó y qué abarca.
 */
export function parseBibleBooksTable(html: string): BibleTableRow[] {
  const rows: BibleTableRow[] = []
  for (const table of html.match(/<table[\s\S]*?<\/table>/g) ?? []) {
    const head = /<thead[\s\S]*?<\/thead>/.exec(table)?.[0] ?? ''
    const headings = (head.match(/<t[hd]\b[\s\S]*?<\/t[hd]>/g) ?? []).map((cell) => spaceEra(htmlToText(cell)))
    const eraOf = (column: number) => ERA.exec(headings[column] ?? '')?.[0] ?? null
    const completedEra = eraOf(3)
    const coveredEra = eraOf(4)

    const body = table.replace(/<thead[\s\S]*?<\/thead>/, '')
    for (const row of body.match(/<tr[\s\S]*?<\/tr>/g) ?? []) {
      const cells = (row.match(/<td[\s\S]*?<\/td>/g) ?? []).map((cell) => htmlToText(cell) || null)
      if (cells.length < 5 || !cells[0]) continue
      rows.push({
        completed: withEra(cells[3] ?? null, completedEra),
        name: cells[0],
        place: cells[2] ?? null,
        timeCovered: withEra(cells[4] ?? null, coveredEra),
        writer: cells[1] ?? null
      })
    }
  }
  return rows
}

/**
 * Separa una lista de libros escrita en prosa: «1 y 2 Samuel, 1 y 2 Reyes, y 1 y 2 Crónicas»,
 * «1, 2 y 3 Juan, y Judas» o «1, 2, and 3 John, Jude».
 */
export function splitBookNames(list: string): string[] {
  const expanded = list.replace(/((?:\d, )*\d),? (?:y|i|and) (\d) ([^\s,]+)/g, (_, firsts: string, last: string, name: string) =>
    [...firsts.split(', '), last].map((n) => `${n} ${name}`).join(', ')
  )
  return expanded
    .split(',')
    .flatMap((part) => part.replace(/^\s*(?:y|i|and)\s+/, '').split(/\s+(?:y|i|and)\s+/))
    .map((name) => name.trim())
    .filter(Boolean)
}

/** «EL PENTATEUCO (5 LIBROS):» → «El pentateuco». */
function groupLabel(heading: string): string {
  const text = htmlToText(heading)
    .replace(/\([^)]*\)/g, '')
    .replace(/:\s*$/, '')
    .trim()
    .toLocaleLowerCase('es')
  return text.charAt(0).toLocaleUpperCase('es') + text.slice(1)
}

/**
 * Lee la página que agrupa los libros. Tras cada título de grupo (h3) vienen parejas de
 * párrafos: la lista de libros en negrita y la frase que los resume. Los grupos de un solo
 * libro («HECHOS DE LOS APÓSTOLES») no traen lista: el libro es el propio título.
 */
export function parseBibleBookGroups(html: string): BibleBookGroup[] {
  const groups: BibleBookGroup[] = []
  let group: null | string = null
  let names: null | string[] = null
  let summaries = 0

  // Solo el cuerpo del artículo: antes va la cabecera de la página y después el pie.
  const start = html.indexOf('class="bodyTxt"')
  const end = html.indexOf('</article>', start)
  const body = start < 0 ? '' : html.slice(start, end < 0 ? undefined : end)

  for (const [, tag, attributes, content] of body.matchAll(/<(h3|p)\b([^>]*)>([\s\S]*?)<\/\1>/g)) {
    if (tag === 'h3') {
      group = groupLabel(content ?? '')
      names = null
      summaries = 0
      continue
    }
    if (!group || /class="[^"]*\bse\b/.test(attributes ?? '')) continue
    const text = htmlToText(content ?? '')
    if (!text) continue
    if (/^\s*<strong>/.test(content ?? '') && /<\/strong>\s*$/.test(content ?? '')) {
      names = splitBookNames(text)
    } else if (names || summaries === 0) {
      groups.push({ group, names: names ?? [group], summary: text })
      names = null
      summaries++
    }
  }
  return groups
}

/**
 * Lee los «Datos interesantes» de la página «Información sobre…» de un libro: los puntos de la
 * lista que sigue a ese título. Muchos libros no los tienen (su página solo trae un vídeo), y en
 * catalán ninguno: jw.org no tiene la Biblia de estudio en ese idioma.
 */
export function parseBibleBookFacts(html: string): string[] {
  const start = html.search(/<h2[^>]*>[^<]*(?:Datos interesantes|Noteworthy Facts)[^<]*<\/h2>/i)
  if (start < 0) return []
  const list = /<ul[^>]*>([\s\S]*?)<\/ul>/.exec(html.slice(start))?.[1] ?? ''
  return (list.match(/<li[\s\S]*?<\/li>/g) ?? []).map(htmlToText).filter(Boolean)
}
