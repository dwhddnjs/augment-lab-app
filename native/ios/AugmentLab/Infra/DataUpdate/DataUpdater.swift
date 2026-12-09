import AugmentCore
import Foundation

/// 새 게임 데이터 릴리스를 뒤에서 받아 두기(spec/data-release.md §2.2·§2.3). 받은 건 **다음 콜드 스타트**에 쓰인다
/// (`DataRelease.load` — 지금 실행 중인 화면은 바꾸지 않는다). 확인: 부팅 5초 뒤, 앞으로 나올 때 24시간이 지났으면.
/// manifest는 `no-cache`라 URLSession 기본 캐시가 ETag로 재검증한다(안 바뀌면 304, 수백 바이트).
@MainActor
final class DataUpdater {
    private var checking = false

    func start() {
        Task {
            try? await Task.sleep(for: .seconds(5))
            check()
        }
        // 10초 살아 있으면 크래시 카운터를 풀고 옛 릴리스 폴더를 지운다
        Task.detached(priority: .utility) {
            try? await Task.sleep(for: .seconds(10))
            DataRelease.markHealthy()
        }
    }

    func onForeground() {
        if DataRelease.shouldCheck() { check() }
    }

    private func check() {
        guard !checking else { return }
        checking = true
        Task.detached(priority: .utility) {
            await Self.fetchAndInstall()
            await MainActor.run { self.checking = false }
        }
    }

    /// 메인 스레드 밖 — 15개 받기·sha256·두 로케일 디코드가 무겁다. 실패는 조용히(번들·지금 릴리스로 계속)
    nonisolated private static func fetchAndInstall() async {
        DataRelease.markChecked()
        do {
            let manifest = try JSONDecoder().decode(DataRelease.Manifest.self, from: try await get(DataRelease.manifestURL))
            let env = DataRelease.Env.live
            guard DataRelease.wants(manifest, env: env) else { return }
            try await DataRelease.install(
                manifest, env: env,
                fetch: { try await get(DataRelease.origin.appending(path: $0)) },
                beforeActivate: { await PrewarmService.prepare(data: $0) }
            )
        } catch {}
    }

    nonisolated private static func get(_ url: URL) async throws -> Data {
        let (data, response) = try await URLSession.shared.data(from: url)
        guard (response as? HTTPURLResponse)?.statusCode == 200 else { throw URLError(.badServerResponse) }
        return data
    }
}
