// 빌드 상세의 공용 카드 행 (RN components/ui/detail-card-row.tsx, spec design-system §2.9, 앱 UI/Headliner/DetailCardRow).
// 왼쪽 강조 테두리 + 아이콘 슬롯 + 이름(+메타) + 설명. 증강·아이템·헤드라이너가 같은 레이아웃을 쓴다. 도메인 무관.
import type { CSSProperties, ReactNode } from 'react'
import s from './headliner.module.css'

export type DetailCardRowProps = {
  /** 왼쪽 강조 테두리 색(CSS 값 — 예: 'var(--rarity-gold)') */
  accentColor: string
  title: ReactNode
  description?: ReactNode
  /** 좁은 가로 패널(픽 현황 서랍·아이템 화면) — 안쪽 여백과 간격을 줄인다 */
  compact?: boolean
  icon: ReactNode
  /** 제목 오른쪽(예: 강화 레벨 별) */
  meta?: ReactNode
  className?: string
  style?: CSSProperties
}

export function DetailCardRow({ accentColor, title, description, compact, icon, meta, className, style }: DetailCardRowProps) {
  const cls = [s.row, compact && s.compact, className].filter(Boolean).join(' ')
  return (
    <div className={cls} style={{ '--row-accent': accentColor, ...style } as CSSProperties}>
      {icon}
      <div className={s.rowBody}>
        <div className={s.rowTitleLine}>
          <span className={`t-label ${s.rowTitle}`}>{title}</span>
          {meta}
        </div>
        {description ? <p className={`t-caption ${s.rowDesc}`}>{description}</p> : null}
      </div>
    </div>
  )
}
