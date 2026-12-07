// W-50 흐름: 화면을 잇는 사용자 경로. 프로필 고르기는 진행 기록(W-50) 참고 — 핵심 흐름은 4개 프로필, 나머지는 데스크톱만.
import { expect, isDesktop, playAramToItems, savedBuilds, test } from './fixtures.ts'

test('랜딩 → 홈 → + → 칼바람 → 아이템 → 저장 → 상세 → 내 빌드', async ({ page }, info) => {
  await page.goto('/')
  // 랜딩 → 홈: 데스크톱은 상단 바 "메인", 모바일은 랜딩에 홈 링크가 없어 티어리스트 CTA → 탭바 "메인"
  if (isDesktop(info.project.name)) {
    await page.getByRole('navigation', { name: '주 메뉴' }).getByRole('link', { name: '메인' }).click()
  } else {
    await page.getByRole('link', { name: '칼바람 티어리스트' }).click()
    await page.getByRole('navigation', { name: '탭' }).getByRole('link', { name: '메인' }).click()
  }
  await expect(page).toHaveURL(/\/home$/)
  await expect(page.locator('h1')).toHaveText('메인')

  // + → 칼바람 → 챔피언 → ✓
  await page.getByRole('button', { name: isDesktop(info.project.name) ? '드래프트 시작' : '추가' }).click()
  await page.getByRole('dialog', { name: '드래프트 모드' }).getByRole('button', { name: /칼바람/ }).click()
  const sheet = page.getByRole('dialog', { name: '챔피언 선택' })
  await sheet.getByRole('searchbox').fill('아리')
  await sheet.getByRole('button', { name: '아리', exact: true }).click()
  await sheet.getByRole('button', { name: '시작' }).click()
  await expect(page).toHaveURL(/\/draft\/aram\?champion=Ahri$/)
  await expect(page.locator('h1')).toHaveText('칼바람 드래프트')

  // 같은 판을 결정적으로: 헤드라이너·seed를 주소로 고정(새 판이 시작된다)
  await page.goto('/draft/aram?champion=Ahri&headliner=bees&seed=42')
  await playAramToItems(page)
  await expect(page.locator('h1')).toContainText('아이템 선택')

  // 아이템 두 개 → 저장
  const grid = page.locator('[class*="_grid_"] button')
  await grid.nth(0).click()
  await grid.nth(1).click()
  await expect(page.locator('h1')).toContainText('2 / 6')
  await page.getByRole('button', { name: '저장' }).click()

  // 상세(?saved=1, 확인창 없이)
  await expect(page).toHaveURL(/\/build\?id=.+&saved=1/)
  await expect(page.locator('h1')).toHaveText('아리')
  const [build] = await savedBuilds(page)
  expect(build).toMatchObject({ championId: 'Ahri' })
  expect(build!.augmentIds).toHaveLength(4)
  expect(build!.itemIds).toHaveLength(2)

  // 상세의 뒤로 = 홈(드래프트로 돌아가지 않는다) → 최근 빌드 → 모두 보기 → 내 빌드
  await page.getByRole('button', { name: '뒤로' }).click()
  await expect(page).toHaveURL(/\/home$/)
  await page.getByRole('button', { name: '전체 보기' }).click()
  await expect(page).toHaveURL(/\/builds$/)
  await expect(page.getByRole('button', { name: '아리' })).toHaveCount(1)
})
