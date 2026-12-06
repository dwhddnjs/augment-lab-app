// 이미지 CDN 미리 연결 — __root의 head().links에 펼쳐 넣는다: links: [...imagePreconnectLinks, …]
// <img>는 crossorigin 없이 받으므로 preconnect에도 crossOrigin을 붙이지 않는다(붙이면 다른 연결이라 재사용 안 됨).
// 주소는 core/data/cdn.ts가 쓰는 호스트와 같아야 한다(preconnect.test.ts가 확인).
export const IMAGE_ORIGINS = ['https://ddragon.leagueoflegends.com', 'https://raw.communitydragon.org'] as const

export const imagePreconnectLinks = IMAGE_ORIGINS.map((href) => ({ rel: 'preconnect', href }))
