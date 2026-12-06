---
id: A-12b
title: 헤드라이너 공용 UI
wave: W1
status: done
depends: A-01, A-02b, A-12a
owns: native/android/app/src/main/java/com/augmentlab/ui/headliner/
spec: design-system.md §2.9·§6·§7, aram.md §2.1, android-mapping.md
rn: src/features/headliners/{assets.ts,components/*}, src/components/ui/detail-card-row.tsx
ios: docs/migration/ios/I-12b-headliner-ui.md
---

# A-12b 헤드라이너 공용 UI

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
빌드 상세·드래프트·아이템 선택이 함께 쓰는 헤드라이너 조각을 만든다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] `HeadlinerAssets`(로고·잉크 메타)
- [x] `HeadlinerLogo`(plain·light·흰 로고 틴트 규칙)
- [x] `SkillIcon`
- [x] `MarkedText`(색 키 → StatTextColors·SkillCardColors)
- [x] `DetailCardRow`
- [x] `HeadlinerSummary`(+compact)

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-12b` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 13종 로고가 잉크 기준으로 정렬돼 보인다
- [ ] 라이트 모드에서 흰 로고가 틴트된다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-12b-headliner-ui.md`
- iOS 승격 후보:
  - `UI/Headliner/TempRemoteImage.swift` → I-05 `RemoteImage`(Infra/Images)로 교체. 시그니처가 같아서 I-05·I-12b가 둘 다 dev에 들어오면 파일을 지우고 `TempRemoteImage` → `RemoteImage` 이름만 바꾸면 된다(SkillIcon·HeadlinerSummary 두 곳).
  - `ChampionSpells[SkillKey]` 서브스크립트(지금 `SkillIcon.swift` 안, 앱 타깃 internal) → `AugmentCore/Data/Models.swift`(I-02a 소유)로 옮길 후보. I-25a 스킬 카드도 쓴다.
  - `HeadlinerSummary`는 I-04a의 `BuildHeadliner`를 몰라서 `id`·`skills`·`stickers`를 따로 받는다. I-04a 머지 뒤 `init(_ headliner: BuildHeadliner?, championId:compact:)` 편의 init(없으면 EmptyView)을 붙이면 RN 호출 모양과 같아진다.

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- `operator fun ChampionSpells.get(SkillKey)`(지금 `ui/headliner/SkillIcon.kt`) → `core/data/Models.kt`(A-02a 소유). A-25a 스킬 카드도 쓴다.
- `LocalGameData`가 `app.shell.Router.kt`에 있어 `ui.headliner`(SkillIcon·HeadlinerSummary)가 `app.shell`을 import한다. `ui`/`infra` 쪽 공용 위치로 옮길 후보(A-06a 소유).

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · 완료
- 한 일: `ui/headliner/` 5개
  - `HeadlinerArt.kt` — `HeadlinerLogoArt`, `HeadlinerAssets`(logo·logoBoxHeight·logoInkLeft(resources, …)·WorldsCardMark·CommandLineReroll·SkillCardArt·stickerPortrait), `HeadlinerLogo(id, size, modifier, plain)`, 로고 갤러리 Preview(다크·라이트, 빨간 세로선)
  - `SkillIcon.kt` — `SkillIcon(spell, skill, size)`, `ChampionSpells[SkillKey]`
  - `MarkedText.kt` — `markedText(text, colors): AnnotatedString`
  - `DetailCardRow.kt` — `DetailCardRow(accentColor, title, modifier, description, compact, meta, icon)`, Preview
  - `HeadlinerSummary.kt` — `HeadlinerSummary(headliner: BuildHeadliner?, modifier, championId, compact)`, Preview(펜타킬 Q·R, 하트스틸 아펠리오스×2·세트 compact, K/DA)
- 검증: `make build`·`make test` 통과.
- 주의점
  - iOS 승격 후보 반영: `RemoteImage`(A-05)를 바로 썼다(TempRemoteImage 없음). `HeadlinerSummary`는 `BuildHeadliner?`를 그대로 받는다(RN 호출 모양).
  - 리소스는 이름 조회(`getIdentifier`) 없이 `R.drawable` 직접 — release shrinkResources 대비.
  - `logoInkLeft`는 그림 비율을 `BitmapFactory` 크기만 읽기로 얻는다(`Resources` 인자). nodpi라 비율이 그대로다.
  - DetailCardRow 왼쪽 3dp: 바깥 둥근 사각형 − 왼쪽만 3dp 들인 둥근 사각형(`Path.combine(Difference)`)을 hairline 테두리 **위에** 그린다(모디파이어 순서: background → 초승달 → border → padding). 내용은 RN처럼 테두리 두께만큼 더 들어간다.
  - 라이트 흰 로고 6종은 `ColorFilter.tint(text.primary)`(SrcIn = iOS template). 커맨드 라인은 칠하지 않고 light 그림으로 바꾼다.
  - 스킬 배지 글자는 글자 크기 설정 무시(`scales = false`), 줄높이 = 글자 크기로 가운데.
  - 스킬 행 강조색은 모드 따라(`RarityColors.color(Gold, isDark)` — RN `useRarityColors`). 스티커 초상은 Crop + TopCenter, 원형.
- 사용자가 볼 것: 위 **사용자 확인** 두 줄. Android Studio Preview `로고 다크`·`로고 라이트`(빨간 세로선), `행 다크/라이트`(왼쪽 테두리 모서리), `요약`.
