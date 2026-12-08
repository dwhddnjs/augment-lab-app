---
id: W-71
title: 웹 로그인·로그아웃·탈퇴 화면
wave: C1
status: todo
depends: W-70
owns: web/src/features/mypage/account/
spec: auth.md §2·§3·§6
app: I-71, A-71
---

# W-71 웹 로그인·로그아웃·탈퇴 화면

> 시작 전에 `docs/migration/README.md` §세션 규칙, `docs/migration/web/README.md` §웹에서 다른 점·§멀티 세션, `docs/migration/server/README.md` §스텁 계약을 읽는다. 브랜치 `web/<ID>`. 수정은 `owns` 경로와 이 파일만 한다. 새 npm 패키지 금지.

## 목표
마이페이지 계정 섹션과 로그인 대화상자. 웹에는 Apple 로그인이 없다. **Google Play 요건: 앱 밖 계정 삭제 경로**가 여기다.

## 체크리스트
- [ ] `AccountSection` — I-71과 같은 행(로그인 / 이메일·로그아웃·계정 삭제)
- [ ] 로그인 `<dialog>` — Google 버튼 · 구분선 · 이메일 → 코드 6자리(`autocomplete="one-time-code"`, `inputmode="numeric"`), 60초 다시 보내기, Esc로 닫기
- [ ] Google: verifier·challenge(Web Crypto, 단위 테스트) → `sessionStorage`에 verifier → `location.assign(<API>/v1/auth/google/start?platform=web&challenge=…&return=<지금 로케일 경로>/mypage)` → 돌아오면 `#ticket`/`#error` 읽고 즉시 `history.replaceState`로 지움 → `POST /v1/auth/ticket`
- [ ] 오류 문구(ko·en), 로그아웃 전 `flush`, 탈퇴 확인창(`auth.md` §6 문구)
- [ ] e2e: 이메일 로그인 대화상자 흐름은 S-11이 서버와 함께 본다 — 여기선 API를 가로채(`page.route`) 대화상자 단계만

## 사용자 확인
- [ ] 데스크톱·모바일 폭에서 로그인 대화상자가 자연스럽다

## 완료 기준
- [ ] `npm --prefix web run typecheck && npm --prefix web test && npm --prefix web run build && npm --prefix web run e2e` 통과
- [ ] 화면이 있으면 dev 서버에서 데스크톱·390 폭으로 한 번 보고 진행 기록에(웹 README §웹에서 다른 점)
- [ ] 사용자 노출 문구는 `L10n({ko, en})`, 색·간격은 `design/tokens.css` 변수만
- [ ] `bash docs/migration/status.sh diff W-71` → owns 밖 변경 없음
- [ ] frontmatter `status: done`, 진행 기록 → 커밋 → push → PR → 머지

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 공개 API / 주의점 / 사용자가 볼 것 -->
