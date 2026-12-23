import { useEffect, useState } from 'react'
import type { ReactNode } from 'react'
import type { ApiClient, Schema } from 'api-client'
import { Link, useNavigate } from './navigation'
import { verseIdPath, versePath } from './routes.mjs'
import { Busy, Failure, useLoad } from './state'

export type Chapter = Schema['Chapter']
export type Verse = Schema['VerseDetail']
export type Source = Schema['Source']
type Speaker = 'krishna' | 'arjuna' | 'sanjaya' | 'dhritarashtra'
const people: Record<string, string> = {
  krishna: 'Śrī Kṛṣṇa', arjuna: 'Arjuna', sanjaya: 'Sañjaya', dhritarashtra: 'Dhṛtarāṣṭra',
  duryodhana: 'Duryodhana', 'sanjaya-arjuna': 'Sañjaya / Arjuna', dronacharya: 'Droṇācārya',
  'kaurava-commanders': 'Kaurava commanders', 'dhritarashtra-krishna': 'Dhṛtarāṣṭra / Śrī Kṛṣṇa',
}

function person(id?: string | null) { return id ? people[id] ?? id : null }

export function VerseLink({ id, children }: { id: string; children?: ReactNode }) {
  const to = verseIdPath(id)
  const label = to?.split('/').filter(Boolean).join('.') ?? id
  return to ? <Link to={to} className="xref" aria-label={`Jump to ${id}`}>{children ?? label}</Link> : <span>{children ?? label}</span>
}

export function SourceLink({ source }: { source: Source }) {
  const url = source.url && /^https?:\/\//i.test(source.url) ? source.url : null
  return <><strong>{source.title}</strong>{url && <> (<a href={url}>Source</a>)</>}
    {source.attribution && <small className="source-note">{source.attribution}</small>}
    {source.license && <small className="source-note">{source.license}</small>}
  </>
}

export function LabeledCard({ label, children }: { label: string; children: ReactNode }) {
  return <div className="card"><div className="card-label">{label}</div>{children}</div>
}

export type Filters = { chapter: number; speaker: Speaker | ''; scope: 'chapter' | 'all'; text: string }
export function VerseNavigator({ api, chapters, filters, change, active }: {
  api: ApiClient; chapters: Chapter[]; filters: Filters; change: (filter: Filters) => void; active?: string
}) {
  const [query, setQuery] = useState(filters.text)
  useEffect(() => {
    const timeout = window.setTimeout(() => setQuery(filters.text.trim()), 300)
    return () => window.clearTimeout(timeout)
  }, [filters.text])
  const validQuery = query.length > 1 ? query : undefined
  const chapter = filters.scope === 'chapter' ? filters.chapter : undefined
  const state = useLoad(`search:${chapter}:${filters.speaker}:${validQuery}`, async signal => {
    const rows: Schema['Verse'][] = []
    const cursors = new Set<string>()
    let cursor: string | undefined
    do {
      const page = await api.get('/v1/verses', {
        signal,
        query: { chapter, speaker: filters.speaker || undefined, term: validQuery, limit: 200, cursor },
      })
      rows.push(...page.data)
      cursor = page.meta.pagination?.nextCursor ?? undefined
      if (cursor) {
        if (cursors.has(cursor)) throw new Error('The verse list returned a repeated cursor.')
        cursors.add(cursor)
      }
    } while (cursor)
    if (validQuery && /^\d{1,2}\.\d{1,3}$/.test(validQuery)) {
      const [chapterNumber, verseNumber] = validQuery.split('.').map(Number)
      rows.sort((a, b) => Number(b.chapter_id === chapterNumber && b.number === verseNumber)
        - Number(a.chapter_id === chapterNumber && a.number === verseNumber))
    }
    return rows
  })
  useEffect(() => {
    const selected = document.querySelector<HTMLElement>('.nav-item[aria-current="page"]')
    const list = selected?.closest('.verse-nav')
    if (!selected || !list || !selected.offsetParent) return
    const current = selected.getBoundingClientRect()
    const viewport = list.getBoundingClientRect()
    if (current.top < viewport.top) list.scrollTop += current.top - viewport.top
    if (current.bottom > viewport.bottom) list.scrollTop += current.bottom - viewport.bottom
  }, [active, state.data])
  const rows = state.data
  return <>
    <label className="sr-only" htmlFor="chapter-select">Chapter</label>
    <select id="chapter-select" value={filters.chapter}
      onChange={event => change({ ...filters, chapter: Number(event.target.value), scope: 'chapter' })}>
      {chapters.map(item => <option key={item.id} value={item.id}>Ch. {item.id}: {item.name_en} ({item.verse_count})</option>)}
    </select>
    <label className="sr-only" htmlFor="speaker-select">Speaker</label>
    <select id="speaker-select" value={filters.speaker}
      onChange={event => change({ ...filters, speaker: event.target.value as Filters['speaker'] })}>
      <option value="">All speakers</option>
      {(['krishna', 'arjuna', 'sanjaya', 'dhritarashtra'] as const).map(key => <option key={key} value={key}>{people[key]}</option>)}
    </select>
    <label className="sr-only" htmlFor="verse-search">Search verses</label>
    <input id="verse-search" type="search" placeholder="Search Sanskrit, IAST, English, 2.47…"
      value={filters.text} onChange={event => change({ ...filters, text: event.target.value })} />
    <fieldset className="scope">
      <legend className="sr-only">Search scope</legend>
      {(['chapter', 'all'] as const).map(scope => <label key={scope} className={filters.scope === scope ? 'selected' : ''}>
        <input type="radio" name="search-scope" value={scope} checked={filters.scope === scope}
          onChange={() => change({ ...filters, scope })} />
        <span>{scope === 'chapter' ? 'This chapter' : 'All 700 verses'}</span>
      </label>)}
    </fieldset>
    {state.error ? <Failure error={state.error} retry={state.retry} /> : !rows ? <Busy label="Loading verses…" /> : <>
      <div className="verse-nav">
        {rows.slice(0, 120).map(row => row.id && row.chapter_id && row.number ? <Link key={row.id}
          to={versePath(row.chapter_id, row.number)} className="nav-item"
          aria-current={row.id === active ? 'page' : undefined}>
          <span className="nav-item-meta"><strong>{row.chapter_id}.{row.number}</strong>
            {row.has_commentary && <span>★ commentary</span>}
          </span>
          {row.translation_preview ? <small>{row.translation_preview}</small>
            : <small lang="sa-Latn">{row.iast?.split('\n').slice(-2).join(' ')}</small>}
        </Link> : null)}
      </div>
      {rows.length === 0 && <p className="hint" role="status">{validQuery ? `No verses match “${validQuery}”.` : 'No verses match these filters.'}</p>}
      {rows.length > 120 && <p className="hint" role="status">Showing first 120 of {rows.length} matches.</p>}
    </>}
  </>
}

export function Scripture({ sanskrit, iast }: { sanskrit?: string; iast?: string }) {
  return <>
    <p className="sanskrit" lang="sa">{sanskrit}</p>
    <p className="iast" lang="sa-Latn">{iast}</p>
  </>
}

function WordTable({ rows }: { rows: NonNullable<Verse['words']> }) {
  return <div className="table-wrap" role="region" tabIndex={0} aria-label="Word-by-word analysis">
    <table><thead><tr>{['Sanskrit', 'IAST', 'Root', 'Grammar', 'Literal', 'Contextual'].map(label => <th key={label} scope="col">{label}</th>)}</tr></thead>
      <tbody>{rows.map(row => <tr key={row.position}>
        <td lang="sa">{row.sanskrit}</td><td lang="sa-Latn">{row.iast}</td><td>{row.root}</td><td>{row.grammar}</td><td>{row.literal}</td><td>{row.contextual}</td>
      </tr>)}</tbody>
    </table>
  </div>
}

type ReaderProps = { api: ApiClient; chapter: number; number: number; chapters: Chapter[]; sources: Source[] }

export function Reader({ api, chapter, number, chapters, sources }: ReaderProps) {
  const route = `${chapter}.${number}`
  const state = useLoad(route, signal => api.get('/v1/verses/{verse}', {
    params: { verse: route }, query: { include: 'translations,words,explanation,commentaries,xrefs' }, signal,
  }).then(response => response.data))
  const verse = state.data
  const title = chapters.find(ch => ch.id === chapter)
  const previousChapter = chapters.find(ch => ch.id === chapter - 1)
  const nextChapter = chapters.find(ch => ch.id === chapter + 1)
  const previous = number > 1 ? versePath(chapter, number - 1) : previousChapter ? versePath(chapter - 1, previousChapter.verse_count) : null
  const next = title && number < title.verse_count ? versePath(chapter, number + 1) : nextChapter ? versePath(chapter + 1, 1) : null
  const navigate = useNavigate()
  const [toast, setToast] = useState('')
  useEffect(() => {
    if (!toast) return
    const timeout = window.setTimeout(() => setToast(''), 1500)
    return () => window.clearTimeout(timeout)
  }, [toast])
  useEffect(() => {
    if (!verse) return
    const onKey = (event: KeyboardEvent) => {
      if (event.altKey || event.ctrlKey || event.metaKey || event.shiftKey || event.defaultPrevented ||
          (event.target instanceof HTMLElement && event.target.closest('input,textarea,select,button,[contenteditable],dialog,.table-wrap'))) return
      const path = event.key === 'ArrowLeft' ? previous : event.key === 'ArrowRight' ? next : null
      if (path) { event.preventDefault(); navigate(path) }
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [navigate, next, previous, verse])
  const copy = async (text: string, label: string) => {
    try { await navigator.clipboard.writeText(text); setToast(`${label} copied`) }
    catch { setToast('Unable to copy. Select the text to copy it.') }
  }
  if (state.error) return <div className="reading"><Failure error={state.error} retry={state.retry} /></div>
  if (!verse) return <Busy label="Loading verse…" />
  const explanation = verse.explanation
  const sourceIds = new Set([
    ...verse.translations?.map(item => item.source_id) ?? [],
    ...verse.commentaries?.map(item => item.source_id) ?? [],
  ])
  const verseSources = sources.filter(source => sourceIds.has(source.id))
  const archive = verse.translations?.filter(item => item.kind === 'archive')
  const speaker = person(verse.speaker_id)
  const listener = person(verse.listener_id)
  return <div className="reading">
    {verse.prelude && <div className="hero prelude">
      <div className="verse-meta">Prelude to Chapter 13 · unnumbered</div>
      <span className="badge">Arjuna → Śrī Kṛṣṇa</span>
      <Scripture sanskrit={verse.prelude.sanskrit} iast={verse.prelude.iast} />
      <p className="prose">{verse.prelude.translation}</p>
      {verse.numbering_note && <div className="notice">{verse.numbering_note}</div>}
    </div>}
    <article className="hero">
      <div className="hero-meta">
        <h1 className="verse-meta">Chapter {chapter}, Verse {number} · {verse.id}</h1>
        {speaker && <span className="badge">{speaker}{listener && ` → ${listener}`}</span>}
        {verse.has_commentary && <span className="badge">★ commentary</span>}
        {verse.alt_number_701 && <span className="badge">701 edition · {chapter}.{verse.alt_number_701}</span>}
      </div>
      {title && <p className="chapter-name" lang="sa">{title.name_sa}</p>}
      <Scripture sanskrit={verse.sanskrit} iast={verse.iast} />
      <div className="copy-actions">
        <button onClick={() => void copy(location.href, 'Link')}>Copy link</button>
        <button onClick={() => void copy(verse.sanskrit ?? '', 'Sanskrit')}>Copy Sanskrit</button>
        <button onClick={() => void copy(verse.iast ?? '', 'IAST')}>Copy IAST</button>
      </div>
    </article>
    {title?.summary && <details className="disclosure"><summary>About Chapter {chapter} · {title.name_en}</summary><p className="prose">{title.summary}</p></details>}
    {verse.translations?.length ? <section className="section"><h2>Translation</h2>
      {verse.translations.filter(item => item.kind !== 'archive').map((item, i) => <LabeledCard key={i}
        label={item.kind === 'literal' ? 'Literal translation' : 'Contemporary English translation'}><p className="prose">{item.body}</p></LabeledCard>)}
      {!!archive?.length && <details className="disclosure"><summary>Archive translation</summary>
        {archive.map((item, i) => <p className="prose" key={i}>{item.body}</p>)}
      </details>}
    </section> : null}
    {verse.words?.length ? <section className="section"><h2>Word-by-Word Analysis</h2><WordTable rows={verse.words} /></section> : null}
    {explanation ? <section className="section"><h2>Explanation &amp; Context</h2>
      {explanation.summary && <p className="prose"><strong>{explanation.summary}</strong></p>}
      {explanation.detail && <p className="prose">{explanation.detail}</p>}
      {explanation.practical && <div className="notice"><strong>Practical Application:</strong> {explanation.practical}</div>}
      <div className="pills">{explanation.concepts?.map(concept => <span className="badge" key={concept}>{concept}</span>)}</div>
      {[
        ['Common Misunderstandings', explanation.misunderstandings],
        ['Reflection Questions', explanation.reflections],
      ].map(([label, values]) => Array.isArray(values) && values.length > 0 && <details className="disclosure" key={String(label)}>
        <summary>{label}</summary><ul>{values.map(value => <li key={value}>{value}</li>)}</ul>
      </details>)}
    </section> : !verse.words?.length && <p className="notice">Commentary is unavailable for this verse.</p>}
    {verse.commentaries?.length ? <section className="section"><h2>Interpretations</h2>
      {verse.commentaries.map(item => <LabeledCard key={item.id} label={`${item.tradition} — ${item.commentator}`}>
        <p className="prose">{item.summary}</p>
      </LabeledCard>)}
    </section> : null}
    {verse.xrefs?.length ? <section className="section"><h2>Cross-References</h2>
      <ul className="reference-list">{verse.xrefs.map(ref => <li key={`${ref.to_verse}:${ref.relationship}`}>
        <VerseLink id={ref.to_verse} /> <span className="badge">{ref.relationship.replaceAll('_', ' ')}</span>
        {ref.note && ` — ${ref.note}`}
      </li>)}</ul>
    </section> : null}
    {!!verseSources.length && <section className="section"><h2>Sources</h2><ul className="reference-list">
      {verseSources.map(source => <li key={source.id}><SourceLink source={source} /></li>)}
    </ul></section>}
    <nav className="pager" aria-label="Adjacent verses">
      {previous ? <Link to={previous}>← Previous</Link> : <span className="disabled">← Start</span>}
      <span>#{verse.global_no} of 700 <span className="pager-tip">· Use ← / →</span></span>
      {next ? <Link to={next}>Next →</Link> : <span className="disabled">End →</span>}
    </nav>
    <div className={toast ? 'toast' : 'sr-only'} role="status">{toast}</div>
  </div>
}
