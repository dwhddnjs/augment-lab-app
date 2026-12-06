// 카드에 겹치는 헤드라이너 표식 (spec aram.md §4, RN card-marks.tsx, 앱 Features/Aram/Cards/AramCard·Android AramCard.kt).
// 가로 화면 예산에 맞춘 크기라 글자 크기 설정을 따르지 않는다. 장식이라 스크린 리더에서 빠진다.
// 커맨드 라인 해킹 아트(라이트 변형 포함)는 ui/surface RerollButton(hacked)이 그린다.
import type { CSSProperties } from 'react'
import { useLocale } from '../../../app/nav.tsx'
import { gameData } from '../../../core/data/load.ts'
import type { AugmentRarity } from '../../../core/data/models.ts'
import { ARAM_ROUNDS, type HeadlinerId, type StickerId } from '../../../core/headliners/rules.ts'
import { CARD_GAP } from '../../../ui/cards/RarityCardFrame.tsx'
import { stickerPortrait, WORLDS_CARD_MARK } from '../../../ui/headliner/assets.ts'
import { HeadlinerLogo } from '../../../ui/headliner/HeadlinerLogo.tsx'
import { MarkedText, statMarkColor } from '../../../ui/headliner/MarkedText.tsx'
import s from './aram-cards.module.css'

/** K/DA 보너스 카드 위 로고 · 열혈 팬 21레벨 카드 윗변 Worlds 로고 · HEARTSTEEL 좌상단 멤버 얼굴 */
export type CardBadge = 'kda' | 'worlds' | { sticker: StickerId }

/**
 * 슬롯 i의 표식. K/DA·열혈 팬의 5번째 선택은 라운드가 아니라 4라운드를 마친 뒤의 보너스다(iOS AramScreen).
 * 보너스가 아니면 슬롯 스티커(HEARTSTEEL만 있다).
 */
export function cardBadgeFor(headliner: HeadlinerId, round: number, sticker: StickerId | null): CardBadge | undefined {
  if (round >= ARAM_ROUNDS && (headliner === 'kda' || headliner === 'worlds')) return headliner
  return sticker ? { sticker } : undefined
}

/** K/DA 마크 높이(글로우 여백 포함). 더 키우면 카드 위 빈자리를 넘어 헤더에 붙는다 */
const KDA_HEIGHT = 21
/** Worlds 로고 폭(카드 폭 대비)과 그림 상자 중 윗변 위로 나가는 비율 — 인게임 21레벨 카드 캡처 비율 */
const WORLDS_WIDTH = 0.3
const WORLDS_ABOVE = 0.55
/** 카드 좌상단에 걸치는 얼굴(펜타킬 스킬 카드 챔피언 얼굴과 같은 자리) */
export const PORTRAIT_SIZE = 32

/** 카드 상자 위에 겹친다 — 카드와 같은 크기의 relative 부모 안에 둔다 */
export function BadgeMark({ badge, rarity, cardWidth }: { badge: CardBadge; rarity: AugmentRarity; cardWidth: number }) {
  if (badge === 'kda') {
    return (
      <span aria-hidden className={s.badge} style={{ top: `calc(-1 * (${KDA_HEIGHT}px + var(--space-half)))` }}>
        <HeadlinerLogo id="kda" size={KDA_HEIGHT} plain />
      </span>
    )
  }
  if (badge === 'worlds') {
    // 빛나는 그림이라 라이트 모드에서도 칠하지 않는다
    const width = (cardWidth * WORLDS_WIDTH) / WORLDS_CARD_MARK.ink
    const height = width / WORLDS_CARD_MARK.aspect
    return (
      <span aria-hidden className={s.badge} style={{ top: -height * WORLDS_ABOVE }}>
        <img src={WORLDS_CARD_MARK.src} alt="" width={width} height={height} draggable={false} />
      </span>
    )
  }
  return <StickerMark sticker={badge.sticker} rarity={rarity} />
}

/**
 * HEARTSTEEL 스티커 — 카드 좌상단 모서리에 걸친 멤버 얼굴, 10° 기울임. 테두리는 카드 프레임과 같은 등급색 1px.
 * 대부분 어두운 카드 그림 위라 모드와 무관하게 다크 팔레트(data-theme="dark").
 */
export function StickerMark({ sticker, rarity }: { sticker: StickerId; rarity: AugmentRarity }) {
  return (
    <span
      aria-hidden
      data-theme="dark"
      className={s.sticker}
      style={
        {
          width: PORTRAIT_SIZE,
          height: PORTRAIT_SIZE,
          borderColor: `var(--rarity-${rarity})`,
          '--portrait': `url(${stickerPortrait(sticker)})`,
        } as CSSProperties
      }
    />
  )
}

/**
 * HEARTSTEEL 스티커 효과 — 카드 밑에 "멤버: 효과". 이름은 강조어 색(k), 효과는 스탯 구간만 그 스탯 색(페이지 모드 따라).
 * sticker가 null이어도 같은 높이를 비워 리롤 버튼 줄을 맞춘다. 칸은 카드 폭, 글자만 카드 + 카드 간격 폭으로 양옆 절반씩 넘친다
 * (칸이 넓으면 카드 사이가 벌어지고 얼굴·리롤 버튼이 어긋난다).
 */
export function StickerLabel({ sticker, cardWidth }: { sticker: StickerId | null; cardWidth: number }) {
  const locale = useLocale()
  // ponytail: 언어별 최장 문구를 재서 줄 수를 고정했다(ko 한 줄, en 두 줄). 문구가 길어지면 재서 맞춰야 한다.
  const [lines, line, top] = locale === 'ko' ? [1, 13, 'var(--space-one)'] : [2, 12, 'var(--space-half)']
  const text = sticker ? gameData(locale).headliners.stickers[sticker] : undefined
  return (
    <span aria-hidden className={s.stickerSlot} style={{ width: cardWidth, height: line * lines, marginTop: top }}>
      {text && (
        <span className={s.stickerText} style={{ width: cardWidth + CARD_GAP, lineHeight: `${line}px`, WebkitLineClamp: lines }}>
          <b className={s.stickerName}>{text.name}</b>: <MarkedText text={text.full} colors={statMarkColor} />
        </span>
      )}
    </span>
  )
}
