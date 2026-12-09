// 앱 셸(spec app-shell §3·§4, design-system §2.10, Android app/shell/CustomTabBar.kt) — 로케일 레이아웃({-$locale}/route.tsx)의 component.
// - 모바일(<768)·폰 가로: 떠 있는 캡슐 탭바 + 원형 `+`. 데스크톱: 상단 바(로고·메뉴·언어·마이페이지·드래프트 시작). 둘 다 그리고 CSS가 고른다(hydration 일치).
// - 드래프트 3화면: 풀스크린·스크롤 잠금, 드래프트 밖으로 가는 이동은 나가기 확인(useBlocker). 드래프트 사이·저장 뒤 빌드 상세는 그냥 보낸다.
// - 랜딩(/)·빌드 상세(/build)는 탭바 없음(랜딩은 자체 모바일 머리, 앱의 빌드 상세는 탭바를 덮는다). /404·없는 주소는 아무것도 없음(404.html과 notFound 화면이 같게).
import { Outlet, useBlocker, useLocation, useMatch, useRouter } from '@tanstack/react-router'
import { type CSSProperties, type MouseEvent, type ReactNode, useEffect } from 'react'
import type { Locale } from '../core/data/locale.ts'
import { L10n } from '../core/settings/l10n.ts'
import { Icon } from '../design/Icon.tsx'
import { localeSwitch, useSetLocale } from '../infra/settings/settings.ts'
import { useSync } from '../infra/sync/useSync.ts'
import { ConfirmDialog } from '../ui/common/Modal.tsx'
import { springEasing } from '../ui/common/spring.ts'
import { useHideOnScroll } from '../ui/common/useHideOnScroll.ts'
import { GlassSurface } from '../ui/surface/Glass.tsx'
import { AppLink, useAppNav, useLocale } from './nav.tsx'
import s from './shell.module.css'

const L = L10n({
  ko: {
    brand: '증강 연구소',
    menu: '주 메뉴',
    tabs: '탭',
    home: '메인',
    tierlist: '티어리스트',
    augments: '증강 도감',
    builds: '내 빌드',
    mypage: '마이페이지',
    plus: '추가',
    start: '드래프트 시작',
    language: '언어',
    exitAram: '칼바람을 종료할까요?',
    exitCustom: '커스텀을 종료할까요?',
    exitCustomMessage: '담은 증강과 아이템은 저장되지 않습니다.',
    exitItems: '저장하지 않고 나갈까요?',
    exitOk: '종료',
    exitLeave: '나가기',
    exitCancel: '계속',
  },
  en: {
    brand: 'Augment Lab',
    menu: 'Main menu',
    tabs: 'Tabs',
    home: 'Home',
    tierlist: 'Tier List',
    augments: 'Augments',
    builds: 'My Builds',
    mypage: 'My Page',
    plus: 'Add',
    start: 'Start Draft',
    language: 'Language',
    exitAram: 'Exit ARAM?',
    exitCustom: 'Exit Custom?',
    exitCustomMessage: "Your picks won't be saved.",
    exitItems: 'Leave without saving?',
    exitOk: 'Exit',
    exitLeave: 'Leave',
    exitCancel: 'Continue',
  },
})

// ── 주소 → 셸 모양 (순수 함수, shell.test.ts) ──

/** 로케일 접두어(/en)와 끝 슬래시를 뗀 앱 경로. '/en' → '/', '/en/home/' → '/home' */
export function appRoute(pathname: string): string {
  const p = pathname.replace(/^\/en(?=\/|$)/, '').replace(/\/+$/, '')
  return p || '/'
}

export type ShellKind = 'draft' | 'bare' | 'top' | 'tabs'
export function shellKind(route: string): ShellKind {
  if (route.startsWith('/draft/')) return 'draft'
  if (route === '/404') return 'bare'
  if (route === '/' || route === '/build') return 'top'
  return 'tabs'
}

export type Tab = 'home' | 'tierlist' | 'mypage'
const TABS: readonly Tab[] = ['home', 'tierlist', 'mypage']
/** 선택 탭 — 내 빌드는 홈 스택. 증강 도감은 탭이 없다(앱에 없는 화면) */
export function tabOf(route: string): Tab | null {
  if (route === '/home' || route === '/builds') return 'home'
  if (route === '/tierlist' || route.startsWith('/tierlist/')) return 'tierlist'
  if (route === '/mypage' || route.startsWith('/mypage/')) return 'mypage'
  return null
}

/** 드래프트에서 확인 없이 가도 되는 곳 — 다른 드래프트 화면, 저장 직후 빌드 상세(?saved=1) */
export function draftMayLeaveTo(next: { pathname: string; search: unknown }): boolean {
  const route = appRoute(next.pathname)
  if (route.startsWith('/draft/')) return true
  return route === '/build' && (next.search as { saved?: unknown } | undefined)?.saved === 1
}

// ── 셸 ──

export function AppShell() {
  useSync() // 빌드 동기화(W-72) — 효과만 있어서 프리렌더에선 아무것도 안 한다
  const route = appRoute(useLocation({ select: (l) => l.pathname }))
  // 없는 주소(/en/nope)는 레이아웃 Outlet에 404가 그려진다 — 404.html처럼 셸 없이
  const notFound = useMatch({ strict: false, select: (m) => !!m._notFound })
  const kind = notFound ? 'bare' : shellKind(route)
  if (kind === 'draft') return <DraftLayout route={route} />
  if (kind === 'bare') return <Outlet />
  return (
    <div className={s.shell} data-tabs={kind === 'tabs' ? '' : undefined}>
      <TopBar />
      <Outlet />
      {kind === 'tabs' && <TabBar tab={tabOf(route)} />}
    </div>
  )
}

/** 드래프트 풀스크린 — 스크롤 잠금, 밖으로 나가는 이동(뒤로가기·X·링크·새로고침)은 확인 뒤에만 */
function DraftLayout({ route }: { route: string }) {
  const t = L.t(useLocale())
  const blocker = useBlocker({ shouldBlockFn: ({ next }) => !draftMayLeaveTo(next), enableBeforeUnload: true, withResolver: true })
  const exit =
    route === '/draft/custom'
      ? { title: t('exitCustom'), message: t('exitCustomMessage'), ok: t('exitOk') }
      : route === '/draft/items'
        ? { title: t('exitItems'), ok: t('exitLeave') }
        : { title: t('exitAram'), ok: t('exitOk') }
  return (
    <div className={s.draft}>
      <Outlet />
      <ConfirmDialog
        open={blocker.status === 'blocked'}
        title={exit.title}
        message={exit.message}
        confirmLabel={exit.ok}
        cancelLabel={t('exitCancel')}
        onConfirm={() => blocker.proceed?.()}
        onCancel={() => blocker.reset?.()}
        destructive
      />
    </div>
  )
}

// ── 데스크톱 상단 바 (시안 d-Home) ──

const LOCALE_LABEL: Record<Locale, string> = { ko: 'KO', en: 'EN' }

function TopBar() {
  // 모든 페이지 — 내려가면 상단 바를 치워 본문을 넓히고, 조금이라도 올리면 다시 내린다
  const hidden = useHideOnScroll()
  // 바 밑에 붙어 다니는 sticky 요소(도감 상세 카드)가 바를 따라 올라가도록 <html>에 알린다
  useEffect(() => {
    document.documentElement.toggleAttribute('data-topbar-hidden', hidden)
    return () => document.documentElement.removeAttribute('data-topbar-hidden')
  }, [hidden])
  const locale = useLocale()
  const t = L.t(locale)
  const setLocale = useSetLocale()
  const router = useRouter()
  return (
    <header className={s.topWrap} data-hidden={hidden || undefined}>
      <nav className={s.topBar} aria-label={t('menu')}>
        <AppLink to="/" exact className={s.brand}>
          <span className={s.logo}>
            <img src="/img/brand_logo.png" alt="" />
          </span>
          {t('brand')}
        </AppLink>
        <span className={s.menu}>
          <AppLink to="/home" className={s.menuLink}>
            {t('home')}
          </AppLink>
          <AppLink to="/tierlist" className={s.menuLink}>
            {t('tierlist')}
          </AppLink>
          <AppLink to="/augments" className={s.menuLink}>
            {t('augments')}
          </AppLink>
          <AppLink to="/builds" className={s.menuLink}>
            {t('builds')}
          </AppLink>
        </span>
        <span className={s.locales} role="group" aria-label={t('language')}>
          {(['ko', 'en'] as const).map((l, i) => (
            <span key={l}>
              {i > 0 && <span aria-hidden> · </span>}
              {/* 링크 — hydrate 전에 눌러도 그 언어 주소로 가고, 크롤러가 언어별 주소를 따라간다. hydrate 뒤엔 저장 + 라우터 이동 */}
              <a
                href={router.buildLocation(localeSwitch(l)).href}
                className={s.localeButton}
                aria-current={l === locale ? 'true' : undefined}
                lang={l}
                onClick={(e) => {
                  if (e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return
                  e.preventDefault()
                  if (l !== locale) void setLocale(l)
                }}
              >
                {LOCALE_LABEL[l]}
              </a>
            </span>
          ))}
        </span>
        <AppLink to="/mypage" className={s.iconLink} aria-label={t('mypage')}>
          <Icon kind="mi" name="account-circle" size={24} />
        </AppLink>
        <LaunchLink className={s.start}>
          <PlusGlyph size={16} stroke={2.6} />
          {t('start')}
        </LaunchLink>
      </nav>
    </header>
  )
}

// ── 모바일 캡슐 탭바 (iOS 26 탭바 모양, Android CustomTabBar) ──

/** 선택 캡슐 스프링 — Android dampingRatio 0.8 · StiffnessMediumLow(400) */
const TAB_SPRING = springEasing({ stiffness: 400, damping: 2 * 0.8 * Math.sqrt(400) })

function TabBar({ tab }: { tab: Tab | null }) {
  const t = L.t(useLocale())
  const index = tab ? TABS.indexOf(tab) : -1
  const links = { home: '/home', tierlist: '/tierlist', mypage: '/mypage' } as const
  return (
    <>
      <div className={s.edge} aria-hidden />
      <nav className={s.tabBar} aria-label={t('tabs')}>
        <GlassSurface kind="chrome" className={s.capsule}>
          <div className={s.track}>
            {index >= 0 && (
              <span
                className={s.selection}
                style={{ '--i': index, '--sp-ms': `${TAB_SPRING.ms}ms`, '--sp-ease': TAB_SPRING.easing } as CSSProperties}
              />
            )}
            {TABS.map((id, i) => (
              <AppLink
                key={id}
                to={links[id]}
                className={s.tab}
                style={{ '--i': i } as CSSProperties}
                data-on={id === tab ? '' : undefined}
                aria-current={id === tab ? 'page' : undefined}
              >
                <span className={s.tabIcon}>
                  {id === 'home' ? <HouseGlyph /> : id === 'tierlist' ? <BarsGlyph /> : <Icon kind="mi" name="account-circle" size={27.2} />}
                </span>
                <span className={s.tabLabel}>{t(id)}</span>
              </AppLink>
            ))}
          </div>
        </GlassSurface>
        <GlassSurface kind="chrome" className={s.plus}>
          <LaunchLink aria-label={t('plus')}>
            <PlusGlyph size={18.3} stroke={2.3} />
          </LaunchLink>
        </GlassSurface>
      </nav>
    </>
  )
}

// ── SF 기호 (Android ui/design/Glyphs.kt와 같은 외곽·선 굵기 — MI 글리프는 굵기·비율이 달라 픽셀이 안 맞는다) ──

function PlusGlyph({ size, stroke }: { size: number; stroke: number }) {
  const e = stroke / 2
  const c = size / 2
  return (
    <svg aria-hidden width={size} height={size} viewBox={`0 0 ${size} ${size}`} className={s.glyph}>
      <path d={`M${c} ${e}V${size - e}M${e} ${c}H${size - e}`} fill="none" stroke="currentColor" strokeWidth={stroke} strokeLinecap="round" />
    </svg>
  )
}

/** house.fill 26.7×23.7 — 지붕 선 2.4 + 굴뚝 + 문이 뚫린 몸체 */
function HouseGlyph() {
  return (
    <svg aria-hidden width={26.7} height={23.7} viewBox="0 0 26.7 23.7" className={s.glyph} fill="currentColor">
      <path d="M1.66 10L13.35 1.5L25.04 10" fill="none" stroke="currentColor" strokeWidth={2.4} strokeLinecap="round" strokeLinejoin="round" />
      <rect x={21} y={3} width={3} height={5} rx={0.6} />
      <path fillRule="evenodd" d="M13.35 4.8L23.6 12.4V21.6Q23.6 23.7 21.5 23.7H5.2Q3.1 23.7 3.1 21.6V12.4ZM10.6 13.6V22.1H16.6V13.6Z" />
    </svg>
  )
}

/** chart.bar 29.3×21.3 — 외곽선 막대 셋(높이 15·18·21.3, 선 1.9, 모서리 2.2) */
function BarsGlyph() {
  const sw = 1.9
  const e = sw / 2
  const bars = [
    [0, 15, 8.33],
    [10.33, 18, 8.33],
    [20.67, 21.3, 8.63],
  ] as const
  return (
    <svg aria-hidden width={29.3} height={21.3} viewBox="0 0 29.3 21.3" className={s.glyph} fill="none" stroke="currentColor" strokeWidth={sw}>
      {bars.map(([x, h, w]) => (
        <rect key={x} x={x + e} y={21.3 - h + e} width={w - sw} height={h - sw} rx={2.2} />
      ))}
    </svg>
  )
}

/**
 * 드래프트 시작(모드 선택 오버레이) 링크 — href는 지금 주소 + `?launch=mode`라 hydrate 전에 눌러도 같은 오버레이가 열린다.
 * href를 `?`로 시작하는 상대 주소로 두는 건 프리렌더 크롤러(`/`·`./`만 따라간다)가 페이지마다 ?launch= 사본을 굽지 않게.
 * hydrate 뒤엔 새로 불러오지 않고 라우터로 연다(nav.launch). 새 탭·수정 키 클릭은 브라우저에 맡긴다.
 */
function LaunchLink({ className, children, 'aria-label': ariaLabel }: { className?: string; children: ReactNode; 'aria-label'?: string }) {
  const nav = useAppNav()
  const params = new URLSearchParams(useLocation().searchStr)
  params.delete('headliner')
  params.set('launch', 'mode')
  const onClick = (e: MouseEvent<HTMLAnchorElement>) => {
    if (e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return
    e.preventDefault()
    void nav.launch('mode')
  }
  return (
    <a href={`?${params}`} className={className} aria-label={ariaLabel} onClick={onClick}>
      {children}
    </a>
  )
}
