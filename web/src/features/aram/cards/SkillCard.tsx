// 펜타킬 스킬 강화 카드 (spec aram.md §4, RN skill-card.tsx, 앱 Features/Aram/Cards/SkillCard).
// 게임 카드 원본(배경·골드 프레임·문양)을 쌓는다. 그림자는 골드 증강과 같다. 카드 안은 모드와 무관하게 어둡다.
// 스킬 아이콘은 DDragon 원본이 64px라 크게 키우면 깨진다 — 게임처럼 문양 안에 작게. 연출은 화면이 className·style로 건다.
import type { CSSProperties } from 'react'
import { useLocale } from '../../../app/nav.tsx'
import { championSquareUrl, spellImageUrl } from '../../../core/data/cdn.ts'
import { gameData } from '../../../core/data/load.ts'
import type { SkillKey } from '../../../core/data/models.ts'
import { CARD_CORNER, CardArt, cardHeight, cardShadow } from '../../../ui/cards/RarityCardFrame.tsx'
import { SKILL_CARD_ART } from '../../../ui/headliner/assets.ts'
import { HeadlinerLogo } from '../../../ui/headliner/HeadlinerLogo.tsx'
import { MarkedText, skillMarkColor } from '../../../ui/headliner/MarkedText.tsx'
import { GameImage } from '../../../ui/image/GameImage.tsx'
import { cx } from '../../../ui/surface/Glass.tsx'
import s from './aram-cards.module.css'
import { PORTRAIT_SIZE } from './CardMarks.tsx'

const LOGO_SIZE = 40
const SWIRL_SIZE = 74
const ICON_SIZE = 34

export type SkillCardProps = {
  skill: SkillKey
  championId?: string
  cardWidth: number
  disabled: boolean
  onPick: () => void
  className?: string
  style?: CSSProperties
}

export function SkillCard({ skill, championId, cardWidth: w, disabled, onPick, className, style }: SkillCardProps) {
  const data = gameData(useLocale())
  const texts = data.headliners
  const champion = championId ? data.championsById.get(championId) : undefined
  const spell = championId ? data.championSpells[championId]?.[skill] : undefined
  const key = skill.toUpperCase()
  const name = texts.skills[skill] ?? key
  const fill = (template: string) => template.replaceAll('{spell}', spell?.name ?? key)
  const shadow = cardShadow('gold', w)

  return (
    <button type="button" className={cx(s.pick, className)} style={style} disabled={disabled} onClick={onPick} aria-label={name}>
      <span
        data-theme="dark"
        className={cx(s.skillCard, shadow.className)}
        style={{ width: w, height: cardHeight(w), borderRadius: w * CARD_CORNER, ...shadow.style }}
      >
        <CardArt rarity="gold" width={w} />
        <span className={s.skillBody}>
          <span className={s.emblem} style={{ width: SWIRL_SIZE, height: SWIRL_SIZE }}>
            <span aria-hidden className={s.swirl} style={{ '--swirl': `url(${SKILL_CARD_ART.swirl})` } as CSSProperties} />
            <span className={s.emblemInner}>
              <span className={s.iconBox} style={{ width: ICON_SIZE, height: ICON_SIZE }}>
                {spell && <GameImage src={spellImageUrl(spell.image)} width={ICON_SIZE} height={ICON_SIZE} alt={spell.name} />}
                <img className={s.iconFrame} src={SKILL_CARD_ART.iconFrame} alt="" draggable={false} />
              </span>
              <span className={s.skillKey}>{`[${key}]`}</span>
            </span>
          </span>
          <span className={s.skillName}>{name}</span>
          <span className={s.skillDesc}>
            <span className={s.skillText} style={{ WebkitLineClamp: 2 }}>
              <MarkedText text={fill(texts.skillTitle)} colors={skillMarkColor} />
            </span>
            <span className={s.skillText}>
              <MarkedText text={fill(texts.skillBonus)} colors={skillMarkColor} />
            </span>
          </span>
        </span>
        {champion && (
          <GameImage
            src={championSquareUrl(champion.imageKey)}
            width={PORTRAIT_SIZE}
            height={PORTRAIT_SIZE}
            className={s.portrait}
          />
        )}
        <HeadlinerLogo id="pentakill" size={LOGO_SIZE} plain className={s.pentaLogo} style={{ top: -LOGO_SIZE / 2 }} />
      </span>
    </button>
  )
}
