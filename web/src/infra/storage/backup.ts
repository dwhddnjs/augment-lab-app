// .alab 내보내기·복원·초기화(storage.md §3.3, RN backup.ts). 형식은 core/backup/backup.ts.
// 웹: 공유 시트 대신 Blob 다운로드, 파일 선택은 <input type="file">이 준 File을 readBackupFile에 넘긴다.
import { BACKUP_KEYS, backupFileName, parseBackup, serializeBackup, type BackupData, type BackupFile } from '../../core/backup/backup.ts'
import { BUILDS_KEY } from '../../core/storage/builds.ts'
import { kv as defaultKv, type Kv, type KvResult } from '../kv.ts'
import { reloadSettings } from '../settings/settings.ts'
import { buildStore, type BuildStore } from './build-store.ts'

function must(r: KvResult<unknown>) {
  if (!r.ok) throw r.error
}

export function createBackup(kv: Kv, builds: BuildStore, reloadOthers: () => void) {
  const reload = () => {
    builds.reload()
    reloadOthers()
  }
  return {
    /** 지금 데이터를 .alab 텍스트로. 저장된 적 없는 키는 빠지고, 빌드 원문은 화면에 보이는 정리된 목록으로 바꾼다 */
    exportText(now = new Date()): string {
      const data: BackupData = {}
      for (const key of BACKUP_KEYS) {
        const r = kv.get(key)
        if (r.ok && r.value != null) data[key] = r.value
      }
      if (data[BUILDS_KEY] != null) data[BUILDS_KEY] = JSON.stringify(builds.list())
      return serializeBackup(data, now.toISOString())
    },
    /** 병합이 아니라 교체 — 파일의 키를 쓰고, 빠진 키를 지우고, 다시 불러온다. 쓰기가 먼저라 중간 실패에도 빈 저장소가 남지 않는다 */
    apply(file: BackupFile): void {
      for (const key of BACKUP_KEYS) {
        const v = file.data[key]
        if (v !== undefined) must(kv.set(key, v))
      }
      for (const key of BACKUP_KEYS) if (file.data[key] === undefined) must(kv.remove(key))
      reload()
    },
    /** 백업 대상 키만 지운다. 리뷰 요청·프리웜 플래그는 남는다 */
    reset(): void {
      for (const key of BACKUP_KEYS) must(kv.remove(key))
      reload()
    },
  }
}

const backup = createBackup(defaultKv, buildStore, reloadSettings)
export const exportBackupText = backup.exportText
export const applyBackup = backup.apply
export const resetAllData = backup.reset

/** 고른 파일을 읽어 검증한다. 우리 파일이 아니거나 손상됐으면 BackupError(저장소는 그대로). 확인창 개수는 parseBuilds(file.data['builds:v1']).length */
export async function readBackupFile(file: Blob): Promise<BackupFile> {
  return parseBackup(await file.text())
}

/** `augment-lab-YYYY-MM-DD.alab`(로컬 날짜)으로 내려받는다. 브라우저 전용 */
export function downloadBackup(now = new Date()): void {
  const url = URL.createObjectURL(new Blob([exportBackupText(now)], { type: 'application/octet-stream' }))
  const a = document.createElement('a')
  a.href = url
  a.download = backupFileName(now)
  a.click()
  // 클릭이 내려받기를 시작한 뒤에 놓는다(바로 놓으면 사파리가 빈 파일을 받는다)
  setTimeout(() => URL.revokeObjectURL(url), 30_000)
}
