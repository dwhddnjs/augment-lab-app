// 헤드라이너 그림 메타 (RN headliners/assets.ts, iOS HeadlinerAssets, Android HeadlinerArt.kt).
// 로고별 예외는 여기에만 둔다 — 그리는 쪽(헤더·등장 연출·판 위 로고)은 이 표만 읽는다.
// 그림은 copy-assets가 Android res/drawable-nodpi/headliners_*.png를 public/img/로 복사한 것.
import { DRAFT_EVENT_IDS, HEADLINER_IDS, type HeadlinerId, type StickerId } from '../../core/headliners/rules.ts'

const img = (name: string) => `/img/headliners_${name.replaceAll('-', '_')}.png`

/**
 * - light: 라이트 모드 판 없는 자리(헤더)에 쓸 그림. 없으면 src 그대로.
 * - small: 작은 자리(홈 시작 타일·빌드 카드 배지)에 쓸 그림. 없으면 src 그대로.
 * - px: 원본(small이 있으면 small) 픽셀 [폭, 높이] — 앱은 파일에서 읽고, 웹은 렌더 전에 알아야 해서 적어 둔다.
 * - aspect: 판 없이 그릴 때 상자의 가로:세로. 기본 1 — 정사각 상자에 contain.
 * - ink: 상자 대비 실제 그림(투명 여백·번진 빛 제외) 비율. 정사각 로고는 긴 변, 가로로 긴 K/DA는 높이. 기본 1.
 * - inkLeft: 그린 폭 대비 왼쪽 투명 여백. 없으면 정사각 로고는 (1 - ink) / 2, 가로로 긴 로고는 0.
 */
export interface HeadlinerLogoArt {
  src: string
  light?: string
  small?: string
  px: readonly [number, number]
  aspect?: number
  ink?: number
  inkLeft?: number
}

const logo = (id: HeadlinerId, px: readonly [number, number]): HeadlinerLogoArt => ({ src: img(id), px })

export const HEADLINER_LOGOS: Record<HeadlinerId, HeadlinerLogoArt> = {
  // K/DA 워드마크: 1000×267, 글로우 여백을 빼면 높이의 73%, 폭의 90%(좌우 5%씩)가 그림.
  kda: { src: img('kda-mark'), px: [1000, 267], aspect: 1000 / 267, ink: 0.73, inkLeft: 0.05 },
  pentakill: logo('pentakill', [419, 416]),
  heartsteel: logo('heartsteel', [504, 392]),
  'true-damage': logo('true-damage', [460, 458]),
  disco: logo('disco', [267, 276]),
  'cafe-cuties': logo('cafe-cuties', [388, 446]),
  bees: { ...logo('bees', [256, 256]), ink: 0.8 },
  // 라이트: 진한 금색 그림자를 깐 판. small: 번진 빛을 절반쯤 걷어낸 판. 번진 빛 때문에 82%만 그림.
  'command-line': {
    ...logo('command-line', [512, 512]),
    light: img('command-line-light'),
    small: img('command-line-small'),
    ink: 0.82,
  },
  worlds: logo('worlds', [481, 489]),
  arcade: logo('arcade', [210, 167]),
  debonair: logo('debonair', [377, 470]),
  'la-ilusion': logo('la-ilusion', [502, 390]),
  // 게임에 로고 파일이 없어 위키 배지를 원판째 쓴다 — 어느 모드에서나 보인다.
  maestro: logo('maestro', [512, 512]),
}

/**
 * 흰 로고 — 판 없이 그리면 라이트 모드에서 배경에 묻혀 글자색으로 칠한다.
 * HEARTSTEEL은 검은 윤곽이 있어 그대로 보이고, 칠하면 글자와 윤곽이 합쳐진다.
 */
export const WHITE_LOGOS: readonly HeadlinerId[] = ['true-damage', 'disco', 'cafe-cuties', 'worlds', 'arcade', 'la-ilusion']

/**
 * 판 없이 그리는 로고의 상자 높이 — 잉크의 긴 변이 inkSize가 되게 한다.
 * 가로로 긴 워드마크(K/DA)는 그림 높이를 절반만 준다(같은 높이면 폭이 네 배로 늘어 혼자 튄다).
 */
export function logoBoxHeight(id: HeadlinerId, inkSize: number): number {
  const { aspect = 1, ink = 1 } = HEADLINER_LOGOS[id]
  return Math.round((aspect > 1 ? inkSize / 2 : inkSize) / ink)
}

/**
 * 상자 왼쪽 끝에서 실제 그림 왼쪽 끝까지. 그림을 다른 요소의 세로선에 맞출 때 그만큼 당긴다(margin-left: -값).
 * contain으로 남는 좌우 여백 + 원본 안 투명 여백(inkLeft).
 */
export function logoInkLeft(id: HeadlinerId, boxHeight: number): number {
  const { px, aspect = 1, ink = 1, inkLeft } = HEADLINER_LOGOS[id]
  const boxW = boxHeight * aspect
  const drawnW = Math.min(boxW, (boxHeight * px[0]) / px[1])
  return (boxW - drawnW) / 2 + drawnW * (inkLeft ?? (aspect > 1 ? 0 : (1 - ink) / 2))
}

/** 열혈 팬 21레벨 카드 윗변에 걸치는 Worlds 로고(파란 빛 두름). 625×633, 빛 여백을 빼면 77%가 그림 */
export const WORLDS_CARD_MARK = { src: img('worlds-card'), ink: 0.77, aspect: 625 / 633 } as const

/** 펜타킬 스킬 카드 장식. 배경·골드 프레임은 증강 카드 것(ui/cards CardArt)을 쓴다 */
export const SKILL_CARD_ART = { swirl: img('skill-card-swirl'), iconFrame: img('skill-card-icon-frame') } as const

/** HEARTSTEEL 스티커 초상(256×128) */
export const stickerPortrait = (id: StickerId): string => img(`sticker-${id}`)

/** 헤드라이너 타일 순서(홈 시작 카드·랜딩) — 드래프트 이벤트가 있는 것 먼저, 각 묶음 안은 등장 순서 */
export const LINEUP: readonly HeadlinerId[] = [
  ...HEADLINER_IDS.filter((id) => DRAFT_EVENT_IDS.includes(id)),
  ...HEADLINER_IDS.filter((id) => !DRAFT_EVENT_IDS.includes(id)),
]

/** 앞 타일 넷의 색이 위에서 내리꽂는 4겹 무대 조명 — background-image 값. radial(34% 70% at x% −14%), x = 13·38·63·88 */
export const STAGE_LIGHTS = LINEUP.slice(0, 4)
  .map((id, i, a) => {
    const x = Math.round(((i + 0.5) / a.length) * 100)
    return `radial-gradient(34% 70% at ${x}% -14%, color-mix(in srgb, var(--headliner-${id}) var(--stage-alpha-light), transparent), transparent)`
  })
  .join(', ')
