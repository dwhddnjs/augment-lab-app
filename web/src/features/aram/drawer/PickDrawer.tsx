// 칼바람 픽 현황 서랍 (spec design-system.md §3.10·aram.md §3, RN picked-drawer.tsx, 앱 Features/Aram/Drawer/PickedDrawer).
// 챔피언 요약 → 헤드라이너 요약(compact) → 3열 증강 그리드("n/6"). W-25b가 헤더 버튼으로 연다 — 가장자리 스와이프 없음, Esc·딤 누름으로 닫힌다(Drawer).
import { useLayoutEffect, useRef, useState } from 'react'
import { useLocale } from '../../../app/nav.tsx'
import { championSquareUrl } from '../../../core/data/cdn.ts'
import { gameData } from '../../../core/data/load.ts'
import { type Augment, augmentDisplayName, type BuildHeadliner, type Champion, championTagLabel } from '../../../core/data/models.ts'
import { L10n } from '../../../core/settings/l10n.ts'
import { AugmentTile } from '../../../ui/cards/AugmentTile.tsx'
import { Drawer } from '../../../ui/common/Modal.tsx'
import { HeadlinerSummary } from '../../../ui/headliner/HeadlinerSummary.tsx'
import { GameImage } from '../../../ui/image/GameImage.tsx'
import s from './drawer.module.css'

const L = L10n({
  ko: { title: '내 빌드', augments: '증강', hp: '체력', ad: '공격력', armor: '방어력', mr: '마저', ms: '이속' },
  en: { title: 'My Build', augments: 'Augments', hp: 'HP', ad: 'AD', armor: 'Armor', mr: 'MR', ms: 'MS' },
})

/** 칼바람 4픽에 보너스(K/DA·열혈 팬)·전환 증강으로 늘어나는 몫까지 3열 두 줄. 더 얻으면 그 이상으로 늘어난다 */
export const PICK_SLOTS = 6
const COLUMNS = 3
/** 안쪽 여백(--space-three)·칸 사이(--space-two) — 칸 크기 계산용, CSS와 같은 값 */
const PAD = 16
const GAP = 8
const CHAMPION_ICON = 56

export type PickDrawerProps = {
  open: boolean
  onClose: () => void
  /** 빌드에 남는 증강(AramDraft.picked) */
  picked?: readonly Augment[]
  championId?: string
  /** 이번 판 헤드라이너(AramDraft.progress) */
  headliner?: BuildHeadliner
}

export function PickDrawer({ open, onClose, ...content }: PickDrawerProps) {
  const t = L.t(useLocale())
  return (
    <Drawer open={open} onClose={onClose} aria-label={t('title')}>
      <PickDrawerContent {...content} />
    </Drawer>
  )
}

/** 서랍 안 내용(테스트용으로 따로 연다 — Drawer는 서버 렌더에서 그리지 않는다) */
export function PickDrawerContent({ picked = [], championId, headliner }: Omit<PickDrawerProps, 'open' | 'onClose'>) {
  const locale = useLocale()
  const t = L.t(locale)
  const champion = championId ? gameData(locale).championsById.get(championId) : undefined
  const ref = useRef<HTMLDivElement>(null)
  // 서랍 폭은 CSS(min(340, 38vw|85vw))가 정한다 — 실제 폭을 재서 칸 크기를 낸다. 닫힌 동안(폭 0)은 이전 값 유지
  const [width, setWidth] = useState(340)
  useLayoutEffect(() => {
    const el = ref.current
    if (!el || typeof ResizeObserver === 'undefined') return
    const ro = new ResizeObserver(() => el.clientWidth > 0 && setWidth(el.clientWidth))
    ro.observe(el)
    return () => ro.disconnect()
  }, [])
  const cell = Math.floor((width - PAD * 2 - GAP * (COLUMNS - 1)) / COLUMNS)
  const cells = Array.from({ length: Math.max(PICK_SLOTS, picked.length) }, (_, i) => picked[i])

  return (
    <div ref={ref} className={s.content}>
      {/* 처음 포커스를 제목에 — 없으면 브라우저가 dialog·스크롤 패널에 포커스 링을 그린다 */}
      <h2 tabIndex={-1} data-autofocus className={`t-heading ${s.title}`}>{t('title')}</h2>
      {champion && <ChampionSummary champion={champion} t={t} />}
      <HeadlinerSummary headliner={headliner} championId={championId} compact />
      <section className={s.augments}>
        <span className={`t-label ${s.secondary}`}>
          {`${t('augments')} ${picked.length}/${PICK_SLOTS}`}
        </span>
        <div className={s.grid} style={{ gridTemplateColumns: `repeat(${COLUMNS}, ${cell}px)` }}>
          {cells.map((a, i) =>
            a ? (
              <div key={a.id} className={s.cell}>
                <AugmentTile iconPath={a.iconPath} rarity={a.rarity} size={cell} background="var(--hero-card-base)" className={s.tile} />
                <span className={`${s.name} ${s[a.rarity]}`}>{augmentDisplayName(a, locale)}</span>
              </div>
            ) : (
              <span key={`empty${i}`} className={s.empty} style={{ width: cell, height: cell }} />
            ),
          )}
        </div>
      </section>
    </div>
  )
}

/** 챔피언 아이콘·이름·역할 + 핵심 스탯 칩 (RN champion-summary.tsx, 앱 ChampionSummary) */
function ChampionSummary({ champion, t }: { champion: Champion; t: ReturnType<typeof L.t> }) {
  const locale = useLocale()
  const st = champion.stats
  const stats = [
    ['hp', st.hp],
    ['ad', st.attackdamage],
    ['armor', st.armor],
    ['mr', st.spellblock],
    ['ms', st.movespeed],
  ] as const
  return (
    <section className={s.champion}>
      <div className={s.championHead}>
        <GameImage src={championSquareUrl(champion.imageKey)} width={CHAMPION_ICON} height={CHAMPION_ICON} className={s.championIcon} />
        <div className={s.championText}>
          <span className={`t-heading ${s.championName}`}>{champion.name}</span>
          <div className={s.tags}>
            {champion.tags.map((tag) => (
              <span key={tag} className={`t-caption ${s.tag}`}>
                {championTagLabel(tag, locale)}
              </span>
            ))}
          </div>
        </div>
      </div>
      <div className={s.stats}>
        {stats.map(([key, value]) => (
          <div key={key} className={s.stat}>
            <span className={`t-caption ${s.tertiary}`}>{t(key)}</span>
            <span className="t-label">{Math.round(value)}</span>
          </div>
        ))}
      </div>
    </section>
  )
}
