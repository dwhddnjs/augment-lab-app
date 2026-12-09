// 로그인 시트(spec/auth.md §2·§3) — Google 버튼 · 또는 · 이메일 → 6자리 코드. 웹엔 Apple 로그인이 없다.
import { type FormEvent, useEffect, useId, useState } from 'react'
import { useLocale } from '../../../app/nav.tsx'
import { Icon } from '../../../design/Icon.tsx'
import { accountStore, api, type Session } from '../../../infra/account/account-store.ts'
import { API_URL, ApiError } from '../../../infra/api/client.ts'
import { Sheet } from '../../../ui/common/Modal.tsx'
import { toast } from '../../../ui/common/toast.ts'
import { cx } from '../../../ui/surface/Glass.tsx'
import s from './account.module.css'
import { challengeOf, googleStartUrl, newVerifier, VERIFIER_KEY } from './google.ts'
import { errorText, L } from './strings.ts'

const RESEND_SECONDS = 60

export function LoginSheet({ open, onClose }: { open: boolean; onClose: () => void }) {
  const locale = useLocale()
  const t = L.t(locale)
  const id = useId()
  const [step, setStep] = useState<'email' | 'code'>('email')
  const [email, setEmail] = useState('')
  const [code, setCode] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [wait, setWait] = useState(0)

  // 다시 보내기 카운트다운
  useEffect(() => {
    if (wait <= 0) return
    const timer = setTimeout(() => setWait((w) => w - 1), 1000)
    return () => clearTimeout(timer)
  }, [wait])

  // 닫으면 처음부터(입력한 이메일은 남긴다)
  useEffect(() => {
    if (open) return
    setStep('email')
    setCode('')
    setError(null)
  }, [open])

  async function run(task: () => Promise<void>) {
    setBusy(true)
    setError(null)
    try {
      await task()
    } catch (e) {
      setError(errorText(t, e))
    } finally {
      setBusy(false)
    }
  }

  const send = () =>
    run(async () => {
      try {
        await api.request('POST', '/v1/auth/email/start', { email: email.trim(), locale })
      } catch (e) {
        if (e instanceof ApiError && e.retryAfter) setWait(e.retryAfter)
        throw e
      }
      setStep('code')
      setCode('')
      setWait(RESEND_SECONDS)
    })

  const verify = (value = code) =>
    run(async () => {
      const session = await api.request<Session>('POST', '/v1/auth/email/verify', { email: email.trim(), code: value, platform: 'web' })
      accountStore.signIn(session)
      onClose()
      toast(t('signedIn'))
    })

  const google = () =>
    run(async () => {
      if (!API_URL) throw new ApiError(0, 'not_configured')
      const verifier = newVerifier()
      sessionStorage.setItem(VERIFIER_KEY, verifier)
      const path = locale === 'en' ? '/en/mypage' : '/mypage'
      // 개발 서버는 localhost라 절대 주소로(서버가 개발 환경에서만 받는다). 배포는 같은 사이트 경로만
      const back = import.meta.env.DEV ? location.origin + path : path
      location.assign(googleStartUrl(API_URL, await challengeOf(verifier), back))
    })

  const onSubmitEmail = (e: FormEvent) => {
    e.preventDefault()
    if (!busy) void send()
  }
  const onSubmitCode = (e: FormEvent) => {
    e.preventDefault()
    if (!busy && code.length === 6) void verify()
  }

  return (
    <Sheet open={open} onClose={onClose} aria-labelledby={`${id}-title`} className={s.sheet}>
      <header className={s.head}>
        <h2 id={`${id}-title`} className={cx('t-heading', s.title)}>
          {t('signIn')}
        </h2>
        <button type="button" className={s.close} aria-label={t('close')} onClick={onClose}>
          <Icon kind="sf" name="xmark" size={20} />
        </button>
      </header>
      <p className={cx('t-body', s.lead)}>{t('lead')}</p>

      <button type="button" className={cx('t-body', s.button, s.secondary)} disabled={busy} onClick={() => void google()}>
        {t('google')}
      </button>
      <div className={cx('t-caption', s.or)}>{t('or')}</div>

      {step === 'email' ? (
        <form className={s.form} onSubmit={onSubmitEmail}>
          <label className={cx('t-label', s.label)} htmlFor={`${id}-email`}>
            {t('email')}
          </label>
          <input
            id={`${id}-email`}
            className={cx('t-body', s.input)}
            type="email"
            autoComplete="email"
            inputMode="email"
            required
            maxLength={254}
            placeholder={t('emailPlaceholder')}
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            data-autofocus
          />
          <button type="submit" className={cx('t-body', s.button, s.primary)} disabled={busy || wait > 0}>
            {wait > 0 ? t('resendIn').replace('{n}', String(wait)) : t('sendCode')}
          </button>
        </form>
      ) : (
        <form className={s.form} onSubmit={onSubmitCode}>
          <p className={cx('t-body', s.note)}>{t('codeSent').replace('{email}', email.trim())}</p>
          <label className={cx('t-label', s.label)} htmlFor={`${id}-code`}>
            {t('code')}
          </label>
          <input
            id={`${id}-code`}
            className={cx('t-body', s.input, s.code)}
            type="text"
            autoComplete="one-time-code"
            inputMode="numeric"
            pattern="\d{6}"
            maxLength={6}
            required
            autoFocus
            value={code}
            onChange={(e) => {
              const v = e.target.value.replace(/\D/g, '').slice(0, 6)
              setCode(v)
              // 6자리가 차면 바로 확인(자동 채우기 포함)
              if (v.length === 6 && !busy) void verify(v)
            }}
          />
          <button type="submit" className={cx('t-body', s.button, s.primary)} disabled={busy || code.length !== 6}>
            {t('verify')}
          </button>
          <div className={s.links}>
            <button type="button" className={cx('t-label', s.link)} onClick={() => setStep('email')}>
              {t('changeEmail')}
            </button>
            <button type="button" className={cx('t-label', s.link)} disabled={busy || wait > 0} onClick={() => void send()}>
              {wait > 0 ? t('resendIn').replace('{n}', String(wait)) : t('resend')}
            </button>
          </div>
        </form>
      )}
      {error && (
        <p role="alert" className={cx('t-label', s.error)}>
          {error}
        </p>
      )}
    </Sheet>
  )
}
