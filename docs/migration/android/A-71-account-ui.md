---
id: A-71
title: Android 로그인·로그아웃·탈퇴 화면
wave: C1
status: todo
depends: A-70
owns: native/android/app/src/main/java/com/augmentlab/ui/account/, native/android/app/src/test/java/com/augmentlab/ui/account/
spec: auth.md §2·§3·§6
app: I-71, W-71
---

# A-71 Android 로그인·로그아웃·탈퇴 화면

> 시작 전에 `docs/migration/README.md` §세션 규칙, `spec/android-mapping.md`, `docs/migration/server/README.md` §스텁 계약을 읽는다. 브랜치 `native/<ID>`를 `origin/dev`에서 만든다(웹 README §멀티 세션 방식). 수정은 `owns` 경로와 이 파일만 한다. 새 Gradle 의존성 금지(HTTP는 `HttpURLConnection`, 브라우저는 `ACTION_VIEW` Intent).

## 목표
I-71과 같은 화면. Android는 Apple 로그인이 없다(애플로 가입한 사람은 같은 이메일 코드로 들어온다).

## 체크리스트
- [ ] `AccountSection` — I-71과 같은 행 구성
- [ ] 로그인 시트 — Google 버튼 · 구분선 · 이메일 → 코드 6자리(자동 채우기 `KeyboardType.NumberPassword` + `autofill` 힌트), 60초 다시 보내기
- [ ] Google: verifier·challenge(순수 함수 + JVM 테스트) → `ACTION_VIEW`로 `<API>/v1/auth/google/start?platform=android&challenge=…` → `augmentlab://auth?ticket=` 딥링크(A-70 연결 지점) → `POST /v1/auth/ticket`. verifier는 프로세스가 죽어도 남게 SharedPreferences에 잠깐 보관(10분)
- [ ] 오류 문구(ko·en)·로그아웃 전 `flush()`·탈퇴 확인창 — I-71과 같은 문구

## 사용자 확인
- [ ] 이메일 코드·Google 로그인, 로그아웃해도 빌드 유지

## 완료 기준
- [ ] `make -C native/android build && make -C native/android test` 통과(에뮬레이터는 띄우지 않는다 — 사용자가 본다)
- [ ] 사용자 노출 문구는 파일 상단 `L10n(ko = …, en = …)`, 색·간격은 `ui/design` 토큰만
- [ ] `bash docs/migration/status.sh diff A-71` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->
