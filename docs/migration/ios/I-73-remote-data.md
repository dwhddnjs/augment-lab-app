---
id: I-73
title: iOS 원격 데이터 적용·프리웜 플래그·증강 아이콘 주소
wave: C1
status: done
depends: I-70
owns: native/ios/AugmentCore/Sources/AugmentCore/Data/, native/ios/AugmentCore/Tests/AugmentCoreTests/Data/, native/ios/AugmentLab/Infra/DataUpdate/, native/ios/AugmentLab/Infra/Images/
spec: data-release.md §1~§3
app: A-73, W-73
---

# I-73 iOS 원격 데이터 적용·프리웜 플래그·증강 아이콘 주소

> 시작 전에 `docs/migration/README.md` §세션 규칙과 `docs/migration/server/README.md` §스텁 계약을 읽는다. 브랜치 `native/<ID>`를 `origin/dev`에서 만든다(웹 README §멀티 세션의 선점·보드·자동 머지 방식). 수정은 `owns` 경로와 이 파일만 한다. 새 SPM 의존성 금지.

## 목표
웹이 발행한 새 게임 데이터를 뒤에서 받아 두었다가 **다음 실행 때** 바꿔 끼운다. 깜빡임·설치 화면 재등장·크래시 루프가 없어야 한다.

## 체크리스트
- [x] `AugmentCore/Data/DataRelease.swift` — 스텁 채우기: `load(locale:)`(`data-release.md` §2.4 — 앱 빌드 번호 비교, 크래시 카운터, 폴더에서 `GameData(locale:url:)`), 매니페스트 모델(`format`·`releaseId`·`files`), sha256 확인 함수. 저장소 접근은 주입(테스트용)
- [x] 테스트: 매니페스트 디코드, 해시 불일치 거부, 빌드 번호가 바뀌면 버림, boots ≥ 2면 버리고 `release:bad`, 깨진 파일이면 nil, 두 로케일 디코드
- [x] `Infra/DataUpdate/DataUpdater.swift` — 스텁 채우기: 첫 화면 5초 뒤·포그라운드 24시간 규칙으로 manifest 확인(ETag), 15개 받기 → 검증 → 임시 폴더 → 프리웜 미리 받기 → 이름 바꾸기 → `release:active`. 10초 살아 있으면 `release:boots = 0`. 폴더 `isExcludedFromBackup`
- [x] `Infra/Images/PrewarmService.swift` — 버전 없는 `prewarm:done`(`data-release.md` §3), `isFirstRun` 규칙, 새 데이터용 `prepare(data:)`(캐시에 없는 것만, 동시 4개)
- [x] 증강 `iconUrl`(선택 필드) — `Augment` 모델에 추가, GameData가 읽을 때 `iconPath → iconUrl` 표를 `CDN`에 등록, `augmentImageURLs(iconPath)`는 표에 있으면 맨 앞에 붙인다(시그니처 그대로 → 호출부 수정 없음, 기존 골든 테스트 유지)

## 사용자 확인
- [ ] (발행 뒤) 앱을 켜 두고 기다린 뒤 다시 켜면 새 패치 데이터 — 화면 깜빡임·설치 화면 없음
- [ ] 앱 업데이트 직후 첫 실행은 새 번들 데이터

## 완료 기준
- [x] `make -C native/ios build && make -C native/ios test` 통과(시뮬레이터는 띄우지 않는다 — 사용자가 본다)
- [x] 사용자 노출 문구는 파일 상단 `L10n(ko:en:)`, 색·간격은 디자인 토큰만
- [x] `bash docs/migration/status.sh diff I-73` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->

### 2026-12-09 · server-help
- 한 일: `DataRelease`(AugmentCore) — `Manifest`(format·releaseId·files, 나머지 필드 무시), `sha256Hex`(CryptoKit), `Env`(폴더·KeyValueStore·앱 빌드 번호 주입, `.live` = Application Support/DataRelease·UserDefaults·CFBundleVersion), `load(locale:env:)`(앱 빌드 번호 다르면 전부 버림, boots ≥ 2면 `release:bad`, 실행당 한 번만 셈, 깨진 파일이면 폴더 지우고 nil), `install`(15개 크기·해시 → `.tmp` → 두 로케일 GameData 디코드 → `beforeActivate` → 이름 바꾸기 → `release:active`·`appBuild`·boots 0, 폴더 isExcludedFromBackup), `markHealthy`(boots 0 + 옛 폴더 정리), `wants`·`shouldCheck`/`markChecked`(24시간). `DataUpdater` — 부팅 5초 뒤·포그라운드 24시간, 매니페스트는 URLSession 기본 캐시(no-cache → ETag 재검증), 10초 뒤 `markHealthy`, 전부 메인 밖. `PrewarmService` — 버전 없는 `prewarm:done`(둘 중 하나라도 있으면 설치 화면 없음, 기존 사용자는 부팅 때 채워 둠), `prepare(data:)`(캐시에 없는 것만 동시 4개). 증강 `iconUrl` — 모델 선택 필드, GameData가 `CDN.registerAugmentIconURLs`, `augmentImageURLs`는 표에 있으면 맨 앞(시그니처 그대로).
- 공개 API: `DataRelease.load(locale:)`(AugmentLabApp이 이미 부름), `CDN.registerAugmentIconURLs`
- 주의점: 받은 데이터는 지금 실행 중인 화면을 바꾸지 않는다(다음 콜드 스타트). 발행 주소는 `DataRelease.origin`(augmentlab.pages.dev) — 커스텀 도메인으로 바꾸면 여기 한 줄.
- 검증: `make build` 성공, `make test` 통과(DataRelease 10 + iconUrl 1 추가). 시뮬레이터는 띄우지 않음.
- 사용자가 볼 것: 사용자 확인 2줄(발행 뒤 다시 켜면 새 데이터·깜빡임 없음, 앱 업데이트 직후 번들 데이터).

