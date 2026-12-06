// 증강 아이콘 타일 (spec design-system.md §2.8, RN augment-tile.tsx, 앱 UI/Cards/AugmentTile) — 빌드 카드·상세·커스텀.
// 희귀도 테두리 1 + 아이콘 0.75×. 아이콘이 어두운 배경 자산이라 모드와 무관하게 어두운 타일·dark 팔레트(data-theme="dark").
import type { CSSProperties } from 'react'
import type { AugmentRarity } from '../../core/data/models.ts'
import { Icon } from '../../design/Icon.tsx'
import { AugmentImage } from '../image/GameImage.tsx'
import s from './cards.module.css'
import { RARITY_GLYPH } from './RarityCardFrame.tsx'

export type AugmentTileProps = {
  iconPath: string
  rarity: AugmentRarity
  size: number
  alt?: string
  /** 기본은 히어로 카드용 반투명 scrim(--hero-tile-bg). 밝은 시트 위에선 불투명 어두운 톤(예: var(--hero-card-base)) */
  background?: string
  className?: string
  style?: CSSProperties
}

export function AugmentTile({ iconPath, rarity, size, alt, background = 'var(--hero-tile-bg)', className, style }: AugmentTileProps) {
  const color = `var(--rarity-${rarity})`
  const img = Math.round(size * 0.75)
  return (
    <span
      data-theme="dark"
      className={className ? `${s.tile} ${className}` : s.tile}
      style={{ width: size, height: size, background, borderColor: color, ...style }}
    >
      <AugmentImage
        iconPath={iconPath}
        size={img}
        alt={alt}
        fallback={<Icon kind="mci" name={RARITY_GLYPH[rarity]} size={Math.round(img * 0.8)} color={color} />}
      />
    </span>
  )
}
