import Foundation

// 빌드 동기화 순수 함수(spec sync.md §3) — 저장소·네트워크 없음. 웹·Android와 같은 시나리오 표(sync-cases.json)로 검사한다.

/// `sync:state` — 서버와 마지막으로 맞춘 빌드 id 집합
public struct SyncState: Codable, Equatable, Sendable {
    public var userId: String
    public var cursor: Int
    public var synced: [String]

    public init(userId: String, cursor: Int = 0, synced: [String] = []) {
        self.userId = userId
        self.cursor = cursor
        self.synced = synced
    }

    /// 원문 → 상태. 없거나 깨졌으면 nil
    public static func parse(_ raw: String?) -> SyncState? {
        guard let raw else { return nil }
        return try? JSONDecoder().decode(SyncState.self, from: Data(raw.utf8))
    }

    public var stringified: String {
        String(decoding: (try? JSONEncoder().encode(self)) ?? Data(), as: UTF8.self)
    }
}

public struct SyncRequest: Equatable, Sendable {
    public var cursor: Int
    public var puts: [SavedBuild]
    public var dels: [String]

    /// `POST /v1/sync` 본문 — 빌드는 저장 원문 그대로(모르는 필드 포함)
    public var body: JSONValue {
        .object(["cursor": .number(Double(cursor)), "puts": .array(puts.map(\.json)), "dels": .array(dels.map(JSONValue.string))])
    }
}

public struct SyncResponse: Decodable, Equatable, Sendable {
    public struct Change: Decodable, Equatable, Sendable {
        public var id: String
        public var build: JSONValue?
        public var deleted: Bool?
        public init(id: String, build: JSONValue? = nil, deleted: Bool? = nil) {
            self.id = id
            self.build = build
            self.deleted = deleted
        }
    }

    public struct Rejected: Decodable, Equatable, Sendable {
        public var id: String
        public var code: String
    }

    public var cursor: Int
    public var changes: [Change]
    public var rejected: [Rejected]
    public var reset: Bool

    public init(cursor: Int, changes: [Change], rejected: [Rejected] = [], reset: Bool = false) {
        self.cursor = cursor
        self.changes = changes
        self.rejected = rejected
        self.reset = reset
    }
}

public enum SyncPrepared: Equatable, Sendable {
    case skip
    case send(SyncRequest, more: Bool, state: SyncState)
}

public struct SyncApplied: Equatable, Sendable {
    public var puts: [SavedBuild]
    public var dels: [String]
    public var state: SyncState
    public var again: Bool
}

public enum SyncLogic {
    /// 로컬과 synced를 비교해 보낼 것을 만든다(§3.1). 깨진 저장소는 "전부 지움"으로 읽지 않고 서버에서 전부 받는다
    public static func prepare(
        builds: [SavedBuild], readFailed: Bool, corrupt: Bool, state: SyncState?, userId: String, maxPuts: Int = 200
    ) -> SyncPrepared {
        let base = state?.userId == userId ? state! : SyncState(userId: userId)
        if readFailed { return .skip }
        if corrupt { return .send(SyncRequest(cursor: 0, puts: [], dels: []), more: false, state: SyncState(userId: userId)) }
        let synced = Set(base.synced)
        let local = Set(builds.map(\.id))
        let pending = builds.filter { !synced.contains($0.id) }
        let request = SyncRequest(cursor: base.cursor, puts: Array(pending.prefix(maxPuts)), dels: base.synced.filter { !local.contains($0) })
        return .send(request, more: pending.count > maxPuts, state: base)
    }

    /// 응답 → 로컬에 합칠 것과 새 상태(§3.2). localNow = 응답을 받은 뒤 다시 읽은 로컬 id
    public static func apply(
        state: SyncState, sentPuts: [String], sentDels: [String], more: Bool, response: SyncResponse, localNow: [String]
    ) -> SyncApplied {
        if response.reset { return SyncApplied(puts: [], dels: [], state: SyncState(userId: state.userId), again: true) }
        let before = Set(state.synced)
        let local = Set(localNow)
        var synced = state.synced
        var seen = before
        func add(_ id: String) { if seen.insert(id).inserted { synced.append(id) } }
        func drop(_ id: String) { if seen.remove(id) != nil { synced.removeAll { $0 == id } } }
        sentPuts.forEach(add) // 거부된 것도 — 무한 재시도 방지
        sentDels.forEach(drop)

        var puts: [SavedBuild] = []
        var dels: [String] = []
        for c in response.changes {
            if c.deleted == true {
                if local.contains(c.id) { dels.append(c.id) }
                drop(c.id)
                continue
            }
            // 이 앱이 못 읽는 빌드 — 받지도, synced에 넣지도 않는다
            guard case .object(let o)? = c.build, let build = SavedBuild(json: o), build.id == c.id else { continue }
            if !local.contains(c.id) && before.contains(c.id) { continue } // 요청 뒤 사용자가 지움 → 다음 sync가 지운다
            if !local.contains(c.id) { puts.append(build) }
            add(c.id)
        }
        return SyncApplied(puts: puts, dels: dels, state: SyncState(userId: state.userId, cursor: response.cursor, synced: synced), again: more)
    }
}
