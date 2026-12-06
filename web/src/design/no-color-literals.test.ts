// 색은 design/tokens.css 변수만 쓴다 — web/src(design 제외)에 #hex·rgb(·rgba( 리터럴이 있으면 실패
import { readFileSync, readdirSync } from 'node:fs'
import { join, relative } from 'node:path'
import { fileURLToPath } from 'node:url'
import { expect, test } from 'vitest'

const src = fileURLToPath(new URL('..', import.meta.url))
const skip = new Set(['design', 'routeTree.gen.ts'])
const LITERAL = /(?<![&\w])#(?:[0-9a-fA-F]{8}|[0-9a-fA-F]{6}|[0-9a-fA-F]{3,4})\b|\brgba?\(/

function files(dir: string): string[] {
  return readdirSync(dir, { withFileTypes: true }).flatMap((e) => {
    if (dir === src && skip.has(e.name)) return []
    const p = join(dir, e.name)
    if (e.isDirectory()) return files(p)
    return /\.(tsx?|css)$/.test(e.name) ? [p] : []
  })
}

test('design 밖에 색 리터럴 없음', () => {
  const hits = files(src).flatMap((f) =>
    readFileSync(f, 'utf8')
      .split('\n')
      .flatMap((line, i) => (LITERAL.test(line) ? [`${relative(src, f)}:${i + 1}: ${line.trim()}`] : [])),
  )
  expect(hits, '색은 var(--…) 토큰으로(design/tokens.css)').toEqual([])
})

test('검사가 실제로 잡는다', () => {
  for (const s of ["color: '#0E0F12'", 'background: rgba(0,0,0,.5)', 'fill="#fff"', 'rgb(1 2 3)']) expect(LITERAL.test(s), s).toBe(true)
  for (const s of ['href="#main"', '&#123;', 'var(--accent)', "id: 'abc#1'"]) expect(LITERAL.test(s), s).toBe(false)
})
