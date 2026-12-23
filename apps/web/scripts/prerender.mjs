import { readFile, mkdir, writeFile } from 'node:fs/promises'
import { fileURLToPath } from 'node:url'
import { versePath } from '../src/routes.mjs'

const app = new URL('../', import.meta.url)
const output = new URL('dist/', app)
const snapshot = new URL('../../../data/gita.json', import.meta.url)
const base = '/' + (process.env.VITE_BASE ?? '').split('/').filter(Boolean).join('/')
const origin = new URL(process.env.WEB_SITE_ORIGIN || 'http://localhost:4173').origin
const site = origin + base.replace(/\/$/, '')
const apiUrl = process.env.WEB_API_BASE_URL?.trim()
const escape = text => String(text ?? '').replace(/[&<>"']/g, char => ({
  '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;',
})[char])

function staticVerse(verse) {
  const prelude = verse.pre ? `<section class="hero prelude"><h2>Prelude to Chapter 13 · unnumbered</h2>
    <p class="sanskrit" lang="sa">${escape(verse.pre.sa)}</p><p class="iast" lang="sa-Latn">${escape(verse.pre.tr)}</p>
    <p class="prose">${escape(verse.pre.en)}</p><p>${escape(verse.rn)}</p></section>` : ''
  const alternate = verse.c === 13 ? ` <span class="badge">701 edition · 13.${verse.v + 1}</span>` : ''
  return `<main id="main" class="reading"><p><a href="${escape(base.replace(/\/$/, '') + '/')}">Gitakosha</a></p>${prelude}
    <article class="hero"><h1 class="verse-meta">Chapter ${verse.c}, Verse ${verse.v} · ${escape(verse.id)}</h1>${alternate}
    <p class="sanskrit" lang="sa">${escape(verse.sa)}</p><p class="iast" lang="sa-Latn">${escape(verse.tr)}</p></article>
    <section class="section"><h2>Translation</h2><p class="prose">${escape(verse.rd || verse.en)}</p></section></main>`
}

const html = await readFile(new URL('index.html', output), 'utf8')
const { verses } = JSON.parse(await readFile(snapshot, 'utf8'))
if (verses.length !== 700 || new Set(verses.map(verse => verse.id)).size !== 700) {
  throw new Error('Expected 700 distinct verses in the validated snapshot.')
}

await writeFile(new URL('404.html', output), html.replace('</head>', '  <meta name="robots" content="noindex" />\n</head>'))
if (apiUrl) {
  const parsed = new URL(apiUrl)
  if (parsed.protocol !== 'https:' || parsed.username || parsed.password || parsed.search || parsed.hash) {
    throw new Error('WEB_API_BASE_URL must be a public HTTPS API URL.')
  }
  await writeFile(new URL('config.json', output), JSON.stringify({ apiBaseUrl: apiUrl, clientId: 'gita-web' }) + '\n')
}

const readerPages = ['/chapters/', '/glossary/', '/popular/', '/about/']
const links = ['/', ...readerPages, '/support/']
const supportFile = new URL('support/index.html', output)
const support = await readFile(supportFile, 'utf8')
await writeFile(supportFile, support.replace('</head>', () =>
  `  <link rel="canonical" href="${escape(site + '/support/')}" />\n</head>`))
for (const verse of verses) {
  const path = versePath(verse.c, verse.v)
  links.push(path)
  const folder = new URL(path.slice(1), output)
  await mkdir(folder, { recursive: true })
  const title = `Bhagavad Gītā ${verse.c}.${verse.v} · Gitakosha`
  const description = (verse.rd || verse.en || verse.tr).replace(/\s+/g, ' ').slice(0, 160)
  const page = html
    .replace(/<title>.*?<\/title>/, () => `<title>${escape(title)}</title>`)
    .replace(/<meta name="description" content="[^"]*"\s*\/>/, () => `<meta name="description" content="${escape(description)}" />`)
    .replace('</head>', () => `  <link rel="canonical" href="${escape(site + path)}" />\n</head>`)
    .replace('<div id="root"></div>', () => `<div id="root">${staticVerse(verse)}</div>`)
  await writeFile(new URL('index.html', folder), page)
}
for (const path of readerPages) {
  const folder = new URL(path.slice(1), output)
  await mkdir(folder, { recursive: true })
  await writeFile(new URL('index.html', folder), html)
}
const entries = links.map(path => `  <url><loc>${escape(site + path)}</loc></url>`).join('\n')
await writeFile(new URL('sitemap.xml', output), `<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n${entries}\n</urlset>\n`)
await writeFile(new URL('robots.txt', output), `User-agent: *\nSitemap: ${site}/sitemap.xml\n`)
console.log(`Prerendered ${verses.length} verse pages in ${fileURLToPath(output)}.`)
