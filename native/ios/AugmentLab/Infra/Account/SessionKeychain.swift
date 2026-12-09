import Foundation
import Security

/// 세션 보관(spec/auth.md §1) — 키체인 generic password, service `com.augmentlab.session`, 첫 잠금 해제 뒤·이 기기만.
/// 값은 Session JSON 그대로. iCloud 키체인·백업으로 다른 기기에 가지 않는다.
enum SessionKeychain {
    private static let base: [String: Any] = [
        kSecClass as String: kSecClassGenericPassword,
        kSecAttrService as String: "com.augmentlab.session",
        kSecAttrAccount as String: "session",
    ]

    static func read() -> Data? {
        var q = base
        q[kSecReturnData as String] = true
        q[kSecMatchLimit as String] = kSecMatchLimitOne
        var out: AnyObject?
        return SecItemCopyMatching(q as CFDictionary, &out) == errSecSuccess ? out as? Data : nil
    }

    @discardableResult
    static func write(_ data: Data) -> Bool {
        let attrs: [String: Any] = [kSecValueData as String: data, kSecAttrAccessible as String: kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly]
        if SecItemUpdate(base as CFDictionary, attrs as CFDictionary) == errSecSuccess { return true }
        return SecItemAdd(base.merging(attrs) { $1 } as CFDictionary, nil) == errSecSuccess
    }

    static func delete() {
        SecItemDelete(base as CFDictionary)
    }
}
