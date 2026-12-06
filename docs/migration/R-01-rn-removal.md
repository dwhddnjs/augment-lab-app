---
id: R-01
title: RN(Expo) 제거
wave: 마무리
status: todo
depends: I-44, A-44, A-45
owns: (직렬 — 저장소 전체)
spec: -
rn: 태그 rn-final (제거 직전의 RN 코드)
ios: -
---

# R-01 RN(Expo) 제거

## 목표
iOS·Android 네이티브 앱이 출시됐으므로 RN 코드를 걷어낸다. 데이터 JSON과 데이터 파이프라인(`scripts/`)만 남긴다.
두 PR로 나눈다 — 앱 빌드에 영향이 있는 이동(1)과 순수 삭제(2).

## 체크리스트
### PR 1 — 데이터 JSON을 `data/`로
- [x] `src/features/*/data/*.json`·`src/lib/version.json` → `data/` (파일명이 모두 달라 평평하게)
- [x] iOS `data-files.xcfilelist`, Android `copyDataJson`·테스트(`RepoData`·`DataAssetsTest`·`AugmentCoreTest`), `sf-card-metrics.swift`
- [x] `scripts/` 데이터 파이프라인 경로, CLAUDE.md·augment-check·README·마이그레이션 README
- [x] 확인: iOS `make test`(95개)·`make build` 후 번들 `Data/` 15개가 `data/`와 바이트 동일, Android 테스트 122개·APK `assets/data/` 15개, 검수 페이지 재생성 결과 변화 없음

### PR 2 — RN 삭제
- [ ] 삭제 직전 커밋에 태그 `rn-final`
- [ ] `src/`, RN 전용 `assets/`, Expo·Metro·ESLint·EAS 설정, RN 의존성, RN 로직을 import 하던 `scripts/check-*`
- [ ] RN에 기대던 남은 연결 끊기: 검수 페이지·`CDNTests`의 로컬 증강 아이콘 표, `fetch-*`의 타입 import
- [ ] 스킬·문서: expo-ui·design-system 스킬 삭제, verify 스킬 네이티브 빌드로, AGENTS.md 삭제, CLAUDE.md·README 네이티브 기준으로

## 남기는 것
- **네이티브 앱 안의 RN → 네이티브 데이터 이관 코드**(iOS `AsyncStorageImport`, Android porcana 정리). 아직 업데이트하지 않은 사용자를 위한 것이라 RN 소스 제거와 무관하다.
- `docs/migration/spec/`·네이티브 코드 주석의 "RN `src/…`" 출처 표기 — 태그 `rn-final`에서 찾는다.

## 진행 기록
- 2026-12-06: PR 1 완료.
