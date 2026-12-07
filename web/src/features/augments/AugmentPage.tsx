// 증강 한 장 (웹 전용, /augments/<id>). 카드 · 희귀도 · 설명 · 잘 맞는 챔피언(티어리스트 추천 순 — 챔피언 페이지 링크).
// 칼바람 풀 밖·모르는 id는 404.
import { notFound } from '@tanstack/react-router'
import { AppLink, useLocale } from '../../app/nav.tsx'
import { championSquareUrl } from '../../core/data/cdn.ts'
import { gameData } from '../../core/data/load.ts'
import { augmentDisplayName } from '../../core/data/models.ts'
import { L10n } from '../../core/settings/l10n.ts'
import { cleanAugmentDescription } from '../../core/text/augment-text.ts'
import { pct } from '../../core/tierlist/tiers.ts'
import { RarityCardFrame } from '../../ui/cards/RarityCardFrame.tsx'
import { EmptyState, TierMark } from '../../ui/common/Common.tsx'
import { GameImage } from '../../ui/image/GameImage.tsx'
import { championFits } from './augments.ts'
import s from './augments.module.css'

const L = L10n({
  ko: {
    back: '증강 도감', silver: '실버', gold: '골드', prismatic: '프리즘', rarity: '{r} 증강', fits: '잘 맞는 챔피언',
    fitsNote: '티어리스트 추천 순 · 이 증강의 티어와 승률', noFits: '이 증강을 추천하는 챔피언이 없습니다', win: '승률',
  },
  en: {
    back: 'Augment Index', silver: 'Silver', gold: 'Gold', prismatic: 'Prismatic', rarity: '{r} augment', fits: 'Best champions',
    fitsNote: 'Tier list order · this augment’s tier and win rate', noFits: 'No champions recommend this augment', win: 'Win',
  },
})

const CARD_W = 220

export function AugmentPage({ id }: { id: string }) {
  const locale = useLocale()
  const t = L.t(locale)
  const data = gameData(locale)
  const augment = data.augmentPool.find((a) => a.id === id)
  if (!augment) throw notFound()
  const fits = championFits(augment.id, data)
  const name = augmentDisplayName(augment, locale)

  return (
    <main className={s.page}>
      <AppLink to="/augments" className={`t-label ${s.back}`}>
        ‹ {t('back')}
      </AppLink>
      <div className={s.detail}>
        <div className={s.detailCard}>
          <RarityCardFrame augment={augment} cardWidth={CARD_W} />
        </div>
        <div className={s.detailText}>
          <span className={`t-label ${s.rarity}`} style={{ color: `var(--rarity-${augment.rarity})` }}>
            {t('rarity').replace('{r}', t(augment.rarity))}
          </span>
          <h1 className={`t-title ${s.title}`}>{name}</h1>
          <p className={`t-body ${s.desc}`}>{cleanAugmentDescription(augment.description)}</p>
          {/* 잘 맞는 챔피언은 설명과 같은 오른쪽 열 — 데스크톱에서 카드 옆 빈 칸을 채운다(모바일은 순서 그대로 아래) */}
          <section className={s.fits} aria-labelledby="aug-fits">
            <div className={s.head}>
              <h2 id="aug-fits" className={`t-heading ${s.fitsTitle}`}>
                {t('fits')}
              </h2>
              <span className={`t-caption ${s.sub}`}>{t('fitsNote')}</span>
            </div>
            {fits.length === 0 ? (
              <EmptyState size="body">{t('noFits')}</EmptyState>
            ) : (
              <ul className={s.fitGrid}>
                {fits.map(({ champion, tier, winRate }) => (
                  <li key={champion.id}>
                    <AppLink to="/tierlist/$champion" champion={champion.id} className={s.fit}>
                      <GameImage src={championSquareUrl(champion.imageKey)} width={46} height={46} alt="" className={s.fitIcon} />
                      <span className={s.fitText}>
                        <span className={`t-label ${s.fitName}`}>{champion.name}</span>
                        <span className={`t-caption ${s.fitRate}`}>
                          {t('win')} <span className={s.win}>{pct(winRate)}</span>
                        </span>
                      </span>
                      <TierMark tier={tier} size="label" className={s.fitTier} />
                    </AppLink>
                  </li>
                ))}
              </ul>
            )}
          </section>
        </div>
      </div>
    </main>
  )
}
