import { createRoot } from 'react-dom/client'
import { createApiClient, readRuntimeConfig } from 'api-client'
import 'theme/tokens.css'
import './style.css'
import { Router, routeFor } from './navigation'
import { App } from './app'
import { Busy, Failure, useLoad } from './state'
import { version } from '../package.json'

function Boot() {
  const state = useLoad('config', async () => createApiClient(
    await readRuntimeConfig(`${import.meta.env.BASE_URL}config.json`),
    version,
  ))
  if (state.error) return <main className="boot"><Failure error={state.error} retry={state.retry} /></main>
  const api = state.data
  if (!api) return <main className="boot"><Busy label="Loading Gitakosha…" size={128} /></main>
  return <Router>{path => <App api={api} route={routeFor(path)} />}</Router>
}

const root = document.getElementById('root')
if (!root) throw new Error('Missing application root')
createRoot(root).render(<Boot />)
