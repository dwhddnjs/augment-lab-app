import CryptoKit
import Foundation

/// 받아 둔 게임 데이터 릴리스(spec/data-release.md §1·§2). 웹 배포가 `/data/v1/`에 발행한 15개 파일을
/// 앱이 뒤에서 받아 두었다가 **다음 실행 때** 바꿔 끼운다. 있으면 그 데이터, 없으면 nil(→ 번들).
public enum DataRelease {
    /// 발행 주소. 매니페스트의 `path`(`/data/v1/<sha>.json`)는 여기에 붙는다
    public static let origin = URL(string: "https://augmentlab.pages.dev")!
    public static let manifestURL = origin.appending(path: "data/v1/manifest.json")

    /// 앱이 읽는 파일 전부(웹 `emit-data-release.ts` `DATA_FILES`와 같다). 하나라도 없으면 받지 않는다
    public static let fileNames = [
        "aram-item-ids.json", "augments.en.json", "augments.ko.json", "champion-spells.en.json", "champion-spells.ko.json",
        "champions.en.json", "champions.ko.json", "headliners.en.json", "headliners.ko.json", "items.en.json", "items.ko.json",
        "tierlist-items.en.json", "tierlist-items.ko.json", "tierlist.json", "version.json",
    ]

    public struct Manifest: Codable, Equatable, Sendable {
        public struct File: Codable, Equatable, Sendable {
            public var sha256: String
            public var size: Int
            public var path: String
        }

        public var format: Int
        public var releaseId: String
        public var files: [String: File]
    }

    public enum Key {
        public static let active = "release:active"
        public static let checkedAt = "release:checkedAt"
        public static let appBuild = "release:appBuild"
        public static let boots = "release:boots"
        public static let bad = "release:bad"
    }

    public enum InstallError: Error, Equatable { case missing(String), mismatch(String) }

    /// 저장 위치·작은 값 저장소·지금 앱 빌드 번호. 테스트는 임시 폴더·메모리 저장소로 바꿔 끼운다
    public struct Env {
        public var root: URL
        public var store: KeyValueStore
        public var appBuild: String

        public init(root: URL, store: KeyValueStore, appBuild: String) {
            self.root = root
            self.store = store
            self.appBuild = appBuild
        }

        public static var live: Env {
            Env(
                root: URL.applicationSupportDirectory.appending(path: "DataRelease"),
                store: UserDefaultsStore(),
                appBuild: Bundle.main.object(forInfoDictionaryKey: "CFBundleVersion") as? String ?? "0"
            )
        }

        func get(_ key: String) -> String? { (try? store.get(key)) ?? nil }
        func set(_ key: String, _ value: String?) {
            if let value { try? store.set(key, value) } else { try? store.remove(key) }
        }
        func folder(_ id: String) -> URL { root.appending(path: id, directoryHint: .isDirectory) }
    }

    public static func sha256Hex(_ data: Data) -> String {
        SHA256.hash(data: data).map { String(format: "%02x", $0) }.joined()
    }

    /// 크래시 카운터는 실행 한 번에 한 번만 센다(로케일을 바꿔 다시 load해도 늘지 않게)
    private static let bootLock = NSLock()
    nonisolated(unsafe) private static var countedRelease: String?

    // MARK: - 부팅 때 고르기 (§2.4)

    public static func load(locale: AppLocale) -> GameData? { load(locale: locale, env: .live) }

    public static func load(locale: AppLocale, env: Env) -> GameData? {
        guard let active = env.get(Key.active) else { return nil }
        // 앱이 업데이트됨 → 새 번들이 이긴다
        if env.get(Key.appBuild) != env.appBuild {
            discardAll(env)
            return nil
        }
        let first = bootLock.withLock { () -> Bool in
            defer { countedRelease = active }
            return countedRelease != active
        }
        if first {
            let boots = Int(env.get(Key.boots) ?? "") ?? 0
            if boots >= 2 { // 연속으로 실행 직후 죽었다 → 이 릴리스를 버리고 다시 받지 않는다
                env.set(Key.bad, active)
                discard(active, env)
                return nil
            }
            env.set(Key.boots, String(boots + 1))
        }
        do {
            let dir = env.folder(active)
            return try GameData(locale: locale) { dir.appending(path: $0) }
        } catch {
            discard(active, env)
            return nil
        }
    }

    /// 앱이 10초 살아 있었다 → 크래시 카운터를 풀고, 지금 릴리스가 아닌 옛 폴더를 지운다
    public static func markHealthy(env: Env = .live) {
        env.set(Key.boots, "0")
        let keep = env.get(Key.active)
        let names = (try? FileManager.default.contentsOfDirectory(atPath: env.root.path)) ?? []
        for name in names where name != keep {
            try? FileManager.default.removeItem(at: env.root.appending(path: name))
        }
    }

    // MARK: - 언제 확인하나 (§2.2)

    /// 앞으로 나올 때 — 마지막 확인이 24시간보다 오래됐으면
    public static func shouldCheck(now: Date = Date(), env: Env = .live) -> Bool {
        guard let raw = env.get(Key.checkedAt), let last = ISO8601DateFormatter().date(from: raw) else { return true }
        return now.timeIntervalSince(last) >= 24 * 3600
    }

    public static func markChecked(now: Date = Date(), env: Env = .live) {
        env.set(Key.checkedAt, ISO8601DateFormatter().string(from: now))
    }

    // MARK: - 받기 (§2.3)

    /// 받을 필요가 있나 — format이 1이고, 지금 것·버린 것과 다르면
    public static func wants(_ m: Manifest, env: Env) -> Bool {
        m.format == 1 && m.releaseId != env.get(Key.active) && m.releaseId != env.get(Key.bad)
    }

    /// 15개를 받아 크기·sha256 확인 → 임시 폴더 → 두 로케일 디코드 → `beforeActivate`(프리웜) → 이름 바꾸기 → `release:active`.
    /// 지금 실행 중인 데이터는 건드리지 않는다 — 다음 콜드 스타트에 적용된다. 실패하면 임시 폴더를 지우고 던진다
    public static func install(
        _ m: Manifest, env: Env, fetch: (String) async throws -> Data, beforeActivate: (GameData) async -> Void = { _ in }
    ) async throws {
        let fm = FileManager.default
        let tmp = env.folder("\(m.releaseId).tmp")
        try? fm.removeItem(at: tmp)
        try fm.createDirectory(at: tmp, withIntermediateDirectories: true)
        do {
            for name in fileNames {
                guard let file = m.files[name] else { throw InstallError.missing(name) }
                let data = try await fetch(file.path)
                guard data.count == file.size, sha256Hex(data) == file.sha256 else { throw InstallError.mismatch(name) }
                try data.write(to: tmp.appending(path: name), options: .atomic)
            }
            // GameData 생성자가 그대로 검증기다 — 두 로케일 모두(로케일을 바꿔도 같은 폴더에서 읽는다)
            var current: GameData?
            for locale in AppLocale.allCases {
                let data = try GameData(locale: locale) { tmp.appending(path: $0) }
                if locale == .ko { current = data }
            }
            if let current { await beforeActivate(current) }
            let dest = env.folder(m.releaseId)
            try? fm.removeItem(at: dest)
            try fm.moveItem(at: tmp, to: dest)
            var root = env.root
            var values = URLResourceValues()
            values.isExcludedFromBackup = true
            try? root.setResourceValues(values)
        } catch {
            try? fm.removeItem(at: tmp)
            throw error
        }
        env.set(Key.active, m.releaseId)
        env.set(Key.appBuild, env.appBuild)
        env.set(Key.boots, "0")
    }

    private static func discard(_ id: String, _ env: Env) {
        try? FileManager.default.removeItem(at: env.folder(id))
        env.set(Key.active, nil)
    }

    private static func discardAll(_ env: Env) {
        try? FileManager.default.removeItem(at: env.root)
        for key in [Key.active, Key.appBuild, Key.boots] { env.set(key, nil) }
    }
}
