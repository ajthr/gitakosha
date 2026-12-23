import type { components, paths } from '../generated/schema'

export type Schema = components['schemas']
type GetPath = { [Path in keyof paths]: paths[Path] extends { get: object } ? Path : never }[keyof paths]
type ResponseFor<Path extends GetPath> =
  paths[Path] extends { get: { responses: { 200: { content: { 'application/json': infer Body } } } } }
    ? Body
    : never

type Parameter = string | number | undefined

export interface RuntimeConfig {
  apiBaseUrl: string
  clientId: 'gita-web'
}

export class ApiError extends Error {
  constructor(message: string, readonly status: number, readonly retryAfter?: string) {
    super(message)
    this.name = 'ApiError'
  }
}

export async function readRuntimeConfig(configUrl: string): Promise<RuntimeConfig> {
  const response = await fetch(configUrl, { cache: 'no-store' })
  if (!response.ok) throw new Error('The site configuration could not be loaded.')
  const data: unknown = await response.json()
  if (!data || typeof data !== 'object' || !('apiBaseUrl' in data) ||
      typeof data.apiBaseUrl !== 'string' || !('clientId' in data) || data.clientId !== 'gita-web') {
    throw new Error('The site configuration is invalid.')
  }
  const url = new URL(data.apiBaseUrl === '/' ? window.location.origin : data.apiBaseUrl)
  if (!['https:', 'http:'].includes(url.protocol) || url.username || url.password || url.search || url.hash) {
    throw new Error('The configured API address is invalid.')
  }
  return { apiBaseUrl: url.href.replace(/\/$/, ''), clientId: data.clientId }
}

export function createApiClient(config: RuntimeConfig, version: string, request = fetch) {
  return {
    async get<Path extends GetPath>(
      path: Path,
      options: { params?: Record<string, Parameter>; query?: Record<string, Parameter>; signal?: AbortSignal } = {},
    ): Promise<ResponseFor<Path>> {
      const pathname = path.replace(/\{(\w+)\}/g, (_, key: string) => {
        const value = options.params?.[key]
        if (value === undefined) throw new Error(`Missing API parameter: ${key}`)
        return encodeURIComponent(value)
      })
      const url = new URL(config.apiBaseUrl + pathname)
      for (const [key, value] of Object.entries(options.query ?? {})) {
        if (value !== undefined) url.searchParams.set(key, String(value))
      }
      const response = await request(url, {
        signal: options.signal,
        headers: { Accept: 'application/json', 'X-Client-Id': config.clientId, 'X-Client-Version': version },
      })
      if (!response.ok) {
        const body = await response.json().catch(() => null) as { error?: { message?: string } } | null
        throw new ApiError(
          body?.error?.message ?? 'The Gitakosha API could not complete this request.',
          response.status,
          response.headers.get('Retry-After') ?? undefined,
        )
      }
      return response.json() as Promise<ResponseFor<Path>>
    },
  }
}

export type ApiClient = ReturnType<typeof createApiClient>
