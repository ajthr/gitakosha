import { createContext, useContext, useEffect, useState } from 'react'
import type { AnchorHTMLAttributes, ReactNode } from 'react'
import { selectRoute } from './routes.mjs'

const base = import.meta.env.BASE_URL.replace(/\/$/, '')
export const localUrl = (path: string) => base + path

const Navigation = createContext<(path: string) => void>(() => {})
export const useNavigate = () => useContext(Navigation)

export function Router({ children }: { children: (path: string) => ReactNode }) {
  const [path, setPath] = useState(() => location.pathname)
  const update = () => { setPath(location.pathname); window.scrollTo(0, 0) }
  useEffect(() => {
    window.addEventListener('popstate', update)
    return () => window.removeEventListener('popstate', update)
  }, [])
  const navigate = (next: string) => {
    if (localUrl(next) === location.pathname) return
    history.pushState(null, '', localUrl(next))
    update()
  }
  return <Navigation.Provider value={navigate}>{children(path)}</Navigation.Provider>
}

export function Link({ to, children, onClick, ...props }: AnchorHTMLAttributes<HTMLAnchorElement> & { to: string }) {
  const navigate = useNavigate()
  return <a {...props} href={localUrl(to)} onClick={event => {
    onClick?.(event)
    if (event.defaultPrevented || event.button !== 0 || event.altKey || event.ctrlKey || event.metaKey || event.shiftKey) return
    event.preventDefault()
    navigate(to)
  }}>{children}</a>
}

export const routeFor = (path: string) => selectRoute(path, import.meta.env.BASE_URL)
