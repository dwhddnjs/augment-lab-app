// 로케일 레이아웃: /en 만 허용(나머지 접두어는 404), 렌더 전에 그 로케일 데이터를 받는다.
import { createFileRoute, notFound } from '@tanstack/react-router'
import { AppShell } from '../../app/AppShell.tsx'
import { NotFound, notFoundHead } from '../../app/NotFound.tsx'
import { loadGameData } from '../../core/data/load.ts'
import { toLocale } from '../../core/data/locale.ts'

export const Route = createFileRoute('/{-$locale}')({
  beforeLoad: async ({ params }) => {
    if (params.locale !== undefined && params.locale !== 'en') throw notFound()
    await loadGameData(toLocale(params.locale))
  },
  // notFound(없는 주소·없는 챔피언/증강)일 땐 404.html(/404 라우트)과 같은 head
  head: ({ match, params }) => (match.status === 'notFound' || match._notFound ? notFoundHead(toLocale(params.locale)) : {}),
  component: AppShell,
  // /en/없는주소: 루트 notFound는 문서(<html>)째 갈아 끼워 en/404.html과 hydrate가 어긋난다(React 오류 418·data-theme 유실) → 여기서 받는다
  notFoundComponent: NotFound,
})
