import { useEffect, useState } from 'react'
import { ApiError } from 'api-client'

type Result<T> = { key: string; data?: T; error?: Error }

export function useLoad<T>(key: string, load: (signal: AbortSignal) => Promise<T>) {
  const [revision, setRevision] = useState(0)
  const [result, setResult] = useState<Result<T>>({ key: '' })
  // The key identifies the request and its inputs, including the API base and filters.
  useEffect(() => {
    const controller = new AbortController()
    setResult({ key })
    load(controller.signal).then(
      data => { if (!controller.signal.aborted) setResult({ key, data }) },
      error => { if (!controller.signal.aborted) setResult({ key, error: error instanceof Error ? error : new Error('The request failed.') }) },
    )
    return () => controller.abort()
  }, [key, revision])
  return { ...(result.key === key ? result : { key }), retry: () => setRevision(value => value + 1) }
}

export function Busy({ label = 'Loading…', size = 48 }: { label?: string; size?: number }) {
  return <div className="busy" role="status">
    <img src={`${import.meta.env.BASE_URL}loader.svg`} alt="" width={size} height={size} />
    <span>{label}</span>
  </div>
}

export function Failure({ error, retry }: { error: Error; retry: () => void }) {
  const limited = error instanceof ApiError && error.status === 429
  return <div className="notice" role="alert">
    <p>{limited && error.retryAfter ? `Too many requests. Try again in ${error.retryAfter} seconds.` : error.message}</p>
    <button onClick={retry}>Retry</button>
  </div>
}
