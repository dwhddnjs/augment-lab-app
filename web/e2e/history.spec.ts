// W-50 히스토리: 드래프트의 나가기 확인(useBlocker), 새로고침, 저장 뒤 뒤로, history state 없는 아이템 화면.
import type { Page } from '@playwright/test'
import { expect, hydrated, isDesktop, playAramToItems, test } from './fixtures.ts'

const ARAM = '/draft/aram?champion=Ahri&headliner=bees&seed=42'

/** 등장 연출이 끝난 첫 카드들의 글자(같은 seed면 같아야 한다) */
async function firstCards(page: Page) {
  await page.locator('[class*="_stage_"]').click()
  const cards = page.locator('main button:not([disabled])')
  await expect(cards.first()).toBeVisible()
  return page.locator('main').innerText()
}

/** 홈 → + → 칼바람 → 아리 → ✓ (앱 안 이동이라 기록은 [홈, 드래프트] — 드래프트 진입은 replace) */
async function startAramFromHome(page: Page) {
  await page.goto('/home?launch=aram&headliner=bees')
  const sheet = page.getByRole('dialog', { name: '챔피언 선택' })
  await sheet.getByRole('button', { name: '아리', exact: true }).click()
  await sheet.getByRole('button', { name: '시작' }).click()
  await expect(page).toHaveURL(/\/draft\/aram\?/)
}

test('드래프트 중 뒤로 → 나가기 확인(계속·종료), Esc도 같은 확인', async ({ page }) => {
  // 문서를 새로 연 기록(page.goto)끼리는 라우터가 막을 수 없다 → 홈에서 앱 안 이동으로 들어간다
  await page.goto('/home')
  await hydrated(page)
  await page.getByRole('link', { name: isDesktop(test.info().project.name) ? '드래프트 시작' : '추가' }).click()
  await page.getByRole('dialog', { name: '드래프트 모드' }).getByRole('button', { name: /칼바람/ }).click()
  const sheet = page.getByRole('dialog', { name: '챔피언 선택' })
  await sheet.getByRole('button', { name: '아리', exact: true }).click()
  await sheet.getByRole('button', { name: '시작' }).click()
  await firstCards(page)
  const confirm = page.getByRole('alertdialog', { name: '칼바람을 종료할까요?' })

  // 브라우저 뒤로 → 확인 → 계속 = 그대로
  await page.evaluate(() => history.back())
  await expect(confirm).toBeVisible()
  await confirm.getByRole('button', { name: '계속' }).click()
  await expect(confirm).toBeHidden()
  await expect(page).toHaveURL(/\/draft\/aram/)

  // Esc → 같은 확인(Chrome이 같은 Esc로 바로 닫지 않는다) → 계속
  if (isDesktop(test.info().project.name)) {
    await page.keyboard.press('Escape')
    await expect(confirm).toBeVisible()
    await confirm.getByRole('button', { name: '계속' }).click()
    await expect(confirm).toBeHidden()
  }

  // 다시 뒤로 → 종료 = 홈
  await page.evaluate(() => history.back())
  await confirm.getByRole('button', { name: '종료' }).click()
  await expect(page).toHaveURL(/\/home$/)
  await expect(page.locator('h1')).toHaveText('메인')
})

test('드래프트 중 새로고침 → beforeunload 확인 → 같은 seed면 같은 카드로 다시 시작', async ({ page }) => {
  await page.goto(ARAM)
  const before = await firstCards(page)
  const dialogs: string[] = []
  page.on('dialog', (d) => {
    dialogs.push(d.type())
    void d.accept()
  })
  await page.reload()
  expect(await firstCards(page)).toBe(before)
  expect(dialogs).toEqual(['beforeunload'])
})

test('저장 뒤 브라우저 뒤로 = 홈(드래프트로 돌아가지 않고 확인창도 없다)', async ({ page }) => {
  await page.goto('/home')
  await startAramFromHome(page)
  await playAramToItems(page)
  await page.getByRole('button', { name: '저장' }).click()
  await expect(page).toHaveURL(/\/build\?id=.+&saved=1/)
  await expect(page.locator('h1')).toHaveText('아리') // 상세 청크가 다 온 뒤에(곧바로 뒤로 가면 WebKit이 CSS 미리받기 중단을 오류로 남긴다)

  await page.goBack()
  await expect(page).toHaveURL(/\/home$/)
  await expect(page.locator('h1')).toHaveText('메인')
  await expect(page.getByRole('alertdialog')).toHaveCount(0)
})

test('history state 없이 /draft/items → 빈 화면(저장 막힘) → 나가기 확인 → 홈', async ({ page }) => {
  await page.goto('/draft/items')
  await expect(page.locator('h1')).toContainText('아이템 선택')
  await expect(page.locator('h1')).toContainText('0 / 6')
  await expect(page.getByRole('button', { name: '저장' })).toBeDisabled()
  await page.getByRole('button', { name: '나가기' }).click()
  await page.getByRole('alertdialog', { name: '저장하지 않고 나갈까요?' }).getByRole('button', { name: '나가기' }).click()
  await expect(page).toHaveURL(/\/home$/)
})
