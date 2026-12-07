// 왼쪽 그리드 → 선택 패널로 끌어 담기 (앱 Features/Custom/Pick/PickDrag, RN custom-screen.tsx 드래그 상태 + drag-cell.tsx).
// spec/design-system.md §3.9. 웹은 클릭 담기와 드래그를 항상 둘 다 받는다(빠른 모드 없음).
//
// 화면(W-29d)이 하나 만들어 그리드와 패널에 넘긴다:
//   const drag = usePickDrag(draft, panelRef, rerender)
//   <AugmentPickGrid draft drag onChange={rerender} />   …  패널은 drag.dropping을 보고 <DropVeil />을 얹는다
// 드롭 판정은 panelRef 요소의 사각형 안에서 놓았는지다 — 가로(좌 6.5 : 우 4.5)든 세로(패널이 위)든 같은 코드로 된다.
// 앱의 "x > 왼쪽 inset + 본문폭 × 6.5/11"은 가로 배치에서 오른쪽 열 전체를 panelRef로 주면 같다.
//
// 터치: 셀 전체가 끄는 손잡이이면서 그리드를 스크롤하는 면이다. 셀에 touch-action:none을 주면 손가락으로 그리드를
// 스크롤할 곳이 카드 사이 8px뿐이라, 셀은 manipulation으로 두고 드래그가 시작된 뒤의 touchmove만 막는다
// (180ms 전에 10px 넘게 움직이면 스크롤로 넘긴다 = 앱 UILongPressGestureRecognizer와 같은 판정).
import { useEffect, useRef, useState, type DragEvent, type PointerEvent as ReactPointerEvent, type ReactNode, type RefObject } from 'react'
import { createPortal } from 'react-dom'
import { useLocale } from '../../../app/nav.tsx'
import { MAX_AUGMENTS, MAX_ITEMS, type CustomDraft } from '../../../core/custom/draft.ts'
import { itemImageUrl } from '../../../core/data/cdn.ts'
import type { Augment, Item } from '../../../core/data/models.ts'
import { L10n } from '../../../core/settings/l10n.ts'
import { Icon } from '../../../design/Icon.tsx'
import { AugmentTile } from '../../../ui/cards/AugmentTile.tsx'
import { toast } from '../../../ui/common/toast.ts'
import { GameImage } from '../../../ui/image/GameImage.tsx'
import s from './pick.module.css'

// 앱은 가득 차면 햅틱 경고뿐이다. 웹엔 햅틱이 없어 아무 반응이 없으면 고장처럼 보여 알림으로 대신한다
const L = L10n({
  ko: { fullAugment: `증강은 ${MAX_AUGMENTS}개까지 담을 수 있어요`, fullItem: `아이템은 ${MAX_ITEMS}개까지 담을 수 있어요` },
  en: { fullAugment: `You can add up to ${MAX_AUGMENTS} augments`, fullItem: `You can add up to ${MAX_ITEMS} items` },
})

/** 끄는 것 — 고스트 모양과 담을 곳을 고른다 */
export type DragPayload = { kind: 'augment'; augment: Augment } | { kind: 'item'; item: Item }

/** 길게 눌러 드래그 시작 — 짧으면 스크롤이 드래그로 오인되고, 길면 굼뜨다 */
export const LONG_PRESS_MS = 180
/** 손가락을 따라다니는 고스트 한 변 */
export const GHOST_SIZE = 64
/** 시작 전에 이만큼 움직이면 스크롤로 본다(앱 UILongPressGestureRecognizer allowableMovement) */
const SLOP = 10

type Point = { x: number; y: number }

/**
 * 누름 → 180ms → 끌기 판정만 하는 상태 기계(DOM 없음, 테스트용으로 분리).
 * - 터치·펜: 시작 전에 SLOP 넘게 움직이면 포기한다(스크롤에 양보). 마우스는 스크롤과 다투지 않아 그대로 기다린다.
 * - 시작된 누름 뒤에 오는 click은 takeClick()이 삼킨다 — 왼쪽에 놓아 취소한 카드가 클릭으로 담기면 안 된다.
 */
export class PressGesture {
  private timer: ReturnType<typeof setTimeout> | undefined
  private start: Point | null = null
  private last: Point = { x: 0, y: 0 }
  private mouse = false
  private swallow = false
  /** 드래그 중(고스트가 떠 있다) */
  active = false

  constructor(private on: { begin(p: Point): void; move(p: Point): void; end(p: Point | null): void }) {}

  down(p: Point, mouse: boolean) {
    this.reset()
    this.swallow = false
    this.start = this.last = p
    this.mouse = mouse
    this.timer = setTimeout(() => {
      this.timer = undefined
      this.active = this.swallow = true
      this.on.begin(this.last)
    }, LONG_PRESS_MS)
  }

  move(p: Point) {
    this.last = p
    if (this.active) return this.on.move(p)
    if (this.start && !this.mouse && Math.hypot(p.x - this.start.x, p.y - this.start.y) > SLOP) this.reset()
  }

  /** 놓음 */
  up(p: Point) {
    this.finish(p)
  }

  /** 시스템이 포인터를 가져감(pointercancel) — 놓은 위치가 없다 = 앱 −1 */
  cancel() {
    this.finish(null)
  }

  takeClick(): boolean {
    const s = this.swallow
    this.swallow = false
    return s
  }

  private finish(p: Point | null) {
    const was = this.active
    this.reset()
    if (was) this.on.end(p)
  }

  private reset() {
    clearTimeout(this.timer)
    this.timer = undefined
    this.start = null
    this.active = false
  }
}

const inside = (r: DOMRect | null, p: Point) => !!r && p.x >= r.left && p.x <= r.right && p.y >= r.top && p.y <= r.bottom

export type PickDrag = {
  /** 고스트에 그릴 것. null이면 드래그 중이 아니다(그리드 스크롤을 막는 데도 쓴다) */
  dragged: DragPayload | null
  /** 손가락이 패널 위에 있다 → 패널이 <DropVeil />을 얹는다. 넘나들 때만 바뀐다 */
  dropping: boolean
  /** 클릭·드롭 공통 담기. 가득 차면 알림 */
  commit(payload: DragPayload): void
  /** 셀 <button>에 펼칠 핸들러(클릭 담기 + 180ms 누름 드래그) */
  cellProps(payload: DragPayload): {
    onPointerDown(e: ReactPointerEvent): void
    onClick(): void
    onDragStart(e: DragEvent): void
  }
  /** 그리드가 그린다(body 포털 — 그리드 안에 두면 왼쪽 열 경계에서 잘린다) */
  ghost: ReactNode
}

/**
 * @param dropRef 놓으면 담기는 곳(선택 패널 또는 가로 배치의 오른쪽 열 전체)
 * @param onChange 담은 뒤 화면이 다시 그린다(CustomDraft는 값을 바꿔 쥐는 클래스)
 */
export function usePickDrag(draft: CustomDraft, dropRef: RefObject<HTMLElement | null>, onChange: () => void): PickDrag {
  const locale = useLocale()
  const [dragged, setDragged] = useState<DragPayload | null>(null)
  const [over, setOver] = useState(false)
  const ghostRef = useRef<HTMLDivElement>(null)
  // 제스처 콜백은 한 번 만들어 두고 최신 값은 ref로 읽는다
  const latest = useRef({ draft, onChange, locale })
  latest.current = { draft, onChange, locale }
  const st = useRef({ payload: null as DragPayload | null, rect: null as DOMRect | null, over: false, last: { x: 0, y: 0 } })
  const detach = useRef<() => void>(() => {})

  const commit = (payload: DragPayload) => {
    const { draft, onChange, locale } = latest.current
    const r = payload.kind === 'augment' ? draft.add(payload.augment) : draft.addItem(payload.item)
    if (r === 'full') toast(L.t(locale)(payload.kind === 'augment' ? 'fullAugment' : 'fullItem'))
    if (r === 'added') onChange()
  }

  const [gesture] = useState(
    () =>
      new PressGesture({
        begin(p) {
          const s = st.current
          s.rect = dropRef.current?.getBoundingClientRect() ?? null
          s.over = false
          s.last = p
          // 드래그 중 글자 선택 막기(셀 밖으로 끌어도)
          document.body.style.userSelect = document.body.style.webkitUserSelect = 'none'
          setDragged(s.payload)
        },
        move(p) {
          const s = st.current
          s.last = p
          // 위치는 렌더를 거치지 않고 바로 쓴다(spec "UI 스레드에서 바로")
          if (ghostRef.current) ghostRef.current.style.transform = ghostTransform(p)
          const o = inside(s.rect, p)
          if (o !== s.over) setOver((s.over = o))
        },
        end(p) {
          const s = st.current
          const payload = s.payload
          document.body.style.userSelect = document.body.style.webkitUserSelect = ''
          s.over = false
          setOver(false)
          setDragged(null)
          if (p && payload && inside(s.rect, p)) commit(payload)
        },
      }),
  )

  // 드래그가 시작된 뒤엔 터치 스크롤·길게 누름 메뉴를 막는다. 시작 전엔 건드리지 않는다(스크롤이 살아 있어야 한다)
  useEffect(() => {
    const block = (e: Event) => gesture.active && e.cancelable && e.preventDefault()
    window.addEventListener('touchmove', block, { passive: false })
    window.addEventListener('contextmenu', block)
    return () => {
      window.removeEventListener('touchmove', block)
      window.removeEventListener('contextmenu', block)
      detach.current()
      gesture.cancel()
    }
  }, [gesture])

  const onPointerDown = (payload: DragPayload, e: ReactPointerEvent) => {
    if (e.button !== 0 || !e.isPrimary) return
    detach.current()
    st.current.payload = payload
    gesture.down({ x: e.clientX, y: e.clientY }, e.pointerType === 'mouse')
    const id = e.pointerId
    const at = (ev: PointerEvent) => ({ x: ev.clientX, y: ev.clientY })
    const move = (ev: PointerEvent) => ev.pointerId === id && gesture.move(at(ev))
    const up = (ev: PointerEvent) => ev.pointerId === id && (detach.current(), gesture.up(at(ev)))
    const cancel = (ev: PointerEvent) => ev.pointerId === id && (detach.current(), gesture.cancel())
    window.addEventListener('pointermove', move)
    window.addEventListener('pointerup', up)
    window.addEventListener('pointercancel', cancel)
    detach.current = () => {
      window.removeEventListener('pointermove', move)
      window.removeEventListener('pointerup', up)
      window.removeEventListener('pointercancel', cancel)
      detach.current = () => {}
    }
  }

  const ghost =
    dragged &&
    createPortal(
      <div ref={ghostRef} aria-hidden className={s.ghost} style={{ width: GHOST_SIZE, height: GHOST_SIZE, transform: ghostTransform(st.current.last) }}>
        {dragged.kind === 'augment' ? (
          <AugmentTile iconPath={dragged.augment.iconPath} rarity={dragged.augment.rarity} size={GHOST_SIZE} />
        ) : (
          <GameImage src={itemImageUrl(dragged.item.imageKey)} width={GHOST_SIZE} height={GHOST_SIZE} fit="contain" style={{ borderRadius: 'var(--radius-sm)' }} />
        )}
      </div>,
      document.body,
    )

  return {
    dragged,
    dropping: dragged !== null && over,
    commit,
    cellProps: (payload) => ({
      onPointerDown: (e) => onPointerDown(payload, e),
      onClick: () => {
        if (!gesture.takeClick()) commit(payload)
      },
      // 이미지 기본 드래그(마우스)가 포인터를 가져가지 않게
      onDragStart: (e) => e.preventDefault(),
    }),
    ghost,
  }
}

/** 고스트 위치 = 손가락 − 32, 1.05배 */
const ghostTransform = (p: Point) => `translate(${p.x - GHOST_SIZE / 2}px, ${p.y - GHOST_SIZE / 2}px) scale(1.05)`

/** 드래그가 패널 위에 있는 동안 활성 열에 얹는 베일(surface.overlay + 화살표 28 accent). 부모가 position:relative */
export function DropVeil() {
  return (
    <span aria-hidden className={s.veil}>
      <Icon kind="mci" name="arrow-down-circle-outline" size={28} color="var(--accent)" />
    </span>
  )
}
