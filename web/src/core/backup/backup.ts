// .alab 백업 형식(storage.md §3, RN backup-format.ts). IO 없음 — 내보내기·복원은 infra/storage/backup.ts.
// 값은 저장된 원문 문자열 그대로 담는다(빌드는 JSON 안의 JSON 문자열). 앱(iOS·Android)과 바이트 단위로 같다.

/** 백업·복원·초기화 대상. 리뷰 요청·프리웜 플래그는 뺀다 */
export const BACKUP_KEYS = ['builds:v1', 'theme:v1', 'locale:v1'] as const
export type BackupKey = (typeof BACKUP_KEYS)[number]
export type BackupData = Partial<Record<BackupKey, string>>

const APP_ID = 'augment-lab'
const FORMAT_VERSION = 1

export interface BackupFile {
  app: typeof APP_ID
  version: typeof FORMAT_VERSION
  /** ISO 8601. 파일에 없으면 '' */
  exportedAt: string
  /** 저장된 적 없는 키는 빠진다(복원할 때 지울 대상) */
  data: BackupData
}

/** parseBackup 실패 코드(검증 순서대로) — 앱과 같은 문자열 */
export type BackupErrorCode = 'not-json' | 'not-object' | 'not-augment-lab' | 'unsupported-version' | 'no-data' | 'builds-corrupt'

export class BackupError extends Error {
  constructor(readonly code: BackupErrorCode) {
    super(code)
  }
}

/** `JSON.stringify(file, null, 2)`. data 키는 BACKUP_KEYS 순서로 담는다 */
export function serializeBackup(data: BackupData, exportedAt: string): string {
  const ordered: BackupData = {}
  for (const k of BACKUP_KEYS) if (data[k] !== undefined) ordered[k] = data[k]
  const file: BackupFile = { app: APP_ID, version: FORMAT_VERSION, exportedAt, data: ordered }
  return JSON.stringify(file, null, 2)
}

/** `augment-lab-2026-08-20.alab` — 사용자가 보는 값이라 UTC가 아니라 기기 로컬 날짜 */
export function backupFileName(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0')
  return `augment-lab-${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}.alab`
}

/** .alab 텍스트를 검증해 읽는다. 우리 파일이 아니거나 손상됐으면 BackupError — 호출부는 실패만 알리고 저장소를 건드리지 않는다 */
export function parseBackup(text: string): BackupFile {
  let raw: unknown
  try {
    raw = JSON.parse(text)
  } catch {
    throw new BackupError('not-json')
  }
  if (!raw || typeof raw !== 'object' || Array.isArray(raw)) throw new BackupError('not-object')
  const file = raw as Record<string, unknown>
  if (file.app !== APP_ID) throw new BackupError('not-augment-lab')
  if (file.version !== FORMAT_VERSION) throw new BackupError('unsupported-version')
  if (!file.data || typeof file.data !== 'object' || Array.isArray(file.data)) throw new BackupError('no-data')

  const source = file.data as Record<string, unknown>
  const data: BackupData = {}
  // 화이트리스트 밖 키·문자열 아닌 값은 조용히 버린다(미래 버전 파일도 아는 키만 복원)
  for (const key of BACKUP_KEYS) {
    const value = source[key]
    if (typeof value === 'string') data[key] = value
  }
  // 빌드는 반드시 JSON 배열 — 깨진 값을 넣으면 목록이 통째로 비어 보인다
  const builds = data['builds:v1']
  if (builds !== undefined) {
    let parsed: unknown
    try {
      parsed = JSON.parse(builds)
    } catch {
      throw new BackupError('builds-corrupt')
    }
    if (!Array.isArray(parsed)) throw new BackupError('builds-corrupt')
  }
  return { app: APP_ID, version: FORMAT_VERSION, exportedAt: typeof file.exportedAt === 'string' ? file.exportedAt : '', data }
}
