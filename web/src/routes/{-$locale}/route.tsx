// 로케일 레이아웃: /en 만 허용(나머지 접두어는 404), 렌더 전에 그 로케일 데이터를 받는다.
import { createFileRoute, notFound } from '@tanstack/react-router'
import { AppShell } from '../../app/AppShell.tsx'
import { loadGameData } from '../../core/data/load.ts'
import { toLocale } from '../../core/data/locale.ts'

export const Route = createFileRoute('/{-$locale}')({
  beforeLoad: async ({ params }) => {
    if (params.locale !== undefined && params.locale !== 'en') throw notFound()
    await loadGameData(toLocale(params.locale))
  },
  component: AppShell,
})
