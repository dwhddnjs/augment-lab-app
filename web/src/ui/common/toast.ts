// 짧은 알림(웹 전용 — alert() 대신). 마운트할 컴포넌트 없이 어디서나 toast('복원했어요').
// popover="manual"이라 맨 위층에 뜬다(열린 확인창·시트 위에도 보인다). 화면 읽기 프로그램엔 role=status로 읽힌다.
import g from '../surface/glass.module.css'
import m from './modal.module.css'

let el: HTMLElement | null = null
let timer: ReturnType<typeof setTimeout> | undefined

/** [message]를 [ms] 동안 보인다. 새 알림은 앞 알림을 바꿔 쓴다 */
export function toast(message: string, ms = 2500) {
  if (!el) {
    el = document.createElement('div')
    el.setAttribute('popover', 'manual')
    el.setAttribute('role', 'status')
    el.className = `${g.glass} ${m.toast}`
    document.body.append(el)
  }
  const t = el
  // popover 미지원(구형) 브라우저는 고정 위치 div로만 보인다 — :popover-open 선택자도 던지므로 쓰지 않는다
  const pop = 'showPopover' in t
  t.textContent = message
  t.removeAttribute('data-leaving')
  // 다시 열어야 그새 열린 모달보다 위층에 놓인다
  if (pop && t.matches(':popover-open')) t.hidePopover()
  if (pop) t.showPopover()
  clearTimeout(timer)
  timer = setTimeout(() => {
    t.setAttribute('data-leaving', '')
    void Promise.allSettled(t.getAnimations().map((a) => a.finished)).then(() => {
      if (pop && t.hasAttribute('data-leaving') && t.matches(':popover-open')) t.hidePopover()
    })
  }, ms)
}
