// 드래프트 첫머리 헤드라이너 등장 연출 (RN aram/components/headliner-reveal.tsx, 앱 Features/Aram/Reveal, spec design-system §3.4).
// 공연 타이틀 카드처럼 화면 전체를 어두운 무대로 덮고 왼쪽에 로고, 오른쪽에 이름을 세운다. 무대는 라이트 모드에서도 어둡다.
// - 2600ms 뒤 또는 클릭·Enter·Space·Esc로 300ms 페이드 → onDone. 끝나는 시점은 타이머로 잰다(앱과 같다).
// - 사라지는 동안에도 클릭을 받아 연타가 뒤에 뜬 카드를 고르지 못한다.
// - 타이밍은 prefers-reduced-motion과 무관하게 같다. 줄임 모드에선 움직임(크기·이동)만 빼고 페이드는 남긴다(CSS).
// - 폰 세로(좁은 폭)는 앱에 없는 배치라 로고 위·문구 아래로 쌓는다.
import { useEffect, useLayoutEffect, useRef, useState, type CSSProperties } from 'react'
import { useLocale } from '../../../app/nav.tsx'
import { gameData } from '../../../core/data/load.ts'
import { isHeadlinerId } from '../../../core/headliners/rules.ts'
import { L10n } from '../../../core/settings/l10n.ts'
import { HeadlinerLogo } from '../../../ui/headliner/HeadlinerLogo.tsx'
import s from './reveal.module.css'

const L = L10n({ ko: { title: '이번 무대의 헤드라이너' }, en: { title: 'NOW ON STAGE' } })

export const REVEAL_HOLD_MS = 2600
export const REVEAL_FADE_MS = 300
const LOGO_H = 180

export function HeadlinerReveal(props: { headliner: string; onDone: () => void }) {
  const { headliner: id, onDone } = props
  const locale = useLocale()
  const [closing, setClosing] = useState(false)
  const doneRef = useRef(onDone)
  doneRef.current = onDone
  const nameRef = useRef<HTMLSpanElement>(null)
  const [fit, setFit] = useState(1)
  const known = isHeadlinerId(id)

  // 닫기 전엔 자동 닫기 타이머, 닫는 중엔 onDone 타이머. 언마운트되면 둘 다 취소된다.
  useEffect(() => {
    if (!known) {
      doneRef.current()
      return
    }
    const t = setTimeout(() => (closing ? doneRef.current() : setClosing(true)), closing ? REVEAL_FADE_MS : REVEAL_HOLD_MS)
    return () => clearTimeout(t)
  }, [closing, known])

  // 이름은 한 줄, 넘치면 글자를 줄인다(RN adjustsFontSizeToFit)
  useLayoutEffect(() => {
    const el = nameRef.current
    if (el && el.scrollWidth > el.clientWidth) setFit(el.clientWidth / el.scrollWidth)
  }, [id, locale])

  if (!known) return null
  const entry = gameData(locale).headliners.headliners[id]
  const close = () => setClosing(true)

  return (
    <button
      type="button"
      data-theme="dark"
      className={closing ? `${s.stage} ${s.closing}` : s.stage}
      style={{ '--c': `var(--headliner-${id})`, '--fit': fit } as CSSProperties}
      aria-label={`${entry?.name ?? ''}. ${entry?.description ?? ''}`}
      autoFocus
      onClick={close}
      onKeyDown={(e) => e.key === 'Escape' && close()}
    >
      <span className={s.wash} aria-hidden />
      <span className={s.row} aria-hidden>
        {/* HEARTSTEEL은 면이 꽉 찬 글자라 같은 크기면 다른 로고보다 무거워 보여 0.78배 */}
        <span className={s.logo}>
          <span className={s.aura} />
          <HeadlinerLogo
            id={id}
            size={LOGO_H}
            plain
            style={{ width: '100%', height: '100%', ...(id === 'heartsteel' ? { transform: 'scale(0.78)' } : {}) }}
          />
        </span>
        <span className={s.divider} />
        <span className={s.copy}>
          <span className={s.eyebrow}>{L.t(locale)('title')}</span>
          <span ref={nameRef} className={s.name}>
            {entry?.name}
          </span>
          <span className={s.description}>{entry?.description}</span>
        </span>
      </span>
    </button>
  )
}
