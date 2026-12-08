// 통합 테스트 시작 전 한 번 — 워크트리 전용 테스트 DB(aal_<slot>_test)를 만들고 마이그레이션
import { dbNames } from '../aliases.mts'
import { ensureDatabase, migrate } from '../scripts/db.mts'

export default async function setup() {
  await ensureDatabase(dbNames.test)
  migrate(dbNames.test)
}
