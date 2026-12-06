// Windows·Linux만 Pretendard 폴백(web/README "폰트") — <html data-font="pretendard">를 달면 tokens.css가 글꼴 스택을 바꾼다.
// Apple(SF + Apple SD Gothic Neo)·Android(Roboto + Noto)는 시스템 글꼴 그대로라 Pretendard를 내려받지 않는다.
// 첫 페인트 전에 돌아야 하므로 boot-script(W-03 소유)가 이 문자열을 이어 붙인다 — W-01 승격 후보.
export const fontBootScript = `(function(){var u=navigator.userAgent;if(/Windows|Linux|CrOS/.test(u)&&!/Android/.test(u))document.documentElement.dataset.font='pretendard'})()`
