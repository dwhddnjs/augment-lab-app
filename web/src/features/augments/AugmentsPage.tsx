// 칼바람 증강 도감 (웹 전용, 시안 d-Augments). 공개·프리렌더 — 카드는 <a href="/augments/<id>">(크롤 가능), ItemList JSON-LD.
// 희귀도 필터·검색은 상태만(URL 아님) — 프리렌더 HTML엔 전부 들어 있다.
import { useState } from 'react'
import { AppLink, useLocale } from '../../app/nav.tsx'
import { gameData } from '../../core/data/load.ts'
import { L10n } from '../../core/settings/l10n.ts'
import { fillFirst } from '../../core/text/augment-text.ts'
import { absolute, localePath } from '../../seo/site.ts'
import { JsonLd } from '../../seo/JsonLd.tsx'
import { RarityCardFrame } from '../../ui/cards/RarityCardFrame.tsx'
import { EmptyState, SearchField, Segmented } from '../../ui/common/Common.tsx'
import { filterAugments, sortAugments, type RarityFilter } from './augments.ts'
import s from './augments.module.css'

const L = L10n({
  ko: {
    title: '칼바람 증강 도감', sub: '아수라장(증바람) 증강 {n}개 · {patch} 패치', search: '증강 이름 (초성 가능)', clear: '지우기',
    rarity: '희귀도', all: '전체', silver: '실버', gold: '골드', prismatic: '프리즘', empty: '검색 결과가 없습니다',
  },
  en: {
    title: 'ARAM Augment Index', sub: '{n} ARAM Mayhem augments · Patch {patch}', search: 'Search augments', clear: 'Clear',
    rarity: 'Rarity', all: 'All', silver: 'Silver', gold: 'Gold', prismatic: 'Prismatic', empty: 'No augments found',
  },
})

const FILTERS: readonly RarityFilter[] = ['all', 'silver', 'gold', 'prismatic']
/** 390 폭에서 두 장이 들어가는 폭(시안 176은 데스크톱) */
const CARD_W = 164

export function AugmentsPage() {
  const locale = useLocale()
  const t = L.t(locale)
  const data = gameData(locale)
  const all = sortAugments(data.augmentPool, locale)
  const [rarity, setRarity] = useState<RarityFilter>('all')
  const [query, setQuery] = useState('')
  const shown = filterAugments(all, rarity, query)
  const count = (f: RarityFilter) => (f === 'all' ? all.length : all.filter((a) => a.rarity === f).length)

  return (
    <main className={s.page}>
      <JsonLd
        data={{
          '@type': 'ItemList',
          name: t('title'),
          numberOfItems: all.length,
          itemListElement: all.map((a, i) => ({
            '@type': 'ListItem',
            position: i + 1,
            name: a.name,
            url: absolute(localePath(locale, `/augments/${a.id}`)),
          })),
        }}
      />
      <div className={s.head}>
        <h1 className={`t-title ${s.title}`}>{t('title')}</h1>
        <span className={`t-label ${s.sub}`}>{fillFirst(fillFirst(t('sub'), '{n}', String(all.length)), '{patch}', data.version.patch)}</span>
      </div>
      <div className={s.controls}>
        <Segmented
          aria-label={t('rarity')}
          className={s.filter}
          options={FILTERS.map((f) => ({ value: f, label: `${t(f)} ${count(f)}` }))}
          value={rarity}
          onChange={setRarity}
        />
        <SearchField value={query} onChange={setQuery} clearLabel={t('clear')} placeholder={t('search')} aria-label={t('search')} className={s.search} />
      </div>
      {shown.length === 0 ? (
        <EmptyState size="body" className={s.empty}>
          {t('empty')}
        </EmptyState>
      ) : (
        <ul className={s.grid}>
          {shown.map((a) => (
            <li key={a.id}>
              <AppLink to="/augments/$id" id={a.id} className={s.card} aria-label={a.name}>
                <RarityCardFrame augment={a} cardWidth={CARD_W} />
              </AppLink>
            </li>
          ))}
        </ul>
      )}
    </main>
  )
}
