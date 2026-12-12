import { defineConfig } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'
import { fileURLToPath, URL } from 'node:url'
export default defineConfig({
  plugins: [uni()],
  resolve: { alias: {
    'uview-ui': fileURLToPath(new URL('./uview-ui', import.meta.url)),
    common: fileURLToPath(new URL('./common', import.meta.url)),
    utils: fileURLToPath(new URL('./utils', import.meta.url)),
    api: fileURLToPath(new URL('./api', import.meta.url))
  } },
  server: { host: '127.0.0.1', port: 9096 }
})
