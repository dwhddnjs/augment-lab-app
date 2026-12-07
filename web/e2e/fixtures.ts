// E2E 공용 — 모든 테스트는 이 test를 쓴다.
// - pageerror·console error(hydration 경고 포함)가 하나라도 나면 테스트가 실패한다(같은 context의 두 번째 page도).
// - 게임 이미지 CDN(DDragon·CDragon)은 1×1 PNG로 바꿔 준다: 네트워크에 기대지 않고 빠르게.
import { test as base, expect, type Page } from '@playwright/test'
import { IMAGE_ORIGINS } from '../src/infra/images/preconnect.ts'

const PNG = Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==', 'base64')

export const test = base.extend<{ errors: string[] }>({
  errors: [
    async ({ context }, use) => {
      const errors: string[] = []
      const watch = (page: Page) => {
        page.on('pageerror', (e) => errors.push(`pageerror: ${e.message}`))
        page.on('console', (m) => m.type() === 'error' && errors.push(`console: ${m.text()} @ ${m.location().url}`))
      }
      context.pages().forEach(watch)
      context.on('page', watch)
      for (const origin of IMAGE_ORIGINS) await context.route(`${origin}/**`, (r) => r.fulfill({ contentType: 'image/png', body: PNG }))
      await use(errors)
      expect(errors, '페이지 오류·콘솔 오류가 없어야 한다').toEqual([])
    },
    { auto: true },
  ],
})

export { expect }

/** 데스크톱 프로필인가(무거운 흐름은 여기서만 돈다) */
export const isDesktop = (projectName: string) => projectName === 'desktop'

/** 저장된 빌드(localStorage builds:v1) */
export async function savedBuilds(page: Page): Promise<Array<{ id: string; championId: string; augmentIds: string[]; itemIds: string[] }>> {
  return page.evaluate(() => JSON.parse(localStorage.getItem('builds:v1') ?? '[]'))
}

/** 칼바람 판을 끝까지 — 등장 연출을 눌러 넘기고, 라운드마다 첫 카드를 골라 아이템 화면까지 */
export async function playAramToItems(page: Page) {
  await page.locator('[class*="_stage_"]').click()
  for (let round = 0; round < 8 && !/\/draft\/items/.test(page.url()); round++) {
    const card = await page.locator('main button:not([disabled])').first().elementHandle()
    if (!card) break
    await page.waitForTimeout(450) // flip 등장(380ms)이 끝나기 전 클릭은 무시된다
    await card.click()
    await page.waitForFunction((el) => !el.isConnected, card) // 다음 라운드 카드로 바뀌거나 화면을 떠난다
  }
  await expect(page).toHaveURL(/\/draft\/items/)
}
