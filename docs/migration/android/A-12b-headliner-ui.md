---
id: A-12b
title: 헤드라이너 공용 UI
wave: W1
status: todo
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
- [ ] `HeadlinerAssets`(로고·잉크 메타)
- [ ] `HeadlinerLogo`(plain·light·흰 로고 틴트 규칙)
- [ ] `SkillIcon`
- [ ] `MarkedText`(색 키 → StatTextColors·SkillCardColors)
- [ ] `DetailCardRow`
- [ ] `HeadlinerSummary`(+compact)

## 완료 기준
- [ ] `make -C native/android build` 통과
- [ ] `bash docs/migration/status.sh diff A-12b` → 소유 경로 밖 변경 없음
- [ ] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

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

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->
