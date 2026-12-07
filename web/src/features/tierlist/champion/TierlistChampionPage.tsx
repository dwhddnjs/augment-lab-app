// 티어리스트 챔피언 페이지 (spec tierlist.md §2, design-system §3.7, Android TierlistChampionScreen) — /tierlist/<slug>.
// 앱의 시트를 웹에서는 페이지로 그린다. 모바일(<768) = 앱 세로 배치(뒤로 원 + 큰 제목 + 헤더·증강·아이템),
// 데스크톱 = 시안 d-TierChampion(경로 표시, 왼쪽 380 헤더·드래프트 버튼·아이템, 오른쪽 증강 3열). 수치는 앱 값.
import { notFound } from '@tanstack/react-router'
import { useEffect, useState, type CSSProperties } from 'react'
import { cdragonIconUrl, championSquareUrl } from '../../../core/data/cdn.ts'
import { gameData } from '../../../core/data/load.ts'
import { augmentDisplayName, championTagLabel, type AugmentRarity, type TierRow } from '../../../core/data/models.ts'
import { L10n } from '../../../core/settings/l10n.ts'
import { cleanAugmentDescription } from '../../../core/text/augment-text.ts'
import { augmentGroups, augTierOf, findTierRow, pct, type TierAugment } from '../../../core/tierlist/tiers.ts'
import { AppLink, championSlug, useAppNav, useLocale } from '../../../app/nav.tsx'
import { AugmentTile } from '../../../ui/cards/AugmentTile.tsx'
import { EmptyState, TierMark } from '../../../ui/common/Common.tsx'
import { ChevronGlyph, LINK_CHEVRON } from '../../../ui/common/Glyph.tsx'
import { GameImage } from '../../../ui/image/GameImage.tsx'
import { GlassButton } from '../../../ui/surface/Glass.tsx'
import s from './champion.module.css'

const L = L10n({
  ko: {
    screenTitle: '챔피언 정보',
    back: '뒤로',
    tierlist: '티어리스트',
    breadcrumb: '경로',
    notFound: '이 챔피언의 티어 정보가 없습니다',
    winRate: '승률',
    pickRate: '픽률',
    draft: '이 챔피언으로 드래프트',
    augments: '증강',
    showAll: '모든 증강 보기',
    showLess: '증강 접기',
    silver: '실버',
    gold: '골드',
    prismatic: '프리즘',
    items: '아이템',
    buildOrder: '빌드 순서',
    situational: '상황별 아이템',
    spellLabel: '추천 스펠, 픽률 {pick}',
  },
  en: {
    screenTitle: 'Champion Info',
    back: 'Back',
    tierlist: 'Tier List',
    breadcrumb: 'Breadcrumb',
    notFound: 'No tier data for this champion',
    winRate: 'Win',
    pickRate: 'Pick',
    draft: 'Draft with this champion',
    augments: 'Augments',
    showAll: 'Show all augments',
    showLess: 'Show fewer augments',
    silver: 'Silver',
    gold: 'Gold',
    prismatic: 'Prismatic',
    items: 'Items',
    buildOrder: 'Build Order',
    situational: 'Situational',
    spellLabel: 'Recommended spells, pick rate {pick}',
  },
})

/** 그룹마다 기본으로 보여주는 개수 */
export const PREVIEW_COUNT = 6
/** 펼칠 때 그룹마다 한 번에 붙이는 개수·간격 — 한 번에 100장 넘게 붙이면 끊긴다 */
export const EXPAND_STEP = 12
const EXPAND_INTERVAL_MS = 50
/** 헤더 초상화 = 옆 글 세 줄(heading 28 + caption 16 + label 20 + 간격 4×2) */
const PORTRAIT = 72
const AUG_ICON = 40
const ITEM_ICON = 44
const SPELL_ICON = 24

export function TierlistChampionPage({ slug }: { slug: string }) {
  const locale = useLocale()
  const t = L.t(locale)
  const data = gameData(locale)
  const champion = data.champions.find((c) => championSlug(c.id) === slug)
  if (!champion) throw notFound()
  const row = findTierRow(data.tierlist.aram, champion.key)
  const nav = useAppNav()
  const back = () => nav.back('/tierlist')

  return (
    <main className={s.page}>
      {/* 모바일: 앱 시트 머리(닫기 원 + 큰 제목). 데스크톱: 경로 표시 */}
      <div className={s.mobileHead}>
        <GlassButton icon={{ kind: 'sf', name: 'chevron.left' }} aria-label={t('back')} onClick={back} />
        <p className={`t-title ${s.largeTitle}`}>{t('screenTitle')}</p>
      </div>
      <nav aria-label={t('breadcrumb')} className={`t-label ${s.crumbs}`}>
        <AppLink to="/tierlist">{t('tierlist')}</AppLink>
        <ChevronGlyph spec={LINK_CHEVRON} />
        <span aria-current="page">{champion.name}</span>
      </nav>

      {row ? (
        <div className={s.layout}>
          <header className={s.header}>
            <GameImage
              src={championSquareUrl(champion.imageKey)}
              width={PORTRAIT}
              height={PORTRAIT}
              priority
              className={s.portrait}
              style={{ '--tc': `var(--tier-${row.tier.toLowerCase()})` } as CSSProperties}
            />
            <div className={s.headText}>
              <div className={s.nameRow}>
                <TierMark tier={row.tier} size="label" className={s.tierBadge} />
                <h1 className={`t-heading ${s.name}`}>{champion.name}</h1>
              </div>
              <span className={`t-caption ${s.secondary}`}>{champion.tags.map((tag) => championTagLabel(tag, locale)).join(' · ')}</span>
              <span className={`t-label ${s.rates}`}>
                {t('winRate')} {pct(row.score)}
                <span className={s.secondary}>
                  {' · '}
                  {t('pickRate')} {pct(row.sub)}
                </span>
              </span>
            </div>
          </header>
          <button type="button" className={`t-label ${s.draft}`} onClick={() => nav.startAram({ champion: champion.id })}>
            {t('draft')}
          </button>
          <AugmentSection row={row} />
          <ItemSection row={row} />
        </div>
      ) : (
        <EmptyState size="body" className={s.empty}>
          {t('notFound')}
        </EmptyState>
      )}
    </main>
  )
}


/** 펼침 개수 — 펼치면 50ms마다 12개씩 가장 큰 그룹이 다 보일 때까지. 접으면(6) 멈추고, 도중에 접으면 예약이 취소된다 */
export function useStagedExpand(largest: number) {
  const [limit, setLimit] = useState(PREVIEW_COUNT)
  useEffect(() => {
    if (limit <= PREVIEW_COUNT || limit >= largest) return
    const id = setTimeout(() => setLimit((l) => l + EXPAND_STEP), EXPAND_INTERVAL_MS)
    return () => clearTimeout(id)
  }, [limit, largest])
  const expanded = limit > PREVIEW_COUNT
  return { limit, expanded, toggle: () => setLimit(expanded ? PREVIEW_COUNT : PREVIEW_COUNT + EXPAND_STEP) }
}

function AugmentSection({ row }: { row: TierRow }) {
  const locale = useLocale()
  const t = L.t(locale)
  const groups = augmentGroups(row, gameData(locale))
  const largest = Math.max(0, ...groups.map((g) => g.list.length))
  const { limit, expanded, toggle } = useStagedExpand(largest)
  if (groups.length === 0) return null

  const more = largest > PREVIEW_COUNT && (
    <button
      type="button"
      className={s.more}
      aria-expanded={expanded}
      onClick={() => {
        // 펼칠 때만 맨 위로 — 증강이 버튼 자리에서 쏟아지면 어지럽다. 접을 땐 버튼이 화면에 남는다
        if (!expanded) window.scrollTo({ top: 0 })
        toggle()
      }}
    >
      {t(expanded ? 'showLess' : 'showAll')}
    </button>
  )
  return (
    <section className={s.augments} aria-labelledby="tc-augments">
      <div className={s.sectionHead}>
        <h2 id="tc-augments" className="t-heading">
          {t('augments')}
        </h2>
        <span className={s.moreTop}>{more}</span>
      </div>
      {groups.map((g) => (
        <div key={g.rarity} className={s.group}>
          <span className={`t-label ${s.secondary}`}>{t(g.rarity)}</span>
          <div className={s.grid}>
            {g.list.slice(0, limit).map((e, i) => (
              <AugmentCard key={e.augment.id} entry={e} rarity={g.rarity} fade={i >= PREVIEW_COUNT} />
            ))}
          </div>
        </div>
      ))}
      <span className={s.moreBottom}>{more}</span>
    </section>
  )
}

/** 카드 한 장 — 아이콘(아래에 걸친 등급 배지) + 이름 2줄, 오른쪽 선은 등급색. 증강 도감으로 가는 링크 */
function AugmentCard({ entry, rarity, fade }: { entry: TierAugment; rarity: AugmentRarity; fade: boolean }) {
  const locale = useLocale()
  const tier = augTierOf(entry.tier)
  const name = augmentDisplayName(entry.augment, locale)
  return (
    <AppLink
      to="/augments/$id"
      id={entry.augment.id}
      className={fade ? `${s.card} ${s.fade}` : s.card}
      title={cleanAugmentDescription(entry.augment.description)}
      style={{ '--tc': `var(--tier-${tier.toLowerCase()})` } as CSSProperties}
    >
      <span className={s.icon}>
        <AugmentTile iconPath={entry.augment.iconPath} rarity={rarity} size={AUG_ICON} background="var(--hero-card-base)" />
        <span className={s.badge}>
          {/* 테두리는 모드와 무관하게 dark 희귀도색(앱 RarityColors.color(rarity, dark = true)) */}
          <span data-theme="dark" className={s.badgeRing} style={{ borderColor: `var(--rarity-${rarity})` }} />
          {tier}
        </span>
      </span>
      <span className={s.cardText}>
        <span className={`t-caption ${s.cardName}`}>{name}</span>
        <span className={s.cardWin}>{pct(entry.winRate)}</span>
      </span>
    </AppLink>
  )
}

/** 아이템 — 제목(오른쪽 끝 추천 스펠) + 빌드 순서 + 상황별. 셋 다 비면 섹션째 뺀다 */
function ItemSection({ row }: { row: TierRow }) {
  const t = L.t(useLocale())
  if (row.build.length === 0 && row.situational.length === 0 && row.spells.length === 0) return null
  return (
    <section className={s.items} aria-labelledby="tc-items">
      <div className={s.sectionHead}>
        <h2 id="tc-items" className="t-heading">
          {t('items')}
        </h2>
        <SpellPill row={row} />
      </div>
      <ItemGrid label={t('buildOrder')} ids={row.build} />
      <ItemGrid label={t('situational')} ids={row.situational} />
    </section>
  )
}

/** 최다 스펠 조합 + 픽률. 스크린리더는 "추천 스펠, 픽률 x" 하나로 읽는다. 아이콘이 하나라도 없으면 숨긴다 */
function SpellPill({ row }: { row: TierRow }) {
  const locale = useLocale()
  const t = L.t(locale)
  const paths = row.spells.map((id) => gameData(locale).tierlist.spellIcons[String(id)])
  if (paths.length === 0 || paths.some((p) => !p)) return null
  const pick = pct(row.spellPick)
  return (
    <span className={s.spellPill} role="img" aria-label={t('spellLabel').replace('{pick}', pick)}>
      {paths.map((p) => (
        <GameImage key={p} src={cdragonIconUrl(p!)} width={SPELL_ICON} height={SPELL_ICON} className={s.spellIcon} />
      ))}
      <span className={`t-label ${s.accent}`}>{pick}</span>
    </span>
  )
}

/** 아이콘 격자(이름은 alt·툴팁). 사전에 없는 id는 건너뛰고, 그릴 게 없으면 라벨까지 숨긴다 */
function ItemGrid({ label, ids }: { label: string; ids: string[] }) {
  const byId = gameData(useLocale()).tierItemsById
  const items = ids.flatMap((id) => byId.get(id) ?? [])
  if (items.length === 0) return null
  return (
    <div className={s.group}>
      <span className={`t-label ${s.secondary}`}>{label}</span>
      <div className={s.itemRow}>
        {items.map((it, i) => (
          <span key={`${it.id}-${i}`} title={it.name} className={s.itemCell}>
            <GameImage src={cdragonIconUrl(it.iconPath)} width={ITEM_ICON} height={ITEM_ICON} alt={it.name} className={s.itemIcon} />
          </span>
        ))}
      </div>
    </div>
  )
}
