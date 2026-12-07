// 저장된 빌드 카드 한 장 (spec home-builds.md §2, RN builds/components/build-card.tsx, 앱 UI/Builds/BuildCard) — 홈 캐러셀·내 빌드 그리드.
// 챔피언 centered splash가 카드를 채우고, 헤드라이너 색(커스텀은 accent)은 테두리·글로우에만 묻힌다.
// 왼쪽 위 배지는 헤드라이너 로고 / 커스텀 아이콘. 둘 다 없는 빌드(헤드라이너 도입 전 칼바람)는 배지·색 없이.
//
// 삭제(웹 적응): 터치 500ms 누름 · 우클릭/메뉴 키(contextmenu) · 호버·포커스 때 보이는 삭제 버튼 → 모두 onDelete.
// 확인창은 목록 화면에 하나만 둔다:
//   const [deleting, setDeleting] = useState<SavedBuild | null>(null)
//   <BuildCard build={b} width={w} onOpen={() => nav.build(b.id)} onDelete={() => setDeleting(b)} />
//   <ConfirmDeleteBuild build={deleting} onClose={() => setDeleting(null)} />
import { useRef, type CSSProperties, type MouseEvent, type PointerEvent } from 'react'
import { useLocale } from '../../app/nav.tsx'
import { resolveIds } from '../../core/data/arrays.ts'
import { championCenteredUrl } from '../../core/data/cdn.ts'
import { gameData } from '../../core/data/load.ts'
import { isHeadlinerId, type HeadlinerId } from '../../core/headliners/rules.ts'
import { L10n } from '../../core/settings/l10n.ts'
import type { SavedBuild } from '../../core/storage/builds.ts'
import { Icon } from '../../design/Icon.tsx'
import { removeBuild } from '../../infra/storage/build-store.ts'
import { AugmentTile } from '../cards/AugmentTile.tsx'
import { ConfirmDialog } from '../common/Modal.tsx'
import { toast } from '../common/toast.ts'
import { HEADLINER_LOGOS, logoBoxHeight, logoInkLeft } from '../headliner/assets.ts'
import { GameImage } from '../image/GameImage.tsx'
import s from './builds.module.css'
import { dayLabel } from './date.ts'

const L = L10n({
  ko: {
    unknownChampion: '알 수 없는 챔피언',
    custom: '커스텀 빌드',
    delete: '빌드 삭제',
    deleteConfirm: '빌드를 삭제할까요?',
    deleteOk: '삭제',
    cancel: '취소',
    deleteFailed: '빌드를 삭제하지 못했어요',
  },
  en: {
    unknownChampion: 'Unknown champion',
    custom: 'Custom build',
    delete: 'Delete build',
    deleteConfirm: 'Delete this build?',
    deleteOk: 'Delete',
    cancel: 'Cancel',
    deleteFailed: "Couldn't delete the build",
  },
})

/** 카드 가로:세로 — centered splash(1280×720)를 높이로 채우면 가운데 얼굴~상체가 남는 비율 */
export const BUILD_CARD_ASPECT = 0.7
/** 터치 길게 누르기(RN Pressable delayLongPress 기본값) */
export const LONG_PRESS_MS = 500
/** 누른 채 이만큼 움직이면 스크롤로 보고 길게 누르기를 취소한다 */
const LONG_PRESS_SLOP = 10

// 아래 수치는 토큰 값(--space-double 12 · --space-one 4 · --space-two 8)으로 칸 수를 계산하는 데만 쓴다
const PAD = 12
const AUG_SIZE = 26
const AUG_GAP = 4
/** 배지 그림의 긴 변(투명 여백 제외, logoBoxHeight). K/DA 워드마크는 높이가 이 절반 */
const BADGE_INK = 24
/** 배지 상자 왼쪽 끝 — 윗줄이 --space-two 들어가 있으니 PAD − 8 이면 아래 챔피언 이름과 같은 세로선 */
const BADGE_LEFT = PAD - 8
/** MCI 글리프는 24 격자 안에 사방 2씩 여백을 둔다 */
const MDI_INSET = 2 / 24

/** 카드 조명색 — 커스텀은 accent(카드가 다크 고정이라 다크 값), 헤드라이너는 그 색, 둘 다 없으면 null */
export function stageColor(build: SavedBuild): string | null {
  if (build.custom) return 'var(--accent)'
  const id = build.headliner?.id
  return id && isHeadlinerId(id) ? `var(--headliner-${id})` : null
}

/** 한 줄에 들어가는 증강 칸 수. 넘치면 마지막 칸을 +n으로 바꾼다 */
export function augmentFit(width: number): number {
  return Math.floor((width - PAD * 2 + AUG_GAP) / (AUG_SIZE + AUG_GAP))
}

export type BuildCardProps = {
  build: SavedBuild
  /** 카드 폭(px). 높이는 폭 ÷ 0.7 */
  width: number
  onOpen: () => void
  onDelete: () => void
}

export function BuildCard({ build, width, onOpen, onDelete }: BuildCardProps) {
  const locale = useLocale()
  const t = L.t(locale)
  const data = gameData(locale)
  const champion = data.championsById.get(build.championId)
  const augments = resolveIds(build.augmentIds, data.augmentsById)
  const tone = stageColor(build)
  const height = width / BUILD_CARD_ASPECT
  const press = useLongPress(onDelete)

  const fit = augmentFit(width)
  const overflow = augments.length > fit
  const shown = overflow ? augments.slice(0, Math.max(0, fit - 1)) : augments
  const name = champion?.name ?? t('unknownChampion')

  return (
    <div data-theme="dark" className={s.wrap} style={{ width, height }}>
      <button
        type="button"
        aria-label={name}
        className={tone ? `${s.card} ${s.toned}` : s.card}
        style={tone ? ({ '--tone': tone } as CSSProperties) : undefined}
        onClick={onOpen}
        {...press}
      >
        {champion && (
          <GameImage
            src={championCenteredUrl(champion.id)}
            width={width}
            height={height}
            style={{ position: 'absolute', inset: 0, background: 'none' }}
          />
        )}
        <span className={`${s.fill} ${s.scrim}`} />
        {tone && <span className={`${s.fill} ${s.corner}`} />}
        <span className={`${s.fill} ${s.edge}`} />

        <span className={s.top}>
          <StageBadge build={build} label={t('custom')} />
          <span className={s.pill}>{dayLabel(build.createdAt, locale)}</span>
        </span>

        <span className={s.bottom}>
          <span className={s.names}>
            {champion && <span className={`t-caption ${s.title}`}>{champion.title}</span>}
            <span className={`t-heading ${s.name}`}>{name}</span>
          </span>
          {augments.length > 0 && (
            <span className={s.augs}>
              {shown.map((aug, i) => (
                <AugmentTile key={`${aug.id}-${i}`} iconPath={aug.iconPath} rarity={aug.rarity} size={AUG_SIZE} />
              ))}
              {overflow && <span className={`t-caption ${s.more}`}>{`+${augments.length - shown.length}`}</span>}
            </span>
          )}
        </span>
      </button>
      <button type="button" aria-label={t('delete')} className={s.delete} onClick={onDelete}>
        <Icon kind="sf" name="trash" size={16} />
      </button>
    </div>
  )
}

/** 왼쪽 위 배지 — 헤드라이너 로고 또는 커스텀 아이콘. 없으면 빈 자리만 남겨 날짜가 오른쪽에 붙어 있게 한다 */
function StageBadge({ build, label }: { build: SavedBuild; label: string }) {
  if (build.custom) {
    return (
      <span className={s.badge} role="img" aria-label={label} style={{ marginLeft: BADGE_LEFT - BADGE_INK * MDI_INSET }}>
        <Icon kind="mci" name="tune-variant" size={BADGE_INK} color="var(--accent)" />
      </span>
    )
  }
  const id = build.headliner?.id
  if (!id || !isHeadlinerId(id)) return <span />
  return <HeadlinerBadge id={id} />
}

/** 판 위가 늘 어두워서 라이트용 그림·흰 로고 칠하기 없이 원본(small이 있으면 small)을 그린다 */
function HeadlinerBadge({ id }: { id: HeadlinerId }) {
  const art = HEADLINER_LOGOS[id]
  const h = logoBoxHeight(id, BADGE_INK)
  const style = {
    '--logo': `url(${art.small ?? art.src})`,
    width: h * (art.aspect ?? 1),
    height: h,
    marginLeft: BADGE_LEFT - logoInkLeft(id, h),
  } as CSSProperties
  return <span aria-hidden className={`${s.badge} ${s.logo}`} style={style} />
}

/**
 * 터치·펜 500ms 누름과 contextmenu(데스크톱 우클릭·메뉴 키·Android 길게 누르기)를 하나로.
 * 길게 누르기가 터진 뒤 따라오는 포인터 클릭은 삼킨다(키보드 클릭 detail 0은 그대로 연다).
 */
function useLongPress(onLong: () => void) {
  const state = useRef<LongPressState>({ fired: false, x: 0, y: 0 }).current
  return longPressHandlers(state, onLong)
}

type LongPressState = { timer?: ReturnType<typeof setTimeout>; fired: boolean; x: number; y: number }
type PointerLike = Pick<PointerEvent, 'pointerType' | 'clientX' | 'clientY'>
type ClickLike = Pick<MouseEvent, 'detail' | 'preventDefault' | 'stopPropagation'>

/** 상태를 밖에서 받는 순수 핸들러 묶음(테스트용으로 분리) */
export function longPressHandlers(st: LongPressState, onLong: () => void) {
  const cancel = () => clearTimeout(st.timer)
  const fire = () => {
    cancel()
    if (st.fired) return
    st.fired = true
    onLong()
  }
  return {
    onPointerDown: (e: PointerLike) => {
      st.fired = false
      cancel()
      if (e.pointerType === 'mouse') return
      st.x = e.clientX
      st.y = e.clientY
      st.timer = setTimeout(fire, LONG_PRESS_MS)
    },
    onPointerMove: (e: PointerLike) => {
      if (Math.hypot(e.clientX - st.x, e.clientY - st.y) > LONG_PRESS_SLOP) cancel()
    },
    onPointerUp: cancel,
    onPointerCancel: cancel,
    onPointerLeave: cancel,
    onContextMenu: (e: Pick<MouseEvent, 'preventDefault'>) => {
      e.preventDefault()
      fire()
    },
    onClickCapture: (e: ClickLike) => {
      if (st.fired && e.detail !== 0) {
        e.preventDefault()
        e.stopPropagation()
      }
      st.fired = false
    },
  }
}

export type ConfirmDeleteBuildProps = {
  /** 지울 빌드. null이면 닫힘 */
  build: SavedBuild | null
  onClose: () => void
}

/** 빌드 삭제 확인창 — 홈 캐러셀과 내 빌드 그리드가 함께 쓴다. 저장소가 바로 알려 목록도 바로 바뀐다 */
export function ConfirmDeleteBuild({ build, onClose }: ConfirmDeleteBuildProps) {
  const t = L.t(useLocale())
  const confirm = () => {
    if (build) {
      try {
        removeBuild(build.id)
      } catch {
        toast(t('deleteFailed'))
      }
    }
    onClose()
  }
  return (
    <ConfirmDialog
      open={build !== null}
      title={t('deleteConfirm')}
      confirmLabel={t('deleteOk')}
      onConfirm={confirm}
      cancelLabel={t('cancel')}
      onCancel={onClose}
      destructive
      accent
    />
  )
}
