// 아이템 아이콘 칸 (앱 Features/ItemSelect/ItemSelectParts ItemSelectGrid.cell, RN item-grid.tsx).
// 칸 = surface.raised(선택이면 accent.subtle), 이미지는 칸보다 4 작게 가운데, 테두리 1 subtle / 선택 2 accent + 오른쪽 위 ✓.
// onClick이 있으면 <button aria-pressed>, 없으면 표시만. size를 안 주면 부모 폭을 채우는 정사각형(모바일 5열 그리드).
import { itemImageUrl } from '../../core/data/cdn.ts'
import type { Item } from '../../core/data/models.ts'
import { GameImage } from '../image/GameImage.tsx'
import { cx } from '../surface/Glass.tsx'
import s from './items.module.css'

/** DDragon 아이템 아이콘 원본 크기(더 큰 소스 없음) */
const SOURCE = 64

export type ItemIconProps = {
  item: Item
  /** 칸 한 변(px). 없으면 부모 폭을 채운다 */
  size?: number
  selected?: boolean
  onClick?: () => void
  className?: string
}

export function ItemIcon({ item, size, selected = false, onClick, className }: ItemIconProps) {
  const img = size === undefined ? SOURCE : size - 4
  const body = (
    <>
      <GameImage
        src={itemImageUrl(item.imageKey)}
        width={img}
        height={img}
        fit="contain"
        style={{ borderRadius: 'var(--radius-sm)', ...(size === undefined && { width: '100%', height: 'auto' }) }}
      />
      {selected && (
        <span className={s.badge} aria-hidden>
          ✓
        </span>
      )}
    </>
  )
  const cls = cx(s.icon, size === undefined && s.fluid, selected && s.selected, className)
  const style = size === undefined ? undefined : { width: size, height: size }
  return onClick ? (
    <button type="button" className={cls} style={style} aria-pressed={selected} aria-label={item.name} title={item.name} onClick={onClick}>
      {body}
    </button>
  ) : (
    <span className={cls} style={style} role="img" aria-label={item.name}>
      {body}
    </span>
  )
}
