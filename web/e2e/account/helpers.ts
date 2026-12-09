// 계정 e2e 도우미 — 웹 화면으로 로그인·저장하고, "다른 기기"는 API를 직접 부른다.
import type { Page } from '@playwright/test'
import { expect, savedBuilds } from '../fixtures.ts'
import { API } from './env.ts'

/** 테스트마다 새 이메일 — 이메일별 60초 제한(늘 켜짐)과 안 부딪히게 */
export const newEmail = (tag: string) => `e2e-${tag}-${Date.now()}-${Math.random().toString(36).slice(2, 7)}@example.com`

async function mailboxCode(email: string): Promise<string> {
  let code = ''
  await expect
    .poll(async () => {
      const res = await fetch(`${API}/test/mailbox?email=${encodeURIComponent(email)}`)
      code = res.ok ? (((await res.json()) as { code: string | null }).code ?? '') : ''
      return code
    })
    .toMatch(/^\d{6}$/)
  return code
}

/** 마이페이지 → 로그인 시트 → 이메일 → 테스트 메일함의 코드 → 로그인 상태 */
export async function signIn(page: Page, email: string) {
  await page.goto('/mypage')
  await page.getByRole('button', { name: /^로그인/ }).click()
  await page.getByLabel('이메일').fill(email)
  await page.getByRole('button', { name: '코드 받기' }).click()
  await page.getByLabel('인증 코드').fill(await mailboxCode(email)) // 6자리가 차면 바로 확인
  // 이메일은 코드 화면 안내문에도 나온다 — 로그인 상태 행(로그아웃)으로 끝을 본다
  await expect(page.getByRole('button', { name: '로그아웃' })).toBeVisible()
}

/** 지금 웹 세션 토큰 — "다른 기기"도 같은 계정이면 동기화 결과가 같다(서버는 기기를 구분하지 않는다) */
export const token = (page: Page) =>
  page.evaluate(() => (JSON.parse(localStorage.getItem('session') ?? 'null') as { token: string } | null)?.token ?? null)

/** 커스텀 화면에서 가렌 빌드 하나 저장 → 빌드 id */
export async function saveCustomBuild(page: Page): Promise<string> {
  await page.goto('/home')
  await page.getByRole('link', { name: '드래프트 시작' }).click()
  await page.getByRole('dialog', { name: '드래프트 모드' }).getByRole('button', { name: /커스텀/ }).click()
  const sheet = page.getByRole('dialog', { name: '챔피언 선택' })
  await sheet.getByRole('searchbox').fill('가렌')
  await sheet.getByRole('button', { name: '가렌', exact: true }).click()
  await sheet.getByRole('button', { name: '시작' }).click()
  await page.getByRole('button', { name: / 담기$/ }).first().click()
  await page.getByRole('button', { name: '저장' }).click()
  await expect(page).toHaveURL(/\/build\?id=.+&saved=1/)
  return new URL(page.url()).searchParams.get('id')!
}

export const localIds = async (page: Page) => (await savedBuilds(page)).map((b) => b.id).sort()

type SyncBody = { cursor: number; puts?: unknown[]; dels?: string[] }
type SyncResult = { cursor: number; changes: Array<{ id: string; build?: unknown; deleted?: true }> }

/** "다른 기기" — 이 토큰으로 POST /v1/sync */
export async function sync(tok: string, body: SyncBody): Promise<{ status: number; json: SyncResult | null }> {
  const res = await fetch(`${API}/v1/sync`, {
    method: 'POST',
    headers: { authorization: `Bearer ${tok}`, 'content-type': 'application/json' },
    body: JSON.stringify({ puts: [], dels: [], ...body }),
  })
  return { status: res.status, json: res.ok ? ((await res.json()) as SyncResult) : null }
}

/** 서버에 살아 있는 빌드 id(cursor 0이면 지운 표시는 안 온다) */
export async function serverIds(tok: string): Promise<string[]> {
  const { json } = await sync(tok, { cursor: 0 })
  return (json?.changes ?? []).filter((c) => !c.deleted).map((c) => c.id).sort()
}

export const otherDeviceBuild = (id: string) => ({
  id,
  mode: 'aram',
  championId: 'Ahri',
  augmentIds: [],
  itemIds: [],
  createdAt: new Date().toISOString(),
})
