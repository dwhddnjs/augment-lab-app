// 홈 (spec home-builds.md §1, iOS HomeScreen). 시작 카드 → 최근 빌드 캐러셀 → 지금 S티어(W-30 소유, 끼워 넣기만).
import { useEffect, useRef, useState, type CSSProperties } from 'react'
import { useSearch } from '@tanstack/react-router'
import { useAppNav, useLocale } from '../../app/nav.tsx'
import { gameData } from '../../core/data/load.ts'
import type { SavedBuild } from '../../core/storage/builds.ts'
import { DRAFT_EVENT_IDS, HEADLINER_IDS, type HeadlinerId } from '../../core/headliners/rules.ts'
import { L10n } from '../../core/settings/l10n.ts'
import { Icon } from '../../design/Icon.tsx'
import { useBuilds } from '../../infra/storage/build-store.ts'
import { BUILD_CARD_ASPECT, BuildCard, ConfirmDeleteBuild } from '../../ui/builds/BuildCard.tsx'
import { MoreLink } from '../../ui/common/Common.tsx'
import { HEADLINER_LOGOS, logoBoxHeight } from '../../ui/headliner/assets.ts'
import { HeadlinerLogo } from '../../ui/headliner/HeadlinerLogo.tsx'
import { TopTierSection } from '../tierlist/top-tier/TopTierSection.tsx'
import s from './home.module.css'

const L = L10n({
  ko: {
    title: '메인', recent: '최근 빌드', seeAll: '전체 보기', startTitle: '헤드라이너 선택', pick: '{name}(으)로 시작',
    emptyHint: '빌드를 완료하면\n여기에 쌓여요', emptyStart: '새 빌드 시작',
  },
  en: {
    title: 'Home', recent: 'Recent Builds', seeAll: 'See All', startTitle: 'Choose a headliner', pick: 'Start with {name}',
    emptyHint: 'Finished builds\nshow up here', emptyStart: 'Start a new build',
  },
})

/** 드래프트 이벤트가 있는 헤드라이너 먼저, 나머지는 뒤로. 각 묶음 안은 등장 순서 */
export const LINEUP: readonly HeadlinerId[] = [
  ...HEADLINER_IDS.filter((id) => DRAFT_EVENT_IDS.includes(id)),
  ...HEADLINER_IDS.filter((id) => !DRAFT_EVENT_IDS.includes(id)),
]
/** 세 번째 카드가 화면 끝에 걸쳐 옆으로 넘길 수 있다는 게 보이는 폭 */
const RECENT_CARD = 148
const RECENT_COUNT = 8
const TILE_W = 96
const LOGO = 40

export function HomePage() {
  const locale = useLocale()
  const t = L.t(locale)
  const nav = useAppNav()
  const builds = useBuilds() // null = 로딩 중(빈 상태와 구분)
  const recent = (builds ?? []).slice(0, RECENT_COUNT)
  const [deleting, setDeleting] = useState<SavedBuild | null>(null)

  // 연타 방지: 챔피언 선택(?launch=)이 떠 있는 동안은 타일을 무시하고, 닫히면 푼다
  const launching = !!(useSearch({ strict: false }) as { launch?: string }).launch
  const busy = useRef(false)
  useEffect(() => {
    if (!launching) busy.current = false
  }, [launching])
  const start = (id: HeadlinerId) => {
    if (busy.current || launching) return
    busy.current = true
    void nav.launch('aram', id)
  }

  return (
    <main className={s.page}>
      <h1 className={`t-title ${s.title}`}>{t('title')}</h1>
      <StartCard t={t} onStart={start} />
      <section className={s.recent} aria-labelledby="home-recent">
        <div className={s.head}>
          <h2 id="home-recent" className={`t-heading ${s.heading}`}>
            {t('recent')}
          </h2>
          {recent.length > 0 && <MoreLink label={t('seeAll')} onClick={() => void nav.go('/builds')} />}
        </div>
        <ul className={s.carousel}>
          {/* 빈 자리도 카드 모양 — 첫 빌드가 그 자리에 들어선다는 게 보이고, 누르면 바로 시작한다 */}
          {builds && recent.length === 0 && (
            <li>
              <button
                type="button"
                className={s.empty}
                style={{ width: RECENT_CARD, height: RECENT_CARD / BUILD_CARD_ASPECT }}
                aria-label={t('emptyStart')}
                onClick={() => void nav.launch('mode')}
              >
                <Icon kind="mci" name="plus" size={28} />
                <span className={`t-caption ${s.emptyHint}`}>{t('emptyHint')}</span>
              </button>
            </li>
          )}
          {recent.map((b) => (
            <li key={b.id}>
              <BuildCard build={b} width={RECENT_CARD} onOpen={() => void nav.build(b.id)} onDelete={() => setDeleting(b)} />
            </li>
          ))}
        </ul>
      </section>
      <TopTierSection />
      <ConfirmDeleteBuild build={deleting} onClose={() => setDeleting(null)} />
    </main>
  )
}

/** 맨 위 시작 카드 — 타일을 누르면 그 헤드라이너로 챔피언 선택. 앞 타일 넷의 색이 위에서 무대 조명처럼 내리꽂는다. 모드와 무관하게 다크 */
function StartCard({ t, onStart }: { t: ReturnType<typeof L.t>; onStart: (id: HeadlinerId) => void }) {
  const locale = useLocale()
  const names = gameData(locale).headliners.headliners
  // 4겹 radial(34% 70% at x% −14%, C73 → C00), x = 13·38·63·88 (JS Math.round)
  const lights = LINEUP.slice(0, 4)
    .map((id, i, a) => {
      const x = Math.round(((i + 0.5) / a.length) * 100)
      return `radial-gradient(34% 70% at ${x}% -14%, color-mix(in srgb, var(--headliner-${id}) var(--stage-alpha-light), transparent), transparent)`
    })
    .join(', ')
  return (
    <section data-theme="dark" className={s.start} style={{ backgroundImage: lights }} aria-labelledby="home-start">
      <h2 id="home-start" className={`t-body ${s.startTitle}`}>
        {t('startTitle')}
      </h2>
      <ul className={s.tiles}>
        {LINEUP.map((id) => {
          const name = names[id]?.name ?? id
          const art = HEADLINER_LOGOS[id]
          const aspect = art.aspect ?? 1
          // 투명 여백을 뺀 그림이 40이 되게 상자를 키우고, 가로로 긴 로고(K/DA)는 타일 폭에 맞춰 줄인다
          const w = Math.min(logoBoxHeight(id, LOGO) * aspect, TILE_W - 12)
          return (
            <li key={id}>
              <button
                type="button"
                className={s.tile}
                style={{ '--c': `var(--headliner-${id})` } as CSSProperties}
                aria-label={t('pick').replace('{name}', name)}
                onClick={() => onStart(id)}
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
    </section>
  )
}
