import AugmentCore
import Foundation
import Observation
import UIKit

/// 빌드 동기화(spec/sync.md §3.3·§4). 로그인 중에만 돈다: 로그인 직후·부팅 때 바로, 빌드가 바뀌면 2초 뒤(보낼 게 있을 때만),
/// 앞으로 나오면 마지막 sync 뒤 30초가 지났을 때, 뒤로 가면 보낼 게 있을 때만 `beginBackgroundTask`로.
/// 한 번에 하나 — 도는 중의 계기는 끝난 뒤 한 번으로 합친다. AugmentLabApp이 만들고 scenePhase를 넘긴다(환경에도 있다).
@MainActor @Observable
final class SyncService {
    @ObservationIgnored private let account: AccountStore
    @ObservationIgnored private let builds: BuildStore
    @ObservationIgnored private let defaults: UserDefaults
    @ObservationIgnored private var running: Task<Void, Never>?
    /// 도는 중 들어온 계기. true = 보낼 게 없어도 보낸다
    @ObservationIgnored private var queued: Bool?
    @ObservationIgnored private var debounce: Task<Void, Never>?
    @ObservationIgnored private var blockedUntil = Date.distantPast
    @ObservationIgnored private var lastSyncAt = Date.distantPast
    @ObservationIgnored private var signedInUser: String?

    init(account: AccountStore, builds: BuildStore, defaults: UserDefaults = .standard) {
        self.account = account
        self.builds = builds
        self.defaults = defaults
    }

    func start() {
        observeBuilds()
        observeAccount()
    }

    /// 빌드 저장소가 바뀜 → 2초 디바운스. 자기 merge가 낸 변경은 보낼 게 없어 요청이 안 나간다
    func onBuildsChanged() {
        debounce?.cancel()
        debounce = Task { [weak self] in
            try? await Task.sleep(for: .seconds(2))
            guard !Task.isCancelled else { return }
            self?.run(force: false)
        }
    }

    func onForeground() {
        if Date().timeIntervalSince(lastSyncAt) >= 30 { run(force: true) }
    }

    /// 보낼 게 있을 때만 — 백그라운드 시간을 받아 끝까지 보낸다
    func onBackground() {
        debounce?.cancel()
        guard hasPending() else { return }
        var task = UIBackgroundTaskIdentifier.invalid
        task = UIApplication.shared.beginBackgroundTask(withName: "build-sync") { UIApplication.shared.endBackgroundTask(task) }
        let done = run(force: false)
        Task {
            await done?.value
            UIApplication.shared.endBackgroundTask(task)
        }
    }

    /// 지금 한 번 동기화하고 끝날 때까지(로그아웃 직전 등)
    func flush() async {
        await run(force: true)?.value
    }

    /// 로그아웃·다른 계정 — 동기화 기록 비우기(빌드는 그대로)
    func reset() {
        debounce?.cancel()
        defaults.removeObject(forKey: AccountStore.syncStateKey)
    }

    // MARK: - 실행

    /// 도는 중이면 끝난 뒤 한 번 더. 기다릴 수 있는 Task(지금 도는 것)를 준다
    @discardableResult
    private func run(force: Bool) -> Task<Void, Never>? {
        guard userId != nil, Date() >= blockedUntil else { return running }
        if let running {
            queued = force || (queued ?? false)
            return running
        }
        let task = Task { [weak self] in
            var next: Bool? = force
            while let f = next {
                self?.queued = nil
                await self?.once(force: f)
                next = self?.queued
            }
            self?.running = nil
        }
        running = task
        return task
    }

    private var userId: String? {
        if case .signedIn(let user) = account.state { user.id } else { nil }
    }

    private func readState() -> SyncState? { SyncState.parse(defaults.string(forKey: AccountStore.syncStateKey)) }

    private func prepare(userId: String) -> SyncPrepared {
        let list = builds.load()
        return SyncLogic.prepare(builds: list, readFailed: builds.readFailed, corrupt: builds.corrupt, state: readState(), userId: userId)
    }

    private func hasPending() -> Bool {
        guard let userId, case .send(let req, _, _) = prepare(userId: userId) else { return false }
        return !req.puts.isEmpty || !req.dels.isEmpty
    }

    /// prepare → POST → merge 먼저 → `sync:state`. again이면 곧바로 다시(최대 20번)
    private func once(force: Bool) async {
        for i in 0..<20 {
            guard let userId else { return }
            guard case .send(let req, let more, let base) = prepare(userId: userId) else { return }
            if i == 0 && !force && req.puts.isEmpty && req.dels.isEmpty { return }

            let response: SyncResponse
            do {
                response = try await account.api.request("POST", "/v1/sync", body: req.body)
            } catch let e as ApiError {
                // 네트워크·5xx는 다음 계기에. 429는 Retry-After까지 계기를 무시. 401은 ApiClient가 로컬 로그아웃
                if e.status == 429 { blockedUntil = Date().addingTimeInterval(TimeInterval(e.retryAfter ?? 60)) }
                return
            } catch {
                return
            }
            lastSyncAt = Date()
            guard self.userId == userId else { return } // 도는 사이 로그아웃·다른 계정
            let r = SyncLogic.apply(
                state: base, sentPuts: req.puts.map(\.id), sentDels: req.dels, more: more,
                response: response, localNow: builds.load().map(\.id)
            )
            // 빌드 먼저 — 실패하면 상태를 안 써서 다음 sync가 같은 changes를 다시 받는다
            do { try builds.merge(puts: r.puts, dels: r.dels) } catch { return }
            guard self.userId == userId else { return }
            defaults.set(r.state.stringified, forKey: AccountStore.syncStateKey)
            if !r.again { return }
        }
    }

    // MARK: - 관찰

    private func observeBuilds() {
        withObservationTracking { _ = builds.builds } onChange: { [weak self] in
            Task { @MainActor in
                self?.onBuildsChanged()
                self?.observeBuilds()
            }
        }
    }

    /// 로그인(또는 다른 계정) → 바로 한 번. 로그아웃 → 기록 비우기
    private func observeAccount() {
        let now = userId
        if now != signedInUser {
            signedInUser = now
            if now != nil { run(force: true) } else { reset() }
        }
        withObservationTracking { _ = account.state } onChange: { [weak self] in
            Task { @MainActor in self?.observeAccount() }
        }
    }
}
