import { defineConfig } from 'vite'
import { tanstackStart } from '@tanstack/react-start/plugin/vite'
import viteReact from '@vitejs/plugin-react'
import { aliases, ports, repoRoot } from './aliases.ts'
import { prerenderPages } from './src/seo/prerender-pages.ts'
import { SITE } from './src/seo/site.ts'

export default defineConfig({
  resolve: { alias: aliases },
  server: { port: ports.dev, strictPort: true, fs: { allow: [repoRoot] } },
  plugins: [
    tanstackStart({
      // 정적 사이트: 모든 페이지를 HTML로 굽는다. autoSubfolderIndex=false → /tierlist.html (트레일링 슬래시 없음)
      prerender: { enabled: true, crawlLinks: true, autoSubfolderIndex: false, failOnError: true },
      pages: prerenderPages(),
      sitemap: { enabled: true, host: SITE },
    }),
    viteReact(),
  ],
})
