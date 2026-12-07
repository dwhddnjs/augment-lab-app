// 404.html을 굽기 위한 경로. Cloudflare Pages는 없는 주소에 dist/404.html을 404 상태로 내준다.
// 브라우저에서 그 주소로 hydrate 되면 라우터가 notFound → 같은 NotFound 화면을 그린다.
import { createFileRoute } from '@tanstack/react-router'
import { NotFound, notFoundHead } from '../../app/NotFound.tsx'
import { toLocale } from '../../core/data/locale.ts'

export const Route = createFileRoute('/{-$locale}/404')({
  head: ({ params }) => notFoundHead(toLocale(params.locale)),
  component: NotFound,
})
