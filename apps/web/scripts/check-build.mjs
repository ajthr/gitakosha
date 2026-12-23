import assert from 'node:assert/strict'
import { readFile, access, readdir } from 'node:fs/promises'

const dir = new URL('../dist/', import.meta.url)
const read = path => readFile(new URL(path, dir), 'utf8')
const sitemap = await read('sitemap.xml')
assert.equal((sitemap.match(/<loc>/g) ?? []).length, 706)
assert.match(sitemap, /\/18\/78\/<\/loc>/)
assert.match(sitemap, /\/support\/<\/loc>/)
const support = await read('support/index.html')
assert.match(support, /<h1[^>]*>Help keep the Gītā accessible\.<\/h1>/)
assert.match(support, /rel="canonical" href="[^"]*\/support\/"/)
assert.match(await read('13/1/index.html'), /Prelude to Chapter 13 · unnumbered/)
assert.match(await read('2/47/index.html'), /BG-02-047/)
assert.match(await read('404.html'), /name="robots" content="noindex"/)
assert.equal(JSON.parse(await read('config.json')).clientId, 'gita-web')
assert.equal(JSON.parse(await read('manifest.webmanifest')).start_url, '.')
const versePages = await Promise.all(Array.from({ length: 18 }, (_, index) =>
  readdir(new URL(`${index + 1}/`, dir), { withFileTypes: true }),
))
assert.equal(versePages.flat().filter(entry => entry.isDirectory()).length, 700)
for (const file of ['chapters/index.html', 'glossary/index.html', 'popular/index.html', 'about/index.html', 'logo.svg']) {
  await access(new URL(file, dir))
}
console.log('Verified 700 verse pages, 6 entry pages, sitemap, fallback and runtime config.')
