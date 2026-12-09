import AugmentCore
import Observation

/// 빌드 동기화 — 스텁(I-70). I-72가 채운다(spec/sync.md): 바뀌면 2초 뒤·앞으로 나올 때·뒤로 갈 때 못 보낸 게 있으면.
/// AugmentLabApp이 만들고 scenePhase를 넘긴다. 환경에도 들어가 있다(로그아웃 직전 `flush`).
@MainActor @Observable
final class SyncService {
    @ObservationIgnored private let account: AccountStore
    @ObservationIgnored private let builds: BuildStore

    init(account: AccountStore, builds: BuildStore) {
        self.account = account
        self.builds = builds
    }

    func start() {}
    func onBuildsChanged() {}
    func onForeground() {}
    func onBackground() {}
    /// 지금 한 번 동기화하고 끝날 때까지(로그아웃 직전 등)
    func flush() async {}
    /// 로그아웃·다른 계정 — 동기화 기록 비우기
    func reset() {}
}
