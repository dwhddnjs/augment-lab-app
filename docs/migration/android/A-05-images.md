---
id: A-05
title: 이미지 로딩·프리웜
wave: W0
status: done
depends: A-01, A-02a, A-03
owns: native/android/app/src/main/java/com/augmentlab/infra/images/, native/android/app/src/test/java/com/augmentlab/infra/images/
spec: app-shell.md §6, design-system.md §2.8, storage.md §4(이미지 캐시), android-mapping.md
rn: src/lib/image-prewarm.ts, src/hooks/use-image-prewarm.ts, src/components/ui/remote-image.tsx, src/components/ui/augment-image.tsx
ios: docs/migration/ios/I-05-images.md
---

# A-05 이미지 로딩·프리웜

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `spec/android-mapping.md`를 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
모든 이미지 표시와 첫 실행 프리웜을 담당한다.

## 체크리스트
> iOS 체크리스트를 옮겨 왔다. SwiftUI 용어·경로는 `android-mapping.md`대로 바꿔 읽는다. 맞지 않는 줄은 시작할 때 고쳐 쓴다.
- [x] Coil 설정: 기본 싱글턴 로더 그대로 쓴다. 디스크 캐시에 시간 만료가 없다(Coil 3 `DefaultCacheStrategy`는 캐시 헤더를 무시하고 항상 캐시를 읽는다 — 크기 LRU만). "기존 캐시와 이어지게"는 Android에 기존 사용자가 없어 해당 없음
- [x] `RemoteImage`: 로딩 배경 raised, 200ms 크로스페이드, Crop
- [x] `AugmentImage`: 로컬 아이콘(drawable) → large → base → small → 희귀도 글리프(0.62)
- [x] `ImagePrefetch.prefetch(context, chain)`: `ImageLoader.enqueue` + URL마다 15초 타임아웃과 경쟁(타임아웃돼도 다운로드는 취소 안 함), 성공하면 멈춤
- [x] `PrewarmService`(Compose state)
    - 체인 순서·중복 제거(Map 의미) → 현재 473개
    - 동시 작업자 12, 진행률(실패도 셈)
    - 플래그 `prewarm:done:<ver>`
    - 보충: 첫 URL 디스크 캐시 확인, `ON_START`마다 실행(`ImagePrewarmEffect`)
- [x] 체인 목록 생성 함수(`prewarmChains`)를 따로 빼서 JVM 테스트(모양·Map 의미). RN 골든 473개·순서는 한 번 전체 비교(진행 기록)

## 완료 기준
- [x] `make -C native/android build` 통과
- [x] `bash docs/migration/status.sh diff A-05` → 소유 경로 밖 변경 없음
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 에뮬레이터에서 보고 체크)
- [ ] 첫 설치 진행률은 I-06c에서 확인한다

## iOS 교훈 (시작 전에 읽는다)
- iOS 작업 파일의 **진행 기록** 주의점: `docs/migration/ios/I-05-images.md`
- iOS 승격 후보:
  - `prewarmChains(_:)`(`Infra/Images/PrewarmChains.swift`)는 AugmentCore만 쓰는 순수 함수다 → `AugmentCore/…/Images/`로 옮기고 RN 골든(473개·순서) 테스트를 상주시키기. 지금은 앱 타깃에 있어 `make test`가 돌리지 않는다(검증 방법은 진행 기록).

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-01 · 완료
- 한 일: `infra/images/` 3개
  - `PrewarmChains.kt` — `prewarmChains(GameData)`(순수 Kotlin) + `dedupeByFirst`(Map 의미)
  - `Images.kt` — `RemoteImage`, `AugmentImage`, 로컬 증강 drawable 표
  - `Prewarm.kt` — `ImagePrefetch`, `PrewarmService`, `ImagePrewarmEffect`
- 검증
  - `make build`·`make test` 통과. 상주 테스트 `PrewarmChainsTest`(모양·순서·Map 의미 — 데이터 갱신에도 안 깨진다).
  - RN 골든 전체 비교: RN `use-image-prewarm`의 `allUrls`를 저장소 루트 `node_modules/.bin/tsx -e`로 뽑고(`.png` require는 `Module._extensions`로 막음) 임시 JUnit 테스트로 비교 → ko·en 모두 **473개, 순서·체인 URL 전부 일치**(증강 다단 184 + 단일 289). 임시 테스트는 커밋하지 않았다.
- iOS 승격 후보(체인 함수를 core로)는 Android에선 해당 없음: `infra/images`에 있지만 android.* 를 안 써서 JVM 테스트가 상주한다(테스트 경로를 owns에 추가).
- 공용 API (다른 작업이 쓰는 것)
  - `RemoteImage(url: String?, modifier, size: Dp? = null, contentScale = Crop, contentDescription: String? = null)` — 모서리는 `modifier.clip(...)`
  - `AugmentImage(iconPath, size, tint, fallbackGlyph: IconRef, modifier, fallbackRatio = 0.62f)` — 글리프는 보통 `Mci(RarityColors.glyph(rarity))`
  - `ImagePrefetch.prefetch(context, chain: List<String>)` (suspend) — 화면별 prefetch(챔피언·아이템 선택, 드래프트 카드·펜타킬 스펠)
  - `PrewarmService(context, data, store)` — `progress`(Compose state), `isFirstRun`, `showSetup`, `start()`, `topUp()`. 앱 루트에 `ImagePrewarmEffect(service)` 한 줄(A-06c). store는 `SharedPreferencesStore`.
- 주의점
  - Coil 설정 코드가 없다. 기본 싱글턴 로더의 디스크 캐시는 시간 만료가 없고(`DefaultCacheStrategy`가 캐시 헤더를 무시) 크기 LRU(기본 디스크 2%, 최대 250MB)만 있다. `cacheDir`라 저장 공간이 부족하면 시스템이 지울 수 있다 → 보충이 다시 받는다.
  - 증강 필터는 RN 그대로 `modes`가 비지 않은 것(`augmentPool`의 "aram 포함"과 지금 데이터에선 같다).
  - 로컬 증강 아이콘은 `getIdentifier`가 아니라 `R.drawable` 직접 표 — release `shrinkResources`가 이름 조회 리소스를 지울 수 있어서. 로컬 아이콘이 늘면 `Cdn.LOCAL_AUGMENT_NAMES`와 이 표를 같이 고친다.
  - 보충은 `ON_START`마다 돈다. 첫 설치(또는 보충)가 도는 중이면 무시한다 → 첫 설치 중 백그라운드 왕복해도 이중으로 받지 않는다.
  - 프리웜 요청은 메모리 캐시에도 원본 크기로 올라간다(RN memory-disk와 같음). 화면은 크기가 달라 메모리는 빗나가고 디스크에서 읽는다.
- 사용자가 볼 것: 화면 연결은 A-06c 이후. 첫 설치 진행률·아이콘 깜빡임 없음은 그때 에뮬레이터에서.
