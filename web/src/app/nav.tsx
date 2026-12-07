// 화면 이동 계약(spec/app-shell.md §3) — 피처는 이것만 쓴다. W-00이 시그니처를 정하고 W-06이 채웠다. 셸 화면은 AppShell.tsx.
// - 로케일 접두어(/en)를 항상 유지한다.
// - 크롤 대상 링크는 AppLink(<a href>)로 그린다.
// - 드래프트 사이 이동(launch → aram → items → build)은 replace.
import { Link, useNavigate, useParams, useRouter } from '@tanstack/react-router'
import type { ComponentProps } from 'react'
import { toLocale, type Locale } from '../core/data/locale.ts'
import type { LaunchMode } from '../features/launch/search.ts'

/**
 * /draft/items 로 넘기는 history state. 새로고침·직접 진입으로 깨지면 undefined.
 * 앱은 증강 객체째 넘긴다(spec app-shell §2 `/aram-items`) — 웹은 id + 전환으로 받은 id(`transmuted`)로 나눠 싣는다:
 *   nav.items({ champion, picked: picked.map((a) => a.id), transmuted: picked.filter((a) => a.transmuted).map((a) => a.id), headliner: progress })
 * 받는 쪽(W-28)은 transmuted를 그대로 NewBuild.transmutedIds로 저장하고, 카드엔 augmentDisplayName으로 접두어를 붙인다.
 * history state는 남이 만든 값일 수 있으니 headliner는 parseBuildHeadliner로 다시 거른다.
 */
export type DraftItemsState = {
  champion: string
  /** 얻은 증강 id(픽 순서) */
  picked: string[]
  /** picked 중 전환 증강으로 얻은 것(없으면 빈 배열이거나 생략) */
  transmuted?: string[]
  headliner?: unknown
}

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

/** 링크에 넘길 로케일 param — 'en'만. 404(/nope 처럼 첫 조각이 locale로 잡힌 주소)에서 /nope/home 링크가 생기지 않게 */
function useLocaleParam(): 'en' | undefined {
  return useLocale() === 'en' ? 'en' : undefined
}

/** 티어리스트 챔피언 주소의 slug — 정의는 seo/site.ts 하나(프리렌더 경로와 같아야 한다) */
import { championSlug } from '../seo/site.ts'
export { championSlug }

/** exact: 하위 경로에선 활성으로 치지 않는다(로고 → / 처럼) */
type AnchorProps = Omit<ComponentProps<'a'>, 'href'> & { exact?: boolean }

/**
 * 로케일을 유지하는 링크(<a href> — 크롤러가 따라간다). 지금 주소와 맞으면 aria-current="page"·data-status="active"가 붙는다.
 * 챔피언·증강 상세: <AppLink to="/tierlist/$champion" champion="Ahri"> · <AppLink to="/augments/$id" id="…">
 */
export function AppLink(props: ({ to: AppPath } | { to: '/tierlist/$champion'; champion: string } | { to: '/augments/$id'; id: string }) & AnchorProps) {
  const locale = useLocaleParam()
  const active = props.exact ? { activeOptions: { exact: true } } : {}
  if (props.to === '/tierlist/$champion') {
    const { to: _, champion, exact: __, ...rest } = props
    return <Link to="/{-$locale}/tierlist/$champion" params={{ locale, champion: championSlug(champion) }} {...active} {...rest} />
  }
  if (props.to === '/augments/$id') {
    const { to: _, id, exact: __, ...rest } = props
    return <Link to="/{-$locale}/augments/$id" params={{ locale, id }} {...active} {...rest} />
  }
  const { to, exact: _, ...rest } = props
  return <Link to={PATHS[to]} params={{ locale }} {...active} {...rest} />
}

export function useAppNav() {
  const navigate = useNavigate()
  const router = useRouter()
  const locale = useLocaleParam()
  return {
    go: (to: AppPath) => navigate({ to: PATHS[to], params: { locale } }),
    /** 챔피언 id(Ahri)든 slug(ahri)든 받는다 */
    tierlistChampion: (champion: string) =>
      navigate({ to: '/{-$locale}/tierlist/$champion', params: { locale, champion: championSlug(champion) } }),
    augment: (id: string) => navigate({ to: '/{-$locale}/augments/$id', params: { locale, id } }),
    /** 드래프트에서 저장한 뒤엔 { saved: true, replace: true } — 셸이 나가기 확인 없이 보낸다 */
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
    /** 뒤로 갈 곳이 없으면(딥링크로 들어옴) fallback(기본 홈). 드래프트 닫기(X)도 이것 — 셸이 나가기 확인을 띄운다.
     *  onClick={nav.back}처럼 이벤트가 들어와도 홈으로 간다 */
    back: (fallback?: AppPath) =>
      router.history.canGoBack()
        ? router.history.back()
        : navigate({ to: PATHS[typeof fallback === 'string' && fallback in PATHS ? fallback : '/home'], params: { locale } }),
  }
}
