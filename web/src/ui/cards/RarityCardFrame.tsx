// 증강 카드 (spec design-system.md §2.7, RN rarity-card-frame.tsx, 앱 UI/Cards/RarityCardFrame).
// 배치는 실제 칼바람 카드를 재서 얻은 비율 — 크기는 폭(W), 세로 위치는 높이(H) 기준(프레임이 높이에 맞춰 늘어난다).
// 카드 안은 모드와 무관하게 어둡다 → 카드에 data-theme="dark"(희귀도 dark 팔레트). 그림자만 페이지 모드를 따른다.
import { useLayoutEffect, useRef, useState, type CSSProperties } from 'react'
import type { Augment, AugmentRarity } from '../../core/data/models.ts'
import { cleanAugmentDescription } from '../../core/text/augment-text.ts'
import { Icon } from '../../design/Icon.tsx'
import { AugmentImage } from '../image/GameImage.tsx'
import s from './cards.module.css'

/** 카드 비율(세로/가로). 프레임을 쓰지 않는 아이템·프리즘 카드도 이 비율을 따른다 */
export const CARD_ASPECT = 14 / 9
/** 모서리 반경(카드 폭 대비) — 프레임 그림의 모서리 비율. 그림자·체크 베일도 이걸 쓴다 */
export const CARD_CORNER = 0.07
/** 카드 행 좌우 여백·카드 사이 간격 = --space-four */
export const CARD_ROW_PAD = 24
export const CARD_GAP = 24
/** 카드 높이의 화면 세로 대비 상한 — 헤더와 리롤 버튼 자리를 남긴다 */
export const CARD_HEIGHT_RATIO = 0.56

/** 카드 한 장 폭 — 가로 count장(보통 3, 마에스트로 4)이 들어가는 폭과 화면 높이 상한 중 작은 쪽 */
export function cardWidthFor(screenW: number, screenH: number, gap = CARD_GAP, heightRatio = CARD_HEIGHT_RATIO, count = 3): number {
  const byWidth = Math.floor((screenW - CARD_ROW_PAD * 2 - gap * (count - 1)) / count)
  const byHeight = Math.floor((screenH * heightRatio) / CARD_ASPECT)
  return Math.min(byWidth, byHeight)
}

export const cardHeight = (width: number) => Math.round(width * CARD_ASPECT)

/** 희귀도 대체 글리프(MCI) */
export const RARITY_GLYPH = { silver: 'shield', gold: 'star', prismatic: 'shimmer' } as const satisfies Record<AugmentRarity, string>

/** 등급색 카드 그림자 — 다크는 등급색 빛 두 겹(폭 비례 blur), 라이트는 네 변 고른 그림자. 펜타킬 스킬 카드는 gold */
export function cardShadow(rarity: AugmentRarity, width: number): { className: string; style: CSSProperties } {
  const blur = (k: number) => `${(width * k).toFixed(1)}px` // RN toFixed(1)
  return {
    className: `${s.shadow} ${s[rarity]}`,
    style: { '--c-blur-in': blur(0.012), '--c-blur-out': blur(0.056) } as CSSProperties,
  }
}

/** 게임 증강 카드 원본 그림(배경 + 등급 프레임), 부모를 채운다. 아이콘 뒤 소용돌이는 _large 아이콘에 이미 있다 */
export function CardArt({ rarity, width }: { rarity: AugmentRarity; width: number }) {
  return (
    <span
      aria-hidden
      className={s.art}
      style={{
        borderRadius: width * CARD_CORNER,
        backgroundImage: `url(/img/augment_card_frame_${rarity}.png), url(/img/augment_card_bg.png)`,
      }}
    />
  )
}

/**
 * 글자 크기 — 카드 폭에 비례한다(인게임 카드: 이름 ≈ 폭 6%, 설명 ≈ 폭 4.5%). 작은 카드(폰)에선 그대로 줄이면 6.6pt라
 * 바닥값을 둔다. 설명 줄 간격은 글자의 1.4배. gap = --space-one
 */
const TEXT_BASE = {
  normal: { name: 12, desc: 9, nameK: 0.06, descK: 0.045 },
  compact: { name: 10, desc: 7.5, nameK: 0.066, descK: 0.054 }, // 그리드 카드는 가까이서 훑는다 — 설명을 조금 더 크게
}
export function cardText(width: number, compact: boolean) {
  const b = compact ? TEXT_BASE.compact : TEXT_BASE.normal
  const name = Math.max(b.name, Math.round(width * b.nameK * 2) / 2)
  const desc = Math.max(b.desc, Math.round(width * b.descK * 2) / 2)
  return { name, desc, descLine: Math.round(desc * 1.4 * 2) / 2, gap: 4 }
}
/** 이름 줄 상자 윗선 → 한글 글자 윗선(글자 크기 대비) */
const NAME_INK_TOP = 0.18
/** 설명 속 골드 금액("250골드", "250 gold") — 등급과 무관하게 금색 굵게 */
const AMOUNT = /(\d[\d,]*\s*(?:골드|gold|원))/i

/** 설명을 일반·금액 조각으로 나눈다(홀수 번째가 금액) */
export const splitAmounts = (text: string): string[] => text.split(new RegExp(AMOUNT.source, 'gi'))

/** 이름 줄 수(최대 2)에 따라 설명이 들어갈 줄 수 — 고정 높이 상자라 넘치면 마지막 줄이 잘리므로 미리 센다 */
export function descLineCount(width: number, compact: boolean, nameLines: number): number {
  const t = cardText(width, compact)
  const h = cardHeight(width)
  const textTop = h * 0.459 - NAME_INK_TOP * t.name
  return Math.max(1, Math.floor((h * 0.9 - textTop - t.name * 1.2 * nameLines - t.gap) / t.descLine))
}

export type RarityCardFrameProps = {
  augment: Augment
  cardWidth: number
  /** 커스텀 그리드용 — 작은 글자, 그림자 없음(카드가 촘촘히 붙는다). 배치는 폭 비례라 그대로 */
  compact?: boolean
  className?: string
  style?: CSSProperties
}

export function RarityCardFrame({ augment, cardWidth: w, compact = false, className, style }: RarityCardFrameProps) {
  const t = cardText(w, compact)
  const h = cardHeight(w)
  const iconSize = Math.round(w * 0.5)
  const nameLine = t.name * 1.2
  const textTop = h * 0.459 - NAME_INK_TOP * t.name
  const side = w * 0.14

  // 이름이 두 줄이면 설명 한 줄을 내준다 — 그려진 이름 높이를 재서 센다
  const nameRef = useRef<HTMLParagraphElement>(null)
  const [nameLines, setNameLines] = useState(1)
  useLayoutEffect(() => {
    const el = nameRef.current
    if (el) setNameLines(Math.min(2, Math.max(1, Math.round(el.getBoundingClientRect().height / nameLine))))
  }, [augment.name, w, nameLine])

  const shadow = compact ? undefined : cardShadow(augment.rarity, w)
  const rarityColor = `var(--rarity-${augment.rarity})`

  return (
    <div
      data-theme="dark"
      role="img"
      aria-label={`${augment.name}. ${cleanAugmentDescription(augment.description)}`}
      className={[s.card, shadow?.className, className].filter(Boolean).join(' ')}
      style={{ width: w, height: h, borderRadius: w * CARD_CORNER, ...shadow?.style, ...style }}
    >
      <CardArt rarity={augment.rarity} width={w} />
      <AugmentImage
        iconPath={augment.iconPath}
        size={iconSize}
        className={s.icon}
        style={{ left: (w - iconSize) / 2, top: h * 0.227 - iconSize / 2 }}
        fallback={<Icon kind="mci" name={RARITY_GLYPH[augment.rarity]} size={Math.round(iconSize * 0.62)} color={rarityColor} />}
      />
      <div aria-hidden className={s.text} style={{ left: side, top: textTop, width: w - side * 2, height: h * 0.9 - textTop, gap: t.gap }}>
        <p ref={nameRef} className={s.name} style={{ fontSize: t.name, lineHeight: `${nameLine}px`, WebkitLineClamp: 2 }}>
          {augment.name}
        </p>
        <p className={s.desc} style={{ fontSize: t.desc, lineHeight: `${t.descLine}px`, WebkitLineClamp: descLineCount(w, compact, nameLines) }}>
          {splitAmounts(cleanAugmentDescription(augment.description)).map((part, i) =>
            i % 2 ? (
              <span key={i} className={s.amount}>
                {part}
              </span>
            ) : (
              part
            ),
          )}
        </p>
      </div>
    </div>
  )
}
