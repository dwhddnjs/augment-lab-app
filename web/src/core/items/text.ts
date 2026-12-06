// 아이템 설명 정리 (RN src/features/items/text.ts) — 스탯 줄은 따로 보여주므로 <stats> 블록을 걷고 고유 효과만 남긴다.
import { cleanAugmentDescription } from '../text/augment-text.ts'

export const cleanItemDescription = (raw: string): string =>
  cleanAugmentDescription(raw.replace(/<stats>[\s\S]*?<\/stats>/gi, ''))
