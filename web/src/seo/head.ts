// 스텁(W-41이 채운다): 라우트마다 <head> 메타. 라우트 파일은 headFor만 부른다.
// W-41: description·canonical·hreflang(ko·en·x-default)·OG·Twitter·JSON-LD, 앱 화면 noindex
import type { Locale } from '../core/data/locale.ts'

export type RouteKey =
  | 'landing' | 'home' | 'tierlist' | 'tierlist-champion' | 'augments' | 'augment'
  | 'builds' | 'build' | 'mypage' | 'data' | 'draft-aram' | 'draft-items' | 'draft-custom'

export type HeadCtx = { locale: Locale; params?: Record<string, string | undefined> }

type Head = { meta: Array<Record<string, string>>; links?: Array<Record<string, string>> }

const NAMES: Record<RouteKey, [ko: string, en: string]> = {
  landing: ['증강 연구소 — 칼바람 증강 드래프트·티어리스트', 'Augment Lab — ARAM Mayhem augment draft & tier list'],
  home: ['메인', 'Home'],
  tierlist: ['칼바람 티어리스트', 'ARAM Tier List'],
  'tierlist-champion': ['챔피언 정보', 'Champion'],
  augments: ['칼바람 증강 도감', 'ARAM Augments'],
  augment: ['증강', 'Augment'],
  builds: ['내 빌드', 'My Builds'],
  build: ['빌드', 'Build'],
  mypage: ['마이페이지', 'My Page'],
  data: ['데이터 관리', 'Data'],
  'draft-aram': ['칼바람 드래프트', 'ARAM Draft'],
  'draft-items': ['아이템 선택', 'Items'],
  'draft-custom': ['커스텀 빌드', 'Custom Build'],
}

export function headFor(route: RouteKey, ctx: HeadCtx): Head {
  const name = NAMES[route][ctx.locale === 'en' ? 1 : 0]
  const brand = ctx.locale === 'en' ? 'Augment Lab' : '증강 연구소'
  return { meta: [{ title: route === 'landing' ? name : `${name} — ${brand}` }] }
}
