// 칼바람 챔피언 티어표 (spec tierlist.md §1, iOS TierlistScreen). 공개·프리렌더 페이지 — 셀은 <a href>(크롤 가능).
// 앱은 티어를 계산하지 않는다: 검색은 보여 줄 챔피언만 고르고(상태만, URL 아님) 빈 티어는 뺀다.
// 셀은 모바일 2열·데스크톱 4열(CSS 격자 — core의 2열 묶음 대신 티어별로 펼친다).
import { useState } from 'react'
import { AppLink, useLocale } from '../../../app/nav.tsx'
import { championSquareUrl } from '../../../core/data/cdn.ts'
import { gameData } from '../../../core/data/load.ts'
import type { Champion, TierRow } from '../../../core/data/models.ts'
import { L10n } from '../../../core/settings/l10n.ts'
import { matchName } from '../../../core/text/hangul.ts'
import { formatSource, pct, tierSections } from '../../../core/tierlist/tiers.ts'
import { EmptyState, SearchField, TierMark } from '../../../ui/common/Common.tsx'
import { GameImage } from '../../../ui/image/GameImage.tsx'
import s from './tierlist.module.css'

const L = L10n({
  ko: {
    title: '칼바람 티어리스트',
    searchPlaceholder: '챔피언 검색 (초성 가능)',
    clear: '지우기',
    empty: '검색 결과가 없습니다',
    pickShort: '픽',
    source:
      'aram.gg 집계 · 패치 {patch} · {date} 기준\n티어는 aram.gg 자체 등급(승률·픽률 종합)을 그대로 씁니다. 챔피언 승률·픽률은 칼바람 광란(아수라장) 기준 중국(텐센트) 서버 통계, 증강 승률은 이용자 클라이언트가 업로드한 표본입니다. 아이템은 일반 칼바람(ARAM) 통계입니다. 표본 편향이 있을 수 있습니다.',
  },
  en: {
    title: 'ARAM Tier List',
    searchPlaceholder: 'Search champions',
    clear: 'Clear',
    empty: 'No champions found',
    pickShort: 'Pick',
    source:
      "Data by aram.gg · Patch {patch} · as of {date}\nTiers are aram.gg's own grades (win rate + pick rate combined). Champion win/pick rates are from ARAM Mayhem on CN (Tencent) servers; augment win rates come from user-uploaded samples. Item stats are from standard ARAM. Sampling bias may apply.",
  },
})

export function TierlistPage() {
  const locale = useLocale()
  const t = L.t(locale)
  const data = gameData(locale)
  const [query, setQuery] = useState('')
  const sections = tierSections(data.tierlist.aram, (row) => {
    const c = data.championsByKey.get(row.key)
    return !!c && matchName(c.name, query)
  })

  return (
    <main className={s.page}>
      <h1 className={`t-title ${s.title}`}>{t('title')}</h1>
      <SearchField value={query} onChange={setQuery} clearLabel={t('clear')} placeholder={t('searchPlaceholder')} aria-label={t('searchPlaceholder')} className={s.search} />
      {sections.length === 0 && <EmptyState size="body" className={s.empty}>{t('empty')}</EmptyState>}
      {sections.map((section) => (
        <section key={section.tier} className={s.section} aria-label={`${section.tier} tier`}>
          <h2 className={s.banner}>
            <TierMark tier={section.tier} size="heading" />
          </h2>
          <ul className={s.grid}>
            {section.rows.flat().map((row) => {
              const champion = data.championsByKey.get(row.key)
              return champion ? (
                <li key={row.key}>
                  <ChampionCell champion={champion} row={row} pickShort={t('pickShort')} />
                </li>
              ) : null
            })}
          </ul>
        </section>
      ))}
      <p className={`t-caption ${s.source}`}>{formatSource(t('source'), data.tierlist)}</p>
    </main>
  )
}

/** 한 칸 — 티어 색 테두리 아이콘 46 + 이름 + 승률(accent) · 픽률. 챔피언 페이지로 가는 링크 */
function ChampionCell({ champion, row, pickShort }: { champion: Champion; row: TierRow; pickShort: string }) {
  return (
    <AppLink to="/tierlist/$champion" champion={champion.id} className={s.cell}>
      <GameImage
        src={championSquareUrl(champion.imageKey)}
        width={46}
        height={46}
        alt=""
        className={s.icon}
        style={{ borderColor: `var(--tier-${row.tier.toLowerCase()})` }}
      />
      <span className={s.cellText}>
        <span className={`t-label ${s.name}`}>{champion.name}</span>
        <span className={`t-caption ${s.rates}`}>
          <span className={s.win}>{pct(row.score)}</span> · {pickShort} {pct(row.sub)}
        </span>
      </span>
    </AppLink>
  )
}
