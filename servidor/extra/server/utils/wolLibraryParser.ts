/**
 * Lector de la Biblioteca en línea (wol.jw.org): sus estanterías, el índice de cada
 * publicación y el texto de cada capítulo. Funciones puras sobre el HTML, sin red.
 *
 * Mismo resultado que la app en modo integrado (`BibliotecaWol.kt`): si se cambia
 * allí, cambiarlo aquí y subir la versión de las claves de caché de `wolLibrary.ts`.
 */

export interface WolEntry {
  title: string
  subtitle: string
  detail: string
  path: string
  image: string
  icon: string
  kind: 'documento' | 'grupo' | 'indice' | 'numero'
}

export interface WolTab {
  title: string
  path: string
  selected: boolean
}

export interface WolIndex {
  title: string
  image: string
  entries: WolEntry[]
  tabs: WolTab[]
}

/** Un trozo del texto. Los campos que no se mandan valen vacío, cero o falso. */
export interface WolBlock {
  type: string
  text?: string
  marker?: string
  level?: number
  box?: number
  pid?: number
  image?: string
  caption?: string
  alt?: string
  ratio?: number
  small?: boolean
  cells?: string[]
}

const TITULO_DE_PAGINA = /<a class="backNav"[^>]*>([\s\S]*?)<\/a>/
const PORTADA = /id="contentThumbnail" value="(\/[^"]*)"/
const ELEMENTO_DE_LISTA = /<li class="([^"]*)"[^>]*>/g
const ENLACE = /<a href="([^"]+)"/
const IMAGEN = /<img [^>]*src="(\/[^"]+)"/
const ICONO = /jwf-jw-icons-all icon-(\w+)/
const ROTULO = /class="title">([\s\S]*?)<\/(?:span|div)>/
const LINEA_1 = /<div class="\s*cardLine1[^"]*">([\s\S]*?)<\/div>/
const LINEA_2 = /<div class="\s*cardLine2[^"]*">([\s\S]*?)<\/div>/
const DETALLE = /<div class="cardTitleDetail">([\s\S]*?)<\/div>/
const IDIOMA_DE_RUTA = /^\/[a-z-]+(?=\/wol\/d\/)/
const ETIQUETAS = /<[^>]+>/g
const ESPACIOS = /[ \t\n\v\f\r]+/g
const ESPACIOS_O_NBSP = /[\s ]+/g

export const RUTA_DE_INDICE = /^\/[a-z-]+\/wol\/(?:library|publication)\/[^?#]+$/
const RUTA_DE_DOCUMENTO = /^\/wol\/d\/[\w-]+\/[\w-]+\/\d+$/

/** Enlaces del texto que se conservan: citas bíblicas, de publicaciones y otros capítulos. */
const ENLACE_UTIL = /^\/wol\/(?:bc|pc|tc|d)\/[\w/-]+(?:#h=\d+[\d:-]*)?$/

const sinEntidades = (s: string) =>
  s
    .replace(/&nbsp;/g, ' ')
    .replace(/&quot;/g, '"')
    .replace(/&#39;/g, "'")
    .replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>')
    .replace(/&amp;/g, '&')

export const textoPlano = (html: string) =>
  sinEntidades(html.replace(ETIQUETAS, '')).replace(ESPACIOS_O_NBSP, ' ').trim()

const textoDe = (patron: RegExp, trozo: string) => textoPlano(patron.exec(trozo)?.[1] ?? '')

const rutaDe = (trozo: string): null | string => {
  const cruda = ENLACE.exec(trozo)?.[1]
  if (!cruda) return null
  const limpia = sinEntidades(cruda).replace(IDIOMA_DE_RUTA, '')
  return RUTA_DE_DOCUMENTO.test(limpia) || RUTA_DE_INDICE.test(limpia) ? limpia : null
}

/** Una página de la biblioteca: una sección, una publicación o un tramo de ella. */
export const indiceDeBiblioteca = (pagina: string, host = ''): WolIndex => {
  const marcas = [...pagina.matchAll(ELEMENTO_DE_LISTA)]
  const entradas: WolEntry[] = []
  const vistas: WolTab[] = []
  const vacia = { detail: '', icon: '', image: '', path: '', subtitle: '' }

  marcas.forEach((m, i) => {
    const clases = (m[1] ?? '').split(' ')
    const trozo = pagina.slice(m.index + m[0].length, marcas[i + 1]?.index ?? pagina.length)
    if (clases.includes('group')) {
      const title = textoDe(ROTULO, trozo)
      if (title) entradas.push({ ...vacia, kind: 'grupo', title })
      return
    }
    const path = rutaDe(trozo)
    if (!path) return
    if (clases.includes('viewPage')) {
      vistas.push({ path, selected: clases.includes('selected'), title: textoDe(ROTULO, trozo) })
    } else if (clases.includes('gridItem')) {
      entradas.push({ ...vacia, kind: 'numero', path, title: textoDe(ROTULO, trozo) })
    } else if (clases.includes('card')) {
      const icon = ICONO.exec(trozo)?.[1] ?? ''
      // Las Biblias tienen su propia pestaña en la app.
      if (icon === 'bi') return
      const imagen = IMAGEN.exec(trozo)?.[1]
      entradas.push({
        detail: textoDe(DETALLE, trozo),
        icon,
        image: imagen ? host + imagen : '',
        kind: path.startsWith('/wol/d/') ? 'documento' : 'indice',
        path,
        subtitle: textoDe(LINEA_2, trozo),
        title: textoDe(LINEA_1, trozo)
      })
    }
  })

  const portada = PORTADA.exec(pagina)?.[1]
  return {
    // Un grupo sin nada debajo (todo lo suyo se descartó) no se enseña.
    entries: entradas.filter((e, i) => {
      const siguiente = entradas[i + 1]
      return e.kind !== 'grupo' || (siguiente !== undefined && siguiente.kind !== 'grupo')
    }),
    image: portada ? host + portada : '',
    tabs: vistas,
    title: textoDe(TITULO_DE_PAGINA, pagina)
  }
}

// ───────────────────────── Un capítulo ─────────────────────────

interface Abierta {
  etiqueta: string
  clases: Set<string>
  numero: number
  marcaUsada: boolean
}

const DE_BLOQUE = new Set(
  (
    'p h1 h2 h3 h4 h5 h6 li ul ol div blockquote aside section ' +
    'figure figcaption table thead tbody tfoot tr td th header dl dt dd'
  ).split(' ')
)
const DE_LINEA = new Map([
  ['b', 'b'],
  ['em', 'i'],
  ['i', 'i'],
  ['strong', 'b'],
  ['sub', 'sub'],
  ['sup', 'sup']
])
const SIN_TEXTO = new Set('textarea label script style button select svg video audio'.split(' '))
const SIN_CIERRE = new Set('img br hr input source meta link wbr col'.split(' '))
const SIN_MARCA = ['noMarker', 'du-listStyleType--none']
const DE_CAJA = ['boxSupplement', 'boxContent']
const TODO_EN_NEGRITA =
  /^<b>(?:(?!<\/b>|<a )[^\n\r])+<\/b>(?:[ \t\n\v\f\r,]*<b>(?:(?!<\/b>|<a )[^\n\r])+<\/b>)*$/

/** Lo que mide una ilustración en la página impresa; las muy pequeñas son adornos. */
const ADORNOS = ['eighth', 'sixteenth', 'tenth', 'twelfth']
const PEQUENAS = ['quarter', 'third', 'half', 'fifth', 'sixth']

/** Una marca interna: el texto de ese `span` es el número de la lista, no parte del párrafo. */
const MARCA = '#marca'

const esCaja = (a: Abierta) => a.etiqueta === 'aside' || DE_CAJA.some((c) => a.clases.has(c))

/** Dónde acaba la etiqueta que empieza en `desde`; un «>» entre comillas no la cierra. */
const finDeEtiqueta = (s: string, desde: number): number => {
  let comilla = ''
  for (let i = desde; i < s.length; i++) {
    const c = s.charAt(i)
    if (comilla) {
      if (c === comilla) comilla = ''
    } else if (c === '"' || c === "'") comilla = c
    else if (c === '>') return i
  }
  return s.length
}

/** La posición tras el cierre de la etiqueta ya abierta, contando las iguales de dentro. */
const trasElCierre = (s: string, desde: number, etiqueta: string): number => {
  let hondura = 1
  let i = desde
  while (i < s.length) {
    const menor = s.indexOf('<', i)
    if (menor < 0) return s.length
    const fin = finDeEtiqueta(s, menor)
    if (s.startsWith(`</${etiqueta}`, menor)) hondura--
    else if (s.startsWith(`<${etiqueta}`, menor)) hondura++
    i = Math.min(fin + 1, s.length)
    if (hondura === 0) return i
  }
  return s.length
}

const atributo = (atributos: string, nombre: string): null | string => {
  const clave = `${nombre}="`
  let i = atributos.indexOf(clave)
  // Que sea el atributo entero: «src» no debe casar con «data-img-small-src».
  while (i > 0 && !/\s/.test(atributos.charAt(i - 1))) i = atributos.indexOf(clave, i + 1)
  if (i < 0) return null
  const desde = i + clave.length
  const hasta = atributos.indexOf('"', desde)
  return hasta < 0 ? null : atributos.slice(desde, hasta)
}

/** Quita lo vacío: la app ya da esos valores por defecto y la respuesta pesa la mitad. */
const sinVacios = (bloque: WolBlock): WolBlock =>
  Object.fromEntries(
    Object.entries(bloque).filter(([, v]) => (Array.isArray(v) ? v.length > 0 : Boolean(v)))
  ) as unknown as WolBlock

/**
 * El texto de un documento, en orden y por bloques. El HTML se recorre etiqueta a
 * etiqueta porque hace falta saber dentro de qué se está (recuadros, listas dentro de
 * listas, tablas, notas). El texto sale como HTML mínimo: `b`, `i`, `sup`, `sub`, `br`
 * y los enlaces que la app sabe abrir.
 */
export const bloquesDeDocumento = (
  contenido: string,
  host = '',
  esCancion = false
): WolBlock[] => {
  const salida: WolBlock[] = []
  const pila: Abierta[] = []
  /** Etiqueta de origen → la que se escribió. */
  const linea: [string, string][] = []
  let texto = ''
  let marca = ''
  let enMarca = 0
  let pid = 0
  let caja = 0
  let cajas = 0
  let celdas: null | string[] = null
  let filaDeCabecera = false
  let imagen = ''
  let proporcion = 0
  let descripcion = ''
  let pie = ''

  const dentro = (...etiquetas: string[]) => pila.some((a) => etiquetas.includes(a.etiqueta))
  const poner = (bloque: WolBlock) => salida.push(sinVacios(bloque))
  const ultimaLista = () => pila.findLast((a) => a.etiqueta === 'ol' || a.etiqueta === 'ul')

  const soltar = () => {
    for (const [, escrita] of linea.toReversed()) {
      if (escrita && escrita !== MARCA) texto += `</${escrita}>`
    }
    linea.length = 0
    enMarca = 0
    const html = texto.replace(ESPACIOS, ' ').trim()
    texto = ''
    const plano = textoPlano(html)
    if (!plano) return
    if (dentro('figure')) {
      // El pie y, si lo trae, el crédito de la foto.
      pie = `${pie} ${plano}`.trim()
      return
    }
    if (celdas && dentro('td', 'th')) {
      const ultima = celdas.at(-1)
      celdas[celdas.length - 1] = ultima ? `${ultima}<br>${html}` : html
      return
    }
    const propia = pila.findLast((a) => a.etiqueta === 'p' || /^h.$/.test(a.etiqueta))
    const clases = propia?.clases ?? new Set<string>()
    const punto = pila.findLast((a) => a.etiqueta === 'li')
    if (dentro('header') && propia?.etiqueta === 'h1') return // el título va aparte

    let type = 'parrafo'
    if (propia?.etiqueta === 'h1' || propia?.etiqueta === 'h2') type = 'seccion'
    else if (propia && propia.etiqueta !== 'p') type = 'apartado'
    else if (clases.has('themeScrp')) type = 'tema'
    else if (clases.has('contextTtl') || clases.has('featureTtl')) type = 'antetitulo'
    else if (clases.has('qu')) type = 'pregunta'
    else if (pila.some((a) => a.clases.has('fn-ref'))) type = 'nota'
    else if (esCancion && propia) type = 'verso'
    else if (punto) type = 'punto'
    else if (dentro('blockquote')) type = 'cita'
    // Los libros antiguos ponen sus subtítulos como párrafos enteros en negrita.
    else if (html.length < 220 && TODO_EN_NEGRITA.test(html)) type = 'apartado'

    let marker = ''
    if (punto && !punto.marcaUsada) {
      punto.marcaUsada = true
      const lista = ultimaLista()
      if (marca.trim()) marker = textoPlano(marca)
      else if (!lista || SIN_MARCA.some((c) => lista.clases.has(c))) marker = ''
      else marker = lista.etiqueta === 'ol' ? `${lista.numero}.` : '•'
    }
    marca = ''
    const level = pila.filter((a) => a.etiqueta === 'li').length
    poner({ box: caja, level, marker, pid, text: html, type })
  }

  const cerrar = (etiqueta: string) => {
    if (DE_BLOQUE.has(etiqueta)) {
      soltar()
      const k = pila.findLastIndex((a) => a.etiqueta === etiqueta)
      if (k >= 0) pila.length = k
      if (etiqueta === 'figure' && imagen) {
        const medidas = pila.flatMap((a) => [...a.clases])
        if (!medidas.some((m) => ADORNOS.includes(m))) {
          poner({
            alt: descripcion,
            box: caja,
            caption: pie,
            image: imagen,
            pid,
            ratio: proporcion,
            small: medidas.some((m) => PEQUENAS.includes(m)),
            type: 'imagen'
          })
        }
        imagen = ''
      } else if (etiqueta === 'tr') {
        if (celdas?.some(Boolean)) {
          poner({ box: caja, cells: celdas, pid, type: filaDeCabecera ? 'cabecera' : 'fila' })
        }
        celdas = null
      }
      if (caja > 0 && !pila.some(esCaja)) caja = 0
      return
    }
    const k = linea.findLastIndex(([origen]) => origen === etiqueta)
    if (k < 0) return
    const escrita = linea.splice(k, 1)[0]?.[1]
    if (escrita === MARCA) enMarca--
    else if (escrita && enMarca === 0) texto += `</${escrita}>`
  }

  let i = 0
  while (i < contenido.length) {
    const menor = contenido.indexOf('<', i)
    if (menor < 0) {
      texto += contenido.slice(i)
      break
    }
    if (enMarca > 0) marca += contenido.slice(i, menor)
    else texto += contenido.slice(i, menor)
    if (contenido.startsWith('<!--', menor)) {
      const fin = contenido.indexOf('-->', menor)
      i = fin < 0 ? contenido.length : fin + 3
      continue
    }
    const mayor = finDeEtiqueta(contenido, menor)
    const cierra = contenido.charAt(menor + 1) === '/'
    const dentroDeEtiqueta = contenido.slice(menor + (cierra ? 2 : 1), mayor)
    const nombre = /^[a-z\d]*/i.exec(dentroDeEtiqueta)?.[0] ?? ''
    const etiqueta = nombre.toLowerCase()
    i = Math.min(mayor + 1, contenido.length)

    if (cierra) {
      cerrar(etiqueta)
      continue
    }

    const atributos = dentroDeEtiqueta.slice(nombre.length)
    const clases = new Set((atributo(atributos, 'class') ?? '').split(' ').filter(Boolean))
    if (SIN_TEXTO.has(etiqueta) || clases.has('gen-field')) {
      i = trasElCierre(contenido, i, etiqueta)
      continue
    }

    const deLinea = DE_LINEA.get(etiqueta)
    if (etiqueta === 'br') texto += '<br>'
    else if (etiqueta === 'img') {
      const src = atributo(atributos, 'src')
      if (src !== null && dentro('figure')) {
        const ancho = Number(atributo(atributos, 'width')) || 0
        const alto = Number(atributo(atributos, 'height')) || 0
        imagen = src.startsWith('/') ? host + src : src
        proporcion = ancho > 0 && alto > 0 ? ancho / alto : 0
        descripcion = textoPlano(atributo(atributos, 'alt') ?? '')
        pie = ''
      }
    } else if (DE_BLOQUE.has(etiqueta)) {
      soltar()
      if (etiqueta === 'li') {
        const lista = ultimaLista()
        if (lista) lista.numero++
      }
      const abierta: Abierta = { clases, etiqueta, marcaUsada: false, numero: 0 }
      pila.push(abierta)
      if (caja === 0 && esCaja(abierta)) caja = ++cajas
      const parrafo = atributo(atributos, 'data-pid')
      if (parrafo && /^\d+$/.test(parrafo)) pid = Number(parrafo)
      if (etiqueta === 'tr') {
        celdas = []
        filaDeCabecera = false
      } else if (etiqueta === 'td' || etiqueta === 'th') {
        celdas?.push('')
        if (etiqueta === 'th' && dentro('thead')) filaDeCabecera = true
      }
    } else if (deLinea) {
      linea.push([etiqueta, deLinea])
      if (enMarca === 0) texto += `<${deLinea}>`
    } else if (etiqueta === 'a') {
      const destino = sinEntidades(atributo(atributos, 'href') ?? '')
      if (ENLACE_UTIL.test(destino)) {
        linea.push(['a', 'a'])
        texto += `<a href="${destino}">`
      } else if (clases.has('fn') || clases.has('fn-symbol')) {
        // La llamada de una nota va como índice, sin enlace: la nota está al final.
        linea.push(['a', 'sup'])
        texto += '<sup>'
      } else linea.push(['a', ''])
    } else if (etiqueta === 'span') {
      const esMarca = clases.has('txtSrcBullet') && dentro('li')
      linea.push(['span', esMarca ? MARCA : ''])
      if (esMarca) enMarca++
    } else if (!SIN_CIERRE.has(etiqueta)) linea.push([etiqueta, ''])
  }
  soltar()
  return salida
}

/**
 * Un capítulo listo para leer, sin el título (que la pantalla ya pone arriba). Los
 * libros antiguos lo repiten en el primer o segundo párrafo, y lo que haya antes
 * («Capítulo 5») es su antetítulo.
 */
export const capituloDeDocumento = (
  contenido: string,
  titulo: string,
  host = '',
  esCancion = false
): WolBlock[] => {
  const todos = bloquesDeDocumento(contenido, host, esCancion)
  const buscado = titulo.toLowerCase()
  const k = todos
    .slice(0, 4)
    .findIndex((b) => b.type !== 'imagen' && textoPlano(b.text ?? '').toLowerCase() === buscado)
  if (k < 0) return todos
  return [
    ...todos.slice(0, k).map((b) => (b.type === 'imagen' ? b : { ...b, type: 'antetitulo' })),
    ...todos.slice(k + 1)
  ]
}
