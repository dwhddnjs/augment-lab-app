// 스텁(W-03이 채운다): 첫 페인트 전에 <html data-theme>를 정하는 인라인 스크립트.
// __root가 <head>에 그대로 넣는다. 저장값 theme:v1 → 'system'이면 OS 설정, 없으면 기본 dark.
export const bootScript = `(function(){try{var t=localStorage.getItem('theme:v1')}catch(e){}var d=document.documentElement;if(t==='system'){t=matchMedia('(prefers-color-scheme: light)').matches?'light':'dark'}d.dataset.theme=t==='light'?'light':'dark'})()`
