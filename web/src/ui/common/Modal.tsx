// 서랍·시트·확인창 — 전부 <dialog>.showModal(). 포커스 가두기·뒤 inert·닫힐 때 포커스 복귀는 브라우저가 한다.
// Esc = onClose(확인창은 취소). 상태는 호출측 `open`이 쥔다 — Esc·바깥 누름은 onClose만 부른다.
// 닫힐 때는 dialog를 바로 close()(모달 해제·클릭 통과)하고, 사라지는 전환이 끝날 때까지만 data-closing으로 그려 둔다.
import { useEffect, useId, useRef, useState, type CSSProperties, type ReactNode, type SyntheticEvent } from 'react'
import { createPortal } from 'react-dom'
import { cx } from '../surface/Glass.tsx'
import m from './modal.module.css'
import { DRAWER_SPRING } from './spring.ts'

/** dialog를 body로 옮긴다 — 조상의 transform·backdrop-filter가 닫히는 전환의 position:fixed를 가두지 않게. 서버 렌더에선 없다 */
function useModal(open: boolean, onClose: () => void) {
  const ref = useRef<HTMLDialogElement>(null)
  const ours = useRef(false)
  const [host, setHost] = useState<HTMLElement | null>(null)
  useEffect(() => setHost(document.body), [])

  useEffect(() => {
    const d = ref.current
    if (!d) return
    if (open) {
      d.removeAttribute('data-closing')
      if (!d.open) {
        d.showModal()
        d.getBoundingClientRect() // 닫힌 모양을 한 번 계산해 둬야 열림 전환이 걸린다
        d.querySelector<HTMLElement>('[data-autofocus]')?.focus()
      }
      d.setAttribute('data-shown', '')
      return
    }
    d.removeAttribute('data-shown')
    if (!d.open) return
    ours.current = true
    d.setAttribute('data-closing', '')
    d.close()
    let live = true
    void Promise.allSettled((d.getAnimations?.({ subtree: true }) ?? []).map((a) => a.finished)).then(() => {
      if (live) d.removeAttribute('data-closing')
    })
    return () => {
      live = false
    }
  }, [open, host])

  const props = {
    ref,
    onCancel: (e: SyntheticEvent) => {
      e.preventDefault()
      onClose()
    },
    // 브라우저가 스스로 닫은 경우(Esc 연타 등)도 상태를 맞춘다
    onClose: () => {
      if (ours.current) ours.current = false
      else onClose()
    },
  }
  return { props, portal: (node: ReactNode) => host && createPortal(node, host) }
}

type ModalProps = {
  open: boolean
  onClose: () => void
  children: ReactNode
  /** 패널 className(크기·안쪽 여백) */
  className?: string
  'aria-label'?: string
  'aria-labelledby'?: string
}

/**
 * 오른쪽 서랍(spec §3.10) — 폭 min(340, 화면 38%)(세로 화면은 85%), 바탕 surface.base, 딤 50%, 스프링 stiffness 1000·damping 500·mass 3.
 * 딤을 누르거나 Esc로 닫힌다. 가장자리 스와이프는 없다(웹 적응).
 */
export function Drawer({ open, onClose, children, className, ...aria }: ModalProps) {
  const { props, portal } = useModal(open, onClose)
  const vars = { '--md-ms': `${DRAWER_SPRING.ms}ms`, '--md-ease': DRAWER_SPRING.easing } as CSSProperties
  return portal(
    <dialog {...props} {...aria} className={cx(m.dialog, m.drawer)} style={vars}>
      <div className={m.scrim} onClick={onClose} />
      <div className={cx(m.panel, m.drawerPanel, className)}>{children}</div>
    </dialog>,
  )
}

/** 시트 — 모바일은 아래에서 올라오는 큰 시트(위 모서리 38, 딤 iOS sheetScrim), 데스크톱(768~)은 가운데 패널. 바깥 누름·Esc로 닫힌다 */
export function Sheet({ open, onClose, children, className, ...aria }: ModalProps) {
  const { props, portal } = useModal(open, onClose)
  return portal(
    <dialog {...props} {...aria} className={cx(m.dialog, m.sheet)}>
      <div className={m.scrim} onClick={onClose} />
      <div className={cx(m.panel, m.sheetPanel, className)}>{children}</div>
    </dialog>,
  )
}

export type ConfirmDialogProps = {
  open: boolean
  title: string
  message?: string
  confirmLabel: string
  onConfirm: () => void
  /** 없으면 확인 버튼 하나 */
  cancelLabel?: string
  onCancel?: () => void
  /** 확인 글자를 시스템 빨강으로 */
  destructive?: boolean
  /** 버튼 글자를 accent로 — 탭 화면 안(iOS 셸 .tint). 드래프트 화면은 기본 라벨색 */
  accent?: boolean
}

/**
 * iOS 26 알림 — 가운데 유리 패널(폭 320, 모서리 34) + 캡슐 버튼 48(취소 왼쪽·확인 오른쪽). alert/confirm 대신.
 * 바깥을 눌러도 닫히지 않는다(iOS와 같다). Esc = 취소(취소가 없으면 확인). 처음 포커스는 취소(없으면 확인).
 */
export function ConfirmDialog({ open, title, message, confirmLabel, onConfirm, cancelLabel, onCancel, destructive, accent }: ConfirmDialogProps) {
  const dismiss = cancelLabel ? (onCancel ?? (() => {})) : onConfirm
  const { props, portal } = useModal(open, dismiss)
  const id = useId()
  return portal(
    <dialog
      {...props}
      role="alertdialog"
      aria-labelledby={`${id}t`}
      aria-describedby={message ? `${id}m` : undefined}
      className={cx(m.dialog, m.alert, accent && m.alertAccent)}
    >
      <div className={m.scrim} />
      <div className={cx(m.alertPanel, message && m.alertLead)}>
        <h2 id={`${id}t`} className={m.alertTitle}>
          {title}
        </h2>
        {message && (
          <p id={`${id}m`} className={m.alertMessage}>
            {message}
          </p>
        )}
        <div className={m.alertButtons}>
          {cancelLabel && (
            <button type="button" data-autofocus className={m.alertButton} onClick={dismiss}>
              {cancelLabel}
            </button>
          )}
          <button
            type="button"
            data-autofocus={cancelLabel ? undefined : ''}
            className={cx(m.alertButton, destructive && m.alertDestructive)}
            onClick={onConfirm}
          >
            {confirmLabel}
          </button>
        </div>
      </div>
    </dialog>,
  )
}
