// 커스텀 모드 화면 조립 (spec custom.md §1·§2, Android feature/custom/screen/CustomScreen.kt).
// 전체 증강·아이템 풀에서 클릭 또는 180ms 눌러 끌어 담는다(빠른 모드 토글 없음 — 웹은 둘 다 항상).
// 가로·데스크톱 = 좌 6.5 : 우 4.5, 폰 세로(<768·세로) = 위 그리드 / 아래 선택 패널(시안 m-Custom). 배치는 CSS가 고르고 상태는 여기 하나.
// 나가기(X·Esc·뒤로가기)는 셸이 확인창을 띄운다. 저장 → 빌드 상세(replace, 확인 없음).
import { useEffect, useReducer, useRef, useState } from 'react'
import { useAppNav, useLocale } from '../../../app/nav.tsx'
import { CustomDraft, type CustomSortKey } from '../../../core/custom/draft.ts'
import { gameData } from '../../../core/data/load.ts'
import { L10n } from '../../../core/settings/l10n.ts'
import { saveBuild } from '../../../infra/storage/build-store.ts'
import { SearchField, Segmented } from '../../../ui/common/Common.tsx'
import { ConfirmDialog, Drawer } from '../../../ui/common/Modal.tsx'
import { cx, GlassButton } from '../../../ui/surface/Glass.tsx'
import g from '../../../ui/surface/glass.module.css'
import { AugmentPickGrid } from '../pick/AugmentPickGrid.tsx'
import { ItemPickGrid } from '../pick/ItemPickGrid.tsx'
import { usePickDrag } from '../pick/PickDrag.tsx'
import type { CustomSearch } from '../search.ts'
import { SelectedPanel } from '../selected/SelectedPanel.tsx'
import s from './custom-screen.module.css'

const L = L10n({
  ko: {
    title: '커스텀 빌드', exit: '종료', save: '저장', settings: '정렬',
    saveError: '빌드 저장에 실패했어요', saveEmpty: '저장할 내용이 없어요', ok: '확인',
    placeholder: '증강 이름을 입력해주세요', placeholderItem: '아이템 이름을 입력해주세요', clear: '지우기',
    augment: '증강', item: '아이템', toggleLabel: '증강 · 아이템 전환',
    sortTitle: '정렬', default: '기본', name: '이름순', rarity: '티어순', sortNote: '증강 목록에만 적용돼요',
  },
  en: {
    title: 'Custom Build', exit: 'Exit', save: 'Save', settings: 'Sort',
    saveError: 'Failed to save the build', saveEmpty: 'Nothing to save yet', ok: 'OK',
    placeholder: 'Search augments by name', placeholderItem: 'Search items by name', clear: 'Clear',
    augment: 'Augment', item: 'Item', toggleLabel: 'Augment / Item',
    sortTitle: 'Sort', default: 'Default', name: 'Name', rarity: 'Tier', sortNote: 'Applies to augments only',
  },
})

const SORTS: readonly CustomSortKey[] = ['default', 'name', 'rarity']

export function CustomScreen({ search }: { search: CustomSearch }) {
  const nav = useAppNav()
  // 챔피언 없이 들어오면(딥링크) 챔피언 선택을 이 위에 연다. 모르는 id는 그대로 둔다(챔피언 없음 = 유효, 저장만 막힌다)
  useEffect(() => {
    if (!search.champion) nav.launch('custom')
  }, [search.champion])
  if (!search.champion) return <div className={s.screen} />
  return <CustomDraftView key={search.champion} championId={search.champion} />
}

function CustomDraftView({ championId }: { championId: string }) {
  const locale = useLocale()
  const t = L.t(locale)
  const nav = useAppNav()
  const draftRef = useRef<CustomDraft>(null)
  draftRef.current ??= new CustomDraft(gameData(locale), championId)
  const draft = draftRef.current
  const [, rerender] = useReducer((n: number) => n + 1, 0)
  const dropRef = useRef<HTMLDivElement>(null)
  const drag = usePickDrag(draft, dropRef, rerender)
  const [sortOpen, setSortOpen] = useState(false)
  const [alert, setAlert] = useState<'saveEmpty' | 'saveError' | null>(null)
  const saving = useRef(false)

  // 저장은 동기라 기다리는 사이 나갈 틈이 없다. 두 번 눌림만 막는다
  const save = () => {
    if (saving.current) return
    const payload = draft.savePayload
    if (!payload) return setAlert('saveEmpty')
    saving.current = true
    try {
      const build = saveBuild(payload)
      void nav.build(build.id, { saved: true, replace: true })
    } catch {
      saving.current = false
      setAlert('saveError')
    }
  }
  const toggle = () => {
    draft.toggleTarget()
    rerender()
  }

  // Esc = 나가기(셸 확인). 서랍·오버레이·확인창(<dialog>)이 열려 있으면 그쪽이 받는다. 입력 중 Esc는 검색창 몫
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key !== 'Escape' || e.repeat || document.querySelector('dialog[open]') || (e.target as HTMLElement).closest?.('input')) return
      e.preventDefault() // 안 막으면 같은 Esc가 방금 뜬 나가기 확인(<dialog>)을 바로 닫는다(Chrome)
      void nav.back()
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  })

  const item = draft.target === 'item'
  return (
    <div className={cx(s.screen, drag.dragged && s.dragging)}>
      <h1 className={s.srOnly}>{t('title')}</h1>
      <header className={s.header}>
        <GlassButton className={s.exit} icon={{ kind: 'sf', name: 'xmark' }} aria-label={t('exit')} onClick={() => void nav.back()} />
        <SearchField
          className={s.search}
          variant="glass"
          value={draft.query}
          onChange={(q) => {
            draft.query = q
            rerender()
          }}
          clearLabel={t('clear')}
          placeholder={t(item ? 'placeholderItem' : 'placeholder')}
          aria-label={t(item ? 'placeholderItem' : 'placeholder')}
        />
        <PickTargetToggle className={s.toggle} item={item} t={t} onToggle={toggle} />
        <span className={s.actions}>
          <GlassButton icon={{ kind: 'sf', name: 'checkmark' }} tint aria-label={t('save')} onClick={save} />
          <GlassButton icon={{ kind: 'sf', name: 'slider.horizontal.3' }} aria-label={t('settings')} onClick={() => setSortOpen(true)} />
        </span>
      </header>
      <div className={s.body}>
        <div className={s.left}>
          {item ? <ItemPickGrid draft={draft} drag={drag} onChange={rerender} /> : <AugmentPickGrid draft={draft} drag={drag} onChange={rerender} />}
        </div>
        {/* 드롭 경계 = 오른쪽(세로는 아래) 칸 전체 */}
        <div ref={dropRef} className={s.right}>
          <SelectedPanel draft={draft} dropping={drag.dropping} onChange={rerender} />
        </div>
      </div>

      {/* 정렬 서랍 — 정렬만(빠른 모드 없음), 증강 목록에만 적용 */}
      <Drawer open={sortOpen} onClose={() => setSortOpen(false)} aria-label={t('sortTitle')} className={s.drawer}>
        <h2 className={cx('t-caption', s.drawerTitle)}>{t('sortTitle')}</h2>
        <Segmented
          aria-label={t('sortTitle')}
          options={SORTS.map((k) => ({ value: k, label: t(k) }))}
          value={draft.sort}
          onChange={(k) => {
            draft.sort = k
            rerender()
          }}
        />
        <p className={cx('t-caption', s.drawerNote)}>{t('sortNote')}</p>
      </Drawer>

      <ConfirmDialog open={alert !== null} title={alert ? t(alert) : ''} confirmLabel={t('ok')} onConfirm={() => setAlert(null)} />
    </div>
  )
}

/**
 * 증강↔아이템 전환(spec design-system §3.6) — 트랙 전체가 스위치 하나, 누를 때마다 반대편. 노브 위치는 target에서 바로 낸다.
 * 두 라벨은 그림일 뿐이라 무엇을 바꾸는 스위치인지(aria-label)와 지금 어느 쪽인지(aria-checked = 아이템)를 따로 알린다.
 */
function PickTargetToggle({ item, t, onToggle, className }: { item: boolean; t: ReturnType<typeof L.t>; onToggle: () => void; className?: string }) {
  return (
    <button type="button" role="switch" aria-checked={item} aria-label={t('toggleLabel')} className={cx(g.glass, s.toggleTrack, className)} onClick={onToggle}>
      <span aria-hidden className={s.knob} data-item={item ? '' : undefined} />
      <span aria-hidden className={cx(s.seg, !item && s.segOn)}>
        {t('augment')}
      </span>
      <span aria-hidden className={cx(s.seg, item && s.segOn)}>
        {t('item')}
      </span>
    </button>
  )
}
