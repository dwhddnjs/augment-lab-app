import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import { parseBuilds } from '../storage/builds.ts'
import { BackupError, backupFileName, parseBackup, serializeBackup, type BackupErrorCode } from './backup.ts'

const fixture = (name: string) => readFileSync(new URL(`./fixtures/${name}`, import.meta.url), 'utf8')
const builds = JSON.stringify([
  { id: 'a', mode: 'aram', championId: 'Ahri', augmentIds: [], itemIds: [], createdAt: '2026-08-20T00:00:00.000Z' },
  { id: 'b', mode: 'aram', championId: 'Jinx', augmentIds: [], itemIds: [], createdAt: '2026-08-19T00:00:00.000Z' },
])
const exportedAt = '2026-08-20T09:30:00.000Z'

describe('.alab 형식', () => {
  it('RN serializeBackup 바이트 골든(iOS·Android 테스트와 같은 값)', () => {
    expect(serializeBackup({ 'builds:v1': '[{"id":"a","note":"x/y\\n"}]', 'theme:v1': 'dark', 'locale:v1': 'ko' }, exportedAt)).toBe(
      '{\n  "app": "augment-lab",\n  "version": 1,\n  "exportedAt": "2026-08-20T09:30:00.000Z",\n  "data": {\n    "builds:v1": "[{\\"id\\":\\"a\\",\\"note\\":\\"x/y\\\\n\\"}]",\n    "theme:v1": "dark",\n    "locale:v1": "ko"\n  }\n}',
    )
    expect(serializeBackup({}, '')).toBe('{\n  "app": "augment-lab",\n  "version": 1,\n  "exportedAt": "",\n  "data": {}\n}')
    // 넘긴 순서와 상관없이 BACKUP_KEYS 순서
    expect(serializeBackup({ 'locale:v1': 'ko', 'theme:v1': 'dark' }, '')).toBe(serializeBackup({ 'theme:v1': 'dark', 'locale:v1': 'ko' }, ''))
  })

  it('왕복', () => {
    const data = { 'builds:v1': builds, 'theme:v1': 'dark', 'locale:v1': 'ko' }
    expect(parseBackup(serializeBackup(data, exportedAt))).toEqual({ app: 'augment-lab', version: 1, exportedAt, data })
  })

  it('파일 이름은 로컬 날짜', () => {
    expect(backupFileName(new Date(2026, 7, 20, 4, 57))).toBe('augment-lab-2026-08-20.alab')
    expect(backupFileName(new Date(2026, 0, 5, 0, 0))).toBe('augment-lab-2026-01-05.alab')
    expect(backupFileName(new Date(2026, 11, 31, 23, 59))).toBe('augment-lab-2026-12-31.alab')
  })

  it('일부 키만 있어도 통과, 화이트리스트 밖·문자열 아닌 값은 버린다, exportedAt 없으면 빈 문자열', () => {
    expect(parseBackup(serializeBackup({ 'locale:v1': 'en' }, exportedAt)).data).toEqual({ 'locale:v1': 'en' })
    const extra = parseBackup('{"app":"augment-lab","version":1,"data":{"locale:v1":"ko","session:v9":"secret-token","theme:v1":3}}')
    expect(extra.data).toEqual({ 'locale:v1': 'ko' })
    expect(extra.exportedAt).toBe('')
  })

  it.each<[string, BackupErrorCode]>([
    ['{ not json', 'not-json'],
    ['', 'not-json'],
    ['[1,2,3]', 'not-object'],
    ['null', 'not-object'],
    ['5', 'not-object'],
    ['{"app":"other","version":1,"data":{}}', 'not-augment-lab'],
    ['{"version":1,"data":{}}', 'not-augment-lab'],
    ['{"app":"augment-lab","version":2,"data":{}}', 'unsupported-version'],
    ['{"app":"augment-lab","version":"1","data":{}}', 'unsupported-version'],
    ['{"app":"augment-lab","version":1}', 'no-data'],
    ['{"app":"augment-lab","version":1,"data":[]}', 'no-data'],
    ['{"app":"augment-lab","version":1,"data":"x"}', 'no-data'],
    ['{"app":"augment-lab","version":1,"data":{"builds:v1":"{oops"}}', 'builds-corrupt'],
    ['{"app":"augment-lab","version":1,"data":{"builds:v1":"{\\"a\\":1}"}}', 'builds-corrupt'],
    // 검증 순서: 앞 단계가 먼저 걸린다
    ['{"app":"other","version":2}', 'not-augment-lab'],
    ['{"app":"augment-lab","version":2}', 'unsupported-version'],
  ])('거부 %s → %s', (text, code) => {
    let err: unknown
    try {
      parseBackup(text)
    } catch (e) {
      err = e
    }
    expect(err).toBeInstanceOf(BackupError)
    expect((err as BackupError).code).toBe(code)
    expect((err as BackupError).message).toBe(code)
  })
})

// 실제 앱 코드로 만든 파일: ios.alab = AugmentCore BuildStore.save → BackupStorage.exportText(키 정렬 JSON),
// android.alab = core BuildStore.save → BackupStorage.exportText(RN과 같은 키 순서). 둘 다 같은 빌드 3개.
describe('앱이 내보낸 .alab', () => {
  const expected = [
    ['Garen', { custom: true }],
    ['Jinx', { transmutedIds: ['deft'], headliner: { id: 'heartsteel', skills: [], stickers: ['ksante', 'ksante'] } }],
    ['Ahri', { headliner: { id: 'pentakill', skills: ['q', 'r'], stickers: [] } }],
  ] as const

  it.each([
    ['ios.alab', 'light', 'ko'],
    ['android.alab', 'system', 'en'],
  ])('%s를 읽는다', (name, theme, locale) => {
    const file = parseBackup(fixture(name))
    expect(file.exportedAt).toBe('2026-08-20T00:05:00.000Z')
    expect(file.data['theme:v1']).toBe(theme)
    expect(file.data['locale:v1']).toBe(locale)
    const list = parseBuilds(file.data['builds:v1'])
    expect(list.map((b) => b.championId)).toEqual(expected.map(([c]) => c))
    list.forEach((b, i) => expect(b).toMatchObject(expected[i]![1]))
    expect(list[2]!.itemIds).toEqual(['1001', '1004'])
    expect(list[0]!.itemIds).toHaveLength(6)
  })

  it('Android 파일은 웹이 다시 내보내도 바이트가 같다', () => {
    const text = fixture('android.alab')
    const file = parseBackup(text)
    expect(serializeBackup({ ...file.data, 'builds:v1': JSON.stringify(parseBuilds(file.data['builds:v1'])) }, file.exportedAt)).toBe(text)
  })
})
