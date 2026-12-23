import { useEffect, useRef, useState } from 'react'
import type { CSSProperties, ReactNode } from 'react'
import type { ApiClient } from 'api-client'
import { Link, localUrl, useNavigate } from './navigation'
import { versePath, type Route } from './routes.mjs'
import { Chapters } from './chapters'
import { About, Glossary, Popular } from './collections'
import { Reader, VerseNavigator, type Filters } from './reader'
import { Busy, Failure, useLoad } from './state'
import './reader.css'

const pages = [
  ['reader', '/', 'Verses'], ['chapters', '/chapters/', '18 Chapters'],
  ['glossary', '/glossary/', 'Glossary & Themes'], ['popular', '/popular/', 'Popular Verses'],
  ['about', '/about/', 'About & Corrections'],
] as const
const scales = [0.9, 1, 1.15, 1.3] as const

function preference(key: string): string | null {
  try { return localStorage.getItem(key) } catch { return null }
}

function save(key: string, value: string) {
  try { localStorage.setItem(key, value) } catch { /* Preferences are optional. */ }
}

export function Shell({ route, sidebar, children }: { route: Route; sidebar?: ReactNode; children: ReactNode }) {
  const [theme, setTheme] = useState(() => preference('gita-theme') === 'dark' ? 'dark' : 'light')
  const [scale, setScale] = useState(() => {
    const previous = Number(preference('gita-scale'))
    const index = scales.findIndex(value => value === previous)
    return index < 0 ? 1 : index
  })
  const [drawer, setDrawer] = useState(false)
  const header = useRef<HTMLElement>(null)
  const dialog = useRef<HTMLDialogElement>(null)
  const opener = useRef<HTMLButtonElement>(null)

  useEffect(() => {
    document.documentElement.dataset.theme = theme
    save('gita-theme', theme)
  }, [theme])
  useEffect(() => { save('gita-scale', String(scales[scale])) }, [scale])
  useEffect(() => {
    const top = header.current
    if (!top) return
    const update = () => document.documentElement.style.setProperty('--chrome-height', `${top.offsetHeight}px`)
    const observer = new ResizeObserver(update)
    observer.observe(top)
    update()
    return () => observer.disconnect()
  }, [])
  useEffect(() => {
    const box = dialog.current
    if (drawer && box && !box.open) box.showModal()
    if (!drawer && box?.open) box.close()
    if (!drawer) return
    const previousOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    const onResize = () => {
      if (window.matchMedia('(min-width: 861px)').matches) setDrawer(false)
    }
    window.addEventListener('resize', onResize)
    return () => {
      window.removeEventListener('resize', onResize)
      document.body.style.overflow = previousOverflow
    }
  }, [drawer])
  useEffect(() => { setDrawer(false) }, [route])

  return <div style={{ '--scale': scales[scale] } as CSSProperties}>
    <a className="skip" href="#main">Skip to content</a>
    <header className="topbar" ref={header}>
      {sidebar && <button ref={opener} className="drawer-toggle" onClick={() => setDrawer(true)} aria-haspopup="dialog">Verses</button>}
      <Link className="brand" to="/">
        <img src={`${import.meta.env.BASE_URL}logo.svg`} width={40} height={40} alt="" />
        <span><span className="brand-sa" lang="sa">श्रीमद्भगवद्गीता</span> <strong>Gitakosha</strong>
          <small>Complete Reference · 18 Chapters · 700 Verses</small>
        </span>
      </Link>
      <nav className="tabs" aria-label="Main navigation">
        {pages.map(([page, to, label]) => <Link key={page} to={to}
          aria-current={route.page === page ? 'page' : undefined}>{label}</Link>)}
        <a href={localUrl('/support/')}>Support</a>
      </nav>
      <div className="controls" aria-label="Reading preferences">
        <button disabled={scale === 0} onClick={() => setScale(value => Math.max(0, value - 1))} aria-label="Decrease reading text size">A−</button>
        <button disabled={scale === scales.length - 1} onClick={() => setScale(value => Math.min(scales.length - 1, value + 1))} aria-label="Increase reading text size">A+</button>
        <button onClick={() => setTheme(value => value === 'dark' ? 'light' : 'dark')}
          aria-label={theme === 'dark' ? 'Switch to light theme' : 'Switch to dark theme'}>{theme === 'dark' ? 'Light' : 'Dark'}</button>
      </div>
    </header>
    <div className={sidebar ? 'shell' : 'shell shell-single'}>
      {sidebar && <aside className="sidebar desktop-sidebar" aria-label="Verse navigator">{!drawer && sidebar}</aside>}
      <main id="main" tabIndex={-1}>{children}</main>
    </div>
    {sidebar && <dialog ref={dialog} className="drawer" aria-label="Verse navigator" onClose={() => {
      setDrawer(false)
      if (opener.current?.offsetParent) opener.current.focus()
    }} onClick={event => { if (event.target === event.currentTarget) setDrawer(false) }}>
      <div className="sidebar drawer-body">
        <button className="drawer-close" onClick={() => setDrawer(false)}>Close navigator</button>
        {drawer && sidebar}
      </div>
    </dialog>}
  </div>
}

export function App({ api, route }: { api: ApiClient; route: Route }) {
  const navigate = useNavigate()
  const routeChapter = route.page === 'reader' ? route.chapter : null
  const [filters, setFilters] = useState<Filters>({ chapter: routeChapter ?? 1, speaker: '', scope: 'chapter', text: '' })
  useEffect(() => {
    if (routeChapter !== null) setFilters(current => current.chapter === routeChapter ? current : { ...current, chapter: routeChapter })
  }, [routeChapter])
  const state = useLoad('reference-data', async signal => {
    const [chapters, sources] = await Promise.all([api.get('/v1/chapters', { signal }), api.get('/v1/sources', { signal })])
    return { chapters: chapters.data, sources: sources.data }
  })
  if (state.error) return <Shell route={route}><div className="reading"><Failure error={state.error} retry={state.retry} /></div></Shell>
  if (!state.data) return <Shell route={route}><Busy label="Loading chapters…" /></Shell>
  const { chapters, sources } = state.data
  const active = route.page === 'reader'
    ? `BG-${String(route.chapter).padStart(2, '0')}-${String(route.number).padStart(3, '0')}`
    : undefined
  const change = (next: Filters) => {
    setFilters(next)
    if (next.chapter !== filters.chapter) navigate(versePath(next.chapter, 1))
  }
  return <Shell route={route} sidebar={<VerseNavigator api={api} chapters={chapters}
    filters={filters} change={change} active={active} />}>
    {route.page === 'reader' && <Reader api={api} chapter={route.chapter} number={route.number} chapters={chapters} sources={sources} />}
    {route.page === 'chapters' && <Chapters chapters={chapters} />}
    {route.page === 'glossary' && <Glossary api={api} />}
    {route.page === 'popular' && <Popular api={api} />}
    {route.page === 'about' && <About api={api} sources={sources} />}
    {route.page === 'missing' && <div className="reading">
      <h1>Page unavailable</h1>
      <Link to="/">Open the reader</Link>
    </div>}
  </Shell>
}
