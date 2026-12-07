// ?launch= 오버레이 (spec launch.md §1·§2, design-system §3.3). __root가 마운트 뒤에 lazy로 띄운다.
// mode   = 모드 선택: 모바일은 + 위 원 버튼 2개, 데스크톱은 "드래프트 시작" 아래 팝오버(시안 d-Launch). 고르면 오버레이를 교체(replace)
// aram·custom = 챔피언 선택 시트 → ✓ = 드래프트로 replace(오버레이는 라우트가 바뀌며 전환 없이 사라진다 = RN close=cut)
import { useNavigate, useRouter } from '@tanstack/react-router'
import { useEffect, useRef, useState } from 'react'
import { useAppNav, useLocale } from '../../app/nav.tsx'
import { gameData } from '../../core/data/load.ts'
import { isHeadlinerId } from '../../core/headliners/rules.ts'
import { L10n } from '../../core/settings/l10n.ts'
import { Icon } from '../../design/Icon.tsx'
import { ChampionGrid } from '../../ui/champions/ChampionGrid.tsx'
import { Sheet } from '../../ui/common/Modal.tsx'
import { HeadlinerLogo } from '../../ui/headliner/HeadlinerLogo.tsx'
import { cx, GlassButton } from '../../ui/surface/Glass.tsx'
import type { LaunchMode } from './search.ts'
import s from './launch.module.css'

const L = L10n({
  ko: {
    modeTitle: '드래프트 모드', aram: '칼바람', custom: '커스텀', aramDesc: '헤드라이너 규칙대로 증강 4번', customDesc: '증강 6개 · 아이템 6칸을 직접',
    selectTitle: '챔피언 선택', close: '닫기', start: '시작',
  },
  en: {
    modeTitle: 'Draft mode', aram: 'ARAM', custom: 'Custom', aramDesc: '4 augment picks by headliner rules', customDesc: 'Pick 6 augments and 6 items yourself',
    selectTitle: 'Choose a champion', close: 'Close', start: 'Start',
  },
})

/** + 에 가까운 것이 칼바람 — 위에서부터 커스텀, 칼바람(LAUNCH_MODES를 뒤집은 순서) */
const MODES = [
  { mode: 'custom', icon: 'tune-variant' },
  { mode: 'aram', icon: 'snowflake' },
] as const

export default function LaunchOverlay(props: { mode: LaunchMode; headliner?: string }) {
  const router = useRouter()
  const nav = useAppNav()
  // 뒤로 갈 곳이 있으면 back(오버레이를 연 기록을 지운다), 딥링크로 바로 들어왔으면 파라미터만 걷어낸다
  const close = () => (router.history.canGoBack() ? router.history.back() : void nav.closeLaunch())
  return props.mode === 'mode' ? <ModeSelect onClose={close} /> : <ChampionSelect mode={props.mode} headliner={props.headliner} onClose={close} />
}

function ModeSelect({ onClose }: { onClose: () => void }) {
  const t = L.t(useLocale())
  const navigate = useNavigate()
  const first = useRef<HTMLButtonElement>(null)
  useEffect(() => {
    first.current?.focus({ preventScroll: true })
    const onKey = (e: KeyboardEvent) => {
      if (e.key !== 'Escape') return
      e.preventDefault()
      onClose()
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [])
  const pick = (mode: LaunchMode) => void navigate({ to: '.', search: (prev) => ({ ...prev, launch: mode, headliner: undefined }), replace: true })
  return (
    <div className={s.modeLayer}>
      <div className={s.dim} onClick={onClose} />
      <div role="dialog" aria-modal="true" aria-label={t('modeTitle')} className={s.modes}>
        {MODES.map(({ mode, icon }, i) => (
          <button
            key={mode}
            ref={mode === 'aram' ? first : undefined}
            type="button"
            className={s.mode}
            style={{ animationDelay: `${(MODES.length - 1 - i) * 70}ms` }}
            onClick={() => pick(mode)}
          >
            <span data-theme="dark" className={s.modeIcon}>
              <Icon kind="mci" name={icon} size={24} />
              {/* 모바일 원 안 라벨(앱처럼 아이콘 아래, 다크 민트). 데스크톱은 옆 이름·설명을 쓴다 */}
              <b className={cx('t-caption', s.circleName)}>{t(mode)}</b>
            </span>
            <span className={s.modeText}>
              <b className={cx('t-caption', s.modeName)}>{t(mode)}</b>
              <small className={s.modeDesc}>{t(`${mode}Desc`)}</small>
            </span>
          </button>
        ))}
      </div>
    </div>
  )
}

function ChampionSelect({ mode, headliner, onClose }: { mode: 'aram' | 'custom'; headliner?: string; onClose: () => void }) {
  const locale = useLocale()
  const t = L.t(locale)
  const nav = useAppNav()
  const [selected, setSelected] = useState<string | null>(null)
  const starting = useRef(false)
  const hl = mode === 'aram' && isHeadlinerId(headliner) ? headliner : undefined
  const hlName = hl && gameData(locale).headliners.headliners[hl]?.name

  const start = () => {
    if (!selected || starting.current) return // 연타 가드
    starting.current = true
    void (mode === 'aram' ? nav.startAram({ champion: selected, headliner: hl }) : nav.startCustom(selected))
  }

  return (
    <Sheet open onClose={onClose} aria-labelledby="launch-select-title" className={s.sheet}>
      <header className={s.head}>
        <h2 id="launch-select-title" className={cx('t-heading', s.title)}>
          {t('selectTitle')}
        </h2>
        {hl && (
          <span className={s.hlChip} style={{ ['--c' as string]: `var(--headliner-${hl})` }}>
            <HeadlinerLogo id={hl} size={20} plain />
            {hlName}
          </span>
        )}
        <GlassButton icon={{ kind: 'sf', name: 'xmark' }} aria-label={t('close')} onClick={onClose} />
        <GlassButton
          icon={{ kind: 'sf', name: 'checkmark' }}
          tint
          aria-label={t('start')}
          disabled={!selected}
          className={s.ok}
          onClick={start}
        />
      </header>
      <ChampionGrid selectedId={selected} onSelect={setSelected} className={s.grid} />
    </Sheet>
  )
}
