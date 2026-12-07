// 커스텀 오른쪽(4.5) — 챔피언 행 + 담은 증강/아이템 5:5 두 칸 (spec custom.md §2, Android feature/custom/selected/SelectedPanel.kt).
// 행·칸 머리·빈 자리를 누르면 제거가 아니라 **칸 전환**, 제거는 x 배지뿐. 챔피언 변경은 draft.championId만 바꾼다(담은 것 유지).
// 쓰는 쪽(W-29d): <SelectedPanel ref={dropRef} draft={draft} dropping={drag.dropping} onChange={rerender} />
import { useState, type ReactNode, type Ref } from 'react'
import { useLocale } from '../../../app/nav.tsx'
import { MAX_AUGMENTS, MAX_ITEMS, type CustomDraft } from '../../../core/custom/draft.ts'
import { itemImageUrl, championSquareUrl } from '../../../core/data/cdn.ts'
import { championTagLabel, type Champion } from '../../../core/data/models.ts'
import { L10n } from '../../../core/settings/l10n.ts'
import { Icon } from '../../../design/Icon.tsx'
import { AugmentTile } from '../../../ui/cards/AugmentTile.tsx'
import { Pill } from '../../../ui/common/Common.tsx'
import { GameImage } from '../../../ui/image/GameImage.tsx'
import { ItemStatPanel } from '../../../ui/items/ItemStatPanel.tsx'
import { cx } from '../../../ui/surface/Glass.tsx'
import { DropVeil } from '../pick/PickDrag.tsx'
import { ChampionChangeOverlay, ChampionStatOverlay } from './ChampionOverlays.tsx'
import s from './selected.module.css'

const L = L10n({
  ko: {
    augments: '증강', items: '아이템', emptyAugment: '카드를 넣어주세요', emptyItem: '아이템을 넣어주세요',
    showAugments: '증강 목록 보기', showItems: '아이템 목록 보기', remove: '제거', stats: '스탯', info: '정보', change: '변경', reset: '선택 초기화',
  },
  en: {
    augments: 'Augments', items: 'Items', emptyAugment: 'Drop a card here', emptyItem: 'Drop an item here',
    showAugments: 'Show augments', showItems: 'Show items', remove: 'Remove', stats: 'Stats', info: 'Info', change: 'Change', reset: 'Clear picks',
  },
})

/** 목록 행 아이콘 틀 30, 아이템 이미지는 그 0.75(증강 타일과 눈 크기를 맞춘다) */
export const PICK_ROW_ICON = 30
const PICK_ROW_IMAGE = Math.round(PICK_ROW_ICON * 0.75)
const CHAMPION_ICON = 44

export type SelectedPanelProps = {
  draft: CustomDraft
  /** 드래그 중이고 손가락이 드롭 경계 안(PickDrag.dropping) — 지금 칸에 베일 */
  dropping: boolean
  /** draft를 바꾼 뒤 화면이 다시 그린다 */
  onChange: () => void
  /** 드롭 경계(가로 배치는 오른쪽 열 전체를 쓰려면 쓰는 쪽이 감싼 요소에 단다) */
  ref?: Ref<HTMLDivElement>
  className?: string
}

export function SelectedPanel({ draft, dropping, onChange, ref, className }: SelectedPanelProps) {
  const locale = useLocale()
  const t = L.t(locale)
  const [overlay, setOverlay] = useState<'stats' | 'change' | null>(null)
  const act = (f: () => void) => () => {
    f()
    onChange()
  }
  // 지금 칸이면 undefined — 눌러도 아무 일이 없다
  const switchTo = (kind: CustomDraft['target']) => (draft.target === kind ? undefined : act(() => draft.toggleTarget()))
  const toAugment = switchTo('augment')
  const toItem = switchTo('item')
  const champion = draft.champion

  return (
    <div ref={ref} className={cx(s.panel, className)}>
      <ChampionRow
        champion={champion}
        t={t}
        locale={locale}
        onShowStats={() => setOverlay('stats')}
        onChange={() => setOverlay('change')}
        onClear={act(() => draft.clear())}
      />
      <div className={s.columns}>
        <PickColumn label={t('augments')} count={`${draft.picked.length}/${MAX_AUGMENTS}`} active={draft.target === 'augment'} dropping={dropping} onSwitch={toAugment} switchLabel={t('showAugments')}>
          {draft.picked.length === 0 ? (
            <EmptyHint text={t('emptyAugment')} onPress={toAugment} />
          ) : (
            <PickList onSwitch={toAugment}>
              {draft.picked.map((a) => (
                <PickRow key={a.id} accent={`var(--rarity-${a.rarity})`} onSwitch={toAugment} removeLabel={t('remove')} onRemove={act(() => draft.remove(a.id))}>
                  {/* 아이콘은 어두운 배경 자산이라 라이트에서도 어두운 톤(빌드 상세와 같다) */}
                  <AugmentTile iconPath={a.iconPath} rarity={a.rarity} size={PICK_ROW_ICON} background="var(--hero-card-base)" />
                  <span className={s.rowName} style={{ color: `var(--rarity-${a.rarity})` }}>
                    {a.name}
                  </span>
                </PickRow>
              ))}
            </PickList>
          )}
        </PickColumn>
        <PickColumn label={t('items')} count={`${draft.items.length}/${MAX_ITEMS}`} active={draft.target === 'item'} dropping={dropping} onSwitch={toItem} switchLabel={t('showItems')}>
          {draft.items.length === 0 ? (
            <EmptyHint text={t('emptyItem')} onPress={toItem} />
          ) : (
            <PickList onSwitch={toItem}>
              {draft.items.map((it) => (
                <PickRow key={it.id} accent="var(--border-strong)" onSwitch={toItem} removeLabel={t('remove')} onRemove={act(() => draft.removeItem(it.id))}>
                  <span className={s.itemFrame}>
                    <GameImage src={itemImageUrl(it.imageKey)} width={PICK_ROW_IMAGE} height={PICK_ROW_IMAGE} fit="contain" className={s.itemImage} />
                  </span>
                  <span className={cx(s.rowName, s.itemName)}>{it.name}</span>
                </PickRow>
              ))}
            </PickList>
          )}
        </PickColumn>
      </div>
      {/* 데스크톱: 사이드바 폭이 남으니 스탯을 시트 대신 바로 펼친다(CSS가 보이고 "정보"를 숨긴다) */}
      {champion && (
        <section className={s.inlineStats} aria-label={t('stats')}>
          <h2 className={s.columnHead}>{t('stats')}</h2>
          <ItemStatPanel baseStats={champion.stats} itemStats={draft.items.map((it) => it.stats)} />
        </section>
      )}

      {champion && <ChampionStatOverlay open={overlay === 'stats'} champion={champion} items={draft.items} onClose={() => setOverlay(null)} />}
      <ChampionChangeOverlay
        open={overlay === 'change'}
        selectedId={draft.championId}
        onSelect={(id) => {
          draft.championId = id
          setOverlay(null)
          onChange()
        }}
        onClose={() => setOverlay(null)}
      />
    </div>
  )
}

/**
 * 맨 윗줄 — 챔피언 아이콘·이름·역할 + 알약 셋(정보·변경·재시작).
 * 챔피언을 못 찾았을 때도 행은 그린다(바꿀 유일한 진입점) — "정보"만 뺀다. 재시작은 확인창 없이 비운다.
 */
function ChampionRow({ champion, t, locale, onShowStats, onChange, onClear }: {
  champion: Champion | undefined
  t: ReturnType<typeof L.t>
  locale: ReturnType<typeof useLocale>
  onShowStats: () => void
  onChange: () => void
  onClear: () => void
}) {
  return (
    <div className={s.championRow}>
      {champion ? (
        <>
          <GameImage src={championSquareUrl(champion.imageKey)} width={CHAMPION_ICON} height={CHAMPION_ICON} alt={champion.name} className={s.championIcon} />
          <span className={s.championText}>
            <span className={cx('t-label', s.ellipsis)}>{champion.name}</span>
            <span className={cx('t-caption', s.ellipsis, s.tags)}>{champion.tags.map((tag) => championTagLabel(tag, locale)).join(' · ')}</span>
          </span>
          <Pill className={s.infoPill} onClick={onShowStats}>
            {t('info')}
          </Pill>
        </>
      ) : (
        <span className={s.spacer} />
      )}
      <Pill tone="accent" onClick={onChange}>
        {t('change')}
      </Pill>
      <Pill tone="danger" square aria-label={t('reset')} title={t('reset')} onClick={onClear}>
        <Icon kind="mci" name="restart" size={16} />
      </Pill>
    </div>
  )
}

/**
 * 한 칸 — 머리(라벨·개수) + 테두리 상자. 지금 담기는 칸만 accent 테두리를 **항상** 켠다.
 * 손가락이 드롭 경계 안이면 그 칸에 베일. 전환 탭은 머리·각 행·빈자리가 각자 받는다(목록이 스크롤돼야 해서 한 겹으로 덮지 않는다).
 */
function PickColumn({ label, count, active, dropping, onSwitch, switchLabel, children }: {
  label: string
  count: string
  active: boolean
  dropping: boolean
  onSwitch: (() => void) | undefined
  switchLabel: string
  children: ReactNode
}) {
  return (
    <section className={s.column}>
      <button type="button" className={s.columnHead} disabled={!onSwitch} aria-label={`${label} ${count}${onSwitch ? ` — ${switchLabel}` : ''}`} onClick={onSwitch}>
        <span>{label}</span>
        <span className={s.count}>{count}</span>
      </button>
      <div className={cx(s.box, active && s.boxActive)}>
        {children}
        {active && dropping && <DropVeil />}
      </div>
    </section>
  )
}

/** 담은 목록 — 행 사이 4, 행 아래 빈자리를 눌러도 칸이 바뀐다 */
function PickList({ onSwitch, children }: { onSwitch: (() => void) | undefined; children: ReactNode }) {
  return (
    <div className={cx(s.list, onSwitch && s.switchable)} onClick={(e) => e.target === e.currentTarget && onSwitch?.()}>
      {children}
    </div>
  )
}

/** 왼쪽 3px 색 띠 행 + 오른쪽 위 제거 배지(유일한 제거 수단, tertiary) */
function PickRow({ accent, onSwitch, removeLabel, onRemove, children }: {
  accent: string
  onSwitch: (() => void) | undefined
  removeLabel: string
  onRemove: () => void
  children: ReactNode
}) {
  return (
    <div className={s.rowWrap}>
      <div className={cx(s.row, onSwitch && s.switchable)} style={{ borderLeftColor: accent }} onClick={onSwitch}>
        {children}
      </div>
      <button type="button" className={s.remove} aria-label={removeLabel} onClick={onRemove}>
        <Icon kind="mci" name="close-circle-outline" size={14} />
      </button>
    </div>
  )
}

/** 빈 칸 = "여기에 넣는 자리" — 담긴 행과 같은 크기의 점선 칸. 아래 빈자리까지 눌린다 */
function EmptyHint({ text, onPress }: { text: string; onPress: (() => void) | undefined }) {
  return (
    <div className={cx(s.emptyWrap, onPress && s.switchable)} onClick={onPress}>
      <span className={s.empty}>{text}</span>
    </div>
  )
}
