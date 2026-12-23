export function versePath(chapter, number) {
  return `/${chapter}/${number}/`
}

export function verseIdPath(id) {
  const match = /^BG-(\d{2})-(\d{3})$/.exec(id)
  return match ? versePath(Number(match[1]), Number(match[2])) : null
}

const pages = new Set(['chapters', 'glossary', 'popular', 'about'])

export function selectRoute(pathname, base) {
  const prefix = base.replace(/\/$/, '')
  if (prefix && pathname !== prefix && !pathname.startsWith(prefix + '/')) return { page: 'missing' }
  const path = pathname.slice(prefix.length).replace(/^\/+|\/+$/g, '')
  if (!path) return { page: 'reader', chapter: 1, number: 1 }
  if (pages.has(path)) return { page: path }
  const match = /^(\d{1,2})\/(\d{1,3})$/.exec(path)
  if (!match) return { page: 'missing' }
  const chapter = Number(match[1])
  const number = Number(match[2])
  if (chapter < 1 || chapter > 18 || number < 1 || number > 78) return { page: 'missing' }
  return { page: 'reader', chapter, number }
}
