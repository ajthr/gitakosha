import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd())
  const configured = env.VITE_BASE?.split('/').filter(Boolean).join('/')
  return {
    plugins: [react()],
    base: configured ? `/${configured}/` : '/',
    server: {
      proxy: {
        '/v1/': process.env.WEB_API_PROXY_TARGET ?? 'http://127.0.0.1:8000',
      },
    },
  }
})
