---
id: W-33
title: 데이터 관리
wave: W2
status: done
depends: W-03, W-04, W-15
owns: web/src/features/data-manage/
spec: mypage.md §2, storage.md §3
rn: src/features/mypage/screens/data-manage-screen.tsx, src/lib/backup.ts
app: I-33
---

# W-33 데이터 관리

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
백업·복원·초기화를 만든다.

## 체크리스트
- [x] 백업 → `.alab` 다운로드
- [x] 복원 → 파일 선택 → `parseBackup` → "빌드 N개로 교체" 확인 → 적용
- [x] busy 가드(파일 창 `cancel` 이벤트로 해제)
- [x] 복원 뒤 테마·로케일 재적용(로케일이 바뀌면 경로 이동)
- [x] 초기화

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-33` → owns 밖 변경 없음
- [x] dev 서버를 열어 자기 화면을 데스크톱·390 폭으로 한 번 보고 진행 기록에 적는다
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 앱 ↔ 웹 백업 왕복

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 섹션 사이 간격 14.45(Android `IosList.SectionGap`)가 `ui/common`에 없다 → 지금은 `data-manage.module.css`의 `.page { gap: 14.45px }`. 마이페이지(W-32)도 같은 값이 필요하니 `SettingsList`(gap 포함 세로 묶음)로 올릴 후보.

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · 구현 완료
- 한 일: `features/data-manage/DataManagePage.tsx` — 백업(`downloadBackup`, `augment-lab-YYYY-MM-DD.alab` 로컬 날짜) · 복원(숨은 `<input type="file">` 형식 필터 없음 → `readBackupFile` → "빌드 N개로 교체" `ConfirmDialog` → `applyBackup`) · 초기화(`resetAllData`). 문구는 iOS `DataManageScreen` 그대로(ko·en). 알림은 앱처럼 확인창(`ConfirmDialog`, 버튼 하나).
- busy: 파일 창을 열 때 켜고, `cancel` 이벤트(React가 `<input>`엔 안 붙여서 직접 `addEventListener`)·잘못된 파일·확인창 취소·적용 끝에서 끈다. 백업은 동기 다운로드라 잡지 않는다.
- 복원 뒤: `applyBackup`이 `reloadSettings`로 테마를 다시 칠한다. 파일의 `locale:v1`이 지금 경로와 다르면 `useSetLocale`로 경로를 옮긴다(`restoredLocale`, 테스트 있음). 파일에 로케일이 없으면 경로 유지(웹은 경로가 이긴다). 초기화는 경로를 바꾸지 않는다.
- 공개 API: 없음(피처 내부). `restoredLocale(file, current)`만 export(테스트용).
- 화면 확인(Playwright 헤드리스, 자기 포트 5186, 데스크톱 1440·iPhone 15): 빌드 1개·light·ko 저장 → 백업 파일에 키 3개 → 초기화 후 키 0·dark → 잘못된 파일 "복원하지 못했습니다" → locale=en 파일 복원 확인창 "빌드 1개로" → 적용 후 `/en/mypage/data`, 빌드 1·light, 제목 "Manage Data". 콘솔 오류 0.
- 주의점: Safari 16.4 미만은 파일 창 `cancel`이 없어 취소하면 busy가 남는다(새로고침으로 풀림, 코드에 `ponytail:` 표시). 제목 `<h1>`은 셸(W-06) 상단 바가 화면 제목을 그리게 되면 정리 대상.
- 사용자가 볼 것: 앱 ↔ 웹 백업 왕복(앱에서 만든 .alab을 웹에서 복원, 반대로도).
