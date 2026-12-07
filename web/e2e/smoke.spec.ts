// W-00 스모크: 정적 결과물이 Cloudflare Pages 규칙대로 열리고, hydrate 오류가 없다. W-50이 흐름 테스트를 더한다.
import { expect, test, type Page } from '@playwright/test'

function watchErrors(page: Page): string[] {
  const errors: string[] = []
  page.on('pageerror', (e) => errors.push(e.message))
  page.on('console', (m) => m.type() === 'error' && errors.push(m.text()))
  return errors
}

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
    const errors = watchErrors(page)
    const res = await page.goto(path)
    expect(res?.status()).toBe(200)
    await expect(page.locator('h1')).toHaveText(h1)
    await expect(page.locator('html')).toHaveAttribute('lang', lang)
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark')
    await page.waitForLoadState('networkidle')
    expect(errors).toEqual([])
  })
}

test('트레일링 슬래시·/ko 접두어는 정규 주소로 옮긴다', async ({ page }) => {
  await page.goto('/tierlist/')
  expect(new URL(page.url()).pathname).toBe('/tierlist')
  await page.goto('/ko/tierlist')
  expect(new URL(page.url()).pathname).toBe('/tierlist')
})

test('없는 주소와 모르는 로케일은 404', async ({ page }) => {
  for (const path of ['/nope', '/fr/tierlist']) {
    const res = await page.goto(path)
    expect(res?.status()).toBe(404)
    await expect(page.locator('h1')).toHaveText('404')
  }
})

test('?launch= 오버레이는 hydrate 뒤에 뜬다', async ({ page }) => {
  const errors = watchErrors(page)
  await page.goto('/home?launch=aram&headliner=bees')
  await expect(page.getByRole('dialog')).toContainText('챔피언 선택') // W-23: 스텁 시절 'aram' 기대값을 실제 제목으로
  expect(errors).toEqual([])
})

test('저장된 라이트 테마가 첫 페인트 전에 적용된다', async ({ page }) => {
  await page.addInitScript(() => localStorage.setItem('theme:v1', 'light'))
  await page.goto('/home')
  await expect(page.locator('html')).toHaveAttribute('data-theme', 'light')
})
