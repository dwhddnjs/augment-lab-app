// W-50 실패 주입: localStorage 용량 초과(QuotaExceededError) 때 롤백·알림, 같은 브라우저 두 탭 동시 저장.
import type { Page } from '@playwright/test'
import { expect, isDesktop, playAramToItems, savedBuilds, seedBuilds, test } from './fixtures.ts'

/** builds:v1 쓰기만 용량 초과로 던지게 한다. 되돌리는 함수를 돌려준다 */
async function failBuildWrites(page: Page) {
  await page.evaluate(() => {
    const w = window as unknown as { __setItem?: Storage['setItem'] }
    w.__setItem = Storage.prototype.setItem
    Storage.prototype.setItem = function (key: string, value: string) {
      if (key === 'builds:v1') throw new DOMException('The quota has been exceeded.', 'QuotaExceededError')
      return w.__setItem!.call(this, key, value)
    }
  })
  return () =>
    page.evaluate(() => {
      Storage.prototype.setItem = (window as unknown as { __setItem: Storage['setItem'] }).__setItem
    })
}

const SEED = [{ id: 'old', championId: 'Garen' }]

test('용량 초과: 홈에서 지우기 실패 → 카드가 그대로 남고 알림', async ({ page }, info) => {
  await page.goto('/home')
  await seedBuilds(page, SEED)
  await page.reload()
  const card = page.getByRole('button', { name: '가렌' })
  await expect(card).toBeVisible()

  await failBuildWrites(page)
  // 데스크톱 = hover로 보이는 삭제 버튼, 폰 = 길게 누르기와 같은 contextmenu
  if (isDesktop(info.project.name)) {
    await card.hover()
    await page.getByRole('button', { name: '빌드 삭제' }).click()
  } else await card.dispatchEvent('contextmenu')
  await page.getByRole('alertdialog', { name: '빌드를 삭제할까요?' }).getByRole('button', { name: '삭제' }).click()
  await expect(page.getByRole('status')).toHaveText('빌드를 삭제하지 못했어요')
  await expect(card).toBeVisible() // 캐시를 먼저 바꿨다가 쓰기 실패로 되돌렸다
  expect((await savedBuilds(page)).map((b) => b.id)).toEqual(['old'])
})

test('용량 초과: 빌드 상세에서 지우기 실패 → 머무르고 알림', async ({ page }) => {
  test.skip(!isDesktop(test.info().project.name), '저장소 로직은 프로필과 무관 — 데스크톱만')
  await page.goto('/builds')
  await seedBuilds(page, SEED)
  await page.goto('/build?id=old')
  await expect(page.locator('h1')).toHaveText('가렌')
  await failBuildWrites(page)
  await page.getByRole('button', { name: '빌드 삭제' }).click()
  await page.getByRole('alertdialog', { name: '빌드를 삭제할까요?' }).getByRole('button', { name: '삭제' }).click()
  await expect(page.getByRole('status')).toHaveText('빌드를 삭제하지 못했어요')
  await expect(page).toHaveURL(/\/build\?id=old$/)
  expect((await savedBuilds(page)).map((b) => b.id)).toEqual(['old'])
})

test('용량 초과: 아이템 화면 저장 실패 → 머무르고 알림, 다시 누르면 저장된다', async ({ page }) => {
  test.skip(!isDesktop(test.info().project.name), '저장소 로직은 프로필과 무관 — 데스크톱만')
  await page.goto('/home')
  await seedBuilds(page, SEED)
  await page.goto('/draft/aram?champion=Ahri&headliner=bees&seed=42')
  await playAramToItems(page)
  const restore = await failBuildWrites(page)
  await page.getByRole('button', { name: '저장' }).click()
  await expect(page.getByRole('status')).toHaveText('빌드 저장에 실패했어요')
  await expect(page).toHaveURL(/\/draft\/items$/)
  expect((await savedBuilds(page)).map((b) => b.id)).toEqual(['old'])

  await restore()
  await page.getByRole('button', { name: '저장' }).click()
  await expect(page).toHaveURL(/\/build\?id=.+&saved=1/)
  expect(await savedBuilds(page)).toHaveLength(2) // 실패한 시도가 유령 빌드로 남지 않는다
})

test('용량 초과: 커스텀 저장 실패 → 확인창 알림, 담은 것은 그대로', async ({ page }) => {
  test.skip(!isDesktop(test.info().project.name), '저장소 로직은 프로필과 무관 — 데스크톱만')
  await page.goto('/draft/custom?champion=Garen')
  await page.getByRole('button', { name: / 담기$/ }).first().click()
  await failBuildWrites(page)
  await page.getByRole('button', { name: '저장' }).click()
  const alert = page.getByRole('alertdialog', { name: '빌드 저장에 실패했어요' })
  await expect(alert).toBeVisible()
  await alert.getByRole('button', { name: '확인' }).click()
  await expect(page).toHaveURL(/\/draft\/custom\?champion=Garen$/)
  await expect(page.getByRole('button', { name: / 담기$/ }).first()).toBeDisabled() // 담은 카드는 그대로
  expect(await savedBuilds(page)).toEqual([])
})

test('두 탭 동시 저장: 옛 목록을 든 두 탭이 저장해도 둘 다 남고, 열려 있던 내 빌드 탭도 따라온다', async ({ context, page }) => {
  test.skip(!isDesktop(test.info().project.name), '저장소 로직은 프로필과 무관 — 데스크톱만')
  await page.goto('/builds')
  await seedBuilds(page, SEED)
  await page.reload()
  await expect(page.getByRole('button', { name: '가렌' })).toHaveCount(1)

  const tabs = await Promise.all([context.newPage(), context.newPage()])
  await Promise.all(tabs.map((t, i) => t.goto(`/draft/custom?champion=${i ? 'Ahri' : 'Yasuo'}`)))
  for (const t of tabs) await t.getByRole('button', { name: / 담기$/ }).first().click()
  // 두 탭이 같은 옛 목록을 들고 있다 — 저장은 쓰기 직전에 다시 읽으니 뒤에 저장한 탭이 앞 탭 것을 덮어쓰지 않는다.
  // ponytail: 같은 몇 ms 안에 두 탭이 동시에 쓰면(Promise.all 클릭) 하나를 잃는다 — localStorage엔 탭 간 트랜잭션이 없다.
  // 사람이 두 탭에서 그렇게 누를 수는 없어 막지 않았다. 필요해지면 navigator.locks + 비동기 저장.
  for (const t of tabs) {
    await t.getByRole('button', { name: '저장' }).click()
    await expect(t).toHaveURL(/\/build\?id=.+&saved=1/)
  }

  expect((await savedBuilds(page)).map((b) => b.championId).sort()).toEqual(['Ahri', 'Garen', 'Yasuo'])
  // 처음 탭은 storage 이벤트로 다시 불러온다
  await expect(page.getByRole('button', { name: /^(가렌|아리|야스오)$/ })).toHaveCount(3)
})
