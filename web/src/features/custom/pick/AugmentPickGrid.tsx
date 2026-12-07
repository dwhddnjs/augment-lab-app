// 커스텀 왼쪽 — 티어 레일 + 증강 카드 그리드 (앱 Features/Custom/Pick/AugmentPickGrid, RN augment-pick-grid.tsx). spec custom.md §2.
// 카드를 클릭하면 담기고, 180ms 눌러 패널로 끌어도 담긴다(PickDrag). 담긴 카드는 눌러 앉히고 ✓, 다시 담기지 않는다.
// 열: 가로·데스크톱 = 148 이상으로 폭을 채우는 만큼(최소 3열), 폰 세로(그리드 폭 < 400) 2열(시안 m-Custom). 레일은 폰 세로에서 가로 칩(ItemFilterBar와 같은 규칙).
import { useLayoutEffect, useRef, useState } from 'react'
import { useLocale } from '../../../app/nav.tsx'
import type { CustomDraft } from '../../../core/custom/draft.ts'
import type { Augment, AugmentRarity } from '../../../core/data/models.ts'
import { L10n } from '../../../core/settings/l10n.ts'
import { Icon, type MciName } from '../../../design/Icon.tsx'
import { CARD_CORNER, cardHeight, RarityCardFrame } from '../../../ui/cards/RarityCardFrame.tsx'
import type { PickDrag } from './PickDrag.tsx'
import s from './pick.module.css'

const L = L10n({
  ko: { all: '전체', silver: '실버', gold: '골드', prismatic: '프리즘', empty: '결과 없음', tiers: '증강 등급', add: '담기' },
  en: { all: 'All', silver: 'Silver', gold: 'Gold', prismatic: 'Prism', empty: 'No results', tiers: 'Augment tiers', add: 'Add' },
})

/** 카드 간격 = --space-two. 그리드 안쪽 여백(같은 8, 폰 세로는 좌우 0)은 CSS가 주고 여기는 내용 폭만 받는다 */
const GAP = 8
/** 이 폭보다 좁으면 2열(폰 세로) */
const TWO_COLUMNS_BELOW = 400
/** 넓은 화면에서 카드 한 장의 최소 폭 — 폭이 늘면 카드를 키우지 않고 열을 늘린다(웹 그리드 auto-fill).
 *  168이면 데스크톱에서 카드 4장이 그리드를 꽉 채워 한 장이 너무 컸다 → 148(5열, 한 장 ≈ 160) */
const MIN_CARD = 148

/** 카드 한 장 폭 — 내리지 않는다(버린 소수가 열 수만큼 쌓여 오른쪽 여백만 넓어진다) */
export function pickCardWidth(contentWidth: number): { columns: number; width: number } {
  const columns = contentWidth < TWO_COLUMNS_BELOW ? 2 : Math.max(3, Math.floor((contentWidth + GAP) / (MIN_CARD + GAP)))
  return { columns, width: Math.max(72, (contentWidth - GAP * (columns - 1)) / columns) }
}

export type AugmentPickGridProps = {
  draft: CustomDraft
  drag: PickDrag
  /** 티어를 바꾸거나 담은 뒤 화면이 다시 그린다 */
  onChange: () => void
}

export function AugmentPickGrid({ draft, drag, onChange }: AugmentPickGridProps) {
  const t = L.t(useLocale())
  const list = draft.list
  const picked = draft.pickedIds
  const ref = useRef<HTMLDivElement>(null)
  const [gridWidth, setGridWidth] = useState(0)
  useLayoutEffect(() => {
    const el = ref.current
    if (!el) return
    // contentRect = 안쪽 여백을 뺀 폭
    const ro = new ResizeObserver(([e]) => setGridWidth(e!.contentRect.width))
    ro.observe(el)
    return () => ro.disconnect()
  }, [])
  const { columns, width } = pickCardWidth(gridWidth)

  return (
    <div className={s.pane}>
      <TierRail
        tier={draft.tier}
        label={t}
        onChange={(tier) => {
          draft.tier = tier
          onChange()
        }}
      />
      <div ref={ref} className={s.scroll} data-dragging={drag.dragged ? '' : undefined}>
        {list.length === 0 ? (
          <p className={`t-caption ${s.empty}`}>{t('empty')}</p>
        ) : (
          gridWidth > 0 && (
            <div className={s.cards} style={{ gridTemplateColumns: `repeat(${columns}, ${width}px)` }}>
              {list.map((a) => (
                <Cell key={a.id} augment={a} width={width} checked={picked.has(a.id)} drag={drag} label={t('add')} />
              ))}
            </div>
          )
        )}
      </div>
      {drag.ghost}
    </div>
  )
}

function Cell({ augment, width, checked, drag, label }: { augment: Augment; width: number; checked: boolean; drag: PickDrag; label: string }) {
  const radius = width * CARD_CORNER
  return (
    <button
      type="button"
      className={s.cell}
      // 담긴 카드는 끌 수도 다시 담을 수도 없다(앱 dragCell enabled: !checked)
      disabled={checked}
      aria-label={`${augment.name} ${label}`}
      title={augment.name}
      // 화면 밖 카드는 그리지 않는다(앱 LazyVGrid) — 높이는 미리 알려 스크롤이 튀지 않게
      style={{ borderRadius: radius, contentVisibility: 'auto', containIntrinsicSize: `auto ${cardHeight(width)}px` }}
      {...drag.cellProps({ kind: 'augment', augment })}
    >
      <RarityCardFrame augment={augment} cardWidth={width} compact />
      {checked && (
        // 담긴 카드는 눌러 앉힌다 — ✓ 배지만으로는 훑어볼 때 안 보인다
        <span aria-hidden className={s.checked} style={{ borderRadius: radius }}>
          <span className={s.check}>✓</span>
        </span>
      )}
    </button>
  )
}

const TIERS: (AugmentRarity | null)[] = [null, 'silver', 'gold', 'prismatic']
/** 레일 전용 아이콘 — 육각형 채움 정도로 등급이 올라간다 */
const TIER_ICON: Record<string, MciName> = { all: 'view-grid-outline', silver: 'hexagon-outline', gold: 'hexagon-slice-6', prismatic: 'hexagon-multiple' }

/** 티어 세로 레일(폭 44 = ItemFilterBar) — 헤더 토글로 아이템 필터 레일과 맞바뀐다. 활성을 다시 누르면 전체 */
function TierRail({ tier, label, onChange }: { tier: AugmentRarity | null; label: (k: 'all' | AugmentRarity | 'tiers') => string; onChange: (t: AugmentRarity | null) => void }) {
  return (
    <div role="group" aria-label={label('tiers')} className={s.rail}>
      {TIERS.map((key) => {
        const name = key ?? 'all'
        const on = tier === key
        return (
          <button
            key={name}
            type="button"
            className={s.tier}
            aria-pressed={on}
            // 전체만 글자색 — 나머지는 증강 등급 고유색
            style={on && key ? { color: `var(--rarity-${key})` } : undefined}
            onClick={() => onChange(on ? null : key)}
          >
            <Icon kind="mci" name={TIER_ICON[name]!} size={20} />
            <span className={s.tierLabel}>{label(name)}</span>
            <span className={s.dot} />
          </button>
        )
      })}
    </div>
  )
}
