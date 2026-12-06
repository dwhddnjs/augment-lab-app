// 루트 문서. W-00 이후 고정 — 바꿔야 하면 승격 후보로 적는다.
import { HeadContent, Outlet, Scripts, createRootRoute, useParams } from '@tanstack/react-router'
import { Suspense, lazy, useEffect, useState, type ReactNode } from 'react'
import { NotFound } from '../app/NotFound.tsx'
import { toLocale } from '../core/data/locale.ts'
import tokensCss from '../design/tokens.css?url'
import { parseLaunchSearch } from '../features/launch/search.ts'
import { imagePreconnectLinks } from '../infra/images/preconnect.ts'
import { bootScript } from '../infra/settings/boot-script.ts'

const LaunchOverlay = lazy(() => import('../features/launch/LaunchOverlay.tsx'))

export const Route = createRootRoute({
  validateSearch: parseLaunchSearch,
  head: () => ({
    meta: [{ charSet: 'utf-8' }, { name: 'viewport', content: 'width=device-width, initial-scale=1, viewport-fit=cover' }],
    links: [...imagePreconnectLinks, { rel: 'stylesheet', href: tokensCss }],
  }),
  component: RootComponent,
  notFoundComponent: NotFound,
})

function RootComponent() {
  return (
    <RootDocument>
      <Outlet />
      <LaunchSlot />
    </RootDocument>
  )
}

function RootDocument({ children }: { children: ReactNode }) {
  const { locale } = useParams({ strict: false })
  return (
    <html lang={toLocale(locale)} suppressHydrationWarning>
      <head>
        <script dangerouslySetInnerHTML={{ __html: bootScript }} />
        <HeadContent />
      </head>
      <body>
        {children}
        <Scripts />
      </body>
    </html>
  )
}

/** ?launch= 오버레이 — 마운트 뒤에만 그린다(프리렌더 HTML에는 없음) */
function LaunchSlot() {
  const { launch, headliner } = Route.useSearch()
  const [mounted, setMounted] = useState(false)
  useEffect(() => setMounted(true), [])
  if (!mounted || !launch) return null
  return (
    <Suspense fallback={null}>
      <LaunchOverlay mode={launch} headliner={headliner} />
    </Suspense>
  )
}
