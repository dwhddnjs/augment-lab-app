// 칼바람 드래프트 카드 한 장 (spec aram.md §4, RN aram-card.tsx, 앱 Features/Aram/Cards/AramCard).
// 누르는 카드(증강 카드 + 표식 + 스티커 효과 줄)와 카드당 1회 리롤 버튼. 선택·등장 연출은 화면(W-25b)이
// cardClassName·cardStyle로 카드 쪽에만 건다 — 리롤 버튼은 밖이라 같이 사라지지 않는다.
import type { CSSProperties } from 'react'
import { useLocale } from '../../../app/nav.tsx'
import { type Augment, augmentDisplayName } from '../../../core/data/models.ts'
import type { StickerId } from '../../../core/headliners/rules.ts'
import { RarityCardFrame } from '../../../ui/cards/RarityCardFrame.tsx'
import { cx } from '../../../ui/surface/Glass.tsx'
import { RerollButton } from '../../../ui/surface/RerollButton.tsx'
import s from './aram-cards.module.css'
import { BadgeMark, type CardBadge, StickerLabel } from './CardMarks.tsx'

export type AramCardProps = {
  augment: Augment
  cardWidth: number
  /** 이번 라운드 이 슬롯 리롤을 썼다 */
  rerolled: boolean
  /** 커맨드 라인 해킹 리롤(AramDraft.hacked) */
  hacked: boolean
  /** 픽·리롤 연출 중 — 카드와 리롤 모두 막는다 */
  disabled: boolean
  badge?: CardBadge
  /** HEARTSTEEL 라운드면 모든 카드에 준다. 스티커 없는 슬롯은 { sticker: null }로 자리만 비운다 */
  stickerLine?: { sticker: StickerId | null }
  onPick: () => void
  onReroll: () => void
  cardClassName?: string
  cardStyle?: CSSProperties
}

export function AramCard({
  augment,
  cardWidth,
  rerolled,
  hacked,
  disabled,
  badge,
  stickerLine,
  onPick,
  onReroll,
  cardClassName,
  cardStyle,
}: AramCardProps) {
  // 카드 틀은 augment.name을 그대로 쓴다 → 전환 증강은 표시 이름으로 바꿔 넘긴다
  const shown = { ...augment, name: augmentDisplayName(augment, useLocale()) }
  return (
    // 효과 줄 자리만큼 리롤 간격을 줄인다(낮은 가로 화면 예산)
    <div className={s.column} style={{ gap: stickerLine ? 'var(--space-two)' : 'var(--space-double)' }}>
      <button type="button" className={cx(s.pick, cardClassName)} style={cardStyle} disabled={disabled} onClick={onPick}>
        <span className={s.frame}>
          <RarityCardFrame augment={shown} cardWidth={cardWidth} />
          {badge && <BadgeMark badge={badge} rarity={augment.rarity} cardWidth={cardWidth} />}
        </span>
        {stickerLine && <StickerLabel sticker={stickerLine.sticker} cardWidth={cardWidth} />}
      </button>
      <RerollButton used={rerolled} hacked={hacked} disabled={disabled} onClick={onReroll} />
    </div>
  )
}
