// 게임 데이터 발행(spec data-release.md §1) — `npm run build`의 마지막 단계. 앱이 출시 없이 새 데이터를 받는다.
//   data/*.json 15개 → dist/client/data/v1/<sha256>.json + manifest.json
//   data/img/*        → dist/client/data/v1/img/ (원본 CDN에 없는 증강 아이콘, 있을 때만)
// 하나라도 없거나 JSON이 아니면 exit 1. releaseId = 발행 커밋의 짧은 해시(12자).
import { execFileSync } from 'node:child_process'
import { createHash } from 'node:crypto'
import { cpSync, existsSync, mkdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'

/** 앱이 읽는 파일 전부. 바꾸면 /v2 문제인지 먼저 본다(§1.1) */
export const DATA_FILES = [
  'aram-item-ids.json',
  'augments.en.json',
  'augments.ko.json',
  'champion-spells.en.json',
  'champion-spells.ko.json',
  'champions.en.json',
  'champions.ko.json',
  'headliners.en.json',
  'headliners.ko.json',
  'items.en.json',
  'items.ko.json',
  'tierlist-items.en.json',
  'tierlist-items.ko.json',
  'tierlist.json',
  'version.json',
] as const

export interface ReleaseManifest {
  format: 1
  releaseId: string
  publishedAt: string
  patch: string
  ddragonVersion: string
  files: Record<string, { sha256: string; size: number; path: string }>
}

/** data/ 폴더 → 매니페스트와 해시 이름 파일(바이트 그대로). 순수 — 같은 입력이면 같은 출력 */
export function buildRelease(dataDir: URL, releaseId: string, publishedAt: string) {
  const blobs: Array<{ name: string; bytes: Buffer }> = []
  const files: ReleaseManifest['files'] = {}
  for (const name of DATA_FILES) {
    const file = new URL(name, dataDir)
    if (!existsSync(file)) throw new Error(`emit-data-release: ${name} 없음`)
    const bytes = readFileSync(file)
    try {
      JSON.parse(bytes.toString('utf8'))
    } catch {
      throw new Error(`emit-data-release: ${name}가 JSON이 아님`)
    }
    const sha256 = createHash('sha256').update(bytes).digest('hex')
    blobs.push({ name: `${sha256}.json`, bytes })
    files[name] = { sha256, size: bytes.length, path: `/data/v1/${sha256}.json` }
  }
  const version = JSON.parse(readFileSync(new URL('version.json', dataDir), 'utf8')) as Record<string, unknown>
  if (typeof version.patch !== 'string' || typeof version.ddragonVersion !== 'string')
    throw new Error('emit-data-release: version.json에 patch·ddragonVersion 없음')
  const manifest: ReleaseManifest = {
    format: 1,
    releaseId,
    publishedAt,
    patch: version.patch,
    ddragonVersion: version.ddragonVersion,
    files,
  }
  return { manifest, blobs }
}

/** outDir(= dist/client/data/v1/)를 비우고 새로 쓴다 */
export function emitRelease(dataDir: URL, outDir: URL, releaseId: string, publishedAt: string) {
  const { manifest, blobs } = buildRelease(dataDir, releaseId, publishedAt)
  rmSync(outDir, { recursive: true, force: true })
  mkdirSync(outDir, { recursive: true })
  for (const b of blobs) writeFileSync(new URL(b.name, outDir), b.bytes)
  writeFileSync(new URL('manifest.json', outDir), `${JSON.stringify(manifest, null, 2)}\n`)
  const img = new URL('img/', dataDir)
  if (existsSync(img)) cpSync(img, new URL('img/', outDir), { recursive: true })
  return manifest
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  try {
    const releaseId = execFileSync('git', ['rev-parse', '--short=12', 'HEAD'], { encoding: 'utf8' }).trim()
    const m = emitRelease(
      new URL('../../data/', import.meta.url),
      new URL('../dist/client/data/v1/', import.meta.url),
      releaseId,
      new Date().toISOString(),
    )
    console.log(`emit-data-release: ${Object.keys(m.files).length}개 · releaseId ${m.releaseId} · patch ${m.patch}`)
  } catch (e) {
    console.error((e as Error).message)
    process.exit(1)
  }
}
