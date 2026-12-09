import AugmentCore
import SwiftUI

/// 마이페이지 계정 섹션(spec/auth.md §6). 로그아웃 상태: "로그인하고 기기 간 빌드 동기화" 행 → 로그인 시트.
/// 로그인 상태: 로그인 이메일 · 로그아웃(마지막 동기화 먼저) · 계정 삭제(빨간 글자, 확인창). 로컬 빌드는 어느 경우에도 남는다.
struct AccountSection: View {
    @Environment(AccountStore.self) private var account
    @Environment(SyncService.self) private var sync
    @Environment(AppSettings.self) private var settings
    @Environment(\.palette) private var palette

    @State private var loginShown = false
    @State private var confirmDelete = false
    @State private var message: String?
    @State private var busy = false

    private var t: (String) -> String { accountL10n.t(settings.locale) }

    var body: some View {
        let row = palette.surface.raised
        let icon = palette.text.primary
        Section(t("account")) {
            switch account.state {
            case .signedOut:
                SettingsRow(t("signIn"), description: t("signInNote"), icon: "person.crop.circle", iconColor: icon, rowBackground: row) {
                    loginShown = true
                }
            case .signedIn(let user):
                SettingsRow(user.email, description: t("loginEmail"), icon: "person.crop.circle.fill", iconColor: icon, rowBackground: row)
                    .analyticsPrivate()
                SettingsRow(t("signOut"), icon: "rectangle.portrait.and.arrow.right", iconColor: icon, rowBackground: row) { signOut() }
                SettingsRow(t("deleteAccount"), icon: "person.crop.circle.badge.xmark", iconColor: palette.status.danger,
                            labelColor: palette.status.danger, rowBackground: row) {
                    if !busy { confirmDelete = true }
                }
            }
        }
        .sheet(isPresented: $loginShown) {
            AccountLoginSheet().providesPalette().analyticsPrivate()
        }
        .alert(t("deleteTitle"), isPresented: $confirmDelete) {
            Button(t("cancel"), role: .cancel) {}
            Button(t("delete"), role: .destructive) { deleteAccount() }
        } message: {
            Text(t("deleteMessage"))
        }
        .alert(message ?? "", isPresented: Binding { message != nil } set: { if !$0 { message = nil } }) {
            Button(t("ok")) {}
        }
        // 401로 풀렸으면 한 번 알린다
        .onChange(of: account.state, initial: true) { _, state in
            if state == .signedOut(expired: true) {
                message = t("expired")
                account.dismissExpired()
            }
        }
    }

    private func signOut() {
        guard !busy else { return }
        busy = true
        Task {
            await sync.flush()
            await account.signOut()
            busy = false
            message = t("signedOut")
        }
    }

    private func deleteAccount() {
        busy = true
        Task {
            do {
                try await account.deleteAccount()
                message = t("deleted")
            } catch {
                message = accountErrorText(t, error) ?? t("unknown")
            }
            busy = false
        }
    }
}
