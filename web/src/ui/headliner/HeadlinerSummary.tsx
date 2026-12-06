// 이번 판 헤드라이너와 그걸로 얻은 것 (RN headliners/components/headliner-summary.tsx, 앱 UI/Headliner/HeadlinerSummary).
// 픽 현황 서랍·아이템 패널·빌드 상세가 함께 쓴다. 헤드라이너가 없거나(옛 빌드·커스텀) 모르는 id면 아무것도 그리지 않는다.
import { useLocale } from '../../app/nav.tsx'
import { cdragonIconUrl } from '../../core/data/cdn.ts'
import { gameData } from '../../core/data/load.ts'
import type { BuildHeadliner } from '../../core/data/models.ts'
import { anvilCount, isHeadlinerId, STICKER_IDS } from '../../core/headliners/rules.ts'
import { L10n } from '../../core/settings/l10n.ts'
import { fillFirst } from '../../core/text/augment-text.ts'
import { stripMarks } from '../../core/text/marked.ts'
import { GameImage } from '../image/GameImage.tsx'
import { stickerPortrait } from './assets.ts'
import { DetailCardRow } from './DetailCardRow.tsx'
import { HeadlinerLogo } from './HeadlinerLogo.tsx'
import s from './headliner.module.css'
import { SkillIcon } from './SkillIcon.tsx'

const L = L10n({ ko: { headliner: '헤드라이너' }, en: { headliner: 'Headliner' } })

/** 좁은 가로 패널(compact)에선 40 아이콘이 글자 폭을 먹어 설명이 한 줄 더 내려간다 */
const ICON_SIZE = { normal: 40, compact: 32 }
const STAT_ANVIL_ICON = cdragonIconUrl('/lol-game-data/assets/ASSETS/Items/Icons2D/220000_StatAnvil.png')

export type HeadlinerSummaryProps = {
  headliner?: BuildHeadliner
  championId?: string
  /** 픽 현황 서랍·아이템 화면처럼 좁은 패널 — 카드 여백과 아이콘을 줄인다 */
  compact?: boolean
}

export function HeadlinerSummary({ headliner, championId, compact = false }: HeadlinerSummaryProps) {
  const locale = useLocale()
  if (!headliner || !isHeadlinerId(headliner.id)) return null
  const data = gameData(locale)
  const texts = data.headliners
  const spells = championId ? data.championSpells[championId] : undefined
  const entry = texts.headliners[headliner.id]
  const accent = 'var(--rarity-gold)'
  const iconSize = compact ? ICON_SIZE.compact : ICON_SIZE.normal

  return (
    <div className={s.summary}>
      <span className={`t-label ${s.summaryLabel}`}>{L.t(locale)('headliner')}</span>

      <DetailCardRow
        compact={compact}
        accentColor="var(--accent)"
        icon={<HeadlinerLogo id={headliner.id} size={iconSize} />}
        title={entry?.name ?? ''}
        description={entry?.description}
      />

      {headliner.skills.map((skill) => (
        <DetailCardRow
          key={skill}
          compact={compact}
          accentColor={accent}
          icon={<SkillIcon spell={spells?.[skill]} skill={skill} size={iconSize} />}
          title={[texts.skills[skill], spells?.[skill]?.name].filter(Boolean).join(' · ')}
          description={texts.skillBonusShort}
        />
      ))}

      {STICKER_IDS.map((id) => {
        const count = headliner.stickers.filter((x) => x === id).length
        const sticker = texts.stickers[id]
        if (count === 0 || !sticker) return null
        const aphelios = id === 'aphelios'
        return (
          <DetailCardRow
            key={id}
            compact={compact}
            accentColor={accent}
            icon={<img src={stickerPortrait(id)} alt="" width={iconSize} height={iconSize} draggable={false} className={s.portrait} />}
            title={count > 1 ? `${sticker.name} ×${count}` : sticker.name}
            meta={aphelios ? <GameImage src={STAT_ANVIL_ICON} width={16} height={16} className={s.anvil} /> : undefined}
            // 색 표기는 카드 위 문구에서만 쓴다
            description={aphelios ? fillFirst(texts.anvils, '{n}', String(anvilCount(headliner.stickers))) : stripMarks(sticker.full)}
          />
        )
      })}
    </div>
  )
}
