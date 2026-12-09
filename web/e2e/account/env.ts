// 계정 e2e 주소 — 설정(playwright.account.config.ts)과 시나리오가 같이 쓴다.
// 로컬: 워크트리별 포트(일반 e2e·dev 서버와 안 겹치게). CI: compose가 띄운 API(E2E_API_URL)와 고정 웹 포트(E2E_WEB_PORT)
import { ports } from '../../aliases.ts'

const slot = ports.e2e - 8788
export const webPort = Number(process.env.E2E_WEB_PORT ?? 8900 + slot)
export const apiPort = 4200 + slot
export const WEB = `http://localhost:${webPort}`
export const API = process.env.E2E_API_URL ?? `http://localhost:${apiPort}`
