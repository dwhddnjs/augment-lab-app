// 커스텀 왼쪽의 아이템 판 — 헤더 토글이 증강 그리드와 맞바꾼다 (앱 Features/Custom/Pick/ItemPickGrid, RN item-pick-grid.tsx).
// 필터 레일은 아이템 선택 화면의 ItemFilterBar 그대로(폭 44 = 티어 레일, 폰 세로는 가로 칩).
// 칸은 48px 이상으로 폭을 채운다(auto-fill) — 아이콘 원본이 64px라 앱 8열(≈50pt) 근처를 넘겨 키우면 흐려진다.
import { useLocale } from '../../../app/nav.tsx'
import type { CustomDraft } from '../../../core/custom/draft.ts'
import { L10n } from '../../../core/settings/l10n.ts'
import { ItemFilterBar } from '../../../ui/items/ItemFilterBar.tsx'
import { ItemIcon } from '../../../ui/items/ItemIcon.tsx'
import type { PickDrag } from './PickDrag.tsx'
import s from './pick.module.css'

const L = L10n({ ko: { empty: '결과 없음', add: '담기' }, en: { empty: 'No results', add: 'Add' } })

export type ItemPickGridProps = {
  draft: CustomDraft
  drag: PickDrag
  /** 필터를 바꾸거나 담은 뒤 화면이 다시 그린다 */
  onChange: () => void
}

export function ItemPickGrid({ draft, drag, onChange }: ItemPickGridProps) {
  const t = L.t(useLocale())
  const list = draft.itemList
  const picked = draft.itemIds
  return (
    <div className={s.pane}>
      <ItemFilterBar
        active={draft.itemFilter}
        onChange={(key) => {
          draft.itemFilter = key
          onChange()
        }}
      />
      <div className={s.scroll} data-dragging={drag.dragged ? '' : undefined}>
        {list.length === 0 ? (
          <p className={`t-caption ${s.empty}`}>{t('empty')}</p>
        ) : (
          <div className={s.items}>
            {list.map((item) => {
              const on = picked.has(item.id)
              return (
                <button
                  key={item.id}
                  type="button"
                  className={s.cell}
                  disabled={on}
                  aria-label={`${item.name} ${t('add')}`}
                  title={item.name}
                  {...drag.cellProps({ kind: 'item', item })}
                >
                  <ItemIcon item={item} selected={on} />
                </button>
              )
            })}
          </div>
        )}
      </div>
      {drag.ghost}
    </div>
  )
}
