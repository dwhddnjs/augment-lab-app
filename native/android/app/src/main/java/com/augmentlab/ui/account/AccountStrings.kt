package com.augmentlab.ui.account

import com.augmentlab.core.settings.L10n
import com.augmentlab.infra.account.ApiError

// 계정 화면 문구(ko·en) — 웹 W-71·iOS I-71과 같은 문구
internal val L = L10n(
    ko = mapOf(
        "account" to "계정", "signIn" to "로그인", "signInNote" to "웹과 앱에서 같은 빌드를 봅니다",
        "lead" to "로그인하면 웹·iPhone·Android에서 같은 빌드를 볼 수 있어요. 비밀번호는 없어요.",
        "google" to "Google로 계속하기", "or" to "또는", "email" to "이메일", "emailPlaceholder" to "name@example.com",
        "sendCode" to "코드 받기", "codeSent" to "{email}(으)로 보낸 6자리 코드를 입력하세요.", "code" to "인증 코드",
        "verify" to "확인", "changeEmail" to "이메일 바꾸기", "resend" to "다시 보내기", "resendIn" to "다시 보내기 ({n}초)",
        "close" to "닫기", "signedIn" to "로그인했어요", "signOut" to "로그아웃",
        "signedOut" to "로그아웃했어요. 이 기기의 빌드는 그대로예요.", "deleteAccount" to "계정 삭제",
        "deleteTitle" to "계정을 삭제할까요?", "deleteMessage" to "계정과 서버의 빌드가 모두 삭제됩니다. 이 기기의 빌드는 남습니다.",
        "delete" to "삭제", "cancel" to "취소", "ok" to "확인", "deleted" to "계정을 삭제했어요",
        "expired" to "로그인이 만료됐어요. 다시 로그인해 주세요.",
        "invalid_code" to "코드가 맞지 않거나 만료됐어요. 다시 확인해 주세요.",
        "rate_limited" to "요청이 너무 잦아요. {n}초 뒤에 다시 시도해 주세요.",
        "rate_limited_soon" to "요청이 너무 잦아요. 잠시 뒤에 다시 시도해 주세요.",
        "daily_mail_limit" to "오늘 보낼 수 있는 메일이 다 찼어요. Google로 로그인해 주세요.",
        "network" to "인터넷 연결을 확인해 주세요.", "not_configured" to "지금은 로그인할 수 없어요.",
        "email_unverified" to "Google 계정의 이메일이 인증되지 않았어요. 이메일 코드로 로그인해 주세요.",
        "google_failed" to "Google 로그인에 실패했어요. 다시 시도해 주세요.",
        "expired_flow" to "로그인 시간이 지났어요. 다시 시도해 주세요.",
        "unknown" to "문제가 생겼어요. 잠시 뒤에 다시 시도해 주세요.",
    ),
    en = mapOf(
        "account" to "Account", "signIn" to "Sign in", "signInNote" to "See the same builds on web and app",
        "lead" to "Sign in to see the same builds on the web, iPhone and Android. No password needed.",
        "google" to "Continue with Google", "or" to "or", "email" to "Email", "emailPlaceholder" to "name@example.com",
        "sendCode" to "Send code", "codeSent" to "Enter the 6-digit code we sent to {email}.", "code" to "Verification code",
        "verify" to "Verify", "changeEmail" to "Change email", "resend" to "Resend", "resendIn" to "Resend ({n}s)",
        "close" to "Close", "signedIn" to "Signed in", "signOut" to "Sign out",
        "signedOut" to "Signed out. Builds on this device are kept.", "deleteAccount" to "Delete account",
        "deleteTitle" to "Delete your account?",
        "deleteMessage" to "Your account and its builds on the server will be deleted. Builds on this device stay.",
        "delete" to "Delete", "cancel" to "Cancel", "ok" to "OK", "deleted" to "Account deleted",
        "expired" to "Your session expired. Please sign in again.",
        "invalid_code" to "That code is wrong or expired. Please check it again.",
        "rate_limited" to "Too many requests. Try again in {n} seconds.",
        "rate_limited_soon" to "Too many requests. Try again in a moment.",
        "daily_mail_limit" to "We've hit today's email limit. Please sign in with Google.",
        "network" to "Check your internet connection.", "not_configured" to "Sign-in isn't available right now.",
        "email_unverified" to "Your Google account's email isn't verified. Please sign in with an email code.",
        "google_failed" to "Google sign-in failed. Please try again.",
        "expired_flow" to "Sign-in timed out. Please try again.",
        "unknown" to "Something went wrong. Please try again later.",
    ),
)

/** 오류 → 문구. 사용자가 취소했으면 null(아무것도 안 띄운다) */
internal fun errorText(t: (String) -> String, err: Any?): String? {
    val code = when (err) {
        is ApiError -> err.code
        is String -> err
        else -> "unknown"
    }
    return when (code) {
        "cancelled" -> null
        "rate_limited" -> (err as? ApiError)?.retryAfter?.let { t("rate_limited").replace("{n}", "$it") } ?: t("rate_limited_soon")
        "expired", "invalid_ticket" -> t("expired_flow")
        "invalid_code", "daily_mail_limit", "network", "not_configured", "email_unverified", "google_failed" -> t(code)
        else -> t("unknown")
    }
}
