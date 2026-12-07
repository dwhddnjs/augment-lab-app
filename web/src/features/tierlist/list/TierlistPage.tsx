// 칼바람 챔피언 티어표 (spec tierlist.md §1). 공개·프리렌더 페이지 — 챔피언 이름은 <a href>(크롤 가능).
// 웹: 통계 사이트처럼 정렬되는 표(순위·챔피언·티어·승률·픽률) + 티어 필터 + 초성 검색. 상태는 화면에만(URL 아님).
// 기본 순서 = 데이터 순서(티어 → aram.gg 순). 승률·픽률 머리글을 누르면 내림차순, 한 번 더 누르면 오름차순.
import { useState } from 'react'
import { AppLink, useLocale } from '../../../app/nav.tsx'
import { championSquareUrl } from '../../../core/data/cdn.ts'
import { gameData } from '../../../core/data/load.ts'
import { championTagLabel, type TierRow } from '../../../core/data/models.ts'
import { L10n } from '../../../core/settings/l10n.ts'
import { matchName } from '../../../core/text/hangul.ts'
import { formatSource, pct, TIERS } from '../../../core/tierlist/tiers.ts'
import { EmptyState, SearchField, Segmented, TierMark } from '../../../ui/common/Common.tsx'
import { GameImage } from '../../../ui/image/GameImage.tsx'
import s from './tierlist.module.css'

const L = L10n({
  ko: {
    title: '티어리스트',
    subtitle: '칼바람 나락 아수라장(증바람) 챔피언 {n}명 · {patch} 패치',
    searchPlaceholder: '챔피언 검색 (초성 가능)',
    clear: '지우기',
    empty: '검색 결과가 없습니다',
    all: '전체',
    tierFilter: '티어',
    rank: '순위',
    champion: '챔피언',
    tier: '티어',
    win: '승률',
    pick: '픽률',
    source:
      'aram.gg 집계 · 패치 {patch} · {date} 기준\n티어는 aram.gg 자체 등급(승률·픽률 종합)을 그대로 씁니다. 챔피언 승률·픽률은 칼바람 광란(아수라장) 기준 중국(텐센트) 서버 통계, 증강 승률은 이용자 클라이언트가 업로드한 표본입니다. 아이템은 일반 칼바람(ARAM) 통계입니다. 표본 편향이 있을 수 있습니다.',
  },
  en: {
    title: 'Tier List',
    subtitle: '{n} champions in ARAM Mayhem · Patch {patch}',
    searchPlaceholder: 'Search champions',
    clear: 'Clear',
    empty: 'No champions found',
    all: 'All',
    tierFilter: 'Tier',
    rank: 'Rank',
    champion: 'Champion',
    tier: 'Tier',
    win: 'Win rate',
    pick: 'Pick rate',
    source:
      "Data by aram.gg · Patch {patch} · as of {date}\nTiers are aram.gg's own grades (win rate + pick rate combined). Champion win/pick rates are from ARAM Mayhem on CN (Tencent) servers; augment win rates come from user-uploaded samples. Item stats are from standard ARAM. Sampling bias may apply.",
  },
})

type SortKey = 'rank' | 'win' | 'pick'
export type TierSort = { key: SortKey; desc: boolean }
type Ranked = { row: TierRow; rank: number }

/** 정렬 — rank는 데이터 순서 그대로, 승률(score)·픽률(sub)은 desc면 높은 순 */
export function sortRows(rows: readonly Ranked[], sort: TierSort): Ranked[] {
  if (sort.key === 'rank') return [...rows]
  const v = (r: Ranked) => (sort.key === 'win' ? r.row.score : r.row.sub)
  return [...rows].sort((a, b) => (sort.desc ? v(b) - v(a) : v(a) - v(b)) || a.rank - b.rank)
}

export function TierlistPage() {
  const locale = useLocale()
  const t = L.t(locale)
  const data = gameData(locale)
  const [query, setQuery] = useState('')
  const [tier, setTier] = useState<'all' | (typeof TIERS)[number]>('all')
  const [sort, setSort] = useState<TierSort>({ key: 'rank', desc: false })

  const ranked: Ranked[] = data.tierlist.aram.filter((row) => data.championsByKey.has(row.key)).map((row, i) => ({ row, rank: i + 1 }))
  const count = (k: string) => (k === 'all' ? ranked.length : ranked.filter((r) => r.row.tier === k).length)
  const shown = sortRows(
    ranked.filter((r) => (tier === 'all' || r.row.tier === tier) && matchName(data.championsByKey.get(r.row.key)!.name, query)),
    sort,
  )
  const toggle = (key: SortKey) => setSort((p) => (key === 'rank' ? { key, desc: false } : p.key === key ? { key, desc: !p.desc } : { key, desc: true }))
  const ariaSort = (key: SortKey) => (sort.key === key ? (key === 'rank' ? 'ascending' : sort.desc ? 'descending' : 'ascending') : undefined)
  const arrow = (key: SortKey) => (sort.key === key && key !== 'rank' ? (sort.desc ? ' ↓' : ' ↑') : '')

  return (
    <main className={s.page}>
      <header className={s.head}>
        <h1 className={`t-title ${s.title}`}>{t('title')}</h1>
        <p className={`t-caption ${s.subtitle}`}>{t('subtitle').replace('{n}', String(ranked.length)).replace('{patch}', data.tierlist.patch)}</p>
      </header>
      <div className={s.controls}>
        <Segmented
          aria-label={t('tierFilter')}
          className={s.filter}
          value={tier}
          onChange={setTier}
          options={[{ value: 'all' as const, label: `${t('all')} ${count('all')}` }, ...TIERS.map((k) => ({ value: k, label: `${k} ${count(k)}` }))]}
        />
        <SearchField value={query} onChange={setQuery} clearLabel={t('clear')} placeholder={t('searchPlaceholder')} aria-label={t('searchPlaceholder')} className={s.search} />
      </div>
      {shown.length === 0 ? (
        <EmptyState size="body" className={s.empty}>
          {t('empty')}
        </EmptyState>
      ) : (
        <table className={s.table}>
          <thead>
            <tr>
              <th scope="col" className={s.rankCol} aria-sort={ariaSort('rank')}>
                <button type="button" onClick={() => toggle('rank')}>
                  {t('rank')}
                </button>
              </th>
              <th scope="col" className={s.championCol}>
                {t('champion')}
              </th>
              <th scope="col" className={s.tierCol}>
                {t('tier')}
              </th>
              <th scope="col" className={s.num} aria-sort={ariaSort('win')}>
                <button type="button" onClick={() => toggle('win')}>
                  {t('win') + arrow('win')}
                </button>
              </th>
              <th scope="col" className={s.num} aria-sort={ariaSort('pick')}>
                <button type="button" onClick={() => toggle('pick')}>
                  {t('pick') + arrow('pick')}
                </button>
              </th>
            </tr>
          </thead>
          <tbody>
            {shown.map(({ row, rank }) => {
              const champion = data.championsByKey.get(row.key)!
              return (
                <tr key={row.key}>
                  <td className={`${s.rankCol} ${s.rank}`}>{rank}</td>
                  <td className={s.championCol}>
                    <AppLink to="/tierlist/$champion" champion={champion.id} className={s.champion}>
                      <GameImage
                        src={championSquareUrl(champion.imageKey)}
                        width={36}
                        height={36}
                        alt=""
                        className={s.icon}
                        style={{ borderColor: `var(--tier-${row.tier.toLowerCase()})` }}
                      />
                      <span className={s.championText}>
                        <span className={s.name}>{champion.name}</span>
                        <span className={s.roles}>{champion.tags.map((tag) => championTagLabel(tag, locale)).join(' · ')}</span>
                      </span>
                    </AppLink>
                  </td>
                  <td className={s.tierCol}>
                    <TierMark tier={row.tier} size="label" />
                  </td>
                  <td className={`${s.num} ${s.win}`}>{pct(row.score)}</td>
                  <td className={s.num}>{pct(row.sub)}</td>
                </tr>
              )
            })}
          </tbody>
        </table>
      )}
      <p className={`t-caption ${s.source}`}>{formatSource(t('source'), data.tierlist)}</p>
    </main>
  )
}
