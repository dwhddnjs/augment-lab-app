// 유리 표면·버튼 (spec design-system.md §2.2~§2.4, Android ui/surface/Glass.kt). 앱의 iOS 26 근사를 backdrop-filter로 낸다.
// 모서리는 호출측이 className/style로 준다(예: borderRadius: 'var(--radius-lg)'). 안은 잘린다(overflow:hidden).
import type { ButtonHTMLAttributes, HTMLAttributes } from 'react'
import { Icon, type MciName, type MiName, type SfName } from '../../design/Icon.tsx'
import s from './glass.module.css'

export const cx = (...names: (string | false | null | undefined)[]) => names.filter(Boolean).join(' ')

export type GlassSurfaceProps = HTMLAttributes<HTMLDivElement> & {
  /** content(기본) = 화면 안 유리. chrome = 탭바·메뉴·툴바 유리(0.75 테두리, 위 밝게) */
  kind?: 'content' | 'chrome'
  /** false = 테두리·그림자 없이 채움만(빌드 상세 헤더처럼 화면 폭 막대) */
  rim?: boolean
}

export function GlassSurface({ kind = 'content', rim = true, className, ...rest }: GlassSurfaceProps) {
  return <div {...rest} className={cx(s.glass, kind === 'chrome' && s.chrome, !rim && s.bare, className)} />
}

export type IconRef = { kind: 'mci'; name: MciName } | { kind: 'mi'; name: MiName } | { kind: 'sf'; name: SfName }

export type GlassButtonProps = Omit<ButtonHTMLAttributes<HTMLButtonElement>, 'children'> & {
  icon?: IconRef
  /** 기호·글자를 accent로(iOS tint:) — 원은 그대로 유리 */
  tint?: boolean
  /** status.danger 기호·글자 */
  destructive?: boolean
} & ({ label: string } | { label?: undefined; 'aria-label': string })

/** 라벨 없으면 원 44(기호 22 = SF 18pt), 있으면 캡슐. 눌림 0.7 */
export function GlassButton({ label, icon, tint, destructive, className, type = 'button', ...rest }: GlassButtonProps) {
  return (
    <button
      type={type}
      {...rest}
      className={cx(s.glass, s.button, !label && s.circle, tint ? s.tint : destructive && s.destructive, className)}
    >
      {icon && <Icon {...icon} size={22} />}
      {label}
    </button>
  )
}
