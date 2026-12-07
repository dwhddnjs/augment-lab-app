// 내 빌드 — 그리드 + 세그먼트 필터 (spec home-builds.md §3, iOS BuildListScreen).
// 웹: 모바일(<768)은 앱처럼 2열, 데스크톱은 폭에 맞춰 열 수를 늘린다(auto-fill). BuildCard가 숫자 폭을 받아 ResizeObserver로 잰다.
import { useEffect, useMemo, useRef, useState } from 'react'
import { useAppNav, useLocale } from '../../app/nav.tsx'
import { gameData } from '../../core/data/load.ts'
import type { SavedBuild } from '../../core/storage/builds.ts'
import { L10n } from '../../core/settings/l10n.ts'
import { useBuilds } from '../../infra/storage/build-store.ts'
import { BuildCard, ConfirmDeleteBuild } from '../../ui/builds/BuildCard.tsx'
import { isWithinWeek } from '../../ui/builds/date.ts'
import { EmptyState, Segmented } from '../../ui/common/Common.tsx'
import s from './build-list.module.css'

const L = L10n({
  ko: { title: '내 빌드', emptyHint: '빌드를 완료하면 여기에 쌓여요', noMatch: '조건에 맞는 빌드가 없어요', all: '전체', week: '최근 7일', prismatic: '프리즘', custom: '커스텀', filter: '빌드 필터' },
  en: { title: 'My Builds', emptyHint: 'Finish a build to see it here', noMatch: 'No builds match this filter', all: 'All', week: '7 days', prismatic: 'Prismatic', custom: 'Custom', filter: 'Build filter' },
})

export type BuildFilter = 'all' | 'week' | 'prismatic' | 'custom'
const FILTERS: readonly BuildFilter[] = ['all', 'week', 'prismatic', 'custom']

/** 필터 조건(앱과 같음): 최근 7일 = 로컬 자정 기준, 프리즘 = 증강 하나라도 prismatic, 커스텀 = custom */
export function filterBuilds(builds: readonly SavedBuild[], filter: BuildFilter, prismaticIds: ReadonlySet<string>, now = new Date()): SavedBuild[] {
  return builds.filter((b) => {
    switch (filter) {
      case 'all':
        return true
      case 'week':
        return isWithinWeek(b.createdAt, now)
      case 'prismatic':
        return b.augmentIds.some((id) => prismaticIds.has(id))
      case 'custom':
        return b.custom === true
    }
  })
}

// 카드 사이 12(Spacing.double), 데스크톱 카드 최소 폭 — 2열 아래로는 줄이지 않는다
const GAP = 12
const DESKTOP_MIN_CARD = 200
const MOBILE_MAX = 767

/** 그리드 폭 → 카드 폭. 모바일 2열, 데스크톱 auto-fill */
export function cardWidthFor(gridWidth: number, viewportWidth: number): number {
  const cols = viewportWidth <= MOBILE_MAX ? 2 : Math.max(2, Math.floor((gridWidth + GAP) / (DESKTOP_MIN_CARD + GAP)))
  return Math.floor(((gridWidth - GAP * (cols - 1)) / cols) * 100) / 100
}

export function BuildListPage() {
  const locale = useLocale()
  const t = L.t(locale)
  const nav = useAppNav()
  const builds = useBuilds()
  const [filter, setFilter] = useState<BuildFilter>('all')
  const [deleting, setDeleting] = useState<SavedBuild | null>(null)
  const grid = useRef<HTMLDivElement>(null)
  const [cardWidth, setCardWidth] = useState(0)

  const prismaticIds = useMemo(() => new Set(gameData(locale).augments.filter((a) => a.rarity === 'prismatic').map((a) => a.id)), [locale])
  const all = builds ?? []
  const shown = filterBuilds(all, filter, prismaticIds)

  useEffect(() => {
    const el = grid.current
    if (!el) return
    const measure = () => setCardWidth(cardWidthFor(el.clientWidth, window.innerWidth))
    measure()
    const ro = new ResizeObserver(measure)
    ro.observe(el)
    return () => ro.disconnect()
  }, [shown.length > 0])

  return (
    <main className={s.page}>
      <h1 className={`t-title ${s.title}`}>{t('title')}</h1>
      {/* 빌드가 하나라도 있을 때만 */}
      {all.length > 0 && (
        <Segmented aria-label={t('filter')} options={FILTERS.map((f) => ({ value: f, label: t(f) }))} value={filter} onChange={setFilter} className={s.filter} />
      )}
      {shown.length === 0 ? (
        // 로딩 중(null)엔 깜빡임 없이 비워 둔다
        builds && <EmptyState size="body" className={s.empty}>{t(all.length === 0 ? 'emptyHint' : 'noMatch')}</EmptyState>
      ) : (
        <div ref={grid} className={s.grid}>
          {cardWidth > 0 &&
            shown.map((b) => <BuildCard key={b.id} build={b} width={cardWidth} onOpen={() => void nav.build(b.id)} onDelete={() => setDeleting(b)} />)}
        </div>
      )}
      <ConfirmDeleteBuild build={deleting} onClose={() => setDeleting(null)} />
    </main>
  )
}
