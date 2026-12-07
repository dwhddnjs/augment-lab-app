// 챔피언 스킬 아이콘 + Q/W/E/R 키 배지 (RN headliners/components/skill-icon.tsx, 앱 UI/Headliner/SkillIcon).
// 이미지가 없거나 실패해도 어느 스킬인지는 읽힌다.
import { spellImageUrl } from '../../core/data/cdn.ts'
import type { ChampionSpell, SkillKey } from '../../core/data/models.ts'
import { GameImage } from '../image/GameImage.tsx'
import s from './headliner.module.css'

export type SkillIconProps = { spell?: ChampionSpell; skill: SkillKey; size: number }

export function SkillIcon({ spell, skill, size }: SkillIconProps) {
  const badge = Math.round(size * 0.42)
  return (
    <span className={s.skill} style={{ width: size, height: size }}>
      {spell && <GameImage src={spellImageUrl(spell.image)} width={size} height={size} alt={spell.name} className={s.skillImage} />}
      <span aria-hidden className={s.badge} style={{ width: badge, height: badge, fontSize: Math.round(badge * 0.6) }}>
        {skill.toUpperCase()}
      </span>
    </span>
  )
}
