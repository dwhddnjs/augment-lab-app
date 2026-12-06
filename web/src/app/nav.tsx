// 화면 이동 계약(spec/app-shell.md §3) — 피처는 이것만 쓴다. W-00이 시그니처를 정하고 W-06이 다듬는다.
// - 로케일 접두어(/en)를 항상 유지한다.
// - 크롤 대상 링크는 AppLink(<a href>)로 그린다.
// - 드래프트 사이 이동(launch → aram → items → build)은 replace.
import { Link, useNavigate, useParams, useRouter } from '@tanstack/react-router'
import type { ComponentProps } from 'react'
import { toLocale, type Locale } from '../core/data/locale.ts'
import type { LaunchMode } from '../features/launch/search.ts'

/** /draft/items 로 넘기는 history state. 새로고침·직접 진입으로 깨지면 undefined */
export type DraftItemsState = { champion: string; picked: string[]; headliner?: unknown }

declare module '@tanstack/react-router' {
  interface HistoryState {
    draftItems?: DraftItemsState
  }
}

const PATHS = {
  '/': '/{-$locale}',
  '/home': '/{-$locale}/home',
  '/tierlist': '/{-$locale}/tierlist',
  '/augments': '/{-$locale}/augments',
  '/builds': '/{-$locale}/builds',
  '/mypage': '/{-$locale}/mypage',
  '/mypage/data': '/{-$locale}/mypage/data',
} as const
export type AppPath = keyof typeof PATHS

export function useLocale(): Locale {
  return toLocale(useParams({ strict: false }).locale)
}

/** 로케일을 유지하는 링크 */
export function AppLink({ to, ...rest }: { to: AppPath } & Omit<ComponentProps<'a'>, 'href'>) {
  const { locale } = useParams({ strict: false })
  return <Link to={PATHS[to]} params={{ locale }} {...rest} />
}

export function useAppNav() {
  const navigate = useNavigate()
  const router = useRouter()
  const { locale } = useParams({ strict: false })
  return {
    go: (to: AppPath) => navigate({ to: PATHS[to], params: { locale } }),
    tierlistChampion: (slug: string) => navigate({ to: '/{-$locale}/tierlist/$champion', params: { locale, champion: slug } }),
    augment: (id: string) => navigate({ to: '/{-$locale}/augments/$id', params: { locale, id } }),
    build: (id: string, opts?: { saved?: boolean; replace?: boolean }) =>
      navigate({ to: '/{-$locale}/build', params: { locale }, search: { id, saved: opts?.saved ? 1 : undefined }, replace: opts?.replace }),
    /** 지금 페이지 위에 모드·챔피언 선택 오버레이를 연다 */
    launch: (mode: LaunchMode, headliner?: string) => navigate({ to: '.', search: (prev) => ({ ...prev, launch: mode, headliner }) }),
    closeLaunch: () => navigate({ to: '.', search: (prev) => ({ ...prev, launch: undefined, headliner: undefined }), replace: true }),
    startAram: (p: { champion: string; headliner?: string; seed?: number }) =>
      navigate({ to: '/{-$locale}/draft/aram', params: { locale }, search: p, replace: true }),
    startCustom: (champion: string) => navigate({ to: '/{-$locale}/draft/custom', params: { locale }, search: { champion }, replace: true }),
    items: (state: DraftItemsState) =>
      navigate({ to: '/{-$locale}/draft/items', params: { locale }, state: (prev) => ({ ...prev, draftItems: state }), replace: true }),
    /** 뒤로 갈 곳이 없으면(딥링크로 들어옴) 홈 */
    back: () => (router.history.canGoBack() ? router.history.back() : navigate({ to: '/{-$locale}/home', params: { locale } })),
  }
}
