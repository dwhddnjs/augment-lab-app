// iOS 카드 글자(SF medium·bold)의 글자 폭·커닝을 CoreText로 재서 Android 표(IosCardMetrics.kt)와 줄바꿈 정답지(테스트 자원)를 만든다.
// 글꼴 파일·글리프 모양은 담지 않는다 — 글자마다 폭 숫자만.
// 실행(macOS, 저장소 루트에서): bash native/android/scripts/sf-card-metrics.sh
import AppKit
import CoreText

let root = CommandLine.arguments[1]
let sizes: [CGFloat] = [9, 7.5] // RarityCardFrame 설명(NormalText·CompactText)
let amount = try! NSRegularExpression(pattern: #"\d[\d,]*\s*(?:골드|gold|원)"#, options: .caseInsensitive)

let raw = try! JSONSerialization.jsonObject(with: Data(contentsOf: URL(fileURLWithPath: root + "/src/features/augments/data/augments.en.json"))) as! [[String: Any]]
let texts = Array(Set(raw.compactMap { $0["description"] as? String }.map(cleanAugmentDescription).filter { !$0.isEmpty })).sorted()

func font(_ size: CGFloat, _ bold: Bool) -> CTFont { NSFont.systemFont(ofSize: size, weight: bold ? .bold : .medium) as CTFont }
func adv(_ s: String, _ f: CTFont) -> CGFloat {
    let a = NSAttributedString(string: s, attributes: [NSAttributedString.Key(kCTFontAttributeName as String): f])
    return CGFloat(CTLineGetTypographicBounds(CTLineCreateWithAttributedString(a), nil, nil, nil))
}
func kt(_ s: String) -> String { s.unicodeScalars.map { $0.properties.isAlphabetic && $0.isASCII || ($0.value >= 0x30 && $0.value <= 0x39) || $0 == " " ? String($0) : String(format: "\\u%04X", $0.value) }.joined() }
func num(_ v: CGFloat) -> String { String(format: "%.5ff", Double(v)) }

let chars = Array(Set(texts.flatMap { Array($0.utf16) }.filter { $0 != 10 })).sorted().map { String(utf16CodeUnits: [$0], count: 1) }
var out = "// 생성 파일 — native/android/scripts/sf-card-metrics.swift 가 만든다. 손으로 고치지 말 것.\npackage com.augmentlab.ui.cards\n\n"
out += "/** iOS 카드 글자(SF)의 글자 폭·커닝(em) — CoreText로 잰 숫자 표. 글꼴 파일·글리프는 없다. 영어 카드 설명에 나오는 글자만 */\ninternal object IosCardMetrics {\n"
out += "    const val CHARS = \"\(kt(chars.joined()))\"\n"
out += "    /** 크기 → [medium, bold] 글자 폭(CHARS 순서) */\n    val ADVANCE: Map<Float, Array<FloatArray>> = mapOf(\n"
for s in sizes {
    let cols = [false, true].map { b in chars.map { num(adv($0, font(s, b)) / s) }.joined(separator: ", ") }
    out += "        \(num(s)) to arrayOf(\n            floatArrayOf(\(cols[0])),\n            floatArrayOf(\(cols[1])),\n        ),\n"
}
out += "    )\n    /** 크기 → medium 글자쌍 커닝. 쌍 두 글자씩 이어 붙인 문자열과 같은 순서의 값 */\n    val KERN: Map<Float, Pair<String, FloatArray>> = mapOf(\n"
var pairs = Set<String>()
for t in texts { let u = Array(t); for i in 1..<max(1, u.count) where u[i] != "\n" && u[i - 1] != "\n" { pairs.insert(String([u[i - 1], u[i]])) } }
let sortedPairs = pairs.sorted()
for s in sizes {
    let f = font(s, false)
    var keys = "", vals: [String] = []
    for p in sortedPairs {
        let k = (adv(p, f) - adv(String(p.first!), f) - adv(String(p.last!), f)) / s
        if abs(k) > 0.00005 { keys += p; vals.append(num(k)) }
    }
    out += "        \(num(s)) to (\"\(kt(keys))\" to floatArrayOf(\(vals.joined(separator: ", ")))),\n"
}
out += "    )\n}\n"
try! out.write(toFile: root + "/native/android/app/src/main/java/com/augmentlab/ui/cards/IosCardMetrics.kt", atomically: true, encoding: .utf8)

// 정답지: 크기·폭마다 CTFramesetter(UILabel과 같은 CoreText 줄바꿈)가 새 줄을 시작한 자리
let widths: [CGFloat: [CGFloat]] = [9: [96, 100, 103.68, 106, 110], 7.5: [62, 68, 74]]
var tsv = ""
for s in sizes { for w in widths[s]! { for t in texts {
    let a = NSMutableAttributedString(string: t, attributes: [.font: NSFont.systemFont(ofSize: s, weight: .medium)])
    for m in amount.matches(in: t, range: NSRange(location: 0, length: (t as NSString).length)) { a.addAttribute(.font, value: NSFont.systemFont(ofSize: s, weight: .bold), range: m.range) }
    let style = NSMutableParagraphStyle(); style.alignment = .center; style.lineBreakStrategy = []
    a.addAttribute(.paragraphStyle, value: style, range: NSRange(location: 0, length: a.length))
    let frame = CTFramesetterCreateFrame(CTFramesetterCreateWithAttributedString(a), CFRange(location: 0, length: 0), CGPath(rect: CGRect(x: 0, y: 0, width: w, height: 100000), transform: nil), nil)
    let starts = (CTFrameGetLines(frame) as! [CTLine]).map { CTLineGetStringRange($0).location }.dropFirst()
    let soft = starts.filter { (t as NSString).character(at: $0 - 1) != 10 }
    tsv += "\(s)\t\(w)\t\(soft.map(String.init).joined(separator: ","))\t\(t.replacingOccurrences(of: "\n", with: "\\n"))\n"
} } }
let res = root + "/native/android/app/src/test/resources"
try! FileManager.default.createDirectory(atPath: res, withIntermediateDirectories: true)
try! tsv.write(toFile: res + "/ios-card-breaks.tsv", atomically: true, encoding: .utf8)
print("texts \(texts.count) chars \(chars.count) pairs \(sortedPairs.count)")
