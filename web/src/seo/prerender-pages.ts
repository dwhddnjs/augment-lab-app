// 스텁(W-41이 채운다): 프리렌더할 경로 목록. vite.config가 빌드 때 읽는다.
// 지금은 정적 경로 × 로케일. W-41이 챔피언 172 × 2 · 증강 233 × 2와 sitemap 메타(alternateRefs)를 더한다.
// 앱 화면(ssr:false)도 넣는다 — 빈 셸 HTML이 있어야 그 주소로 바로 들어와도 열린다.
const STATIC = ['/', '/home', '/tierlist', '/augments', '/builds', '/build', '/mypage', '/mypage/data', '/draft/aram', '/draft/items', '/draft/custom']

export function prerenderPages(): Array<{ path: string }> {
  const pages = STATIC.flatMap((p) => [{ path: p }, { path: p === '/' ? '/en' : `/en${p}` }])
  // /404 → 404.html: Cloudflare Pages가 없는 주소에 이 파일을 404로 내준다
  return [...pages, { path: '/404' }]
}
