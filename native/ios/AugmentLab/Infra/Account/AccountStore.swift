import Foundation
import Observation

// 계정 상태(spec/auth.md §1·§6). 토큰은 키체인(SessionKeychain), 동기화 기록은 UserDefaults `sync:state`.
// 로그아웃·401·탈퇴 모두 빌드는 남기고 세션·`sync:state`만 지운다.

struct AccountUser: Codable, Equatable {
    let id: String
    let email: String
}

/// 로그인 응답(spec/api.md §2) 그대로
struct AccountSession: Codable, Equatable {
    let token: String
    let expiresAt: String
    let user: AccountUser
}

enum AccountState: Equatable {
    /// `expired`: 401로 풀렸다 — "다시 로그인해 주세요"를 한 번 보여 주고 `dismissExpired()`
    case signedOut(expired: Bool)
    case signedIn(AccountUser)
}

@MainActor @Observable
final class AccountStore {
    static let syncStateKey = "sync:state"

    private(set) var state: AccountState
    @ObservationIgnored private var session: AccountSession?
    @ObservationIgnored private let defaults: UserDefaults
    /// 이 계정 토큰을 다는 API 클라이언트. I-71·I-72는 이것만 쓴다
    @ObservationIgnored private(set) lazy var api = ApiClient(
        baseURL: ApiConfig.baseURL,
        token: { [weak self] in self?.token },
        onUnauthorized: { [weak self] in self?.clear(expired: true) }
    )

    /// 부팅 때 키체인에서 복원
    init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
        let restored = SessionKeychain.read().flatMap { try? JSONDecoder().decode(AccountSession.self, from: $0) }
        session = restored
        state = restored.map { .signedIn($0.user) } ?? .signedOut(expired: false)
    }

    var token: String? { session?.token }

    func signIn(_ session: AccountSession) {
        if let data = try? JSONEncoder().encode(session) { SessionKeychain.write(data) }
        self.session = session
        state = .signedIn(session.user)
    }

    /// local = 서버에 안 알림. 아니면 `POST /v1/auth/logout`(실패해도 진행). 마지막 동기화는 부르는 쪽(I-72 `flush`)이 먼저
    func signOut(local: Bool = false) async {
        if !local, token != nil { _ = try? await api.send("POST", "/v1/auth/logout") }
        clear(expired: false)
    }

    /// `DELETE /v1/me` → 성공하면 로컬 로그아웃. 실패면 ApiError를 던지고 그대로
    func deleteAccount() async throws {
        try await api.send("DELETE", "/v1/me")
        clear(expired: false)
    }

    func dismissExpired() {
        if case .signedOut = state { state = .signedOut(expired: false) }
    }

    private func clear(expired: Bool) {
        SessionKeychain.delete()
        defaults.removeObject(forKey: Self.syncStateKey)
        session = nil
        state = .signedOut(expired: expired)
    }
}
