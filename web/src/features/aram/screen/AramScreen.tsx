// 칼바람 드래프트 화면 (spec aram.md §1·§3, RN aram-screen.tsx, iOS Features/Aram/Screen/AramScreen).
// 엔진(AramDraft)·연출 상태는 이 컴포넌트(페이지 루트)에 있다 — 폰을 돌려 배치가 바뀌어도 판은 그대로다.
// 배치: 데스크톱·폰 가로 = 앱 가로(카드 n장 한 줄), 폰 세로 = 시안 m-Aram(카드를 가로 줄로 쌓는다).
// 등장 연출이 먼저 화면을 덮고, 끝난 뒤 카드를 마운트한다(그때 flip 등장). 1·2·3(·4) 키로 고르고 Esc로 나간다.
import { type CSSProperties, type RefObject, useEffect, useLayoutEffect, useRef, useState } from 'react'
import { useAppNav, useLocale } from '../../../app/nav.tsx'
import { type AramPickResult, AramDraft } from '../../../core/aram/draft.ts'
import { augmentImageUrls, spellImageUrl } from '../../../core/data/cdn.ts'
import { gameData } from '../../../core/data/load.ts'
import { ARAM_ROUNDS, type HeadlinerId, seededRandom, skillChoices } from '../../../core/headliners/rules.ts'
import { L10n } from '../../../core/settings/l10n.ts'
import { CARD_GAP, CARD_HEIGHT_RATIO, cardWidthFor } from '../../../ui/cards/RarityCardFrame.tsx'
import { logoBoxHeight } from '../../../ui/headliner/assets.ts'
import { HeadlinerLogo } from '../../../ui/headliner/HeadlinerLogo.tsx'
import { cx, GlassButton, GlassSurface } from '../../../ui/surface/Glass.tsx'
import { AramCard } from '../cards/AramCard.tsx'
import { cardBadgeFor } from '../cards/CardMarks.tsx'
import { SkillCard } from '../cards/SkillCard.tsx'
import { PickDrawer, PickDrawerContent } from '../drawer/PickDrawer.tsx'
import { HeadlinerReveal } from '../reveal/HeadlinerReveal.tsx'
import type { AramSearch } from '../search.ts'
import s from './aram-screen.module.css'
import { PortraitAugmentRow, PortraitSkillRow } from './PortraitRows.tsx'
import { type CardEntryMode, type CardExitMode, useCardPickAnim } from './useCardPickAnim.ts'

const L = L10n({
  ko: { title: '칼바람 드래프트', round: '라운드', skillRound: '스킬 강화', exit: '나가기', picks: '픽 현황', keys: '{keys} 키로 선택 · Esc 나가기' },
  en: { title: 'ARAM draft', round: 'Round', skillRound: 'Empower', exit: 'Exit', picks: 'Picks', keys: 'Press {keys} to pick · Esc to exit' },
})

/** 헤더 로고 잉크 긴 변 — 정사각 로고는 40이면 라운드 pill과 키가 같아 무겁다 */
const HEADER_LOGO_INK = 32
/** 헤더 밑에서 카드까지(화면 높이 대비) — K/DA 마크가 헤더에서 떨어지고 HEARTSTEEL 줄이 낮은 화면에서 넘치지 않는 값 */
const CARD_TOP_RATIO = 0.07
/** 이 폭 미만의 세로 화면이 폰 세로 배치 */
const PORTRAIT_MAX_WIDTH = 768
/** 이 크기 이상이면 데스크톱 배치 — 픽 현황을 서랍 대신 오른쪽 패널로 늘 띄우고, 카드는 세로 가운데 */
const WIDE_MIN = { w: 1100, h: 600 }
/** 오른쪽 패널 폭(CSS .aside와 같은 값) */
const ASIDE_WIDTH = 340
/** 데스크톱 카드 폭 상한 — 더 키우면 한 번에 훑어보기 어렵고 화면이 카드로만 찬다 */
const CARD_MAX_WIDTH = 272
/** 데스크톱 카드 사이(CSS .wideRow gap과 같은 값) — 넓은 화면에선 장마다 떨어져 보이게 앱(24)보다 넓게(48도 붙어 보였다) */
const WIDE_CARD_GAP = 64

/** 주소의 챔피언(id 또는 소문자 slug) → 데이터의 id. 모르면 undefined */
export function resolveChampionId(ids: Iterable<string>, raw: string | undefined): string | undefined {
  if (!raw) return undefined
  const lower = raw.toLowerCase()
  for (const id of ids) if (id.toLowerCase() === lower) return id
  return undefined
}

/** 키 → 고를 슬롯(0부터). 숫자 키가 아니거나 슬롯 밖이면 null */
export function slotForKey(key: string, count: number): number | null {
  const n = Number(key)
  return /^[1-9]$/.test(key) && n <= count ? n - 1 : null
}

/** 연출 클래스 — 퇴장 중이면 퇴장, 아니면 등장 */
function motionClass(exit: CardExitMode, entry: CardEntryMode): string {
  return (exit === 'none' ? (entry === 'flip' ? s.flipIn : s.fadeIn) : s[exit]) ?? ''
}

export function AramScreen({ search }: { search: AramSearch }) {
  const data = gameData(useLocale())
  const nav = useAppNav()
  const championId = resolveChampionId(data.championsById.keys(), search.champion)
  // 챔피언 없이 들어오면(딥링크) 챔피언 선택을 이 위에 연다 — 고르면 같은 주소로 다시 시작한다(replace)
  useEffect(() => {
    if (!championId) nav.launch('aram', search.headliner)
  }, [championId])
  if (!championId) return <div className={s.screen} />
  // 주소가 바뀌면(새 판) 엔진을 새로 만든다
  return <AramDraftView key={`${championId}|${search.headliner}|${search.seed}`} championId={championId} search={search} />
}

function AramDraftView({ championId, search }: { championId: string; search: AramSearch }) {
  const locale = useLocale()
  const t = L.t(locale)
  const data = gameData(locale)
  const nav = useAppNav()

  // 엔진은 ref 하나 — 값은 메서드 호출로만 바뀌고, 다시 그리기는 연출 상태(setState)가 맡는다
  const ref = useRef<AramDraft>(null)
  ref.current ??= new AramDraft(
    data.augmentPool,
    search.headliner as HeadlinerId | undefined,
    search.seed === undefined ? Math.random : seededRandom(search.seed),
  )
  const draft = ref.current
  const id = draft.progress.id
  const anim = useCardPickAnim(draft.cardCount)
  const [introDone, setIntroDone] = useState(false)
  const [drawerOpen, setDrawerOpen] = useState(false)

  const rootRef = useRef<HTMLDivElement>(null)
  const size = useElementSize(rootRef)
  const portrait = size.w < PORTRAIT_MAX_WIDTH && size.h > size.w
  const wide = size.w >= WIDE_MIN.w && size.h >= WIDE_MIN.h

  // 카드 아이콘은 등장 연출 동안 받아 둔다(리롤로 한 장만 바뀌어도). 펜타킬 스킬 아이콘도.
  useEffect(() => {
    for (const card of draft.currentCards) prefetch(augmentImageUrls(card.iconPath)[0])
  }, [draft.currentCards])
  useEffect(() => {
    if (id !== 'pentakill') return
    for (const spell of Object.values(data.championSpells[championId] ?? {})) prefetch(spellImageUrl(spell.image))
  }, [id, championId, data])

  /** 마지막 라운드면 아이템 선택으로 — 카드는 고른 모습 그대로 멈춘다 */
  const leaveIfDone = (r: AramPickResult) => {
    if (!r.done) return false
    nav.items({
      champion: championId,
      picked: r.picked.map((a) => a.id),
      transmuted: r.picked.filter((a) => a.transmuted).map((a) => a.id),
      headliner: r.progress,
    })
    return true
  }

  const skills = draft.needsSkillPick ? skillChoices(draft.progress.skills) : null
  const choose = (i: number) => {
    if (!anim.settled(i)) return
    const skill = skills?.[i]
    anim.pick(i, () => leaveIfDone(skill ? draft.pickSkill(skill) : draft.pick(i)))
  }
  const reroll = (i: number) => anim.reroll(i, () => draft.reroll(i))

  // 키보드: 1·2·3(·4) 선택, Esc 나가기(셸이 확인). 서랍·확인창(<dialog>)이 열려 있으면 그쪽이 받는다.
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (!introDone || e.repeat || e.altKey || e.ctrlKey || e.metaKey || document.querySelector('dialog[open]')) return
      if (e.key === 'Escape') {
        e.preventDefault() // 안 막으면 같은 Esc가 방금 뜬 나가기 확인(<dialog>)을 바로 닫는다(Chrome)
        return void nav.back()
      }
      const i = slotForKey(e.key, skills ? skills.length : draft.cardCount)
      if (i !== null) choose(i)
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  })

  // 열혈 팬의 21레벨 증강은 5라운드로 센다. K/DA 보너스는 4라운드 뒤 덤이라 `4 / 4`를 유지한다.
  const total = id === 'worlds' ? draft.rounds : ARAM_ROUNDS
  const heartsteel = id === 'heartsteel'
  const cardWidth = wide
    ? Math.min(CARD_MAX_WIDTH, cardWidthFor(size.w - ASIDE_WIDTH, size.h, WIDE_CARD_GAP, CARD_HEIGHT_RATIO, draft.cardCount))
    : cardWidthFor(size.w, size.h, CARD_GAP, CARD_HEIGHT_RATIO, draft.cardCount)
  const keys = Array.from({ length: skills ? skills.length : draft.cardCount }, (_, i) => i + 1).join(' · ')
  const motion = (i: number) => ({
    className: motionClass(anim.exit[i]!, anim.entry[i]!),
    style: { '--i': i } as CSSProperties,
  })

  const cards = skills
    ? skills.map((skill, i) => {
        const m = motion(i)
        const props = { skill, championId, disabled: anim.animating, onPick: () => choose(i), ...m }
        return portrait ? (
          <PortraitSkillRow key={`${anim.roundKey}-${skill}`} {...props} />
        ) : (
          <SkillCard key={`${anim.roundKey}-${skill}`} cardWidth={cardWidth} {...props} />
        )
      })
    : draft.currentCards.map((augment, i) => {
        const m = motion(i)
        const sticker = draft.slotStickers[i] ?? null
        const props = {
          augment,
          rerolled: draft.rerolled[i] ?? false,
          hacked: draft.hacked,
          disabled: anim.animating,
          badge: cardBadgeFor(id, draft.round, sticker),
          onPick: () => choose(i),
          onReroll: () => reroll(i),
        }
        return portrait ? (
          <PortraitAugmentRow key={`${anim.roundKey}-${augment.id}`} {...props} sticker={heartsteel ? sticker : undefined} {...m} />
        ) : (
          <AramCard
            key={`${anim.roundKey}-${augment.id}`}
            {...props}
            cardWidth={cardWidth}
            stickerLine={heartsteel ? { sticker } : undefined}
            cardClassName={m.className}
            cardStyle={m.style}
          />
        )
      })

  // 데스크톱은 오른쪽 패널이 화면 높이 전체를 쓰고 헤더는 카드 무대 위에만 — 라운드 표시와 카드 줄이 같은 중심
  const header = (
    <header className={s.header}>
      <GlassButton icon={{ kind: 'sf', name: 'xmark' }} aria-label={t('exit')} onClick={() => nav.back()} />
      <div className={s.center} role="group" aria-label={data.headliners.headliners[id]?.name ?? id}>
        {/* 라운드 표시가 헤더 한가운데 남도록 로고는 pill 왼쪽 바깥에 띄운다 */}
        <HeadlinerLogo id={id} size={logoBoxHeight(id, HEADER_LOGO_INK)} plain className={s.logo} />
        <GlassSurface className={s.pill}>
          <span className={cx('t-label', s.roundLabel)}>{t(skills ? 'skillRound' : 'round')}</span>
          <RoundIndicator round={Math.min(draft.round, total)} total={total} />
        </GlassSurface>
      </div>
      {wide ? (
        <span className={s.headerSpacer} />
      ) : (
        <GlassButton icon={{ kind: 'sf', name: 'list.bullet' }} aria-label={t('picks')} onClick={() => setDrawerOpen(true)} />
      )}
    </header>
  )

  return (
    <div ref={rootRef} className={s.screen}>
      <h1 className="sr-only">{t('title')}</h1>
      {wide ? (
        <div className={s.wideBody}>
          <div className={s.wideMain}>
            {header}
            <main className={s.wideStage}>
              {introDone && (
                <>
                  <div className={s.wideRow}>{cards}</div>
                  <p className={cx('t-caption', s.keyHint)}>{t('keys').replace('{keys}', keys)}</p>
                </>
              )}
            </main>
          </div>
          <aside className={s.aside} aria-label={t('picks')}>
            <PickDrawerContent picked={draft.picked} championId={championId} headliner={draft.progress} />
          </aside>
        </div>
      ) : (
        <>
          {header}
          {introDone &&
            (portrait ? (
              <main className={s.rows}>{cards}</main>
            ) : (
              <main className={s.cardRow} style={{ paddingTop: Math.round(size.h * CARD_TOP_RATIO) }}>
                {cards}
              </main>
            ))}
        </>
      )}

      {!introDone && (
        <HeadlinerReveal
          headliner={id}
          onDone={() => {
            anim.enter()
            setIntroDone(true)
          }}
        />
      )}
      <PickDrawer
        open={drawerOpen}
        onClose={() => setDrawerOpen(false)}
        picked={draft.picked}
        championId={championId}
        headliner={draft.progress}
      />
    </div>
  )
}

/** 라운드 점 + "n / total" (RN round-indicator.tsx) */
function RoundIndicator({ round, total }: { round: number; total: number }) {
  return (
    <span className={s.indicator} aria-label={`${round} / ${total}`}>
      {Array.from({ length: total }, (_, i) => (
        <span key={i} aria-hidden className={cx(s.dot, i < round && s.dotOn)} />
      ))}
      <span aria-hidden className={cx('t-caption', s.count)}>{`${round} / ${total}`}</span>
    </span>
  )
}

/** 요소 크기(드래프트 레이아웃이 화면 전체라 = 창 크기). 첫 그림은 창 크기로 */
function useElementSize(ref: RefObject<HTMLElement | null>) {
  const [size, setSize] = useState(() => ({ w: window.innerWidth, h: window.innerHeight }))
  useLayoutEffect(() => {
    const el = ref.current
    if (!el) return
    const ro = new ResizeObserver(() => {
      const r = el.getBoundingClientRect()
      setSize((p) => (p.w === r.width && p.h === r.height ? p : { w: r.width, h: r.height }))
    })
    ro.observe(el)
    return () => ro.disconnect()
  }, [ref])
  return size
}

function prefetch(url: string | undefined) {
  if (url) new Image().src = url
}
