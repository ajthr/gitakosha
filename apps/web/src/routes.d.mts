export type Route =
  | { page: 'reader'; chapter: number; number: number }
  | { page: 'chapters' | 'glossary' | 'popular' | 'about' | 'missing' }

export function versePath(chapter: number, number: number): string
export function verseIdPath(id: string): string | null
export function selectRoute(pathname: string, base: string): Route
