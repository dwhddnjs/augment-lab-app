import CryptoKit
import Foundation
import Security

/// 로그인 순수 부분(spec/auth.md §3·§4) — PKCE verifier·challenge, 애플 nonce, 구글 시작 주소, 콜백 읽기.
/// 웹 `google.ts`·서버 `pkce.ts`와 같은 규칙. Foundation만 써서 swiftc 한 줄로 따로 돌려 볼 수 있다(진행 기록).
enum AccountAuth {
    /// 32바이트 난수 → base64url 43자. 구글 verifier·애플 nonce 원문 둘 다
    static func randomToken() -> String {
        var bytes = [UInt8](repeating: 0, count: 32)
        _ = SecRandomCopyBytes(kSecRandomDefault, bytes.count, &bytes)
        return base64url(Data(bytes))
    }

    /// base64url(sha256(verifier)) — RFC 7636 S256
    static func challenge(_ verifier: String) -> String { base64url(Data(SHA256.hash(data: Data(verifier.utf8)))) }

    /// 애플 요청에 넣는 값 = sha256(nonce 원문) hex. 서버가 토큰의 nonce와 비교한다
    static func nonceHash(_ raw: String) -> String { SHA256.hash(data: Data(raw.utf8)).map { String(format: "%02x", $0) }.joined() }

    static func googleStartURL(api: URL, challenge: String) -> URL? {
        var c = URLComponents(string: api.absoluteString.replacingOccurrences(of: #"/+$"#, with: "", options: .regularExpression) + "/v1/auth/google/start")
        c?.queryItems = [URLQueryItem(name: "platform", value: "ios"), URLQueryItem(name: "challenge", value: challenge)]
        return c?.url
    }

    enum Callback: Equatable { case ticket(String), error(String) }

    /// `augmentlab://auth?ticket=…` / `?error=…`. 둘 다 없으면 nil
    static func readCallback(_ url: URL) -> Callback? {
        let items = URLComponents(url: url, resolvingAgainstBaseURL: false)?.queryItems ?? []
        if let t = items.first(where: { $0.name == "ticket" })?.value, !t.isEmpty { return .ticket(t) }
        if let e = items.first(where: { $0.name == "error" })?.value, !e.isEmpty { return .error(e) }
        return nil
    }

    private static func base64url(_ d: Data) -> String {
        d.base64EncodedString().replacingOccurrences(of: "+", with: "-").replacingOccurrences(of: "/", with: "_")
            .replacingOccurrences(of: "=", with: "")
    }
}
