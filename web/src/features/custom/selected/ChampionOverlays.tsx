// 화면을 나가지 않는 두 오버레이(spec custom.md §2) — 라우트가 아니라 담은 것이 사라지지 않는다.
// 챔피언 변경 = 공용 ChampionGrid(검색·그리드, 역할 칩 없음), 스탯 = 담은 아이템을 반영한 ItemStatPanel. 껍데기는 공용 Sheet(바깥·Esc로 닫힘).
import { useLocale } from '../../../app/nav.tsx'
import { championSquareUrl } from '../../../core/data/cdn.ts'
import { championTagLabel, type Champion, type Item } from '../../../core/data/models.ts'
import { L10n } from '../../../core/settings/l10n.ts'
import { Icon } from '../../../design/Icon.tsx'
import { ChampionGrid } from '../../../ui/champions/ChampionGrid.tsx'
import { Sheet } from '../../../ui/common/Modal.tsx'
import { GameImage } from '../../../ui/image/GameImage.tsx'
import { ItemStatPanel } from '../../../ui/items/ItemStatPanel.tsx'
import { cx } from '../../../ui/surface/Glass.tsx'
import s from './selected.module.css'

const L = L10n({
  ko: { changeTitle: '챔피언 변경', statTitle: '스탯', close: '닫기' },
  en: { changeTitle: 'Change champion', statTitle: 'Stats', close: 'Close' },
})

const STAT_ICON = 38

function Header({ title, onClose }: { title: string; onClose: () => void }) {
  const t = L.t(useLocale())
  return (
    <header className={s.sheetHead}>
      <h2 className="t-heading">{title}</h2>
      <button type="button" className={s.close} aria-label={t('close')} onClick={onClose}>
        <Icon kind="mci" name="close" size={20} />
      </button>
    </header>
  )
}

/** 고르면 onSelect(id) → 화면이 draft.championId만 바꾼다. 지금 챔피언을 다시 누르면(null) 그냥 닫는다 */
export function ChampionChangeOverlay({ open, selectedId, onSelect, onClose }: { open: boolean; selectedId: string; onSelect: (id: string) => void; onClose: () => void }) {
  const t = L.t(useLocale())
  return (
    <Sheet open={open} onClose={onClose} aria-label={t('changeTitle')} className={s.changeSheet}>
      <Header title={t('changeTitle')} onClose={onClose} />
      {open && <ChampionGrid selectedId={selectedId} roles={false} onSelect={(id) => (id ? onSelect(id) : onClose())} className={s.changeGrid} />}
    </Sheet>
  )
}

/** 챔피언 머리말(아이콘·이름·타이틀·역할) + 합산 스탯 표. 표는 한 열이라 좁은 시트 */
export function ChampionStatOverlay({ open, champion, items, onClose }: { open: boolean; champion: Champion; items: readonly Item[]; onClose: () => void }) {
  const locale = useLocale()
  const t = L.t(locale)
  return (
    <Sheet open={open} onClose={onClose} aria-label={t('statTitle')} className={s.statSheet}>
      <Header title={t('statTitle')} onClose={onClose} />
      <div className={s.statChampion}>
        <GameImage src={championSquareUrl(champion.imageKey)} width={STAT_ICON} height={STAT_ICON} alt="" className={s.championIcon} />
        <span className={s.championText}>
          <span className={cx('t-label', s.ellipsis)}>{champion.name}</span>
          <span className={cx(s.ellipsis, s.statSub)}>{[champion.title, ...champion.tags.map((tag) => championTagLabel(tag, locale))].join(' · ')}</span>
        </span>
      </div>
      <div className={s.statScroll}>
        <ItemStatPanel baseStats={champion.stats} itemStats={items.map((it) => it.stats)} />
      </div>
    </Sheet>
  )
}
