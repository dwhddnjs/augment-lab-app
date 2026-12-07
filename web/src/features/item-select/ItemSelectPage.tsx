// 아이템 선택 (spec item-select.md, 앱 Features/ItemSelect/ItemSelectScreen·ItemSelectParts, RN item-select-screen.tsx).
// 데스크톱·폰 가로: 왼쪽(세로 필터 + 64px 칸을 폭만큼 채우는 그리드·칸 아래 가격 + 떠 있는 트레이) : 오른쪽 고정 폭(챔피언·합산 스탯·헤드라이너·증강).
// 폰 세로(시안 m-Items) = 가로 필터 칩 + 5열 그리드 + 아래 "스탯 보기"(시트로 오른쪽 패널) + 트레이. 상태는 하나라 배치만 CSS가 바꾼다.
// 진입 값은 history state(W-06 DraftItemsState) — 깨지면 []/없음. 나가기는 nav.back()(셸이 확인창), 저장 뒤엔 빌드 상세로 replace.
import { useLayoutEffect, useRef, useState } from 'react'
import { useAppNav, useLocale, type DraftItemsState } from '../../app/nav.tsx'
import { MAX_ITEMS } from '../../core/custom/draft.ts'
import { championSquareUrl } from '../../core/data/cdn.ts'
import type { Locale } from '../../core/data/locale.ts'
import { gameData } from '../../core/data/load.ts'
import { augmentDisplayName, championTagLabel, type Augment, type BuildHeadliner, type Champion, type Item } from '../../core/data/models.ts'
import { ITEM_FILTERS, type ItemFilterKey } from '../../core/items/filters.ts'
import { computeStats, STAT_LABELS } from '../../core/items/stats.ts'
import { L10n } from '../../core/settings/l10n.ts'
import { saveBuild } from '../../infra/storage/build-store.ts'
import { AugmentTile } from '../../ui/cards/AugmentTile.tsx'
import { Sheet } from '../../ui/common/Modal.tsx'
import { toast } from '../../ui/common/toast.ts'
import { HeadlinerSummary } from '../../ui/headliner/HeadlinerSummary.tsx'
import { GameImage } from '../../ui/image/GameImage.tsx'
import { ItemFilterBar } from '../../ui/items/ItemFilterBar.tsx'
import { ItemIcon } from '../../ui/items/ItemIcon.tsx'
import { ItemStatPanel } from '../../ui/items/ItemStatPanel.tsx'
import { GlassButton, GlassSurface } from '../../ui/surface/Glass.tsx'
import { buildPayload, parseItemsState, toggleItem } from './state.ts'
import s from './item-select.module.css'

const L = L10n({
  ko: {
    title: '아이템 선택',
    stats: '스탯',
    augments: '증강',
    save: '저장',
    exit: '나가기',
    saveError: '빌드 저장에 실패했어요',
    viewStats: '{name} 스탯 보기',
    picked: '고른 아이템',
    remove: '{name} 빼기',
  },
  en: {
    title: 'Item Select',
    stats: 'Stats',
    augments: 'Augments',
    save: 'Save',
    exit: 'Leave',
    saveError: 'Failed to save the build',
    viewStats: '{name} stats',
    picked: 'Selected items',
    remove: 'Remove {name}',
  },
})

export function ItemSelectPage(props: { state: DraftItemsState | undefined }) {
  const locale = useLocale()
  const t = L.t(locale)
  const nav = useAppNav()
  const data = gameData(locale)
  // 진입 값은 처음 한 번만 읽는다(이후 history state가 바뀌어도 화면 값은 그대로)
  const [input] = useState(() => parseItemsState(props.state))
  const [itemIds, setItemIds] = useState<string[]>([])
  const [filter, setFilter] = useState<ItemFilterKey | null>(null)
  const [statsOpen, setStatsOpen] = useState(false)
  const saving = useRef(false)

  const champion = data.championsById.get(input.championId)
  const predicate = filter && ITEM_FILTERS.find((f) => f.key === filter)?.predicate
  const shown = predicate ? data.itemPool.filter(predicate) : data.itemPool
  const selected = itemIds.flatMap((id) => data.itemsById.get(id) ?? [])
  const augments = input.augmentIds.flatMap((id) => {
    const a = data.augmentsById.get(id)
    return a ? [{ ...a, transmuted: input.transmutedIds.includes(id) }] : []
  })
  const toggle = (item: Item) => setItemIds((ids) => toggleItem(ids, item.id))

  // 저장은 동기(W-04) — RN useAlive 확인이 필요 없다. 두 번 눌러 두 개 저장되지 않게만 막는다
  const save = () => {
    if (saving.current) return
    saving.current = true
    try {
      const build = saveBuild(buildPayload(input, itemIds))
      nav.build(build.id, { saved: true, replace: true })
    } catch {
      saving.current = false
      toast(t('saveError'))
    }
  }

  const detail = (
    <DetailPanel champion={champion} items={selected} augments={augments} headliner={input.headliner} statsLabel={t('stats')} augmentsLabel={t('augments')} />
  )

  return (
    <div className={s.page}>
      <header className={s.header}>
        <GlassButton aria-label={t('exit')} icon={{ kind: 'sf', name: 'xmark' }} onClick={() => nav.back()} />
        <h1 className={s.title}>
          <span className="t-heading">{t('title')}</span>
          <span className={`t-label ${s.count}`}>{`${itemIds.length} / ${MAX_ITEMS}`}</span>
        </h1>
        {/* 챔피언을 모르면(깨진 진입) 저장할 빌드가 없다 */}
        <GlassButton aria-label={t('save')} icon={{ kind: 'sf', name: 'checkmark' }} tint disabled={!champion} onClick={save} />
      </header>
      <div className={s.body}>
        <section className={s.left}>
          <ItemFilterBar active={filter} onChange={setFilter} className={s.filters} />
          <div className={s.gridArea}>
            <div className={s.grid}>
              {shown.map((item) => (
                <div key={item.id} className={s.cell}>
                  <ItemIcon item={item} selected={itemIds.includes(item.id)} onClick={() => toggle(item)} />
                  <span aria-hidden className={s.price}>
                    {item.gold.total}
                  </span>
                </div>
              ))}
            </div>
          </div>
          <div className={s.bottom}>
            {champion && (
              <button type="button" className={`t-label ${s.statsButton}`} onClick={() => setStatsOpen(true)}>
                {statsSummary(champion, selected, locale, t('viewStats'))}
              </button>
            )}
            <SlotTray items={selected} label={t('picked')} removeLabel={t('remove')} onRemove={toggle} />
          </div>
        </section>
        <aside className={s.detail}>{detail}</aside>
      </div>
      <Sheet open={statsOpen} onClose={() => setStatsOpen(false)} aria-label={t('stats')} className={s.sheet}>
        {detail}
      </Sheet>
    </div>
  )
}

/** 폰 세로 아래 버튼 — "다리우스 스탯 보기 · 체력 3640 · 공격력 214"(시안 m-Items) */
function statsSummary(champion: Champion, items: Item[], locale: Locale, label: string) {
  const c = computeStats(
    champion.stats,
    items.map((i) => i.stats),
  )
  const stat = (k: 'hp' | 'attackdamage') => `${STAT_LABELS[k][locale]} ${Math.round(c[k].total)}`
  return [label.replace('{name}', champion.name), stat('hp'), stat('attackdamage')].join(' · ')
}

/** 떠 있는 6칸 트레이 — 채운 칸을 누르면 뺀다, 빈 칸은 점선 + "+" (앱 ItemSlotTray) */
function SlotTray({ items, label, removeLabel, onRemove }: { items: Item[]; label: string; removeLabel: string; onRemove: (item: Item) => void }) {
  return (
    <GlassSurface className={s.tray} role="group" aria-label={label}>
      {Array.from({ length: MAX_ITEMS }, (_, i) => {
        const item = items[i]
        return item ? (
          <button key={item.id} type="button" className={s.slot} aria-label={removeLabel.replace('{name}', item.name)} title={item.name} onClick={() => onRemove(item)}>
            <ItemIcon item={item} />
          </button>
        ) : (
          <span key={`empty-${i}`} className={s.empty} aria-hidden>
            +
          </span>
        )
      })}
    </GlassSurface>
  )
}

const AUGMENT_COLUMNS = 3
/** 증강 카드 상한 — 오른쪽 패널(최대 400) 3열 */
const MAX_CELL = 80
/** 증강 칸 사이 = --space-two */
const AUGMENT_GAP = 8

type DetailPanelProps = {
  champion: Champion | undefined
  items: Item[]
  augments: Augment[]
  headliner: BuildHeadliner | undefined
  statsLabel: string
  augmentsLabel: string
}

/** 오른쪽 상세 — 챔피언 · 합산 스탯 · 헤드라이너(compact) · 증강 카드 3열 (앱 ItemDetailPanel) */
function DetailPanel({ champion, items, augments, headliner, statsLabel, augmentsLabel }: DetailPanelProps) {
  const locale = useLocale()
  const gridRef = useRef<HTMLDivElement>(null)
  const [gridWidth, setGridWidth] = useState(0)
  useLayoutEffect(() => {
    const el = gridRef.current
    if (!el || typeof ResizeObserver === 'undefined') return
    const ro = new ResizeObserver(() => setGridWidth(el.clientWidth))
    ro.observe(el)
    return () => ro.disconnect()
  }, [])
  // 넓은 데스크톱에선 MAX_CELL에서 멈춘다
  const cardSize = Math.min(MAX_CELL, Math.floor((gridWidth - AUGMENT_GAP * (AUGMENT_COLUMNS - 1)) / AUGMENT_COLUMNS))

  return (
    <div className={s.detailContent}>
      {champion && (
        <>
          <div className={s.champion}>
            <GameImage src={championSquareUrl(champion.imageKey)} width={52} height={52} className={s.championIcon} />
            <div className={s.championText}>
              <span className="t-body">{champion.name}</span>
              <span className={`t-caption ${s.tertiary}`}>{champion.title}</span>
              <span className={`t-caption ${s.disabled}`}>{champion.tags.map((tag) => championTagLabel(tag, locale)).join(' · ')}</span>
            </div>
          </div>
          <div className={s.section}>
            <span className={`t-caption ${s.tertiary}`}>{statsLabel}</span>
            <ItemStatPanel baseStats={champion.stats} itemStats={items.map((i) => i.stats)} />
          </div>
        </>
      )}
      {headliner && (
        <div className={s.headliner}>
          <HeadlinerSummary headliner={headliner} championId={champion?.id} compact />
        </div>
      )}
      {augments.length > 0 && (
        <div className={s.section}>
          <span className={`t-caption ${s.tertiary}`}>{augmentsLabel}</span>
          <div ref={gridRef} className={s.augments}>
            {cardSize > 0 &&
              augments.map((a, i) => (
                <div key={`${a.id}-${i}`} className={s.augment} style={{ width: cardSize }}>
                  <AugmentTile iconPath={a.iconPath} rarity={a.rarity} size={cardSize} background="var(--hero-card-base)" />
                  <span className={s.augmentName} style={{ ['--rarity' as string]: `var(--rarity-${a.rarity})` }}>
                    {augmentDisplayName(a, locale)}
                  </span>
                </div>
              ))}
          </div>
        </div>
      )}
    </div>
  )
}
