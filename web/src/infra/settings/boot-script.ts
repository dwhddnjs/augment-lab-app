import { fontBootScript } from '../../design/font-boot.ts'

// 첫 페인트 전에 <html data-theme>를 정하는 인라인 스크립트. __root가 <head>에 그대로 넣는다.
// theme:v1 → 'system'이면 OS 설정, 없으면 dark(core/settings/theme.ts와 같은 규칙).
// 페이지가 열려 있는 동안 OS 테마가 바뀌거나 다른 탭이 theme:v1을 바꾸면 다시 맞춘다.
export const bootScript = `(function(){var d=document.documentElement,m=matchMedia('(prefers-color-scheme: light)');function a(){var t;try{t=localStorage.getItem('theme:v1')}catch(e){}if(t==='system')t=m.matches?'light':'dark';d.dataset.theme=t==='light'?'light':'dark'}a();m.addEventListener('change',a);addEventListener('storage',function(e){if(e.key==='theme:v1'||e.key===null)a()})})()` + ';' + fontBootScript
