// 랜딩 (시안 d-Landing·m-Landing) — 검색 유입용. 히어로 → 지금 S티어 → 기능 4개 → 헤드라이너로 시작 → FAQ → 푸터.
// 데스크톱 상단 바는 셸(AppShell 'top')이 그리고, 모바일(<768·폰 가로)은 셸이 바를 숨기니 여기서 작은 헤더를 그린다.
import type { CSSProperties, MouseEvent, ReactNode } from 'react'
import { AppLink, useAppNav, useLocale } from '../../app/nav.tsx'
import type { Locale } from '../../core/data/locale.ts'
import { gameData } from '../../core/data/load.ts'
import { DRAFT_EVENT_IDS, HEADLINER_IDS, type HeadlinerId } from '../../core/headliners/rules.ts'
import { L10n } from '../../core/settings/l10n.ts'
import { Icon } from '../../design/Icon.tsx'
import { useSetLocale } from '../../infra/settings/settings.ts'
import { JsonLd } from '../../seo/JsonLd.tsx'
import { localePath, STORE } from '../../seo/site.ts'
import { RarityCardFrame } from '../../ui/cards/RarityCardFrame.tsx'
import { HEADLINER_LOGOS, logoBoxHeight } from '../../ui/headliner/assets.ts'
import { HeadlinerLogo } from '../../ui/headliner/HeadlinerLogo.tsx'
import { TopTierSection } from '../tierlist/top-tier/TopTierSection.tsx'
import s from './landing.module.css'

// ponytail: 마이페이지(MypagePage)와 같은 값 두 벌 — 피처끼리 import 금지라 복사. seo/site.ts로 올릴 후보
const GITHUB_URL = 'https://github.com/dwhddnjs/aram-augment-lab-app'
const PRIVACY_URL = 'https://dwhddnjs.github.io/augment-lab-app/privacy/'

const L = L10n({
  ko: {
    brand: '증강 연구소',
    start: '시작',
    badge: '칼바람 나락 · 아수라장(증바람) · {patch} 패치',
    h1a: '증강 4번, 아이템 6칸.',
    h1b: '게임 전에 미리 굴려 보세요.',
    lead: '증강 연구소는 롤 칼바람 증강 드래프트 시뮬레이터이자 챔피언·증강 티어리스트입니다. 웹에서 바로 하고, 같은 빌드를 앱에서도 이어서 보세요.',
    cta: '웹에서 바로 시작',
    ctaTier: '칼바람 티어리스트',
    alab: '앱 ↔ 웹 빌드는 .alab 백업 파일로 옮겨요',
    f1: '칼바람 드래프트',
    f1d: '헤드라이너 {n}종 규칙 그대로. 라운드마다 3장 중 1장, 카드마다 리롤 1번.',
    f2: '커스텀 빌드',
    f2d: '원하는 증강 6개와 아이템 6칸을 직접 담고 합산 스탯을 봐요.',
    f3: '티어리스트',
    f3d: '챔피언 {n}명의 승률·픽률과 추천 증강, 빌드 순서까지.',
    f4: '내 빌드 · 백업',
    f4d: '브라우저에 저장하고, 같은 .alab 파일로 앱과 주고받아요.',
    headliners: '헤드라이너로 시작',
    headlinersHint: '타일을 누르면 그 헤드라이너로 시작해요',
    pick: '{name}(으)로 시작',
    faq: '자주 묻는 질문',
    faqLead: '증바람·칼바람 증강이 처음이라면.',
    q1: '증바람이 뭔가요?',
    a1: '칼바람 나락에 증강이 붙은 모드(아수라장)를 부르는 말이에요. 라운드마다 증강 3장 중 하나를 고릅니다.',
    q2: '웹과 앱 기능이 같나요?',
    a2: '네. 칼바람 드래프트·커스텀 빌드·티어리스트·내 빌드·백업을 같은 규칙과 데이터로 씁니다. 웹은 설치 없이 바로 열려요.',
    q3: '티어는 어디 데이터인가요?',
    a3: 'aram.gg 집계(패치 {patch})입니다. 티어는 aram.gg 자체 등급(승률·픽률 종합)이고, 챔피언 승률·픽률은 아수라장 기준 통계예요.',
    q4: '내 빌드는 어디에 저장되나요?',
    a4: '이 브라우저에만 저장되고 서버로 보내지 않아요. 마이페이지 › 데이터 관리에서 .alab 파일로 백업하면 앱과 주고받을 수 있어요.',
    privacy: '개인정보처리방침',
    otherLang: 'English',
    otherLangShort: 'EN',
    riot: '증강 연구소는 Riot Games가 제작·후원·승인하지 않은 비공식 서비스입니다. League of Legends 및 Riot Games는 Riot Games, Inc.의 상표 또는 등록 상표입니다.',
  },
  en: {
    brand: 'Augment Lab',
    start: 'Start',
    badge: 'ARAM · ARAM Mayhem · Patch {patch}',
    h1a: '4 augments, 6 item slots.',
    h1b: 'Roll your build before the game.',
    lead: 'Augment Lab is an ARAM Mayhem augment draft simulator and a champion & augment tier list for League of Legends. Play right here on the web, then pick up the same builds in the app.',
    cta: 'Start on the web',
    ctaTier: 'ARAM Tier List',
    alab: 'Move builds between app and web with an .alab backup file',
    f1: 'ARAM Draft',
    f1d: 'All {n} headliner rules. Pick 1 of 3 cards each round, one reroll per card.',
    f2: 'Custom Build',
    f2d: 'Pick any 6 augments and 6 items yourself and see the combined stats.',
    f3: 'Tier List',
    f3d: 'Win and pick rates for {n} champions, with recommended augments and build order.',
    f4: 'My Builds · Backup',
    f4d: 'Saved in your browser, and shared with the app through the same .alab file.',
    headliners: 'Start with a headliner',
    headlinersHint: 'Tap a tile to start with that headliner',
    pick: 'Start with {name}',
    faq: 'FAQ',
    faqLead: 'New to ARAM Mayhem augments?',
    q1: 'What is ARAM Mayhem?',
    a1: 'ARAM with augments. Each round you pick one of three augment cards.',
    q2: 'Does the web do everything the app does?',
    a2: 'Yes. ARAM draft, custom builds, the tier list, My Builds and backup all use the same rules and data. The web needs no install.',
    q3: 'Where does the tier data come from?',
    a3: "aram.gg (patch {patch}). Tiers are aram.gg's own grades (win rate + pick rate combined); champion win and pick rates are from ARAM Mayhem.",
    q4: 'Where are my builds stored?',
    a4: 'Only in this browser — nothing is sent to a server. Back them up as an .alab file in My Page › Data to move them to the app.',
    privacy: 'Privacy Policy',
    otherLang: '한국어',
    otherLangShort: 'KO',
    riot: "Augment Lab isn't endorsed by Riot Games and doesn't reflect the views or opinions of Riot Games or anyone officially involved in producing or managing Riot Games properties. Riot Games and all associated properties are trademarks or registered trademarks of Riot Games, Inc.",
  },
})

/** 히어로 카드 3장(시안과 같은 증강) — 데이터에 없으면 그 자리만 빈다 */
const HERO = [
  { id: 'big-brain', w: 160 },
  { id: 'biggest-snowball-ever', w: 190 },
  { id: 'blade-waltz', w: 160 },
] as const

/** 드래프트 이벤트가 있는 헤드라이너 먼저(홈 시작 카드와 같은 순서) */
const LINEUP: readonly HeadlinerId[] = [
  ...HEADLINER_IDS.filter((id) => DRAFT_EVENT_IDS.includes(id)),
  ...HEADLINER_IDS.filter((id) => !DRAFT_EVENT_IDS.includes(id)),
]
const TILE_W = 120
/** 4겹 무대 조명(홈 시작 카드와 같은 식) — 앞 타일 넷의 색 */
const LIGHTS = LINEUP.slice(0, 4)
  .map((id, i, a) => {
    const x = Math.round(((i + 0.5) / a.length) * 100)
    return `radial-gradient(34% 70% at ${x}% -14%, color-mix(in srgb, var(--headliner-${id}) var(--stage-alpha-light), transparent), transparent)`
  })
  .join(', ')
const LOGO = 44

export function LandingPage() {
  const locale = useLocale()
  const t = L.t(locale)
  const nav = useAppNav()
  const data = gameData(locale)
  const patch = data.version.patch
  const faq = (['1', '2', '3', '4'] as const).map((n) => ({ q: t(`q${n}`), a: t(`a${n}`).replace('{patch}', patch) }))

  return (
    <main className={s.page}>
      <MobileHeader locale={locale} t={t} onStart={() => void nav.launch('mode')} />

      <section className={`${s.wrap} ${s.hero}`}>
        <div className={s.heroText}>
          <span className={`t-caption ${s.badge}`}>{t('badge').replace('{patch}', patch)}</span>
          <h1 className={s.h1}>
            {t('h1a')}
            <br />
            {t('h1b')}
          </h1>
          <p className={s.lead}>{t('lead')}</p>
          <div className={s.ctas}>
            <button type="button" className={s.cta} onClick={() => void nav.launch('mode')}>
              {t('cta')}
            </button>
            <AppLink to="/tierlist" className={s.ctaGhost}>
              {t('ctaTier')}
            </AppLink>
          </div>
          <div className={s.stores}>
            <a className={s.store} href={STORE.ios} target="_blank" rel="noopener">
              <AppleGlyph />
              App Store
            </a>
            <a className={s.store} href={STORE.android} target="_blank" rel="noopener">
              <PlayGlyph />
              Google Play
            </a>
            <span className={`t-caption ${s.storeHint}`}>{t('alab')}</span>
          </div>
        </div>
        <div className={s.stage} data-theme="dark" aria-hidden>
          <div className={s.cards}>
            {HERO.map(({ id, w }) => {
              const augment = data.augmentsById.get(id)
              return augment ? <RarityCardFrame key={id} augment={augment} cardWidth={w} className={s.heroCard} /> : null
            })}
          </div>
        </div>
      </section>

      <div className={`${s.wrap} ${s.section}`}>
        <TopTierSection />
      </div>

      <section className={`${s.wrap} ${s.section} ${s.features}`}>
        <Feature icon={<Icon kind="mci" name="cards-outline" size={28} />} title={t('f1')} body={t('f1d').replace('{n}', String(HEADLINER_IDS.length))} />
        <Feature icon={<Icon kind="mci" name="tune-variant" size={28} />} title={t('f2')} body={t('f2d')} />
        <Feature icon={<Icon kind="mi" name="bar-chart" size={28} />} title={t('f3')} body={t('f3d').replace('{n}', String(data.champions.length))} />
        <Feature icon={<Icon kind="mci" name="tray-arrow-down" size={28} />} title={t('f4')} body={t('f4d')} />
      </section>

      <section className={`${s.wrap} ${s.section} ${s.stack}`} aria-labelledby="landing-headliners">
        <h2 id="landing-headliners" className={`t-heading ${s.h2}`}>
          {t('headliners')}
        </h2>
        <div className={s.lineup} data-theme="dark" style={{ backgroundImage: LIGHTS }}>
          <ul className={s.tiles}>
            {LINEUP.map((id) => {
              const name = data.headliners.headliners[id]?.name ?? id
              const aspect = HEADLINER_LOGOS[id].aspect ?? 1
              const w = Math.min(logoBoxHeight(id, LOGO) * aspect, TILE_W - 16)
              return (
                <li key={id}>
                  <button
                    type="button"
                    className={s.tile}
                    style={{ '--c': `var(--headliner-${id})` } as CSSProperties}
                    aria-label={t('pick').replace('{name}', name)}
                    onClick={() => void nav.launch('aram', id)}
                  >
                    <span className={s.logoBox}>
                      <HeadlinerLogo id={id} size={LOGO} plain style={{ width: w, height: w / aspect }} />
                    </span>
                    <span className={s.tileName}>{name}</span>
                  </button>
                </li>
              )
            })}
          </ul>
          <p className={s.lineupHint}>{t('headlinersHint')}</p>
        </div>
      </section>

      <section className={`${s.wrap} ${s.section} ${s.faq}`} aria-labelledby="landing-faq">
        <div className={s.faqHead}>
          <h2 id="landing-faq" className={s.faqTitle}>
            {t('faq')}
          </h2>
          <p className={s.faqLead}>{t('faqLead')}</p>
        </div>
        <div className={s.faqList}>
          {faq.map((f, i) => (
            <details key={f.q} className={s.fq} open={i === 0}>
              <summary>{f.q}</summary>
              <p>{f.a}</p>
            </details>
          ))}
        </div>
        <JsonLd
          data={{
            '@type': 'FAQPage',
            mainEntity: faq.map((f) => ({ '@type': 'Question', name: f.q, acceptedAnswer: { '@type': 'Answer', text: f.a } })),
          }}
        />
      </section>

      <footer className={`${s.wrap} ${s.footer}`}>
        <div className={s.footLinks}>
          <a href={GITHUB_URL} target="_blank" rel="noopener">
            GitHub
          </a>
          <a href={locale === 'ko' ? PRIVACY_URL : `${PRIVACY_URL}en/`} target="_blank" rel="noopener">
            {t('privacy')}
          </a>
          <LocaleLink locale={locale}>
            {t('otherLang')}
          </LocaleLink>
        </div>
        <p className={`t-caption ${s.riot}`}>{t('riot')}</p>
      </footer>
    </main>
  )
}

type T = ReturnType<typeof L.t>

/** 모바일 전용 헤더(시안 m-Landing) — 로고·이름 · 언어 · 시작 */
function MobileHeader({ locale, t, onStart }: { locale: Locale; t: T; onStart: () => void }) {
  return (
    <header className={s.mHeader}>
      <span className={s.mLogo}>
        <img src="/img/brand_logo.png" alt="" />
      </span>
      <b className={s.mBrand}>{t('brand')}</b>
      <LocaleLink locale={locale} className={`t-caption ${s.mLang}`}>
        {t('otherLangShort')}
      </LocaleLink>
      <button type="button" className={s.mStart} onClick={onStart}>
        {t('start')}
      </button>
    </header>
  )
}

/** 다른 언어 랜딩으로 — 크롤러가 따라가는 <a href>, 누르면 locale:v1에도 저장 */
function LocaleLink({ locale, className, children }: { locale: Locale; className?: string; children: string }) {
  const setLocale = useSetLocale()
  const next: Locale = locale === 'ko' ? 'en' : 'ko'
  const onClick = (e: MouseEvent) => {
    e.preventDefault()
    void setLocale(next)
  }
  return (
    <a href={localePath(next, '/')} hrefLang={next} lang={next} className={className} onClick={onClick}>
      {children}
    </a>
  )
}

function Feature({ icon, title, body }: { icon: ReactNode; title: string; body: string }) {
  return (
    <article className={s.feature}>
      <span className={s.featureIcon}>{icon}</span>
      <h3 className={s.featureTitle}>{title}</h3>
      <p className={s.featureBody}>{body}</p>
    </article>
  )
}

/** 스토어 마크(시안 그대로) — 글리프 폰트에 없다 */
function AppleGlyph() {
  return (
    <svg aria-hidden width={18} height={18} viewBox="0 0 24 24" fill="currentColor">
      <path d="M16.4 12.6c0-2.4 2-3.5 2-3.6-1.1-1.6-2.8-1.8-3.4-1.8-1.4-.2-2.8.8-3.5.8-.7 0-1.8-.8-3-.8C6.9 7.3 5 8.5 5 11.6c0 3.4 2.6 7.8 4 7.8 1.1 0 1.5-.7 2.9-.7 1.4 0 1.7.7 2.9.7 1.3 0 2.4-2.1 2.9-3.4-1.4-.6-2.3-2-2.3-3.4zM14 5.6c.6-.8 1-1.8.9-2.8-.9 0-2 .6-2.6 1.4-.6.7-1 1.7-.9 2.7 1 .1 2-.5 2.6-1.3z" />
    </svg>
  )
}
function PlayGlyph() {
  return (
    <svg aria-hidden width={18} height={18} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.8} strokeLinejoin="round">
      <path d="M5 3.5v17l9-8.5z M5 3.5l12 7-3 2 M5 20.5l12-7-3-1" />
    </svg>
  )
}
