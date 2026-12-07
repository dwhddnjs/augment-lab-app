// W-50 흐름: 화면을 잇는 사용자 경로. 프로필 고르기는 진행 기록(W-50) 참고 — 핵심 흐름은 4개 프로필, 나머지는 데스크톱만.
import { expect, isDesktop, playAramToItems, savedBuilds, seedBuilds, test } from './fixtures.ts'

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

test('커스텀: 증강·아이템 담기 → 저장 → 상세', async ({ page }, info) => {
  await page.goto('/home')
  await page.getByRole('button', { name: isDesktop(info.project.name) ? '드래프트 시작' : '추가' }).click()
  await page.getByRole('dialog', { name: '드래프트 모드' }).getByRole('button', { name: /커스텀/ }).click()
  const sheet = page.getByRole('dialog', { name: '챔피언 선택' })
  await sheet.getByRole('searchbox').fill('가렌')
  await sheet.getByRole('button', { name: '가렌', exact: true }).click()
  await sheet.getByRole('button', { name: '시작' }).click()
  await expect(page).toHaveURL(/\/draft\/custom\?champion=Garen$/)

  // 증강 두 장(클릭 담기) → 아이템으로 전환 → 한 개
  const augments = page.getByRole('button', { name: / 담기$/ })
  await augments.nth(0).click()
  await augments.nth(1).click()
  await page.getByRole('switch', { name: '증강 · 아이템 전환' }).click()
  await page.getByRole('button', { name: / 담기$/ }).first().click()
  await page.getByRole('button', { name: '저장' }).click()

  await expect(page).toHaveURL(/\/build\?id=.+&saved=1/)
  await expect(page.locator('h1')).toHaveText('가렌')
  const [build] = await savedBuilds(page)
  expect(build).toMatchObject({ championId: 'Garen', mode: 'aram', custom: true })
  expect(build!.augmentIds).toHaveLength(2)
  expect(build!.itemIds).toHaveLength(1)
})

test('티어리스트: 초성 검색 → 챔피언 페이지', async ({ page }) => {
  await page.goto('/tierlist')
  await page.getByRole('searchbox', { name: '챔피언 검색 (초성 가능)' }).fill('ㅇㄹ')
  await page.getByRole('link', { name: /^아리/ }).first().click()
  await expect(page).toHaveURL(/\/tierlist\/ahri$/)
  await expect(page.locator('h1')).toHaveText('아리')
})

test('마이페이지: 테마·언어를 바꾸면 저장되고 새로고침해도 남는다', async ({ page }) => {
  test.skip(!isDesktop(test.info().project.name), '설정 저장은 프로필과 무관 — 데스크톱만')
  await page.goto('/mypage')
  await page.getByRole('combobox', { name: '테마' }).selectOption('light')
  await expect(page.locator('html')).toHaveAttribute('data-theme', 'light')
  await page.getByRole('combobox', { name: '언어' }).selectOption('en')
  await expect(page).toHaveURL(/\/en\/mypage$/)
  await expect(page.locator('h1')).toHaveText('My Page')
  await expect(page.locator('html')).toHaveAttribute('lang', 'en')
  expect(await page.evaluate(() => [localStorage.getItem('theme:v1'), localStorage.getItem('locale:v1')])).toEqual(['light', 'en'])

  await page.reload()
  await expect(page.locator('html')).toHaveAttribute('data-theme', 'light')
  await expect(page.locator('h1')).toHaveText('My Page')
  // 로케일은 경로가 이긴다 — 저장값이 en이어도 / 는 한국어
  await page.goto('/home')
  await expect(page.locator('h1')).toHaveText('메인')
  // 상단 바 언어 버튼
  await page.getByRole('group', { name: '언어' }).getByRole('button', { name: 'EN' }).click()
  await expect(page).toHaveURL(/\/en\/home$/)
  await expect(page.locator('h1')).toHaveText('Home')
})

test('데이터 관리: .alab 백업 → 초기화 → 복원', async ({ page }) => {
  test.skip(!isDesktop(test.info().project.name), '파일 왕복은 프로필과 무관 — 데스크톱만')
  await page.goto('/mypage/data')
  await seedBuilds(page, [{ id: 'b1', championId: 'Ahri' }, { id: 'b2', championId: 'Garen' }])
  await page.evaluate(() => {
    localStorage.setItem('theme:v1', 'light')
    localStorage.setItem('locale:v1', 'en') // 경로(ko)와 다른 저장값 — 복원하면 주소를 옮긴다(W-33)
  })
  await page.reload()

  // 백업 = 다운로드
  const [download] = await Promise.all([page.waitForEvent('download'), page.getByRole('button', { name: /^백업/ }).click()])
  expect(download.suggestedFilename()).toMatch(/^augment-lab-\d{4}-\d{2}-\d{2}\.alab$/)
  const file = await download.path()

  // 초기화
  await page.getByRole('button', { name: /^초기화/ }).click()
  await page.getByRole('alertdialog', { name: '모든 데이터를 삭제할까요?' }).getByRole('button', { name: '삭제' }).click()
  await expect(page.getByRole('alertdialog', { name: '삭제했습니다' })).toBeVisible()
  await page.getByRole('alertdialog', { name: '삭제했습니다' }).getByRole('button', { name: '확인' }).click()
  expect(await savedBuilds(page)).toEqual([])
  await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark')

  // 복원
  const [chooser] = await Promise.all([page.waitForEvent('filechooser'), page.getByRole('button', { name: /^복원/ }).click()])
  await chooser.setFiles(file)
  const confirm = page.getByRole('alertdialog', { name: '데이터를 복원할까요?' })
  await expect(confirm).toContainText('빌드 2개로')
  await confirm.getByRole('button', { name: '복원' }).click()
  await expect(page.getByRole('alertdialog', { name: 'Restored' })).toBeVisible()
  await expect(page).toHaveURL(/\/en\/mypage\/data$/)
  await expect(page.locator('h1')).toHaveText('Manage Data')
  expect((await savedBuilds(page)).map((b) => b.id).sort()).toEqual(['b1', 'b2'])
  await expect(page.locator('html')).toHaveAttribute('data-theme', 'light')
})
