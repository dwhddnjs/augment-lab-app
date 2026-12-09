import AuthenticationServices
import AugmentCore
import SwiftUI

/// 로그인 시트(spec/auth.md §2·§3·§4) — Apple · Google(같은 크기, App Store 4.8) · 또는 · 이메일 → 6자리 코드.
/// 성공하면 `AccountStore.signIn` 후 닫는다(동기화는 SyncService가 계정 변화를 보고 시작한다).
struct AccountLoginSheet: View {
    @Environment(AccountStore.self) private var account
    @Environment(AppSettings.self) private var settings
    @Environment(\.palette) private var palette
    @Environment(\.colorScheme) private var colorScheme
    @Environment(\.webAuthenticationSession) private var webAuth
    @Environment(\.dismiss) private var dismiss

    private enum Step { case email, code }
    private static let resendSeconds = 60

    @State private var step = Step.email
    @State private var email = ""
    @State private var code = ""
    @State private var busy = false
    @State private var error: String?
    @State private var wait = 0
    @State private var nonce = ""
    @FocusState private var codeFocused: Bool

    private var t: (String) -> String { accountL10n.t(settings.locale) }
    private var trimmedEmail: String { email.trimmingCharacters(in: .whitespacesAndNewlines) }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: Spacing.three) {
                    Text(t("lead")).rnText(.body).foregroundStyle(palette.text.secondary)
                    providerButtons
                    Text(t("or")).rnText(.caption).foregroundStyle(palette.text.tertiary).frame(maxWidth: .infinity)
                    if step == .email { emailStep } else { codeStep }
                    if let error {
                        Text(error).rnText(.label).foregroundStyle(palette.status.danger)
                    }
                }
                .padding(Spacing.three)
            }
            .background(palette.surface.base)
            .navigationTitle(t("signIn"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button { dismiss() } label: { Image(systemName: "xmark") }.accessibilityLabel(t("close"))
                }
            }
        }
        .tint(palette.accent.default)
        .interactiveDismissDisabled(busy)
        // 다시 보내기 카운트다운
        .task(id: wait) {
            guard wait > 0 else { return }
            try? await Task.sleep(for: .seconds(1))
            if wait > 0 { wait -= 1 }
        }
    }

    // MARK: - Apple·Google

    private var providerButtons: some View {
        VStack(spacing: Spacing.double) {
            SignInWithAppleButton(.continue) { req in
                nonce = AccountAuth.randomToken()
                req.requestedScopes = [.email]
                req.nonce = AccountAuth.nonceHash(nonce)
            } onCompletion: { result in
                apple(result)
            }
            .signInWithAppleButtonStyle(colorScheme == .dark ? .white : .black)
            .frame(height: accountControlHeight)
            .clipShape(Radius.shape(Radius.md))
            .disabled(busy)

            Button { google() } label: {
                Text(t("google"))
                    .rnText(.body)
                    .foregroundStyle(palette.text.primary)
                    .frame(maxWidth: .infinity, minHeight: accountControlHeight)
                    .background(palette.surface.raised, in: Radius.shape(Radius.md))
                    .overlay(Radius.shape(Radius.md).strokeBorder(palette.border.default))
            }
            .buttonStyle(.plain)
            .disabled(busy)
        }
    }

    private func apple(_ result: Result<ASAuthorization, Error>) {
        let raw = nonce
        run {
            let auth = try result.get()
            guard let cred = auth.credential as? ASAuthorizationAppleIDCredential,
                  let token = cred.identityToken.flatMap({ String(data: $0, encoding: .utf8) }),
                  let code = cred.authorizationCode.flatMap({ String(data: $0, encoding: .utf8) })
            else { throw ApiError(status: 0, code: "invalid_token") }
            let body = ["identityToken": token, "authorizationCode": code, "rawNonce": raw]
            try await signIn(account.api.request("POST", "/v1/auth/apple", body: body))
        }
    }

    private func google() {
        run {
            guard let api = ApiConfig.baseURL else { throw ApiError(status: 0, code: "not_configured") }
            let verifier = AccountAuth.randomToken()
            guard let url = AccountAuth.googleStartURL(api: api, challenge: AccountAuth.challenge(verifier)) else {
                throw ApiError(status: 0, code: "not_configured")
            }
            let back = try await webAuth.authenticate(using: url, callbackURLScheme: "augmentlab", preferredBrowserSession: .shared)
            switch AccountAuth.readCallback(back) {
            case .ticket(let ticket):
                try await signIn(account.api.request("POST", "/v1/auth/ticket", body: ["ticket": ticket, "verifier": verifier]))
            case .error(let code):
                throw ApiError(status: 0, code: code)
            case nil:
                throw ApiError(status: 0, code: "google_failed")
            }
        }
    }

    // MARK: - 이메일 코드

    private var emailStep: some View {
        VStack(spacing: Spacing.double) {
            TextField(t("emailPlaceholder"), text: $email)
                .textContentType(.emailAddress)
                .keyboardType(.emailAddress)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
                .submitLabel(.send)
                .onSubmit(send)
                .modifier(AccountFieldStyle())
            Button(action: send) {
                Text(wait > 0 ? t("resendIn").replacingOccurrences(of: "{n}", with: String(wait)) : t("sendCode"))
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .controlSize(.large)
            .disabled(busy || wait > 0 || !trimmedEmail.contains("@"))
        }
    }

    private var codeStep: some View {
        VStack(alignment: .leading, spacing: Spacing.double) {
            Text(t("codeSent").replacingOccurrences(of: "{email}", with: trimmedEmail))
                .rnText(.body).foregroundStyle(palette.text.secondary)
            TextField(t("code"), text: $code)
                .textContentType(.oneTimeCode)
                .keyboardType(.numberPad)
                .focused($codeFocused)
                .modifier(AccountFieldStyle())
                .onChange(of: code) { _, v in
                    let digits = String(v.filter(\.isNumber).prefix(6))
                    if digits != v { code = digits }
                    // 6자리가 차면 바로 확인(자동 채우기 포함)
                    if digits.count == 6 && !busy { verify(digits) }
                }
            Button { verify(code) } label: {
                Text(t("verify")).frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .controlSize(.large)
            .disabled(busy || code.count != 6)
            HStack {
                Button(t("changeEmail")) { step = .email; error = nil }
                Spacer()
                Button(wait > 0 ? t("resendIn").replacingOccurrences(of: "{n}", with: String(wait)) : t("resend"), action: send)
                    .disabled(busy || wait > 0)
            }
            .rnText(.label)
        }
        .onAppear { codeFocused = true }
    }

    private func send() {
        guard !busy, wait == 0, trimmedEmail.contains("@") else { return }
        run {
            do {
                try await account.api.send("POST", "/v1/auth/email/start", body: ["email": trimmedEmail, "locale": settings.locale.rawValue])
            } catch let e as ApiError {
                if let n = e.retryAfter { wait = n }
                throw e
            }
            step = .code
            code = ""
            wait = Self.resendSeconds
        }
    }

    private func verify(_ value: String) {
        run {
            let body = ["email": trimmedEmail, "code": value, "platform": "ios"]
            try await signIn(account.api.request("POST", "/v1/auth/email/verify", body: body))
        }
    }

    // MARK: -

    private func signIn(_ session: AccountSession) async throws {
        account.signIn(session)
        dismiss()
    }

    /// 한 번에 하나. 취소(Apple·Google 창 닫기)는 조용히
    private func run(_ task: @escaping () async throws -> Void) {
        guard !busy else { return }
        busy = true
        error = nil
        Task {
            do {
                try await task()
            } catch let e as ASAuthorizationError where e.code == .canceled {
            } catch let e as ASWebAuthenticationSessionError where e.code == .canceledLogin {
            } catch {
                self.error = accountErrorText(t, error)
            }
            busy = false
        }
    }
}

/// Apple·Google 버튼과 입력칸 높이(Apple 버튼 기본 높이)
private let accountControlHeight: CGFloat = 50

/// 이메일·코드 입력칸
private struct AccountFieldStyle: ViewModifier {
    @Environment(\.palette) private var palette

    func body(content: Content) -> some View {
        content
            .rnText(.body)
            .padding(.horizontal, Spacing.double)
            .frame(minHeight: accountControlHeight)
            .background(palette.surface.raised, in: Radius.shape(Radius.md))
            .overlay(Radius.shape(Radius.md).strokeBorder(palette.border.default))
    }
}
