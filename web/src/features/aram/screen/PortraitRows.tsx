// 폰 세로 카드 줄 (웹 전용, 시안 m-Aram). 세로 폭에 세로 카드 3장을 넣으면 폭 ~98이라 글이 안 읽혀서
// 같은 내용을 가로 줄로 그린다: 등급 테두리 카드(아이콘 타일·이름·설명·HEARTSTEEL 효과) + 오른쪽 리롤.
// 카드 안은 세로 카드처럼 모드와 무관하게 어둡다(data-theme="dark"). 그림자만 페이지 모드를 따른다.
import type { CSSProperties, ReactNode } from 'react'
import { useLocale } from '../../../app/nav.tsx'
import { gameData } from '../../../core/data/load.ts'
import { type Augment, augmentDisplayName, type SkillKey } from '../../../core/data/models.ts'
import type { StickerId } from '../../../core/headliners/rules.ts'
import { cleanAugmentDescription } from '../../../core/text/augment-text.ts'
import { AugmentTile } from '../../../ui/cards/AugmentTile.tsx'
import { cardShadow } from '../../../ui/cards/RarityCardFrame.tsx'
import { HeadlinerLogo } from '../../../ui/headliner/HeadlinerLogo.tsx'
import { MarkedText, skillMarkColor, statMarkColor } from '../../../ui/headliner/MarkedText.tsx'
import { SkillIcon } from '../../../ui/headliner/SkillIcon.tsx'
import { cx } from '../../../ui/surface/Glass.tsx'
import { RerollButton } from '../../../ui/surface/RerollButton.tsx'
import { type CardBadge, StickerMark } from '../cards/CardMarks.tsx'
import s from './aram-screen.module.css'

const TILE = 56
const BADGE_LOGO = 20
/** 그림자 blur 비례 기준 — 세로 카드 한 장 폭쯤(줄 폭을 그대로 쓰면 빛이 너무 퍼진다) */
const SHADOW_WIDTH = 140

type Motion = { className?: string; style?: CSSProperties }

export function PortraitAugmentRow({
  augment,
  rerolled,
  hacked,
  disabled,
  badge,
  sticker,
  onPick,
  onReroll,
  className,
  style,
}: {
  augment: Augment
  rerolled: boolean
  hacked: boolean
  disabled: boolean
  badge?: CardBadge
  /** HEARTSTEEL 라운드면 슬롯 스티커(없으면 null), 아니면 undefined */
  sticker?: StickerId | null
} & Motion & { onPick: () => void; onReroll: () => void }) {
  const locale = useLocale()
  const text = sticker ? gameData(locale).headliners.stickers[sticker] : undefined
  return (
    <div className={s.row}>
      <RowCard rarity={augment.rarity} disabled={disabled} onPick={onPick} className={className} style={style}>
        <AugmentTile iconPath={augment.iconPath} rarity={augment.rarity} size={TILE} background="var(--hero-card-base)" />
        <span className={s.rowText}>
          <span className={s.rowName}>{augmentDisplayName(augment, locale)}</span>
          <span className={s.rowDesc}>{cleanAugmentDescription(augment.description)}</span>
          {text && (
            <span className={s.rowSticker}>
              <b className={s.rowStickerName}>{text.name}</b>: <MarkedText text={text.full} colors={statMarkColor} />
            </span>
          )}
        </span>
        {badge &&
          (typeof badge === 'object' ? (
            <StickerMark sticker={badge.sticker} rarity={augment.rarity} />
          ) : (
            <HeadlinerLogo id={badge} size={BADGE_LOGO} plain className={s.rowBadge} />
          ))}
      </RowCard>
      <RerollButton used={rerolled} hacked={hacked} disabled={disabled} onClick={onReroll} />
    </div>
  )
}

export function PortraitSkillRow({
  skill,
  championId,
  disabled,
  onPick,
  className,
  style,
}: { skill: SkillKey; championId: string; disabled: boolean; onPick: () => void } & Motion) {
  const data = gameData(useLocale())
  const texts = data.headliners
  const spell = data.championSpells[championId]?.[skill]
  const fill = (template: string) => template.replaceAll('{spell}', spell?.name ?? skill.toUpperCase())
  return (
    <div className={s.row}>
      <RowCard rarity="gold" disabled={disabled} onPick={onPick} className={className} style={style}>
        <SkillIcon spell={spell} skill={skill} size={TILE} />
        <span className={s.rowText}>
          <span className={s.rowName}>{texts.skills[skill] ?? skill.toUpperCase()}</span>
          <span className={s.rowDesc}>
            <MarkedText text={fill(texts.skillTitle)} colors={skillMarkColor} />
          </span>
          <span className={s.rowDesc}>
            <MarkedText text={fill(texts.skillBonus)} colors={skillMarkColor} />
          </span>
        </span>
        <HeadlinerLogo id="pentakill" size={BADGE_LOGO} plain className={s.rowBadge} />
      </RowCard>
    </div>
  )
}

function RowCard({
  rarity,
  disabled,
  onPick,
  className,
  style,
  children,
}: { rarity: Augment['rarity']; disabled: boolean; onPick: () => void; children: ReactNode } & Motion) {
  const shadow = cardShadow(rarity, SHADOW_WIDTH)
  return (
    <button
      type="button"
      className={cx(s.rowPick, shadow.className, className)}
      style={{ ...shadow.style, ...style }}
      disabled={disabled}
      onClick={onPick}
    >
      <span data-theme="dark" className={s.rowCard} style={{ borderColor: `var(--rarity-${rarity})` }}>
        {children}
      </span>
    </button>
  )
}
