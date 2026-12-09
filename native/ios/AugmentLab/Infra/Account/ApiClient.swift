import Foundation

// 서버 API(spec/api.md §0·§2) — URLSession + Bearer. 오류는 ApiError, 401이면 로컬 로그아웃.

/// status 0 = 서버에 닿지 못함(`network`) 또는 주소 없음(`not_configured`). 429면 `retryAfter`초
struct ApiError: Error, Equatable {
    let status: Int
    let code: String
    var retryAfter: Int?

    /// 응답 → 오류. 본문이 `{error:{code}}`가 아니면 `http_<status>`
    static func parse(status: Int, body: Data, retryAfter: String?) -> ApiError {
        struct Body: Decodable { struct Inner: Decodable { let code: String }; let error: Inner }
        let code = (try? JSONDecoder().decode(Body.self, from: body))?.error.code ?? "http_\(status)"
        let wait = retryAfter.flatMap { Int($0.trimmingCharacters(in: .whitespaces)) }.flatMap { status == 429 && $0 > 0 ? $0 : nil }
        return ApiError(status: status, code: code, retryAfter: wait)
    }
}

/// 서버 주소 — Info.plist `API_URL`. DEBUG는 스킴 환경 변수 `API_URL`이 있으면 그것(로컬 서버 확인용). 비어 있으면 nil
enum ApiConfig {
    static var baseURL: URL? {
        #if DEBUG
        if let env = ProcessInfo.processInfo.environment["API_URL"], !env.isEmpty { return URL(string: env) }
        #endif
        guard let s = Bundle.main.object(forInfoDictionaryKey: "API_URL") as? String, !s.isEmpty else { return nil }
        return URL(string: s)
    }
}

/// 서버 API. Bearer는 `token()`이 주는 지금 토큰. 받은 401이 **보낸 토큰 = 지금 토큰**일 때만 `onUnauthorized`
/// (요청 도중 다른 계정으로 바뀌었으면 새 세션을 지우지 않는다).
///
///     let session: AccountSession = try await api.request("POST", "/v1/auth/email/verify", body: req)
@MainActor
final class ApiClient {
    private let baseURL: URL?
    private let token: () -> String?
    private let onUnauthorized: () -> Void
    private let urlSession: URLSession

    init(baseURL: URL?, token: @escaping () -> String?, onUnauthorized: @escaping () -> Void, urlSession: URLSession = .shared) {
        self.baseURL = baseURL
        self.token = token
        self.onUnauthorized = onUnauthorized
        self.urlSession = urlSession
    }

    /// 본문을 그대로(204면 빈 Data)
    @discardableResult
    func send(_ method: String, _ path: String, body: (any Encodable)? = nil) async throws -> Data {
        guard let baseURL, let url = URL(string: baseURL.absoluteString.trimmingSuffix("/") + path) else {
            throw ApiError(status: 0, code: "not_configured")
        }
        var req = URLRequest(url: url, timeoutInterval: 30)
        req.httpMethod = method
        req.setValue("application/json", forHTTPHeaderField: "Accept")
        let sent = token()
        if let sent { req.setValue("Bearer \(sent)", forHTTPHeaderField: "Authorization") }
        if let body {
            req.setValue("application/json", forHTTPHeaderField: "Content-Type")
            req.httpBody = try JSONEncoder().encode(body)
        }
        let data: Data
        let response: URLResponse
        do {
            (data, response) = try await urlSession.data(for: req)
        } catch {
            throw ApiError(status: 0, code: "network")
        }
        let status = (response as? HTTPURLResponse)?.statusCode ?? 0
        if status == 401, let sent, token() == sent { onUnauthorized() }
        guard (200..<300).contains(status) else {
            throw ApiError.parse(status: status, body: data, retryAfter: (response as? HTTPURLResponse)?.value(forHTTPHeaderField: "Retry-After"))
        }
        return data
    }

    func request<T: Decodable>(_ method: String, _ path: String, body: (any Encodable)? = nil) async throws -> T {
        try JSONDecoder().decode(T.self, from: try await send(method, path, body: body))
    }
}

private extension String {
    func trimmingSuffix(_ s: String) -> String {
        var r = self
        while r.hasSuffix(s) { r.removeLast(s.count) }
        return r
    }
}
