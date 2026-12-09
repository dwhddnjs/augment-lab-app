// 계정 화면 문구(ko·en)와 오류 → 문구
import { L10n } from '../../../core/settings/l10n.ts'
import { ApiError } from '../../../infra/api/client.ts'

export const L = L10n({
  ko: {
    account: '계정',
    signIn: '로그인',
    signInNote: '웹과 앱에서 같은 빌드를 봅니다',
    lead: '로그인하면 웹·iPhone·Android에서 같은 빌드를 볼 수 있어요. 비밀번호는 없어요.',
    google: 'Google로 계속하기',
    or: '또는',
    email: '이메일',
    emailPlaceholder: 'name@example.com',
    sendCode: '코드 받기',
    codeSent: '{email}(으)로 보낸 6자리 코드를 입력하세요.',
    code: '인증 코드',
    verify: '확인',
    changeEmail: '이메일 바꾸기',
    resend: '다시 보내기',
    resendIn: '다시 보내기 ({n}초)',
    close: '닫기',
    signedIn: '로그인했어요',
    signOut: '로그아웃',
    signedOut: '로그아웃했어요. 이 기기의 빌드는 그대로예요.',
    deleteAccount: '계정 삭제',
    deleteTitle: '계정을 삭제할까요?',
    deleteMessage: '계정과 서버의 빌드가 모두 삭제됩니다. 이 기기의 빌드는 남습니다.',
    delete: '삭제',
    cancel: '취소',
    deleted: '계정을 삭제했어요',
    expired: '로그인이 만료됐어요. 다시 로그인해 주세요.',
    // 오류
    invalid_code: '코드가 맞지 않거나 만료됐어요. 다시 확인해 주세요.',
    rate_limited: '요청이 너무 잦아요. {n}초 뒤에 다시 시도해 주세요.',
    rate_limited_soon: '요청이 너무 잦아요. 잠시 뒤에 다시 시도해 주세요.',
    daily_mail_limit: '오늘 보낼 수 있는 메일이 다 찼어요. Google로 로그인해 주세요.',
    network: '인터넷 연결을 확인해 주세요.',
    not_configured: '지금은 로그인할 수 없어요.',
    email_unverified: 'Google 계정의 이메일이 인증되지 않았어요. 이메일 코드로 로그인해 주세요.',
    google_failed: 'Google 로그인에 실패했어요. 다시 시도해 주세요.',
    expired_flow: '로그인 시간이 지났어요. 다시 시도해 주세요.',
    unknown: '문제가 생겼어요. 잠시 뒤에 다시 시도해 주세요.',
  },
  en: {
    account: 'Account',
    signIn: 'Sign in',
    signInNote: 'See the same builds on web and app',
    lead: 'Sign in to see the same builds on the web, iPhone and Android. No password needed.',
    google: 'Continue with Google',
    or: 'or',
    email: 'Email',
    emailPlaceholder: 'name@example.com',
    sendCode: 'Send code',
    codeSent: 'Enter the 6-digit code we sent to {email}.',
    code: 'Verification code',
    verify: 'Verify',
    changeEmail: 'Change email',
    resend: 'Resend',
    resendIn: 'Resend ({n}s)',
    close: 'Close',
    signedIn: 'Signed in',
    signOut: 'Sign out',
    signedOut: 'Signed out. Builds on this device are kept.',
    deleteAccount: 'Delete account',
    deleteTitle: 'Delete your account?',
    deleteMessage: 'Your account and its builds on the server will be deleted. Builds on this device stay.',
    delete: 'Delete',
    cancel: 'Cancel',
    deleted: 'Account deleted',
    expired: 'Your session expired. Please sign in again.',
    invalid_code: "That code is wrong or expired. Please check it again.",
    rate_limited: 'Too many requests. Try again in {n} seconds.',
    rate_limited_soon: 'Too many requests. Try again in a moment.',
    daily_mail_limit: "We've hit today's email limit. Please sign in with Google.",
    network: 'Check your internet connection.',
    not_configured: "Sign-in isn't available right now.",
    email_unverified: "Your Google account's email isn't verified. Please sign in with an email code.",
    google_failed: 'Google sign-in failed. Please try again.',
    expired_flow: 'Sign-in timed out. Please try again.',
    unknown: 'Something went wrong. Please try again later.',
  },
})

type T = ReturnType<typeof L.t>

/** 서버 오류 코드(또는 구글 콜백 #error) → 보여 줄 문구. 사용자가 취소한 건 null(조용히) */
export function errorText(t: T, err: unknown): string | null {
  const code = err instanceof ApiError ? err.code : typeof err === 'string' ? err : 'unknown'
  switch (code) {
    case 'cancelled':
      return null
    case 'rate_limited': {
      const n = err instanceof ApiError ? err.retryAfter : undefined
      return n ? t('rate_limited').replace('{n}', String(n)) : t('rate_limited_soon')
    }
    case 'expired':
    case 'invalid_ticket':
      return t('expired_flow')
    case 'invalid_code':
    case 'daily_mail_limit':
    case 'network':
    case 'not_configured':
    case 'email_unverified':
    case 'google_failed':
      return t(code)
    default:
      return t('unknown')
  }
}
