// 데이터 백업·복원·초기화 (spec mypage.md §2, storage.md §3, iOS DataManageScreen).
// 웹: 공유 시트 대신 .alab 다운로드, 파일 선택기는 <input type="file">(형식 필터 없음), 알림은 <dialog>.
import { useEffect, useRef, useState } from 'react'
import { useAppNav, useLocale } from '../../app/nav.tsx'
import type { BackupFile } from '../../core/backup/backup.ts'
import { toLocale, type Locale } from '../../core/data/locale.ts'
import { L10n } from '../../core/settings/l10n.ts'
import { LOCALE_KEY } from '../../core/settings/theme.ts'
import { parseBuilds } from '../../core/storage/builds.ts'
import { useAccount } from '../../infra/account/account-store.ts'
import { useSetLocale } from '../../infra/settings/settings.ts'
import { applyBackup, downloadBackup, readBackupFile, resetAllData } from '../../infra/storage/backup.ts'
import { SettingsRow, SettingsSection } from '../../ui/common/Common.tsx'
import { ConfirmDialog } from '../../ui/common/Modal.tsx'
import { GlassButton } from '../../ui/surface/Glass.tsx'
import s from './data-manage.module.css'

const L = L10n({
  ko: {
    title: '데이터 관리',
    back: '뒤로',
    backupSection: '백업 · 복원',
    backupFooter: '백업 파일(.alab)에는 저장된 빌드와 테마·언어 설정이 담깁니다. 앱을 지우기 전에 백업해 두면 재설치 후 그대로 되돌릴 수 있어요.',
    backup: '백업',
    backupDesc: '지금 데이터를 .alab 파일로 내보냅니다',
    restore: '복원',
    restoreDesc: '백업 파일을 불러와 현재 데이터를 덮어씁니다',
    resetSection: '초기화',
    resetFooter: '되돌릴 수 없습니다. 지우기 전에 백업을 먼저 권합니다.',
    reset: '초기화',
    resetDesc: '저장된 빌드와 설정을 모두 지웁니다',
    restoreConfirmTitle: '데이터를 복원할까요?',
    restoreConfirmBody: '백업 파일의 빌드 {n}개로 교체됩니다. 지금 기기에 있는 데이터는 사라집니다.',
    restoreOk: '복원',
    restoreDone: '복원했습니다',
    restoreFail: '복원하지 못했습니다',
    restoreFailBody: '증강연구소 백업 파일(.alab)이 맞는지 확인해 주세요.',
    backupFail: '백업하지 못했습니다',
    backupFailBody: '잠시 후 다시 시도해 주세요.',
    resetConfirmTitle: '모든 데이터를 삭제할까요?',
    resetConfirmBody: '저장된 빌드와 테마·언어 설정이 모두 지워집니다. 되돌릴 수 없어요.',
    // 로그인 중이면 복원·초기화로 사라진 빌드가 계정의 다른 기기에서도 지워진다(spec sync.md §5)
    accountNote: '계정의 모든 기기에 적용됩니다.',
    resetOk: '삭제',
    resetDone: '삭제했습니다',
    cancel: '취소',
    ok: '확인',
  },
  en: {
    title: 'Manage Data',
    back: 'Back',
    backupSection: 'Backup & Restore',
    backupFooter:
      'A backup file (.alab) holds your saved builds and theme/language settings. Back up before deleting the app to restore everything after reinstalling.',
    backup: 'Back Up',
    backupDesc: 'Export your current data as an .alab file',
    restore: 'Restore',
    restoreDesc: 'Load a backup file and overwrite current data',
    resetSection: 'Erase',
    resetFooter: "This can't be undone. Back up first.",
    reset: 'Erase',
    resetDesc: 'Deletes all saved builds and settings',
    restoreConfirmTitle: 'Restore data?',
    restoreConfirmBody: "{n} build(s) from the backup will replace what's on this device.",
    restoreOk: 'Restore',
    restoreDone: 'Restored',
    restoreFail: "Couldn't restore",
    restoreFailBody: 'Make sure the file is an Augment Lab backup (.alab).',
    backupFail: "Couldn't back up",
    backupFailBody: 'Please try again in a moment.',
    resetConfirmTitle: 'Erase all data?',
    resetConfirmBody: "Saved builds and theme/language settings will be deleted. This can't be undone.",
    accountNote: 'This applies to every device on your account.',
    resetOk: 'Erase',
    resetDone: 'Erased',
    cancel: 'Cancel',
    ok: 'OK',
  },
})

type Dialog = { kind: 'restoreConfirm'; file: BackupFile } | { kind: 'resetConfirm' } | { kind: 'message'; title: string; body?: string }

/** 복원한 파일이 지금 경로와 다른 로케일을 담고 있으면 그 로케일(경로를 옮긴다). 파일에 로케일이 없으면 경로 유지 */
export function restoredLocale(file: BackupFile, current: Locale): Locale | null {
  const raw = file.data[LOCALE_KEY]
  if (raw == null) return null
  const next = toLocale(raw)
  return next === current ? null : next
}

export function DataManagePage() {
  const locale = useLocale()
  const t = L.t(locale)
  const signedIn = useAccount().status === 'signedIn'
  const nav = useAppNav()
  const setLocale = useSetLocale()
  const input = useRef<HTMLInputElement>(null)
  // 파일 창·복원 확인이 떠 있는 동안 다른 행을 막는다. RN과 달리 복원은 적용이 끝날 때까지 막는다
  const [busy, setBusy] = useState(false)
  const [dialog, setDialog] = useState<Dialog | null>(null)

  // React는 <input>의 cancel(버블 안 함)을 붙이지 않는다 → 직접 단다.
  // ponytail: cancel이 없는 구형 브라우저(Safari <16.4)는 busy가 남는다 — 새로고침으로 풀린다. 필요하면 window focus로 보강
  useEffect(() => {
    const el = input.current
    const off = () => setBusy(false)
    el?.addEventListener('cancel', off)
    return () => el?.removeEventListener('cancel', off)
  }, [])

  const backup = () => {
    if (busy) return
    try {
      downloadBackup()
    } catch {
      setDialog({ kind: 'message', title: t('backupFail'), body: t('backupFailBody') })
    }
  }

  const pickFile = () => {
    if (busy || !input.current) return
    setBusy(true)
    input.current.value = '' // 같은 파일을 다시 골라도 change가 오게
    input.current.click()
  }

  const picked = async (file: File | undefined) => {
    if (!file) return setBusy(false)
    try {
      setDialog({ kind: 'restoreConfirm', file: await readBackupFile(file) })
    } catch {
      // 우리 파일이 아니거나 손상 → 실패 알림만, 저장소는 그대로(코드와 무관하게 한 문구)
      setBusy(false)
      setDialog({ kind: 'message', title: t('restoreFail'), body: t('restoreFailBody') })
    }
  }

  const apply = (file: BackupFile) => {
    try {
      applyBackup(file) // 테마는 여기서 다시 칠한다(reloadSettings)
      const next = restoredLocale(file, locale)
      setDialog({ kind: 'message', title: L.t(next ?? locale)('restoreDone') })
      if (next) void setLocale(next)
    } catch {
      setDialog({ kind: 'message', title: t('restoreFail'), body: t('restoreFailBody') })
    } finally {
      setBusy(false)
    }
  }

  const reset = () => {
    try {
      resetAllData()
      setDialog({ kind: 'message', title: t('resetDone') })
    } catch {
      setDialog(null) // 앱도 초기화 실패는 조용히 넘긴다
    }
  }

  const close = () => setDialog(null)
  const withAccount = (body: string) => (signedIn ? `${body} ${t('accountNote')}` : body)
  const n = dialog?.kind === 'restoreConfirm' ? parseBuilds(dialog.file.data['builds:v1']).length : 0

  return (
    <main className={s.page} aria-busy={busy}>
      {/* 앱 내비게이션 바: 뒤로(마이페이지) + 가운데 제목 */}
      <header className={s.head}>
        <GlassButton icon={{ kind: 'sf', name: 'chevron.left' }} aria-label={t('back')} className={s.back} onClick={() => nav.back('/mypage')} />
        <h1 className={`t-heading ${s.title}`}>{t('title')}</h1>
      </header>
      <SettingsSection header={t('backupSection')} footer={t('backupFooter')}>
        <SettingsRow
          label={t('backup')}
          description={t('backupDesc')}
          icon={{ kind: 'sf', name: 'square.and.arrow.up' }}
          iconColor="var(--accent)"
          onClick={backup}
        />
        <SettingsRow
          label={t('restore')}
          description={t('restoreDesc')}
          icon={{ kind: 'sf', name: 'square.and.arrow.down' }}
          iconColor="var(--accent)"
          onClick={pickFile}
        />
      </SettingsSection>
      <SettingsSection header={t('resetSection')} footer={t('resetFooter')}>
        <SettingsRow
          label={t('reset')}
          description={t('resetDesc')}
          icon={{ kind: 'sf', name: 'trash' }}
          iconColor="var(--status-danger)"
          labelColor="var(--status-danger)"
          onClick={() => !busy && setDialog({ kind: 'resetConfirm' })}
        />
      </SettingsSection>

      {/* 형식 필터 없음(앱과 같음 — .alab은 등록된 형식이 없다). 창을 닫으면 cancel 이벤트로 busy를 푼다 */}
      <input
        ref={input}
        type="file"
        hidden
        onChange={(e) => void picked(e.currentTarget.files?.[0])}
      />

      <ConfirmDialog
        open={dialog?.kind === 'restoreConfirm'}
        title={t('restoreConfirmTitle')}
        message={withAccount(t('restoreConfirmBody').replace('{n}', String(n)))}
        cancelLabel={t('cancel')}
        onCancel={() => {
          setBusy(false)
          close()
        }}
        confirmLabel={t('restoreOk')}
        destructive
        onConfirm={() => dialog?.kind === 'restoreConfirm' && apply(dialog.file)}
      />
      <ConfirmDialog
        open={dialog?.kind === 'resetConfirm'}
        title={t('resetConfirmTitle')}
        message={withAccount(t('resetConfirmBody'))}
        cancelLabel={t('cancel')}
        onCancel={close}
        confirmLabel={t('resetOk')}
        destructive
        onConfirm={reset}
      />
      <ConfirmDialog
        open={dialog?.kind === 'message'}
        title={dialog?.kind === 'message' ? dialog.title : ''}
        message={dialog?.kind === 'message' ? dialog.body : undefined}
        confirmLabel={t('ok')}
        onConfirm={close}
      />
    </main>
  )
}
