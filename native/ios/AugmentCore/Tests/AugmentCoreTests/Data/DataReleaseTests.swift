import Foundation
import Testing
@testable import AugmentCore

/// I-73: 받아 둔 릴리스(spec data-release.md §2). 저장소 data/*.json을 "발행본"으로 써서 받기·고르기를 돌린다
@Suite(.serialized)
struct DataReleaseTests {
    let root = FileManager.default.temporaryDirectory.appending(path: "dr-\(UUID().uuidString)")
    let store = MemoryKeyValueStore()
    var env: DataRelease.Env { DataRelease.Env(root: root, store: store, appBuild: "42") }

    /// 저장소 data/ → 매니페스트 + 경로별 바이트
    static func release(_ id: String) -> (DataRelease.Manifest, [String: Data]) {
        var files: [String: DataRelease.Manifest.File] = [:]
        var blobs: [String: Data] = [:]
        for name in DataRelease.fileNames {
            let data = try! Data(contentsOf: RepoData.root.appending(path: "data/\(name)"))
            let sha = DataRelease.sha256Hex(data)
            files[name] = .init(sha256: sha, size: data.count, path: "/data/v1/\(sha).json")
            blobs["/data/v1/\(sha).json"] = data
        }
        return (DataRelease.Manifest(format: 1, releaseId: id, files: files), blobs)
    }

    func install(_ id: String, tamper: Bool = false) async throws {
        let (m, blobs) = Self.release(id)
        try await DataRelease.install(m, env: env) { path in
            var d = blobs[path]!
            if tamper && path == m.files["items.ko.json"]!.path { d[d.startIndex] = UInt8(ascii: " ") }
            return d
        }
    }

    @Test func decodesManifestIgnoringExtraFields() throws {
        let json = #"{"format":1,"releaseId":"691b5536a1c2","publishedAt":"x","patch":"26.24","ddragonVersion":"16.24.1","files":{"version.json":{"sha256":"ab","size":3,"path":"/data/v1/ab.json"}}}"#
        let m = try JSONDecoder().decode(DataRelease.Manifest.self, from: Data(json.utf8))
        #expect(m.releaseId == "691b5536a1c2")
        #expect(m.files["version.json"]?.size == 3)
        #expect(DataRelease.fileNames.count == 15)
    }

    @Test func installThenLoadBothLocales() async throws {
        let (m, _) = Self.release("r-ok")
        #expect(DataRelease.wants(m, env: env))
        var prepared: AppLocale?
        let (_, blobs) = Self.release("r-ok")
        try await DataRelease.install(m, env: env, fetch: { blobs[$0]! }, beforeActivate: { prepared = $0.locale })
        #expect(prepared == .ko)
        #expect(store.values[DataRelease.Key.active] == "r-ok")
        #expect(store.values[DataRelease.Key.appBuild] == "42")
        #expect(!DataRelease.wants(m, env: env))
        #expect(!FileManager.default.fileExists(atPath: root.appending(path: "r-ok.tmp").path))
        let ko = try #require(DataRelease.load(locale: .ko, env: env))
        let en = try #require(DataRelease.load(locale: .en, env: env))
        #expect(ko.augments.count == en.augments.count)
        #expect(store.values[DataRelease.Key.boots] == "1", "로케일을 바꿔 다시 읽어도 한 번만 센다")
    }

    @Test func hashMismatchRejectsAndCleansUp() async throws {
        await #expect(throws: DataRelease.InstallError.mismatch("items.ko.json")) { try await install("r-bad-hash", tamper: true) }
        #expect(store.values[DataRelease.Key.active] == nil)
        #expect(!FileManager.default.fileExists(atPath: root.appending(path: "r-bad-hash.tmp").path))
    }

    @Test func missingFileRejects() async throws {
        var (m, blobs) = Self.release("r-missing")
        m.files["tierlist.json"] = nil
        await #expect(throws: DataRelease.InstallError.missing("tierlist.json")) {
            try await DataRelease.install(m, env: env) { blobs[$0]! }
        }
    }

    @Test func appUpdateDiscardsRelease() async throws {
        try await install("r-update")
        let updated = DataRelease.Env(root: root, store: store, appBuild: "43")
        #expect(DataRelease.load(locale: .ko, env: updated) == nil)
        #expect(store.values[DataRelease.Key.active] == nil)
        #expect(!FileManager.default.fileExists(atPath: root.path))
    }

    @Test func crashLoopMarksBad() async throws {
        let (m, _) = Self.release("r-crash")
        try await install("r-crash")
        store.values[DataRelease.Key.boots] = "2"
        #expect(DataRelease.load(locale: .ko, env: env) == nil)
        #expect(store.values[DataRelease.Key.bad] == "r-crash")
        #expect(store.values[DataRelease.Key.active] == nil)
        #expect(!DataRelease.wants(m, env: env), "버린 릴리스는 다시 받지 않는다")
    }

    @Test func brokenFileFallsBackToBundle() async throws {
        try await install("r-broken")
        try Data("{".utf8).write(to: root.appending(path: "r-broken/augments.ko.json"))
        #expect(DataRelease.load(locale: .ko, env: env) == nil)
        #expect(store.values[DataRelease.Key.active] == nil)
    }

    @Test func markHealthyResetsBootsAndRemovesOldFolders() async throws {
        try await install("r-old")
        try await install("r-new")
        store.values[DataRelease.Key.boots] = "1"
        DataRelease.markHealthy(env: env)
        #expect(store.values[DataRelease.Key.boots] == "0")
        #expect(!FileManager.default.fileExists(atPath: root.appending(path: "r-old").path))
        #expect(FileManager.default.fileExists(atPath: root.appending(path: "r-new").path))
    }

    @Test func checkEvery24Hours() {
        let t = Date(timeIntervalSince1970: 1_800_000_000)
        #expect(DataRelease.shouldCheck(now: t, env: env))
        DataRelease.markChecked(now: t, env: env)
        #expect(!DataRelease.shouldCheck(now: t.addingTimeInterval(23 * 3600), env: env))
        #expect(DataRelease.shouldCheck(now: t.addingTimeInterval(24 * 3600), env: env))
    }

    @Test func formatOtherThanOneIsIgnored() {
        var (m, _) = Self.release("r-v2")
        m.format = 2
        #expect(!DataRelease.wants(m, env: env))
    }
}

struct AugmentIconURLTests {
    @Test func iconUrlGoesFirstOnlyWhenPresent() throws {
        let path = "/lol-game-data/assets/ASSETS/UX/Kiwi/Augments/Icons/BrandNew_small.png"
        let before = CDN.augmentImageURLs(path)
        let json = #"[{"id":"brandnew","name":"n","description":"d","rarity":"gold","iconPath":"\#(path)","iconUrl":"https://augmentlab.pages.dev/data/v1/img/brandnew.png","modes":["aram"]},{"id":"x","name":"n","description":"d","rarity":"gold","iconPath":"/a/Other_small.png","modes":[]}]"#
        let augments = try JSONDecoder().decode([Augment].self, from: Data(json.utf8))
        CDN.registerAugmentIconURLs(augments)
        #expect(CDN.augmentImageURLs(path) == [URL(string: "https://augmentlab.pages.dev/data/v1/img/brandnew.png")!] + before)
        #expect(CDN.augmentImageURLs("/a/Other_small.png").count == 3)
        #expect(augments[1].iconUrl == nil)
    }
}
