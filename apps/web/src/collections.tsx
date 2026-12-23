import type { ApiClient, Schema } from 'api-client'
import { Link } from './navigation'
import { Busy, Failure, useLoad } from './state'
import { LabeledCard, SourceLink, VerseLink } from './reader'
import { verseIdPath } from './routes.mjs'
import './collections.css'

function VersePills({ verses }: { verses: string[] }) {
  return <ul className="pills reference-pills">{verses.map(id => <li key={id}><VerseLink id={id} /></li>)}</ul>
}

export function Glossary({ api }: { api: ApiClient }) {
  const state = useLoad('glossary', async signal => {
    const [terms, themes] = await Promise.all([api.get('/v1/glossary', { signal }), api.get('/v1/themes', { signal })])
    return { terms: terms.data, themes: themes.data }
  })
  if (state.error) return <div className="reading"><Failure error={state.error} retry={state.retry} /></div>
  if (!state.data) return <Busy label="Loading glossary…" />
  return <div className="reading">
    <h1>Core Philosophical Glossary</h1>
    <p className="intro">Follow a verse reference to read the passage in context.</p>
    {state.data.terms.map(term => <LabeledCard key={term.id} label={term.iast}>
      <h2 className="term-sanskrit" lang="sa">{term.sanskrit}</h2>
      <p>{term.meaning}</p><VersePills verses={term.key_verses} />
    </LabeledCard>)}
    <section className="section">
      <h2 className="view-heading">Key Themes Across Chapters</h2>
      {state.data.themes.map(theme => <LabeledCard key={theme.id} label={`Chapters ${theme.chapters.join(', ')}`}>
        <h3 className="theme-title">{theme.title}</h3>
        <VersePills verses={theme.key_verses} />
      </LabeledCard>)}
    </section>
  </div>
}

export function Popular({ api }: { api: ApiClient }) {
  const state = useLoad('popular', async signal => {
    const list = (await api.get('/v1/popular', { signal })).data
    const entries = []
    for (let i = 0; i < list.length; i += 4) {
      entries.push(...await Promise.all(list.slice(i, i + 4).map(async item => {
        const verse = (await api.get('/v1/verses/{verse}', { params: { verse: item.verse_id }, signal })).data
        return { ...item, preview: verse.sanskrit?.split('\n').slice(-2).join(' ') }
      })))
    }
    return entries
  })
  if (state.error) return <div className="reading"><Failure error={state.error} retry={state.retry} /></div>
  if (!state.data) return <Busy label="Loading popular verses…" />
  return <div className="reading">
    <h1>Popular Verses</h1>
    <ol className="popular-list">{state.data.map(item => {
      const to = verseIdPath(item.verse_id)
      if (!to) return null
      return <li key={item.verse_id}><Link className="card-link" to={to}>
        <strong>{to.split('/').filter(Boolean).join('.')}</strong> — {item.label}
        <span className="popular-preview" lang="sa">{item.preview}</span>
      </Link></li>
    })}</ol>
  </div>
}

function isSanskrit(text: string | null) { return text && /[\u0900-\u097f]/.test(text) ? 'sa' : undefined }

export function About({ api, sources }: { api: ApiClient; sources: Schema['Source'][] }) {
  const state = useLoad('corrections', async signal => {
    const items: Schema['Correction'][] = []
    const seen = new Set<string>()
    let cursor: string | undefined
    do {
      const page = await api.get('/v1/corrections', { signal, query: { cursor } })
      items.push(...page.data)
      cursor = page.meta.pagination?.nextCursor ?? undefined
      if (cursor && seen.has(cursor)) throw new Error('The corrections list returned a repeated cursor.')
      if (cursor) seen.add(cursor)
    } while (cursor)
    return items
  })
  return <div className="reading">
    <h1>About this reference</h1>
    <LabeledCard label="Verse numbering">
      <p className="prose">This reference follows the traditional 700-verse count. Chapter 13 has 34 numbered verses.
        Arjuna’s opening question, <i lang="sa-Latn">prakṛtiṃ puruṣaṃ caiva</i>, appears as an unnumbered prelude on <VerseLink id="BG-13-001" />.
        In editions that number the question, the following Chapter 13 verse numbers are one higher.</p>
    </LabeledCard>
    <LabeledCard label="Sources and licensing">
      <p className="prose">Sanskrit and IAST were cross-checked for every verse. Source-specific terms apply to translations and commentary.</p>
      <ul className="reference-list">{sources.map(source => <li key={source.id}><SourceLink source={source} /></li>)}</ul>
    </LabeledCard>
    <section className="section">
      <h2 className="view-heading">Corrections made in this edition{state.data ? ` (${state.data.length})` : ''}</h2>
      {state.error ? <Failure error={state.error} retry={state.retry} /> : !state.data ? <Busy label="Loading corrections…" /> :
        !state.data.length ? <p>No corrections recorded.</p> : <>
          <p className="hint">Scroll the table to view all columns.</p>
          <div className="table-wrap" tabIndex={0} role="region" aria-label="Corrections audit log">
            <table><thead><tr>{['Verse', 'Field', 'Was', 'Now', 'Why'].map(label => <th scope="col" key={label}>{label}</th>)}</tr></thead>
              <tbody>{state.data.map(row => <tr key={row.id}>
                <td><VerseLink id={row.verse_id} /></td><td>{row.field}</td><td lang={isSanskrit(row.was)}>{row.was}</td>
                <td lang={isSanskrit(row.now)}>{row.now}</td><td>{row.reason}</td>
              </tr>)}</tbody>
            </table>
          </div>
        </>}
    </section>
  </div>
}
