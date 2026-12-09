import { createHash } from 'node:crypto'
import { cpSync, existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { pathToFileURL } from 'node:url'
import { afterEach, describe, expect, it } from 'vitest'
import { buildRelease, DATA_FILES, emitRelease } from './emit-data-release.ts'

const data = new URL('../../data/', import.meta.url)
const temps: string[] = []
const tempDir = () => {
  const d = mkdtempSync(join(tmpdir(), 'w73-'))
  temps.push(d)
  return pathToFileURL(`${d}/`)
}
afterEach(() => {
  for (const d of temps.splice(0)) rmSync(d, { recursive: true, force: true })
})

describe('emit-data-release', () => {
  it('매니페스트 모양 — 15개, version.json 값, 경로 = 해시', () => {
    const { manifest } = buildRelease(data, 'abc123def456', '2026-12-10T04:30:00.000Z')
    const version = JSON.parse(readFileSync(new URL('version.json', data), 'utf8'))
    expect(manifest).toMatchObject({ format: 1, releaseId: 'abc123def456', publishedAt: '2026-12-10T04:30:00.000Z' })
    expect(manifest.patch).toBe(version.patch)
    expect(manifest.ddragonVersion).toBe(version.ddragonVersion)
    expect(Object.keys(manifest.files).sort()).toEqual([...DATA_FILES].sort())
    for (const f of Object.values(manifest.files)) expect(f.path).toBe(`/data/v1/${f.sha256}.json`)
  })

  it('쓴 파일의 sha256·size가 매니페스트와 같고 원본 바이트 그대로', () => {
    const out = tempDir()
    const m = emitRelease(data, out, 'r', 't')
    expect(JSON.parse(readFileSync(new URL('manifest.json', out), 'utf8'))).toEqual(m)
    for (const [name, f] of Object.entries(m.files)) {
      const bytes = readFileSync(new URL(`${f.sha256}.json`, out))
      expect(createHash('sha256').update(bytes).digest('hex')).toBe(f.sha256)
      expect(bytes.length).toBe(f.size)
      expect(bytes.equals(readFileSync(new URL(name, data)))).toBe(true)
    }
  })

  it('같은 입력 → 같은 출력', () => {
    expect(buildRelease(data, 'r', 't')).toEqual(buildRelease(data, 'r', 't'))
  })

  it('파일이 없거나 JSON이 아니면 실패, data/img는 복사', () => {
    const src = tempDir()
    for (const n of DATA_FILES) cpSync(new URL(n, data), new URL(n, src))
    writeFileSync(new URL('items.ko.json', src), '{ 깨짐')
    expect(() => buildRelease(src, 'r', 't')).toThrow('items.ko.json가 JSON이 아님')
    rmSync(new URL('items.ko.json', src))
    expect(() => buildRelease(src, 'r', 't')).toThrow('items.ko.json 없음')
    cpSync(new URL('items.ko.json', data), new URL('items.ko.json', src))

    mkdirSync(new URL('img/', src))
    cpSync(new URL('version.json', data), new URL('img/x.png', src))
    const out = tempDir()
    emitRelease(src, out, 'r', 't')
    expect(existsSync(new URL('img/x.png', out))).toBe(true)
  })
})
