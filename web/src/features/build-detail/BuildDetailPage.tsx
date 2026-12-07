// 빌드 상세 (spec home-builds.md §4, design-system §3.8, iOS BuildDetailScreen). 당겨서 확대는 뺀다(웹 적응).
// 모바일: 스플래시 배너 300이 스크롤 276에 걸쳐 0으로 접히고, 접힘 45~80%에서 머리 바탕·챔피언 이름이 페이드 인. 시트가 배너와 24 겹친다.
// 데스크톱(시안 d-BuildDetail): 배너 위에 머리가 겹치고 본문은 2열(헤드라이너·증강 | 아이템·스탯). 배치는 CSS만 다르다.
// 빌드는 한 번만 읽어 둔다 — 삭제 뒤 나가는 동안에도 내용이 남는다.
import { useNavigate, useParams } from '@tanstack/react-router'
import { useEffect, useRef, useState, type CSSProperties } from 'react'
import { useAppNav, useLocale } from '../../app/nav.tsx'
import { resolveIds } from '../../core/data/arrays.ts'
import { championSplashUrl, championSquareUrl, itemImageUrl } from '../../core/data/cdn.ts'
import { gameData } from '../../core/data/load.ts'
import type { Locale } from '../../core/data/locale.ts'
import { augmentDisplayName, championTagLabel, type Augment, type Champion, type Item } from '../../core/data/models.ts'
import { formatItemStats } from '../../core/items/stats.ts'
import { cleanItemDescription } from '../../core/items/text.ts'
import { L10n } from '../../core/settings/l10n.ts'
import type { SavedBuild } from '../../core/storage/builds.ts'
import { cleanAugmentDescription } from '../../core/text/augment-text.ts'
import { Icon } from '../../design/Icon.tsx'
import { removeBuild, useBuilds } from '../../infra/storage/build-store.ts'
import { AugmentTile } from '../../ui/cards/AugmentTile.tsx'
import { ConfirmDialog } from '../../ui/common/Modal.tsx'
import { toast } from '../../ui/common/toast.ts'
import { DetailCardRow } from '../../ui/headliner/DetailCardRow.tsx'
import { HeadlinerSummary } from '../../ui/headliner/HeadlinerSummary.tsx'
import { GameImage } from '../../ui/image/GameImage.tsx'
import { ItemStatPanel } from '../../ui/items/ItemStatPanel.tsx'
import { cx, GlassButton } from '../../ui/surface/Glass.tsx'
import s from './build-detail.module.css'

const L = L10n({
  ko: {
    title: '빌드', back: '뒤로', augments: '증강', items: '아이템', stats: '합산 스탯', delete: '빌드 삭제',
    deleteConfirm: '빌드를 삭제할까요?', deleteOk: '삭제', cancel: '취소', notFound: '빌드를 찾을 수 없어요', deleteFailed: '빌드를 삭제하지 못했어요',
  },
  en: {
    title: 'Build', back: 'Back', augments: 'Augments', items: 'Items', stats: 'Total Stats', delete: 'Delete Build',
    deleteConfirm: 'Delete this build?', deleteOk: 'Delete', cancel: 'Cancel', notFound: 'Build not found', deleteFailed: "Couldn't delete the build",
  },
})

/** spec §3.8 — 배너 300, 시트 겹침 24 → 276에서 0. 머리 바탕·이름은 [276×0.45, 276×0.8] → [0, 1] */
export const BANNER = 300
export const COLLAPSE = BANNER - 24
export const bannerHeight = (y: number) => Math.max(0, BANNER * (1 - Math.max(0, y) / COLLAPSE))
export const headerFade = (y: number) => Math.min(1, Math.max(0, (y - COLLAPSE * 0.45) / (COLLAPSE * 0.35)))

/** RN `toLocaleDateString('ko-KR' | 'en-US')` → "2026. 11. 27." / "11/27/2026" */
export const buildDate = (iso: string, locale: Locale) => {
  const d = new Date(iso)
  return Number.isNaN(d.getTime()) ? '' : d.toLocaleDateString(locale === 'ko' ? 'ko-KR' : 'en-US')
}

export function BuildDetailPage(props: { id?: string; saved: boolean }) {
  const locale = useLocale()
  const t = L.t(locale)
  const builds = useBuilds()
  // null = 로딩 중(빈 화면). 처음 읽은 값을 붙잡는다
  const [build, setBuild] = useState<SavedBuild | null | undefined>(undefined)
  useEffect(() => {
    if (builds && build === undefined) setBuild(builds.find((b) => b.id === props.id) ?? null)
  }, [builds])

  const nav = useAppNav()
  const navigate = useNavigate()
  const { locale: param } = useParams({ strict: false })
  // 저장하고 막 들어왔으면 뒤로 = 홈(드래프트로 돌아가지 않는다). 아니면 이전 화면, 없으면 내 빌드
  const back = () => (props.saved ? void navigate({ to: '/{-$locale}/home', params: { locale: param }, replace: true }) : void nav.back('/builds'))

  if (build === undefined) return <main className={s.page} />
  if (build === null)
    return (
      <main className={cx(s.page, s.notFound)}>
        <h1 className="sr-only">{t('title')}</h1>
        <Icon kind="mci" name="cards-outline" size={56} className={s.notFoundIcon} />
        <p className={cx('t-body', s.notFoundText)}>{t('notFound')}</p>
      </main>
    )
  return <Detail build={build} t={t} locale={locale} onBack={back} />
}

function Detail({ build, t, locale, onBack }: { build: SavedBuild; t: ReturnType<typeof L.t>; locale: Locale; onBack: () => void }) {
  const data = gameData(locale)
  const champion = data.championsById.get(build.championId)
  const transmuted = new Set(build.transmutedIds ?? [])
  const augments = resolveIds(build.augmentIds, data.augmentsById).map((a) => (transmuted.has(a.id) ? { ...a, transmuted: true } : a))
  const items = resolveIds(build.itemIds, data.itemsById)
  const [confirming, setConfirming] = useState(false)

  // 스크롤 → CSS 변수(리렌더 없이). 데스크톱 CSS는 이 값을 안 쓴다
  const root = useRef<HTMLElement>(null)
  useEffect(() => {
    const apply = () => {
      const y = window.scrollY
      root.current?.style.setProperty('--bh', `${bannerHeight(y)}px`)
      root.current?.style.setProperty('--fade', `${headerFade(y)}`)
    }
    apply()
    window.addEventListener('scroll', apply, { passive: true })
    return () => window.removeEventListener('scroll', apply)
  }, [])

  const remove = () => {
    setConfirming(false)
    try {
      removeBuild(build.id)
    } catch {
      // 쓰기 실패(용량 초과 등) — 저장소가 목록을 되돌렸다. 머무르고 알린다(홈·내 빌드의 ConfirmDeleteBuild와 같은 문구)
      return toast(t('deleteFailed'))
    }
    onBack()
  }

  return (
    <main ref={root} className={s.page} style={{ '--bh': `${BANNER}px`, '--fade': 0 } as CSSProperties}>
      <div className={s.banner} aria-hidden>
        {champion && <img src={championSplashUrl(champion.id)} alt="" className={s.splash} />}
      </div>
      <div className={s.bar}>
        <span className={s.barBg} aria-hidden />
        <GlassButton icon={{ kind: 'sf', name: 'chevron.left' }} aria-label={t('back')} onClick={onBack} />
        <span className={cx('t-heading', s.barTitle)} aria-hidden>
          {champion?.name}
        </span>
        <GlassButton icon={{ kind: 'sf', name: 'trash' }} destructive aria-label={t('delete')} onClick={() => setConfirming(true)} />
      </div>
      <div className={s.sheet}>
        {champion ? <ChampionHeader champion={champion} date={buildDate(build.createdAt, locale)} locale={locale} /> : <h1 className="sr-only">{t('title')}</h1>}
        <div className={s.cols}>
          <div className={s.col}>
            {build.headliner && <HeadlinerSummary headliner={build.headliner} championId={build.championId} />}
            <AugmentList augments={augments} label={t('augments')} locale={locale} />
          </div>
          <div className={s.col}>
            {items.length > 0 && <ItemList items={items} label={t('items')} locale={locale} />}
            {champion && (
              <section className={s.section}>
                <h2 className={cx('t-label', s.label)}>{t('stats')}</h2>
                <ItemStatPanel baseStats={champion.stats} itemStats={items.map((i) => i.stats)} />
              </section>
            )}
          </div>
        </div>
      </div>
      <ConfirmDialog
        open={confirming}
        title={t('deleteConfirm')}
        confirmLabel={t('deleteOk')}
        onConfirm={remove}
        cancelLabel={t('cancel')}
        onCancel={() => setConfirming(false)}
        destructive
        accent
      />
    </main>
  )
}

/** 아이콘 64(accent 테두리 1.5) · 이름(heading·heavy) · 칭호 · 역할 칩 · 생성일 */
function ChampionHeader({ champion, date, locale }: { champion: Champion; date: string; locale: Locale }) {
  return (
    <header className={s.champion}>
      <GameImage src={championSquareUrl(champion.imageKey)} width={104} height={104} alt="" className={s.championIcon} style={{ width: 'var(--icon)', height: 'var(--icon)' }} />
      <div className={s.championText}>
        <h1 className={cx('t-heading', s.championName)}>{champion.name}</h1>
        <span className={cx('t-caption', s.muted)}>{champion.title}</span>
        <span className={s.tags}>
          {champion.tags.map((tag) => (
            <span key={tag} className={cx('t-caption', s.tag)}>
              {championTagLabel(tag, locale)}
            </span>
          ))}
        </span>
      </div>
      <span className={cx('t-caption', s.muted, s.date)}>{date}</span>
    </header>
  )
}

function AugmentList({ augments, label, locale }: { augments: Augment[]; label: string; locale: Locale }) {
  return (
    <section className={s.section}>
      <h2 className={cx('t-label', s.label)}>
        {label} {augments.length}
      </h2>
      {augments.map((a, i) => (
        <DetailCardRow
          key={`${a.id}-${i}`}
          accentColor={`var(--rarity-${a.rarity})`}
          title={augmentDisplayName(a, locale)}
          description={cleanAugmentDescription(a.description)}
          icon={<AugmentTile iconPath={a.iconPath} rarity={a.rarity} size={56} background="var(--hero-card-base)" />}
        />
      ))}
    </section>
  )
}

/** 아이템은 "훑는" 데이터 — 인셋 그룹 하나에 행을 쌓고 사이는 홈만 판다 */
function ItemList({ items, label, locale }: { items: Item[]; label: string; locale: Locale }) {
  return (
    <section className={s.section}>
      <h2 className={cx('t-label', s.label)}>
        {label} {items.length}
      </h2>
      <ul className={s.items}>
        {items.map((item, i) => {
          const effect = cleanItemDescription(item.description)
          return (
            <li key={`${item.id}-${i}`} className={s.item}>
              <GameImage src={itemImageUrl(item.imageKey)} width={40} height={40} alt="" className={s.itemIcon} />
              <span className={s.itemText}>
                <span className={cx('t-label', s.itemName)}>{item.name}</span>
                <span className={cx('t-caption', s.itemStats)}>{formatItemStats(item.stats, locale)}</span>
                {effect && <span className={cx('t-caption', s.itemEffect)}>{effect}</span>}
              </span>
            </li>
          )
        })}
      </ul>
    </section>
  )
}
