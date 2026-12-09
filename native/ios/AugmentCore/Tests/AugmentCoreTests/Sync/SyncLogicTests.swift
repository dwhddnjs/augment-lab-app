import Foundation
import Testing
@testable import AugmentCore

/// 공용 시나리오(spec sync-cases.json) — 웹·Android와 같은 표를 저장소에서 그대로 읽는다
struct SyncLogicTests {
    static let cases: [String: JSONValue] = {
        let url = RepoData.root.appendingPathComponent("docs/migration/spec/sync-cases.json")
        guard case .object(let o)? = JSONValue.parse(try! String(contentsOf: url, encoding: .utf8)) else { fatalError("sync-cases.json") }
        return o
    }()
    static let prepareCases = cases["prepare"]!.array!.map { $0.object! }
    static let applyCases = cases["apply"]!.array!.map { $0.object! }
    static func named(_ list: [[String: JSONValue]], _ name: String) -> [String: JSONValue] { list.first { $0["name"] == .string(name) }! }

    static func build(_ id: String, mode: String = "aram") -> JSONValue {
        .object(["id": .string(id), "mode": .string(mode), "championId": .string("Ahri"), "augmentIds": .array([]),
                 "itemIds": .array([]), "createdAt": .string("2026-12-09T00:00:00.000Z")])
    }
    static func saved(_ id: String) -> SavedBuild { SavedBuild(json: build(id).object!)! }
    static func ids(_ v: JSONValue?) -> [String] { v?.array?.compactMap(\.string) ?? [] }
    static func state(_ v: JSONValue?) -> SyncState? {
        guard let o = v?.object else { return nil }
        return SyncState(userId: o["userId"]!.string!, cursor: Int(o["cursor"]!.number!), synced: ids(o["synced"]))
    }
    static func sorted(_ s: SyncState) -> SyncState { SyncState(userId: s.userId, cursor: s.cursor, synced: s.synced.sorted()) }

    @Test func twentyCases() { #expect(Self.prepareCases.count + Self.applyCases.count == 20) }

    @Test(arguments: prepareCases.map { $0["name"]!.string! })
    func prepare(_ name: String) {
        let c = Self.named(Self.prepareCases, name)
        let local = c["local"]!.object!
        let r = SyncLogic.prepare(
            builds: Self.ids(local["ids"]).map(Self.saved), readFailed: local["readFailed"] == .bool(true),
            corrupt: local["corrupt"] == .bool(true), state: Self.state(c["state"]), userId: c["userId"]!.string!,
            maxPuts: c["maxPuts"]?.number.map { Int($0) } ?? 200
        )
        let e = c["expect"]!.object!
        if e["kind"] == .string("skip") {
            #expect(r == .skip, "\(name)")
            return
        }
        guard case .send(let req, let more, let state) = r else { Issue.record("send여야 한다: \(name)"); return }
        #expect(req.cursor == Int(e["cursor"]!.number!), "\(name)")
        #expect(req.puts.map(\.id) == Self.ids(e["puts"]), "\(name)")
        #expect(req.dels.sorted() == Self.ids(e["dels"]).sorted(), "\(name)")
        #expect(more == (e["more"] == .bool(true)), "\(name)")
        #expect(Self.sorted(state) == Self.sorted(Self.state(e["state"])!), "\(name)")
    }

    @Test(arguments: applyCases.map { $0["name"]!.string! })
    func apply(_ name: String) {
        let c = Self.named(Self.applyCases, name)
        let req = c["request"]!.object!
        let res = c["response"]!.object!
        let changes = res["changes"]!.array!.map { ch -> SyncResponse.Change in
            let o = ch.object!
            let id = o["id"]!.string!
            return o["deleted"] == .bool(true) ? .init(id: id, deleted: true) : .init(id: id, build: Self.build(id, mode: o["mode"]?.string ?? "aram"))
        }
        let rejected = res["rejected"]!.array!.map { r in SyncResponse.Rejected(id: r.object!["id"]!.string!, code: r.object!["code"]!.string!) }
        let response = SyncResponse(cursor: Int(res["cursor"]!.number!), changes: changes, rejected: rejected, reset: res["reset"] == .bool(true))
        let r = SyncLogic.apply(
            state: Self.state(c["state"])!, sentPuts: Self.ids(req["puts"]), sentDels: Self.ids(req["dels"]),
            more: req["more"] == .bool(true), response: response, localNow: Self.ids(c["localNow"])
        )
        let e = c["expect"]!.object!
        #expect(r.puts.map(\.id).sorted() == Self.ids(e["merge"]!.object!["puts"]).sorted(), "\(name)")
        #expect(r.dels.sorted() == Self.ids(e["merge"]!.object!["dels"]).sorted(), "\(name)")
        #expect(Self.sorted(r.state) == Self.sorted(Self.state(e["state"])!), "\(name)")
        #expect(r.again == (e["again"] == .bool(true)), "\(name)")
    }

    @Test func requestBodyKeepsUnknownFields() throws {
        var o = Self.build("b1").object!
        o["future"] = .number(1)
        let req = SyncRequest(cursor: 3, puts: [SavedBuild(json: o)!], dels: ["x"])
        let back = JSONValue.parse(try req.body.stringified())!.object!
        #expect(back["cursor"] == .number(3))
        #expect(back["dels"] == .array([.string("x")]))
        #expect(back["puts"]?.array?.first?.object?["future"] == .number(1))
    }

    @Test func parseState() {
        let s = SyncState(userId: "u", cursor: 3, synced: ["a"])
        #expect(SyncState.parse(s.stringified) == s)
        for raw in [nil, "", "{", "[]", #"{"userId":"u","cursor":"3","synced":[]}"#] { #expect(SyncState.parse(raw) == nil) }
    }

    @Test func decodesServerResponse() throws {
        let json = #"{"cursor":42,"changes":[{"id":"a","build":{"id":"a","mode":"aram","championId":"Ahri","augmentIds":[],"itemIds":[],"createdAt":"x"}},{"id":"b","deleted":true}],"rejected":[{"id":"c","code":"too_large"}],"reset":false}"#
        let r = try JSONDecoder().decode(SyncResponse.self, from: Data(json.utf8))
        #expect(r.cursor == 42)
        #expect(r.changes[1].deleted == true)
        #expect(r.rejected == [.init(id: "c", code: "too_large")])
    }
}

private extension JSONValue {
    var object: [String: JSONValue]? { if case .object(let o) = self { o } else { nil } }
    var number: Double? { if case .number(let n) = self { n } else { nil } }
}
