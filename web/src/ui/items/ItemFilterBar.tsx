// 아이템 필터 탭 8개 (spec item-select.md §3, 앱 UI/Items/ItemFilterBar·FilterIcon, RN item-filter-bar.tsx).
// 기본은 세로 레일(폭 44, 아이콘 20 + 활성 점). 폰 세로(<768, 폰 가로 제외)에선 CSS가 가로 글자 칩으로 바꾼다(시안 m-Items).
// 활성 탭이나 "전체"를 다시 누르면 필터가 풀린다(null).
import { useLocale } from '../../app/nav.tsx'
import { championClassIconUrl } from '../../core/data/cdn.ts'
import { ITEM_FILTERS, type ItemFilter, type ItemFilterKey } from '../../core/items/filters.ts'
import { L10n } from '../../core/settings/l10n.ts'
import { Icon, type MciName } from '../../design/Icon.tsx'
import { cx } from '../surface/Glass.tsx'
import s from './items.module.css'

const L = L10n({ ko: { filters: '아이템 분류' }, en: { filters: 'Item categories' } })

/** 레일 폭 — 그리드·트레이 정렬에 쓴다(RN SIDE_TAB_WIDTH) */
export const ITEM_FILTER_BAR_WIDTH = 44
/** 커스텀 화면 증강 티어 레일과 같은 크기(헤더 토글로 맞바뀌는 두 레일) */
const ICON_SIZE = 20

export type ItemFilterBarProps = {
  /** null = 전체 */
  active: ItemFilterKey | null
  onChange: (key: ItemFilterKey | null) => void
  className?: string
}

export function ItemFilterBar({ active, onChange, className }: ItemFilterBarProps) {
  const locale = useLocale()
  return (
    <div role="group" aria-label={L.t(locale)('filters')} className={cx(s.bar, className)}>
      {ITEM_FILTERS.map((f) => {
        const on = active === f.key || (f.key === 'all' && active === null)
        const label = f[locale]
        return (
          <button
            key={f.key}
            type="button"
            className={s.tab}
            aria-pressed={on}
            aria-label={label}
            title={label}
            onClick={() => onChange(f.key === 'all' || on ? null : f.key)}
          >
            <FilterIcon filter={f} />
            <span className={s.dot} />
            <span className={s.label}>{label}</span>
          </button>
        )
      })}
    </div>
  )
}

/** 역할은 CDragon 역할 아이콘을 글자색으로 칠하고(mask), 모르는 역할이면 MCI sword, 나머지는 MCI 글리프 */
function FilterIcon({ filter }: { filter: ItemFilter }) {
  if (filter.iconType === 'mci') return <Icon kind="mci" name={filter.icon as MciName} size={ICON_SIZE} />
  const url = championClassIconUrl(filter.classTag)
  if (!url) return <Icon kind="mci" name="sword" size={ICON_SIZE} />
  return <span aria-hidden className={s.mask} style={{ width: ICON_SIZE, height: ICON_SIZE, ['--mask' as string]: `url(${url})` }} />
}
