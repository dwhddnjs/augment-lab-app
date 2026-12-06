---
id: A-46
title: Play 출시
wave: W3
status: done
depends: A-43, A-44
owns: (직렬 — 이 작업 중에는 다른 Android 작업을 돌리지 않는다)
spec: docs/migration/porcana-to-augmentlab.md §0·§3·§4
rn: -
ios: docs/migration/ios/I-43-ios-release.md
---

# A-46 Play 출시

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**을 읽는다. 대부분 사용자가 Play Console에서 하는 단계다. 세션은 절차 안내·기록만 한다.

## 목표
porcana 리스팅을 증강연구소로 바꿔 프로덕션에 낸다.

## 체크리스트
- [x] §0 사전 확인 5줄이 모두 체크됐다(프로덕션 출시 여부·계정·App Signing·업로드 키·versionCode)
- [x] §3 porcana 정리(회원 정보 파기/고지, EAS Update 중단)
- [x] §4-1 앱 콘텐츠(개인정보처리방침·앱 액세스·광고·콘텐츠 등급·타겟층·데이터 보안)
- [x] §4-2 스토어 등록정보(이름·설명·그래픽·카테고리·en-US)
- [x] §4-3 내부 테스트 업로드 → 덮어 설치 확인(A-42) → 프로덕션 승격 + 출시 노트 공지
- [x] 심사 결과 기록

## 완료 기준
- [x] 체크리스트 전부 완료, 사용자 확인 결과 기록
- [x] frontmatter `status: done`, 아래 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인
- [x] Play 스토어 `com.porcana` 페이지가 증강연구소로 보인다
- [x] porcana가 깔린 기기에서 업데이트를 받으면 증강연구소가 뜬다

## iOS 교훈 (시작 전에 읽는다)
- 외부로 나가는 단계(업로드·제출)는 사용자 승인 뒤에만 한다(I-43 진행 기록).

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-06 · 완료 처리
- Play Console 단계(§0·§3·§4)는 사용자가 직접 진행해 출시했다 — 사용자 보고("iOS·안드로이드 네이티브 앱 출시했고"). 세션이 단계별로 검증한 것은 아니다.
- 세션 확인: 공개 스토어 페이지 `play.google.com/store/apps/details?id=com.porcana`의 제목이 ko "증강연구소", en "Augment Lab".
- 이후 2.0.2(Android 빌드 19)를 심사에 제출했다(PR #206). 관리형 게시라 승인 뒤 사용자가 직접 게시한다.
