// 마이페이지 계정 섹션(spec/auth.md §6) — 로그아웃 상태: "로그인" 행 / 로그인 상태: 이메일·로그아웃·계정 삭제.
// Google Play 요건(앱 밖 계정 삭제 경로)이 여기다. 구글 로그인에서 돌아온 #ticket도 여기서 받는다.
import { useEffect, useState } from 'react'
import { useLocale } from '../../../app/nav.tsx'
import { accountStore, api, type Session, useAccount } from '../../../infra/account/account-store.ts'
import { flushSync } from '../../../infra/sync/useSync.ts'
import { SettingsRow, SettingsSection } from '../../../ui/common/Common.tsx'
import { ConfirmDialog } from '../../../ui/common/Modal.tsx'
import { toast } from '../../../ui/common/toast.ts'
import { readAuthHash, VERIFIER_KEY } from './google.ts'
import { LoginSheet } from './LoginSheet.tsx'
import { errorText, L } from './strings.ts'

const ICON = 'var(--text-primary)'
const DANGER = 'var(--status-danger)' // 데이터 관리의 초기화 행과 같은 색

/** 로그아웃 기호(Material "logout") — 아이콘 표에 없어서 직접. 21 칸 */
const LogoutGlyph = (
  <svg width="21" height="21" viewBox="0 0 24 24" aria-hidden="true">
    <path fill="currentColor" d="M17 7l-1.41 1.41L18.17 11H8v2h10.17l-2.58 2.58L17 17l5-5zM4 5h8V3H4c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h8v-2H4V5z" />
  </svg>
)

/** 구글 로그인에서 돌아오면 주소의 #ticket을 바로 지우고 세션으로 바꾼다 */
function useGoogleReturn(t: ReturnType<typeof L.t>) {
  useEffect(() => {
    const got = readAuthHash(location.hash)
    if (!got) return
    history.replaceState(history.state, '', location.pathname + location.search)
    const verifier = sessionStorage.getItem(VERIFIER_KEY)
    sessionStorage.removeItem(VERIFIER_KEY)
    if ('error' in got) {
      const msg = errorText(t, got.error)
      if (msg) toast(msg)
      return
    }
    if (!verifier) return void toast(t('expired_flow'))
    api
      .request<Session>('POST', '/v1/auth/ticket', { ticket: got.ticket, verifier })
      .then((session) => {
        accountStore.signIn(session)
        toast(t('signedIn'))
      })
      .catch((e: unknown) => toast(errorText(t, e) ?? t('unknown')))
    // 처음 한 번만
  }, [])
}

export function AccountSection() {
  const t = L.t(useLocale())
  const account = useAccount()
  const [loginOpen, setLoginOpen] = useState(false)
  const [confirmDelete, setConfirmDelete] = useState(false)
  const [busy, setBusy] = useState(false)
  useGoogleReturn(t)

  // 401로 풀렸으면 한 번 알린다
  const expired = account.status === 'signedOut' && account.expired
  useEffect(() => {
    if (!expired) return
    toast(t('expired'))
    accountStore.dismissExpired()
  }, [expired, t])

  async function signOut() {
    if (busy) return
    setBusy(true)
    await flushSync().catch(() => {})
    await accountStore.signOut()
    setBusy(false)
    toast(t('signedOut'))
  }

  async function deleteAccount() {
    setConfirmDelete(false)
    setBusy(true)
    try {
      await accountStore.deleteAccount()
      toast(t('deleted'))
    } catch (e) {
      toast(errorText(t, e) ?? t('unknown'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      {account.status === 'signedIn' ? (
        <SettingsSection header={t('account')}>
          <SettingsRow label={account.user.email} icon={{ kind: 'sf', name: 'envelope' }} iconColor={ICON} />
          <SettingsRow label={t('signOut')} icon={LogoutGlyph} iconColor={ICON} onClick={() => void signOut()} />
          <SettingsRow label={t('deleteAccount')} icon={{ kind: 'sf', name: 'trash' }} iconColor={DANGER} labelColor={DANGER} onClick={() => setConfirmDelete(true)} />
        </SettingsSection>
      ) : (
        <SettingsSection header={t('account')}>
          <SettingsRow label={t('signIn')} description={t('signInNote')} icon={{ kind: 'sf', name: 'person.crop.circle' }} iconColor={ICON} onClick={() => setLoginOpen(true)} />
        </SettingsSection>
      )}
      <LoginSheet open={loginOpen} onClose={() => setLoginOpen(false)} />
      <ConfirmDialog
        open={confirmDelete}
        title={t('deleteTitle')}
        message={t('deleteMessage')}
        confirmLabel={t('delete')}
        cancelLabel={t('cancel')}
        destructive
        accent
        onConfirm={() => void deleteAccount()}
        onCancel={() => setConfirmDelete(false)}
      />
    </>
  )
}
