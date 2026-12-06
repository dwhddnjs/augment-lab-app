// 챔피언 레벨 1 기본 스탯 + 아이템 합산 스탯 행 (spec data.md §6, 앱 UI/Items/ItemStatPanel, RN item-stat-panel.tsx).
// 핵심 13개는 항상(마나류는 마나 없는 챔피언이면 숨김), 나머지는 값이 있을 때만. 아이템으로 더해진 양은 "총합 (+추가분)"(accent).
import { useLocale } from '../../app/nav.tsx'
import type { ChampionStats, ItemStats } from '../../core/data/models.ts'
import { computeStats, STAT_DISPLAY_ORDER, STAT_LABELS, type StatKey, type StatValue } from '../../core/items/stats.ts'
import { GlassSurface } from '../surface/Glass.tsx'
import s from './items.module.css'

export type ItemStatPanelProps = {
  baseStats: ChampionStats
  /** 담은 아이템들의 Item.stats */
  itemStats: ItemStats[]
  className?: string
}

export function ItemStatPanel({ baseStats, itemStats, className }: ItemStatPanelProps) {
  const locale = useLocale()
  const computed = computeStats(baseStats, itemStats)
  return (
    // 앱은 유리 위에 subtle 테두리 1을 덧그린다 → 유리 테두리 색만 바꾼다
    <GlassSurface className={className ? `${s.stats} ${className}` : s.stats} style={{ borderColor: 'var(--border-subtle)' }}>
      <dl className={`${s.list} t-caption`}>
        {STAT_DISPLAY_ORDER.filter((k) => isStatVisible(k, computed[k])).map((k) => {
          const v = computed[k]
          const added = addedText(k, v)
          return (
            <div key={k} className={s.row}>
              <dt>{STAT_LABELS[k][locale]}</dt>
              <dd>
                {formatNumber(v.total, STAT_LABELS[k].decimals ?? 0) + (STAT_LABELS[k].unit ?? '')}
                {added && <span className={s.added}>{` (${added})`}</span>}
              </dd>
            </div>
          )
        })}
      </dl>
    </GlassSurface>
  )
}

export function isStatVisible(key: StatKey, v: StatValue): boolean {
  if ((key === 'mp' || key === 'mpregen') && v.total === 0) return false
  return !!STAT_LABELS[key].core || v.total !== 0 || v.added !== 0
}

/** 증가분 글자. 공격 속도는 아이템 % 증가율(added = base × Σ% → added/base = Σ%), 나머지는 그대로 */
export function addedText(key: StatKey, v: StatValue): string | null {
  if (v.added <= 0) return null
  const meta = STAT_LABELS[key]
  return key === 'attackspeed' && v.base > 0
    ? `+${formatNumber((v.added / v.base) * 100, 0)}%`
    : `+${formatNumber(v.added, meta.decimals ?? 0)}${meta.unit ?? ''}`
}

/** RN formatNumber: 0자리면 Math.round, 아니면 parseFloat(toFixed(d)) */
export const formatNumber = (v: number, decimals: number) =>
  decimals === 0 ? String(Math.round(v)) : String(parseFloat(v.toFixed(decimals)))
