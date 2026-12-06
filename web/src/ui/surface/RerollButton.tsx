// 카드 아래 원형 리롤 버튼 (spec design-system §2.5·§3.5, Android feature/aram/cards/RerollButton.kt).
// 카드당 1회 — 쓰면(used) 가라앉은 표면 + 흐린 기호로 잠긴다. 픽 연출 중(disabled)엔 안 쓴 버튼도 0.35.
// hacked(커맨드 라인 해킹 리롤)면 원 대신 금색 그림이 버튼이 되고 주기적으로 번쩍인다(동작 줄이기면 생략).
import { useLocale } from '../../app/nav.tsx'
import { L10n } from '../../core/settings/l10n.ts'
import { Icon } from '../../design/Icon.tsx'
import { cx } from './Glass.tsx'
import r from './reroll.module.css'

const L = L10n({ ko: { reroll: '리롤' }, en: { reroll: 'Reroll' } })
const ART = '/img/headliners_command_line_reroll'
const ART_SIZE = 50

export type RerollButtonProps = { used: boolean; hacked: boolean; disabled: boolean; onClick: () => void; className?: string }

export function RerollButton({ used, hacked, disabled, onClick, className }: RerollButtonProps) {
  const label = L.t(useLocale())('reroll')
  const common = { type: 'button', 'aria-label': label, disabled: used || disabled, onClick } as const

  if (hacked && !used) {
    const img = (suffix: string, cls?: string) => (
      <img className={cls} src={`${ART}${suffix}.png`} alt="" width={ART_SIZE} height={ART_SIZE} loading="lazy" draggable={false} />
    )
    return (
      <button {...common} className={cx(r.slot, r.hacked, disabled && r.dimmed, className)}>
        <span className={r.art}>
          {img('', r.dark)}
          {img('_light', r.light)}
          {img('_flash', r.flash)}
        </span>
      </button>
    )
  }

  return (
    <button {...common} className={cx(r.slot, r.circle, used && r.used, disabled && !used && r.dimmed, className)}>
      <Icon kind="mci" name="refresh" size={18} />
    </button>
  )
}
