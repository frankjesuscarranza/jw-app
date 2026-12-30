import { wolRepository } from '#server/repository/wol'

/**
 * El programa semanal de reuniones desde la Biblioteca en línea (wol.jw.org),
 * con el MISMO JSON que construye la app en modo integrado (ReunionesWol.kt):
 * si se cambia el formato allí, hay que cambiarlo aquí (y subir la v de la
 * clave de caché).
 *
 * La página semanal enseña dos documentos: la Guía de actividades (pub mwb,
 * Vida y Ministerio) y el artículo de estudio de La Atalaya. De la página
 * salen los dos identificadores y los títulos de las secciones en el idioma
 * pedido; de cada documento, su contenido.
 */

export interface MeetingRef {
  label: string
  path: string
  /** El nombre de la publicación citada, para que el botón se entienda. */
  pub: string
  /** El documento citado, para abrirlo en la Biblioteca. */
  doc: string
}

/** Un vídeo del programa: su clave en jw.org y el párrafo de `body` que lo pide. */
export interface MeetingVideo {
  key: string
  at: number
}

export interface MeetingPart {
  type: string
  text: string
  detail: string
  body: string[]
  image: string
  imageCaption: string
  refs: MeetingRef[]
  /** Qué párrafos de `body` son preguntas para responder (su posición). */
  questions: number[]
  videos: MeetingVideo[]
}

interface WatchtowerStudy {
  title: string
  theme: string
  song: string
  /** El enlace a la letra de la canción en el cancionero, si lo hay. */
  songRef: MeetingRef | null
  body: MeetingPart[]
}

export interface MeetingsWeek {
  week: string
  reading: string
  vmTitle: string
  wtTitle: string
  vm: MeetingPart[]
  wt: WatchtowerStudy | null
}

const DOC_MWB = /pub-mwb docId-(\d+)/
const DOC_W = /pub-w docId-(\d+)/
const TITULO_SECCION = /<h2>([^<]+)<\/h2>/g
const CABECERA = /<header>[\s\S]*?<\/header>/
const LECTURA = /<h2[^>]*>([\s\S]*?)<\/h2>/
const ELEMENTO = /<h([23])([^>]*)>([\s\S]*?)<\/h\1>/g
const DURACION = /\(([^()]*\d+[^()]*min[^()]*)\)\s*$/
const DURACION_SUELTA = /\(([^()]*\d+[^()]*min[^()]*)\)/
const SOLO_DURACION = /^\([^()]*\d+[^()]*min[^()]*\)$/
const TEMA = /<p[^>]*class="[^"]*themeScrp[^"]*"[^>]*>([\s\S]*?)<\/p>/
const PARRAFO = /<p[^>]*>([\s\S]*?)<\/p>/g
const CANCION = /^(canci[oó]n|song|can[çc][oó]) ?\d+/iu
const ETIQUETAS = /<[^>]+>/g
const FIGURA = /<figure[\s\S]*?<\/figure>/g
const FUENTE_DE_IMAGEN = /src="([^"]+)"/
// Una cita de publicación con su texto: «<a href="/wol/pc/…"><em>lmd</em> lección 1 punto 4</a>».
const CITA_PC = /<a [^>]*href="(\/wol\/pc\/[^"]+)"[^>]*>([\s\S]*?)<\/a>/g
const PIE_DE_IMAGEN = /<figcaption[^>]*>([\s\S]*?)<\/figcaption>/
// Una llamada de nota al pie («a», «b») dentro del texto del artículo.
const NOTA_AL_PIE = /<a [^>]*class="fn[^"]*"[^>]*>[\s\S]*?<\/a>/g
const NUMERO_DE_PARRAFO = /<span [^>]*class="[^"]*parNum[^"]*"[^>]*>[\s\S]*?<\/span>/g
const CAMPO_DE_FORMULARIO = /gen-field|screenReaderText/
const CAMPO_DE_RESPUESTA = /^\s*<div class="gen-field"/
// El enlace a un vídeo: «…/finder?lank=pub-jwb-115_7_VIDEO&amp;wtlocale=S».
const VIDEO = /href="https:\/\/www\.jw\.org\/finder\?[^"]*?lank=([\w-]+_VIDEO)/g
const BLOQUE_O_PARRAFO = /<(h2|p|figure)([^>]*)>([\s\S]*?)<\/\1>/g
// Un recuadro del artículo: va en su `aside`, y lo que sigue ya es otra vez el artículo.
const RECUADRO = /<div [^>]*class="[^"]*boxSupplement[^"]*"[^>]*>\s*<aside[\s\S]*?<\/aside>/g
const GRUPO_DE_NOTAS = /<div [^>]*class="[^"]*groupFootnote/
const CLASE = /class="([^"]*)"/
const ESPACIOS = /[\s ]+/g

const PARTE_VACIA: MeetingPart = {
  type: '',
  text: '',
  detail: '',
  body: [],
  image: '',
  imageCaption: '',
  refs: [],
  questions: [],
  videos: []
}

const limpiar = (html: string) => html.replace(ETIQUETAS, '').replace(ESPACIOS, ' ').trim()

/** Los docId de la semana en la página de reuniones: Guía de actividades y Atalaya. */
const docIds = (paginaSemanal: string): [string, string] | null => {
  const mwb = DOC_MWB.exec(paginaSemanal)?.[1]
  const w = DOC_W.exec(paginaSemanal)?.[1]
  return mwb && w ? [mwb, w] : null
}

/** Los títulos de las dos secciones, en el idioma de la página. */
const titulosDeSecciones = (paginaSemanal: string): [string, string] | null => {
  const titulos = [...paginaSemanal.matchAll(TITULO_SECCION)].map((m) => limpiar(m[1]))
  return titulos.length >= 2 ? [titulos[0], titulos[1]] : null
}

/** La lectura bíblica de la semana, del encabezado de la Guía de actividades. */
const lectura = (contenidoMwb: string): string => {
  const cabecera = CABECERA.exec(contenidoMwb)?.[0]
  if (!cabecera) return ''
  return limpiar(LECTURA.exec(cabecera)?.[1] ?? '')
}

/** «Lectura de la Biblia (4 mins.)» → el texto sin la duración, y la duración aparte. */
const sinDuracion = (texto: string): [string, string] => {
  const m = DURACION.exec(texto)
  if (!m) return [texto, '']
  return [(texto.slice(0, m.index) + texto.slice(m.index + m[0].length)).trim(), m[1].trim()]
}

/** Dirección absoluta y pie de la ilustración de una figura, si los tiene. */
const imagenDe = (figura: string | undefined, host: string): [string, string] => {
  if (!figura) return ['', '']
  const src = FUENTE_DE_IMAGEN.exec(figura)?.[1]
  if (!src) return ['', '']
  const absoluta = src.startsWith('/') ? host + src : src
  const pie = PIE_DE_IMAGEN.exec(figura)?.[1]
  return [absoluta, pie ? limpiar(pie) : '']
}

/** Los párrafos de desarrollo de un punto, sin la duración ni los campos de respuesta. */
const parrafos = (trozo: string) =>
  [...trozo.matchAll(PARRAFO)]
    .filter((m) => !CAMPO_DE_FORMULARIO.test(m[0]))
    .map((m) => {
      const entero = limpiar(m[1])
      // La duración ya se enseña aparte: fuera también cuando abre el párrafo.
      const d = DURACION_SUELTA.exec(entero)
      return {
        // Las preguntas llevan detrás su campo para responder.
        esPregunta: CAMPO_DE_RESPUESTA.test(trozo.slice(m.index + m[0].length)),
        texto: d && d.index === 0 ? entero.slice(d[0].length).trim() : entero,
        videos: [...new Set([...m[1].matchAll(VIDEO)].map((v) => v[1]))]
      }
    })
    .filter((p) => p.texto.length > 0 && !SOLO_DURACION.test(p.texto))

/** El programa de Vida y Ministerio: bloques, puntos con duración e ilustración, canciones. */
const programa = (contenidoMwb: string, host: string): MeetingPart[] => {
  const cuerpo = contenidoMwb.replace(CABECERA, '')
  const partes: MeetingPart[] = []
  const elementos = [...cuerpo.matchAll(ELEMENTO)]
  // Algunas semanas la ilustración viene entre la cabecera del bloque y su
  // primer punto: se guarda aquí y la hereda el punto siguiente.
  let figuraPendiente: [string, string] = ['', '']
  elementos.forEach((m, i) => {
    const [, nivel, atributos, interior] = m
    const texto = limpiar(interior)
    if (!texto) return
    const tipo = nivel === '2' ? 'seccion' : atributos.includes('dc-icon--music') ? 'cancion' : 'punto'
    if (tipo === 'seccion') {
      const hastaSeccion = i + 1 < elementos.length ? elementos[i + 1].index : cuerpo.length
      const trozoSeccion = cuerpo.substring((m.index ?? 0) + m[0].length, hastaSeccion)
      figuraPendiente = imagenDe(trozoSeccion.match(FIGURA)?.[0], host)
      partes.push({ ...PARTE_VACIA, type: tipo, text: texto })
      return
    }
    let [limpio, duracion] = sinDuracion(texto)
    const hasta = i + 1 < elementos.length ? elementos[i + 1].index : cuerpo.length
    const trozo = cuerpo.substring((m.index ?? 0) + m[0].length, hasta)
    if (!duracion) {
      // La duración suele venir justo después del título, en el bloque que
      // sigue: «(10 mins.)». Solo vale si aparece ahí al principio.
      const d = DURACION_SUELTA.exec(limpiar(trozo))
      if (d && d.index < 20) duracion = d[1].trim()
    }
    // La ilustración del punto, si la hay (o la heredada de la cabecera de su
    // bloque); su pie deja de contar como párrafo.
    let [imagen, pie] = imagenDe(trozo.match(FIGURA)?.[0], host)
    // Solo los puntos la heredan: una canción intermedia no la gasta.
    if (tipo === 'punto') {
      if (!imagen && figuraPendiente[0]) {
        ;[imagen, pie] = figuraPendiente
      }
      figuraPendiente = ['', '']
    }
    // Las citas de publicación del punto (lmd, th, rr…), para abrirlas al toque.
    // Una cita partida en varios enlaces seguidos del mismo pasaje («w25.08 31
    // párrs. 1, 2,» + «6») vuelve a ser una sola: etiquetas juntas y las rutas
    // separadas por comas, para pedirlas todas al abrirla.
    const vistas = new Set<string>()
    const refs: MeetingRef[] = []
    // En una canción el enlace está en el propio título y lleva a su letra.
    for (const cita of (tipo === 'cancion' ? interior : trozo).matchAll(CITA_PC)) {
      const label = limpiar(cita[2])
      if (!label || vistas.has(cita[1])) continue
      vistas.add(cita[1])
      const anterior = refs[refs.length - 1]
      const pasaje = (ruta: string) => ruta.slice(0, ruta.lastIndexOf('/'))
      if (anterior && pasaje(anterior.path.split(',').pop() ?? '') === pasaje(cita[1])) {
        anterior.label = `${anterior.label} ${label}`.replace(ESPACIOS, ' ').trim()
        anterior.path = `${anterior.path},${cita[1]}`
      } else {
        refs.push({ label, path: cita[1], pub: '', doc: '' })
      }
    }
    const desarrollo = parrafos(trozo.replace(FIGURA, ''))
    partes.push({
      type: tipo,
      text: limpio,
      detail: duracion,
      body: desarrollo.map((p) => p.texto),
      image: imagen,
      imageCaption: pie,
      refs,
      questions: desarrollo.flatMap((p, n) => (p.esPregunta ? [n] : [])),
      videos: desarrollo.flatMap((p, at) => p.videos.map((key) => ({ key, at })))
    })
  })
  return partes
}

/** La ficha del estudio de La Atalaya: título, tema (su texto base) y canción. */
const atalaya = (contenidoW: string, titulo: string): WatchtowerStudy => {
  const cabecera = CABECERA.exec(contenidoW)?.[0] ?? ''
  const cancion =
    [...cabecera.matchAll(PARRAFO)].map((m) => limpiar(m[1])).find((t) => CANCION.test(t)) ?? ''
  // El enlace de la canción en la cabecera lleva a su letra en el cancionero.
  const refCancion =
    [...cabecera.matchAll(CITA_PC)]
      .map((m) => ({ label: limpiar(m[2]), path: m[1], pub: '', doc: '' }))
      .find((r) => CANCION.test(r.label)) ?? null
  const tema = TEMA.exec(contenidoW)?.[1]
  return {
    title: limpiar(titulo),
    theme: tema ? limpiar(tema) : '',
    song: cancion,
    songRef: refCancion,
    body: []
  }
}

/** El artículo de estudio entero: subtítulos, preguntas, párrafos, ilustraciones, recuadros y notas. */
const articulo = (contenidoW: string, host: string): MeetingPart[] => {
  const cuerpo = contenidoW.replace(CABECERA, '').replace(NUMERO_DE_PARRAFO, '')
  const partes: MeetingPart[] = []
  const recuadros = [...cuerpo.matchAll(RECUADRO)].map((m) => ({
    desde: m.index,
    hasta: m.index + m[0].length,
    parte: null as MeetingPart | null
  }))
  const notas = GRUPO_DE_NOTAS.exec(cuerpo)?.index ?? cuerpo.length
  for (const m of cuerpo.matchAll(BLOQUE_O_PARRAFO)) {
    const [, etiqueta, atributos, interior] = m
    const recuadro = recuadros.find((r) => m.index >= r.desde && m.index < r.hasta)
    if (etiqueta === 'figure') {
      const [imagen, pie] = imagenDe(m[0], host)
      if (imagen) {
        partes.push({ ...PARTE_VACIA, type: 'imagen', text: pie, image: imagen, imageCaption: pie })
      }
      continue
    }
    if (CAMPO_DE_FORMULARIO.test(m[0])) continue
    const clase = CLASE.exec(atributos)?.[1] ?? ''
    if (clase.includes('themeScrp') || clase.includes('pubRefs') || clase.includes('contextTtl')) continue
    const texto = limpiar(interior.replace(NOTA_AL_PIE, ''))
    if (!texto) continue
    if (recuadro) {
      // El primer bloque del recuadro es su título; los demás se le van sumando.
      if (recuadro.parte) recuadro.parte.body.push(texto)
      else {
        const esTitulo = etiqueta === 'h2'
        recuadro.parte = {
          ...PARTE_VACIA,
          type: 'recuadro',
          text: esTitulo ? texto : '',
          body: esTitulo ? [] : [texto]
        }
        partes.push(recuadro.parte)
      }
      continue
    }
    // Las del repaso final no llevan la clase, pero sí el campo para responder.
    const esPregunta =
      clase.split(' ').includes('qu') || CAMPO_DE_RESPUESTA.test(cuerpo.slice(m.index + m[0].length))
    const type =
      etiqueta === 'h2'
        ? 'seccion'
        : m.index > notas
          ? 'nota'
          : esPregunta
            ? 'pregunta'
            : 'parrafo'
    partes.push({ ...PARTE_VACIA, type, text: texto })
  }
  return partes
}

const wolOptions = {
  headers: {
    Accept: 'application/json',
    'User-Agent': 'Mozilla/5.0 (compatible; JW-API/1.0)',
    'X-Requested-With': 'XMLHttpRequest'
  }
}

/**
 * Baja y parsea la semana entera; cacheada un día. La «v12» de la clave debe ir
 * a la par con la `v` que manda la app en la ruta /meetings.
 */
const fetchWeek = defineCachedFunction(
  async (langwritten: JwLangCode, year: number, week: number): Promise<MeetingsWeek> => {
    try {
      // P. ej. https://wol.jw.org/es/wol/h/r4/lp-s → host, idioma y biblioteca.
      const home = (await wolRepository.fetchHomepage(langwritten)).url
      const parts = /^(https:\/\/[^/]+)\/([^/]+)\/wol\/h\/(.+)$/.exec(home)
      if (!parts) throw apiInternalError(`Unexpected WOL homepage '${home}'`)
      const [, host, locale, library] = parts

      const paginaSemanal = await $fetch<string>(
        `${host}/${locale}/wol/meetings/${library}/${year}/${week}`,
        { headers: { 'User-Agent': wolOptions.headers['User-Agent'] }, responseType: 'text' }
      )
      const ids = docIds(paginaSemanal)
      const titulos = titulosDeSecciones(paginaSemanal)
      if (!ids || !titulos) {
        throw apiNotFoundError(`No meetings program found for ${year}/W${week} (${langwritten})`)
      }

      const documento = (id: string) =>
        $fetch<{ title: string; content: string }>(`${host}/wol/d/${library}/${id}`, wolOptions)
      const [mwb, w] = await Promise.all([documento(ids[0]), documento(ids[1])])

      const vm = programa(mwb.content, host)

      // El nombre de la publicación de cada cita (La Atalaya, Disfruta de la
      // vida…), para que el botón se entienda sin saberse las abreviaturas, y el
      // documento, para abrirlo entero.
      const rutas = [...new Set(vm.flatMap((p) => p.refs.map((r) => r.path.split(',')[0])))]
      const citados = new Map<string, { pub: string; doc: string }>()
      await Promise.all(
        rutas.map(async (ruta) => {
          try {
            const doc = await $fetch<{ items: { publicationTitle?: string; url?: string }[] }>(
              `${host}${ruta}`,
              wolOptions
            )
            const { publicationTitle: pub = '', url = '' } = doc.items?.[0] ?? {}
            citados.set(ruta, { pub, doc: url.startsWith('/wol/d/') ? url : '' })
          } catch {
            // Sin nombre ni documento: la cita se abre igual, por su extracto.
          }
        })
      )
      for (const parte of vm) {
        for (const ref of parte.refs) {
          Object.assign(ref, citados.get(ref.path.split(',')[0]))
        }
      }

      return {
        week: limpiar(mwb.title),
        reading: lectura(mwb.content),
        vmTitle: titulos[0],
        wtTitle: titulos[1],
        vm,
        wt: { ...atalaya(w.content, w.title), body: articulo(w.content, host) }
      }
    } catch (error) {
      throw toFetchApiError(error, {
        notFoundMessage: `No meetings program found for ${year}/W${week} (${langwritten})`,
        serviceName: 'WOL'
      })
    }
  },
  {
    getKey: (langwritten: JwLangCode, year: number, week: number) =>
      `v12-${langwritten}-${year}-${week}`,
    maxAge: 60 * 60 * 24,
    name: 'meetingsWolService.fetchWeek'
  }
)

/** El programa de reuniones de una semana ISO, como lo espera la app. */
export const meetingsWolService = {
  getWeek: (langwritten: JwLangCode, year: number, week: number) =>
    fetchWeek(langwritten, year, week)
}
