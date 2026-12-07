// 챔피언 선택 그리드 (spec launch.md §2, 앱 Features/Launch/ChampionSelectScreen ChampionGrid·Custom ChampionChangeOverlay).
// 검색창(초성 검색, data.md §5) + 역할 칩(전체 + 6, 활성 칩 재탭 = 해제) + 그리드(4열, ≥768은 8열), 이름은 localeCompare(locale) 정렬.
// 칸을 누르면 선택 토글(이미 고른 칸을 다시 누르면 onSelect(null)). 높이는 부모가 정한다 — 검색창은 고정, 칩·그리드가 함께 스크롤.
import { useState } from 'react'
import { useLocale } from '../../app/nav.tsx'
import { championClassIconUrl, championSquareUrl } from '../../core/data/cdn.ts'
import { gameData } from '../../core/data/load.ts'
import type { Locale } from '../../core/data/locale.ts'
import { CHAMPION_TAGS, type Champion, championTagLabel } from '../../core/data/models.ts'
import { L10n } from '../../core/settings/l10n.ts'
import { matchName } from '../../core/text/hangul.ts'
import { Icon } from '../../design/Icon.tsx'
import { EmptyState, SearchField } from '../common/Common.tsx'
import { GameImage } from '../image/GameImage.tsx'
import { cx } from '../surface/Glass.tsx'
import s from './champions.module.css'

const L = L10n({
  ko: { search: '챔피언 검색 (초성 가능)', clear: '지우기', all: '전체', roles: '역할', empty: '결과 없음' },
  en: { search: 'Search champions', clear: 'Clear', all: 'All', roles: 'Roles', empty: 'No results' },
})

/** DDragon 챔피언 square 원본 크기 */
const SQUARE = 120
const CHIP_ICON = 24

export type ChampionGridProps = {
  selectedId: string | null
  /** 누른 챔피언 id. 이미 고른 칸을 다시 누르면 null */
  onSelect: (id: string | null) => void
  /** 역할 칩(런치). 커스텀 챔피언 변경은 false(앱도 칩 없음) */
  roles?: boolean
  className?: string
}

export function ChampionGrid({ selectedId, onSelect, roles = true, className }: ChampionGridProps) {
  const locale = useLocale()
  const t = L.t(locale)
  const [query, setQuery] = useState('')
  const [tag, setTag] = useState<string | null>(null)
  const list = filterChampions(gameData(locale).champions, tag, query, locale)

  return (
    <div className={cx(s.root, className)}>
      <SearchField value={query} onChange={setQuery} clearLabel={t('clear')} placeholder={t('search')} aria-label={t('search')} className={s.search} />
      {/* 스크롤을 시작하면 키보드를 내린다(앱 scrollDismissesKeyboard) */}
      <div className={s.scroll} onTouchMove={blurInput}>
        {roles && (
          <div role="group" aria-label={t('roles')} className={s.chips}>
            <button type="button" className={s.chip} aria-pressed={tag === null} aria-label={t('all')} title={t('all')} onClick={() => setTag(null)}>
              <Icon kind="sf" name="square.grid.2x2.fill" size={CHIP_ICON} />
            </button>
            {CHAMPION_TAGS.map((r) => {
              const label = championTagLabel(r, locale)
              return (
                <button key={r} type="button" className={s.chip} aria-pressed={tag === r} aria-label={label} title={label} onClick={() => setTag(tag === r ? null : r)}>
                  <span aria-hidden className={s.mask} style={{ ['--mask' as string]: `url(${championClassIconUrl(r)})` }} />
                </button>
              )
            })}
          </div>
        )}
        {list.length === 0 ? (
          <EmptyState className={s.empty}>{t('empty')}</EmptyState>
        ) : (
          <div className={s.grid}>
            {list.map((c) => {
              const on = c.id === selectedId
              return (
                <button key={c.id} type="button" className={s.cell} aria-pressed={on} onClick={() => onSelect(on ? null : c.id)}>
                  <span className={s.frame}>
                    <GameImage src={championSquareUrl(c.imageKey)} width={SQUARE} height={SQUARE} style={{ width: '100%', height: 'auto' }} />
                  </span>
                  <span className={cx('t-label', s.name)}>{c.name}</span>
                </button>
              )
            })}
          </div>
        )}
      </div>
    </div>
  )
}

/** 역할(null = 전체)·초성 검색으로 거르고 이름순(localeCompare) */
export const filterChampions = (champions: readonly Champion[], tag: string | null, query: string, locale: Locale): Champion[] =>
  champions.filter((c) => (tag === null || c.tags.includes(tag)) && matchName(c.name, query)).sort((a, b) => a.name.localeCompare(b.name, locale))

function blurInput() {
  const el = document.activeElement
  if (el instanceof HTMLInputElement) el.blur()
}
