// 소형 공용 UI (spec design-system.md §2.9, Android ui/common/Common.kt·IosList.kt, ChampionSelect·Tierlist 검색창, SelectedPanel 알약).
// 숫자는 앱 3x 캡처 값 그대로(pt = CSS px). 사용자 노출 글자는 없다 — 라벨은 호출측이 번역해 넘긴다.
import { useId, type ButtonHTMLAttributes, type CSSProperties, type InputHTMLAttributes, type ReactElement, type ReactNode } from 'react'
import type { Tier } from '../../core/data/models.ts'
import { Icon } from '../../design/Icon.tsx'
import { cx, type IconRef } from '../surface/Glass.tsx'
import g from '../surface/glass.module.css'
import s from './common.module.css'
import { ChevronGlyph, LINK_CHEVRON, ROW_CHEVRON, SearchGlyph } from './Glyph.tsx'
import { SEGMENT_SPRING } from './spring.ts'

type ButtonProps = Omit<ButtonHTMLAttributes<HTMLButtonElement>, 'children'>

/** "전체 보기 ›" — label 14/600 accent + chevron 12 칸, 사이 2. 눌림 표시 없음, 터치 영역 사방 8 넓힘(hitSlop) */
export function MoreLink({ label, className, type = 'button', ...rest }: ButtonProps & { label: string }) {
  return (
    <button type={type} {...rest} className={cx(s.more, className)}>
      {label}
      <span className={s.moreChevron}>
        <ChevronGlyph spec={LINK_CHEVRON} />
      </span>
    </button>
  )
}

const HANGUL = /[가-힣]/

/** iOS 26 insetGrouped 섹션 — 머리글 17 semibold 회색 + 둥근 카드(26) + 꼬리글 13. 카드 안 행 사이 구분선은 자동 */
export function SettingsSection({ header, footer, children, className }: { header?: string; footer?: string; children: ReactNode; className?: string }) {
  return (
    <section className={cx(s.section, className)}>
      {header && <h2 className={s.sectionHeader}>{header}</h2>}
      <div className={s.card}>{children}</div>
      {footer ? <p className={cx(s.sectionFooter, HANGUL.test(footer) && s.hangul)}>{footer}</p> : <div className={s.noFooter} />}
    </section>
  )
}

export type SettingsRowProps = {
  label: string
  /** 앱 글리프(IconRef, 21 칸) 또는 직접 그린 SVG */
  icon: IconRef | ReactElement
  /** CSS 색(토큰 변수) */
  iconColor: string
  value?: string
  /** 라벨 아래 보조 설명(13/18) */
  description?: string
  /** 위험 동작(초기화)용. 없으면 iOS 라벨색 */
  labelColor?: string
  /** 있으면 행 전체가 버튼 + chevron */
  onClick?: () => void
  /** 있으면 새 탭으로 여는 바깥 링크 + chevron (onClick보다 먼저) */
  href?: string
}

/** 설정 행 — 아이콘 26 칸 · 라벨(+설명) · 값 · chevron. 높이 52.33, 눌림 0.6. onClick·href가 없으면 정적 행 */
export function SettingsRow({ label, icon, iconColor, value, description, labelColor, onClick, href }: SettingsRowProps) {
  const body = (
    <>
      <span className={s.rowIcon} style={{ color: iconColor }}>
        {'kind' in icon ? <Icon {...icon} size={21} /> : icon}
      </span>
      <span className={s.rowText}>
        <span className={cx(description && s.rowLabelDrop)} style={{ color: labelColor }}>
          {label}
        </span>
        {description && <span className={s.rowNote}>{description}</span>}
      </span>
      {value && <span>{value}</span>}
      {(onClick || href) && <ChevronGlyph spec={ROW_CHEVRON} />}
    </>
  )
  if (href)
    return (
      <a className={cx(s.row, s.pressable)} href={href} target="_blank" rel="noopener noreferrer">
        {body}
      </a>
    )
  if (onClick)
    return (
      <button type="button" className={cx(s.row, s.pressable)} onClick={onClick}>
        {body}
      </button>
    )
  return <div className={s.row}>{body}</div>
}

/**
 * 티어 표시 — 등급색 가로 그라데이션(1A→A6→1A) + 등급색 1 테두리(66) + 글자 800 text.primary.
 * heading(20, 자간 2) = 목록 배너, label(14, 자간 1) = 상세 배지. 크기·모서리는 호출측 className/style.
 */
export function TierMark({ tier, size, className, style }: { tier: Tier; size: 'heading' | 'label'; className?: string; style?: CSSProperties }) {
  return (
    <span
      className={cx(s.tier, size === 'heading' ? s.tierHeading : s.tierLabel, className)}
      style={{ '--tm': `var(--tier-${tier.toLowerCase()})`, ...style } as CSSProperties}
    >
      {tier}
    </span>
  )
}

/** iOS 26 세그먼트(Picker .segmented) — 높이 32 캡슐, 선택 칸이 스프링으로 미끄러진다. 라디오라 화살표 키로 고른다 */
export function Segmented<T extends string>({
  options,
  value,
  onChange,
  className,
  'aria-label': ariaLabel,
}: {
  options: readonly { value: T; label: string }[]
  value: T
  onChange: (value: T) => void
  className?: string
  'aria-label': string
}) {
  const name = useId()
  const index = Math.max(0, options.findIndex((o) => o.value === value))
  const vars = { '--n': options.length, '--i': index, '--seg-ms': `${SEGMENT_SPRING.ms}ms`, '--seg-ease': SEGMENT_SPRING.easing }
  return (
    <div role="radiogroup" aria-label={ariaLabel} className={cx(s.seg, className)} style={vars as CSSProperties}>
      <span aria-hidden className={s.segThumb} />
      {options.map((o) => (
        <label key={o.value} className={s.segItem}>
          <input type="radio" name={name} value={o.value} checked={o.value === value} onChange={() => onChange(o.value)} />
          <span>{o.label}</span>
        </label>
      ))}
    </div>
  )
}

export type SearchFieldProps = Omit<InputHTMLAttributes<HTMLInputElement>, 'value' | 'onChange' | 'type' | 'className'> & {
  value: string
  onChange: (value: string) => void
  /** 지우기 버튼 이름(번역은 호출측) */
  clearLabel: string
  /** nav = 내비 바 회색 캡슐 44(티어리스트), glass = 떠 있는 유리 캡슐 48(챔피언 선택) */
  variant?: 'nav' | 'glass'
  className?: string
}

/** iOS 검색창 — 돋보기 + 17 글자, 글자가 있으면 지우기(close-circle 18). Enter는 키보드를 내린다 */
export function SearchField({ value, onChange, clearLabel, variant = 'nav', className, onKeyDown, ...rest }: SearchFieldProps) {
  return (
    <div className={cx(s.search, variant === 'glass' ? cx(g.glass, g.chrome, s.searchGlass) : s.searchNav, className)}>
      <SearchGlyph className={s.searchIcon} />
      <input
        type="search"
        enterKeyHint="search"
        autoComplete="off"
        {...rest}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        onKeyDown={(e) => {
          if (e.key === 'Enter') e.currentTarget.blur()
          onKeyDown?.(e)
        }}
        className={s.searchInput}
      />
      {value && (
        <button type="button" className={s.searchClear} aria-label={clearLabel} onClick={() => onChange('')}>
          <Icon kind="mci" name="close-circle" size={18} />
        </button>
      )}
    </div>
  )
}

/** 유리 알약 버튼(커스텀 패널 동작) — 높이 28, 진한 테두리, 글자 11/600, 눌림 0.55. square = 28 정사각(아이콘만, aria-label 필수) */
export function Pill({ tone, square, className, type = 'button', ...rest }: ButtonHTMLAttributes<HTMLButtonElement> & { tone?: 'accent' | 'danger'; square?: boolean }) {
  return (
    <button
      type={type}
      {...rest}
      className={cx(g.glass, s.pill, square && s.pillSquare, tone === 'accent' && s.accent, tone === 'danger' && s.danger, className)}
    />
  )
}

/** 빈 목록 안내 — tertiary 가운데. caption = 빌드 목록(위 24), body = 티어리스트 검색(위 32) */
export function EmptyState({ children, size = 'caption', className }: { children: ReactNode; size?: 'caption' | 'body'; className?: string }) {
  return <p className={cx(s.empty, size === 'body' ? s.emptyBody : s.emptyCaption, className)}>{children}</p>
}
