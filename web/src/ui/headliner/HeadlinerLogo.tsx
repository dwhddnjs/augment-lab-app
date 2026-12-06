// 헤드라이너 로고 (RN headliners/components/headliner-logo.tsx, 앱 UI/Headliner/HeadlinerLogo).
// 로고는 대부분 흰색이라 기본은 라이트 모드에서도 보이도록 어두운 판 위에 그린다(판 안쪽 여백 0.12).
// plain은 판 없이 로고만(헤더) — size는 상자 높이, 폭은 로고 aspect를 따른다.
// 라이트 모드 분기(라이트 전용 그림·흰 로고 칠하기)는 CSS가 data-theme로 한다 → 프리렌더에서도 맞다. 장식이라 스크린 리더에서 빠진다.
import type { CSSProperties } from 'react'
import type { HeadlinerId } from '../../core/headliners/rules.ts'
import { HEADLINER_LOGOS, WHITE_LOGOS } from './assets.ts'
import s from './headliner.module.css'

export type HeadlinerLogoProps = {
  id: HeadlinerId
  size: number
  plain?: boolean
  className?: string
  style?: CSSProperties
}

export function HeadlinerLogo({ id, size, plain = false, className, style }: HeadlinerLogoProps) {
  const art = HEADLINER_LOGOS[id]
  const vars = { '--logo': `url(${art.src})`, ...(plain && art.light ? { '--logo-light': `url(${art.light})` } : {}) }
  const cls = plain ? `${s.plain}${WHITE_LOGOS.includes(id) ? ` ${s.white}` : ''}` : s.plate
  const box = plain ? { width: size * (art.aspect ?? 1), height: size } : { width: size, height: size, padding: size * 0.12 }
  return (
    <span aria-hidden className={className ? `${cls} ${className}` : cls} style={{ ...vars, ...box, ...style } as CSSProperties} />
  )
}
