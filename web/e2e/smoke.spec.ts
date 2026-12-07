// W-00 스모크: 정적 결과물이 Cloudflare Pages 규칙대로 열리고, hydrate 오류가 없다. W-50이 흐름 테스트를 더한다.
// 페이지 오류·콘솔 오류 검사는 fixtures.ts의 test가 모든 테스트에 건다.
import { expect, test } from './fixtures.ts'

const PAGES: Array<[path: string, lang: string, h1: string]> = [
  ['/', 'ko', '증강 4번, 아이템 6칸.게임 전에 미리 굴려 보세요.'], // W-40: 스텁 h1 → 랜딩 헤드라인(<br>은 textContent에 안 남는다)
  ['/en', 'en', '4 augments, 6 item slots.Roll your build before the game.'],
  ['/home', 'ko', '메인'],
  ['/tierlist', 'ko', '티어리스트'],
  ['/en/tierlist', 'en', 'Tier List'], // W-30: 스텁 시절 한국어 고정이던 기대값을 로케일 제목으로
  ['/augments', 'ko', '칼바람 증강 도감'],
  ['/builds', 'ko', '내 빌드'],
  ['/mypage/data', 'ko', '데이터 관리'],
  ['/draft/aram?champion=Yasuo&seed=42', 'ko', '칼바람 드래프트'],
]

for (const [path, lang, h1] of PAGES) {
  test(`열림 ${path}`, async ({ page }) => {
    const res = await page.goto(path)
    expect(res?.status()).toBe(200)
    await expect(page.locator('h1')).toHaveText(h1)
    await expect(page.locator('html')).toHaveAttribute('lang', lang)
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark')
    await page.waitForLoadState('networkidle')
  })
}

test('트레일링 슬래시·/ko 접두어는 정규 주소로 옮긴다', async ({ page }) => {
  await page.goto('/tierlist/')
  expect(new URL(page.url()).pathname).toBe('/tierlist')
  await page.goto('/ko/tierlist')
  expect(new URL(page.url()).pathname).toBe('/tierlist')
})

// W-51-01: 404.html(ko·en)과 클라이언트 notFound 렌더가 같아야 hydrate 오류(React #418)가 없다. 라이트 테마도 유지
const NOT_FOUND = ['/nope', '/en/nope', '/fr/tierlist', '/tierlist/nope', '/en/tierlist/nope', '/augments/nope', '/en/augments/nope']
test('없는 주소·모르는 로케일·없는 챔피언/증강은 404', async ({ page, errors }) => {
  await page.addInitScript(() => localStorage.setItem('theme:v1', 'light'))
  for (const path of NOT_FOUND) {
    const res = await page.goto(path)
    expect(res?.status()).toBe(404)
    await expect(page.locator('h1')).toHaveText('404')
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'light')
    await expect(page).toHaveTitle(path.startsWith('/en/') ? '404 — Augment Lab' : '404 — 증강 연구소')
    await page.waitForLoadState('networkidle')
  }
  // 문서 자체의 404는 Chromium이 콘솔에 남긴다 — 그것만 있으면 통과
  expect(errors.filter((e) => !/status of 404 .* @ http:\/\/localhost:\d+\/(en\/)?(nope|fr\/tierlist|tierlist\/nope|augments\/nope)$/.test(e))).toEqual([])
  errors.length = 0
})

test('?launch= 오버레이는 hydrate 뒤에 뜬다', async ({ page }) => {
  await page.goto('/home?launch=aram&headliner=bees')
  await expect(page.getByRole('dialog')).toContainText('챔피언 선택') // W-23: 스텁 시절 'aram' 기대값을 실제 제목으로
})

test('저장된 라이트 테마가 첫 페인트 전에 적용된다', async ({ page }) => {
  await page.addInitScript(() => localStorage.setItem('theme:v1', 'light'))
  await page.goto('/home')
  await expect(page.locator('html')).toHaveAttribute('data-theme', 'light')
})
