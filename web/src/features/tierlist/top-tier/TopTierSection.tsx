// 홈·랜딩이 끼워 넣는 "지금 S티어"(spec tierlist.md §1, iOS TopTierSection) — 피처 간 import 예외.
// S티어 전원을 소스 순서로 가로로 넘긴다. 아바타는 챔피언 페이지 링크, "티어리스트"는 탭으로.
// 놓이는 본문의 좌우 여백(16)만큼 캐러셀을 밖으로 빼서 화면 끝까지 넘어가게 한다.
import { AppLink, useAppNav, useLocale } from '../../../app/nav.tsx'
import { championSquareUrl } from '../../../core/data/cdn.ts'
import { gameData } from '../../../core/data/load.ts'
import { L10n } from '../../../core/settings/l10n.ts'
import { MoreLink } from '../../../ui/common/Common.tsx'
import { GameImage } from '../../../ui/image/GameImage.tsx'
import s from './top-tier.module.css'

const L = L10n({
  ko: { title: '지금 S티어', more: '티어리스트' },
  en: { title: 'S Tier Now', more: 'Tier List' },
})

const AVATAR = 56

export function TopTierSection() {
  const locale = useLocale()
  const t = L.t(locale)
  const nav = useAppNav()
  const data = gameData(locale)
  const top = data.tierlist.aram.filter((r) => r.tier === 'S')
  return (
    <section className={s.section} aria-labelledby="top-tier-title">
      <div className={s.head}>
        <h2 id="top-tier-title" className={`t-heading ${s.title}`}>
          {t('title')}
        </h2>
        <MoreLink label={t('more')} onClick={() => void nav.go('/tierlist')} />
      </div>
      <ul className={s.row}>
        {top.map((row) => {
          const champion = data.championsByKey.get(row.key)
          return champion ? (
            <li key={row.key}>
              <AppLink to="/tierlist/$champion" champion={champion.id} className={s.item}>
                <GameImage src={championSquareUrl(champion.imageKey)} width={AVATAR} height={AVATAR} alt="" className={s.avatar} />
                <span className={`t-caption ${s.name}`}>{champion.name}</span>
              </AppLink>
            </li>
          ) : null
        })}
      </ul>
    </section>
  )
}
