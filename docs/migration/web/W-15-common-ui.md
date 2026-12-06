---
id: W-15
title: 소형 공용 UI
wave: W1
status: done
depends: W-01, W-10
owns: web/src/ui/common/
spec: design-system.md §2.9
rn: src/components/ui/*
app: I-15
---

# W-15 소형 공용 UI

> 시작 전에 `docs/migration/README.md`의 **세션 규칙**과 `docs/migration/web/README.md`의 **웹에서 다른 점**을 읽는다. 수정은 `owns` 경로와 이 파일만 한다.

## 목표
여러 화면이 쓰는 작은 컴포넌트를 모은다.

## 체크리스트
- [x] MoreLink·SettingsRow·TierMark·Segmented·SearchField·Pill
- [x] Drawer·Sheet(`<dialog>`, Esc 닫기, 포커스 가두기)·EmptyState
- [x] ConfirmDialog·Toast(알림) — `alert/confirm` 금지

## 완료 기준
- [x] `npm --prefix web run build && npm --prefix web test` 통과
- [x] `bash docs/migration/status.sh diff W-15` → owns 밖 변경 없음
- [x] frontmatter `status: done`, 진행 기록 작성 → 커밋 → push → `gh pr create --base dev`

## 사용자 확인 (사용자가 브라우저에서 보고 체크)
- [ ] 없음

## 승격 후보
<!-- 공용 파일(다른 작업 소유)을 바꿔야 했던 것. 임시로 자기 폴더에 구현하고 여기에 적는다. -->
- 없음. (SF 기호 chevron.right·magnifyingglass는 `ui/common/Glyph.tsx`에 SVG로 그렸다 — 다른 작업도 필요하면 여기서 가져다 쓴다)

## 진행 기록
<!-- 세션마다 아래에 추가: ### YYYY-MM-DD · 한 일 / 다음 단계 / 주의점 -->

### 2026-12-07 · W-15 완료
- **한 일**: `web/src/ui/common/`에 소형 공용 UI. 값은 Android `ui/common`(iOS 3x 캡처) 그대로.
- **공개 API**
  - `Common.tsx`
    - `<MoreLink label onClick>` — 버튼, accent 14/600 + chevron 12 칸, hitSlop 8
    - `<SettingsSection header? footer?>` — iOS insetGrouped 카드(반경 26, 머리글 17 semibold, 꼬리글 13·한글 줄 간격 따로). 행 사이 구분선 자동
    - `<SettingsRow label icon={IconRef|ReactElement} iconColor value? description? labelColor? onClick? href?>` — onClick = 버튼, href = 새 탭 링크, 둘 다 없으면 정적 행. 높이 52.33, 눌림 0.6
    - `<TierMark tier size='heading'|'label' className? style?>` — 크기·모서리는 호출측(예: `style={{ width: 56, height: 36, borderRadius: 'var(--radius-full)' }}`)
    - `<Segmented options={[{value,label}]} value onChange aria-label>` — 라디오 묶음(화살표 키), 선택 칸 스프링
    - `<SearchField value onChange clearLabel variant?='nav'|'glass' …input 속성>` — nav = 티어리스트 회색 44, glass = 챔피언 선택 유리 48. Enter는 blur
    - `<Pill tone?='accent'|'danger' square?>` — 유리 알약 28(커스텀 패널), 눌림 0.55. square면 aria-label 필수
    - `<EmptyState size?='caption'|'body'>` — tertiary 가운데(빌드 목록 caption·위 24, 티어리스트 body·위 32)
  - `Modal.tsx` — 전부 `<dialog>.showModal()`(포커스 가두기·뒤 inert·포커스 복귀는 브라우저), 상태는 호출측 `open`
    - `<Drawer open onClose aria-label className?>` — 오른쪽, 폭 min(340, 38vw)(세로 화면 85vw), 딤 50%, 스프링 1000/500/3. 딤·Esc로 닫힘
    - `<Sheet open onClose aria-label className?>` — 모바일 아래 큰 시트(위 모서리 38), 768~ 가운데 패널(640×860 이내). 바깥·Esc로 닫힘
    - `<ConfirmDialog open title message? confirmLabel onConfirm cancelLabel? onCancel? destructive? accent?>` — iOS 26 알림. 바깥 눌러도 안 닫힘, Esc = 취소(없으면 확인), 첫 포커스 = 취소. `accent` = 탭 화면 안(버튼 글자 accent), 드래프트는 끔
  - `toast(message, ms=2500)` (`toast.ts`) — 마운트 없이 호출. popover라 모달 위에도 뜬다, role=status
  - `Glyph.tsx` `ChevronGlyph spec={LINK_CHEVRON|ROW_CHEVRON}`·`SearchGlyph`, `spring.ts` `springEasing({stiffness,damping,mass})→{easing: linear(…), ms}`·`DRAWER_SPRING`·`SEGMENT_SPRING`
- **주의점**
  - 모달은 클라이언트에서 `document.body`로 포털한다(서버 렌더 결과는 빈 문자열). 닫히면 바로 `close()` — 사라지는 전환(서랍 약 2.6초 꼬리)은 클릭이 통과하는 상태로만 그린다.
  - 열린 동안 `html` 스크롤 잠금(`:has(dialog[open])`).
  - 사용자 노출 글자가 없다 — 지우기 라벨·버튼 글자는 호출측 L10n.
  - 서랍 가장자리 스와이프·시트 끌어내리기는 없다(웹 적응).
- **확인**: typecheck·test(232)·build·e2e(52) 통과. 임시 데모를 dev 서버에 띄워 Playwright로 데스크톱·390 폭을 봤다 — 서랍 열림·Tab 가둠·Esc·딤 클릭 닫힘·포커스 복귀, 시트(가운데/아래), 확인창 바깥 클릭 무시·확인 후 토스트, 세그먼트 화살표 키. 콘솔 오류 없음. 데모는 지웠다.
- **사용자가 볼 것**: 이 컴포넌트를 쓰는 화면(W-20·21·30·32·33 등)이 붙은 뒤 브라우저에서.
