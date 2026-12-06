// 스텁(W-23이 채운다): ?launch= 오버레이(모드 선택 → 챔피언 선택). __root가 마운트 뒤에 lazy로 띄운다.
import type { LaunchMode } from './search.ts'

export default function LaunchOverlay(props: { mode: LaunchMode; headliner?: string }) {
  return (
    <div role="dialog" aria-label="launch">
      W-23 스텁 · {props.mode}
      {props.headliner ? ` · ${props.headliner}` : ''}
    </div>
  )
}
