// 계정·동기화 e2e(S-11) — 실제 서버 + 실제 웹 빌드. 구글은 외부 로그인이라 빼고 서버 통합 테스트(S-04)로 갈음한다.
import { expect, test } from '../fixtures.ts'
import { API } from './env.ts'
import { localIds, newEmail, otherDeviceBuild, saveCustomBuild, serverIds, signIn, sync, token } from './helpers.ts'

test('① 로그인 → 저장하면 다른 기기에 보이고 ② 다른 기기의 저장·삭제가 새로고침 뒤 웹에 반영된다', async ({ page }) => {
  await signIn(page, newEmail('roundtrip'))
  const tok = (await token(page))!
  const mine = await saveCustomBuild(page)
  await expect.poll(() => serverIds(tok), { timeout: 15_000 }).toEqual([mine]) // 2초 디바운스 뒤

  // 다른 기기: 새 빌드 하나 올리고, 웹이 만든 빌드는 지운다
  const theirs = `other-${Date.now()}`
  expect((await sync(tok, { cursor: 0, puts: [otherDeviceBuild(theirs)], dels: [mine] })).status).toBe(200)
  await page.reload() // 마운트 때 바로 동기화
  await expect.poll(() => localIds(page)).toEqual([theirs])
})

test('③ 서버에 못 닿는 동안 저장한 빌드는 다시 닿으면 올라간다', async ({ page, errors }) => {
  await signIn(page, newEmail('offline'))
  const tok = (await token(page))!
  await page.route(`${API}/**`, (r) => r.abort('internetdisconnected'))
  const id = await saveCustomBuild(page)
  await page.waitForTimeout(3_000) // 디바운스 2초 → 실패
  expect(await localIds(page)).toEqual([id])
  expect(await serverIds(tok)).toEqual([])

  await page.unroute(`${API}/**`)
  errors.splice(0) // 끊긴 동안의 요청 실패 로그는 의도한 것
  await page.reload()
  await expect.poll(() => serverIds(tok), { timeout: 15_000 }).toEqual([id])
})

test('④ 로그아웃해도 기기의 빌드는 남는다', async ({ page }) => {
  await signIn(page, newEmail('logout'))
  const tok = (await token(page))!
  const id = await saveCustomBuild(page)
  await expect.poll(() => serverIds(tok), { timeout: 15_000 }).toEqual([id])

  await page.goto('/mypage')
  await page.getByRole('button', { name: '로그아웃' }).click()
  await expect(page.getByRole('button', { name: /^로그인/ })).toBeVisible()
  expect(await token(page)).toBeNull()
  expect(await page.evaluate(() => localStorage.getItem('sync:state'))).toBeNull()
  expect(await localIds(page)).toEqual([id])
  expect((await fetch(`${API}/v1/me`, { headers: { authorization: `Bearer ${tok}` } })).status).toBe(401)
})

test('⑤ 탈퇴하면 계정은 사라지고(옛 토큰 401) 웹의 빌드는 남는다', async ({ page }) => {
  await signIn(page, newEmail('delete'))
  const tok = (await token(page))!
  const id = await saveCustomBuild(page)
  await expect.poll(() => serverIds(tok), { timeout: 15_000 }).toEqual([id])

  await page.goto('/mypage')
  await page.getByRole('button', { name: '계정 삭제' }).click()
  await page.getByRole('alertdialog', { name: '계정을 삭제할까요?' }).getByRole('button', { name: '삭제', exact: true }).click()
  await expect(page.getByRole('button', { name: /^로그인/ })).toBeVisible()
  expect(await token(page)).toBeNull()
  expect(await localIds(page)).toEqual([id])
  // 계정·빌드 행 cascade 삭제 자체는 서버 통합 테스트(S-02·S-06)가 본다
  expect((await sync(tok, { cursor: 0 })).status).toBe(401)
})

test('⑥ 탭 두 개에서 동시에 저장해도 중복·유실이 없다', async ({ page, context }) => {
  await signIn(page, newEmail('tabs'))
  const tok = (await token(page))!
  const other = await context.newPage()
  await other.goto('/mypage')
  const ids = (await Promise.all([saveCustomBuild(page), saveCustomBuild(other)])).sort()
  expect(new Set(ids).size).toBe(2)

  await expect.poll(() => serverIds(tok), { timeout: 20_000 }).toEqual(ids)
  for (const p of [page, other]) await expect.poll(() => localIds(p)).toEqual(ids)
})
