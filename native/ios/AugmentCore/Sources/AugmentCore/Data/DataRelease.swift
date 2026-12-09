/// 받아 둔 게임 데이터 릴리스(spec/data-release.md) — 스텁(I-70). I-73이 채운다.
/// 있으면 그 데이터, 없으면 nil(→ 번들). 스텁은 항상 nil.
public enum DataRelease {
    public static func load(locale: AppLocale) -> GameData? { nil }
}
