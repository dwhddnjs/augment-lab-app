// 404.html을 굽기 위한 경로. Cloudflare Pages는 없는 주소에 dist/404.html을 404 상태로 내준다.
// 브라우저에서 그 주소로 hydrate 되면 라우터가 notFound → 같은 NotFound 화면을 그린다.
import { createFileRoute } from '@tanstack/react-router'
import { NotFound } from '../../app/NotFound.tsx'

export const Route = createFileRoute('/{-$locale}/404')({
  head: () => ({ meta: [{ title: '404 — 증강 연구소' }, { name: 'robots', content: 'noindex' }] }),
  component: NotFound,
})
