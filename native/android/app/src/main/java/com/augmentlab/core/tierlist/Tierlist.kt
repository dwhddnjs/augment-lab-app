package com.augmentlab.core.tierlist

import com.augmentlab.core.data.Augment
import com.augmentlab.core.data.GameData
import com.augmentlab.core.data.Rarity
import com.augmentlab.core.data.Tier
import com.augmentlab.core.data.TierRow
import com.augmentlab.core.data.TierlistFile
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * 티어리스트 계산 (RN `src/features/tierlist/tiers.ts`, `use-augment-groups.ts`). spec/data.md §7.
 * 앱은 티어를 계산하지 않는다 — aram.gg 결과를 그대로 보여 주고, 행은 이미 티어순이다(다시 정렬 금지).
 */
object Tierlist {
    /** 한 줄 셀 수 */
    const val COLUMNS = 2

    /** 소스 티어 1~4 → S~C. 범위 밖은 D. */
    fun augTier(sourceTier: Int): Tier = Tier.entries.getOrNull(sourceTier - 1) ?: Tier.D

    /**
     * 0.583 → "58.3%". JS `(n*100).toFixed(1)`과 같은 반올림 — 이진 값의 정확한 전개에서 동률은 큰 쪽(0.1225 → "12.3%").
     * `BigDecimal(double)`이 정확한 전개라 HALF_UP이 JS와 같다(`String.format`은 동률 처리가 다르다).
     */
    fun pct(n: Double): String = BigDecimal(n * 100).setScale(1, RoundingMode.HALF_UP).toPlainString() + "%"

    /** footer 문구의 `{patch}`·`{date}`를 처음 한 번씩 채운다(JS `replace`는 첫 번째만 바꾼다). */
    fun formatSource(text: String, file: TierlistFile): String =
        text.replaceFirst("{patch}", file.patch).replaceFirst("{date}", file.date)

    /** `rows` = `COLUMNS`개씩 끊은 줄. 마지막 줄은 모자랄 수 있다(화면이 빈 셀로 채운다). */
    data class Section(val tier: Tier, val rows: List<List<TierRow>>)

    /** 티어별 섹션. 검색(`match`)은 챔피언을 숨기기만 하고 티어는 바꾸지 않는다. 빈 섹션은 뺀다. */
    fun sections(rows: List<TierRow>, match: ((TierRow) -> Boolean)? = null): List<Section> =
        Tier.entries.mapNotNull { tier ->
            rows.filter { it.tier == tier && (match?.invoke(it) ?: true) }
                .takeIf { it.isNotEmpty() }
                ?.let { Section(tier, it.chunked(COLUMNS)) }
        }

    fun findRow(rows: List<TierRow>, key: String): TierRow? = rows.firstOrNull { it.key == key }

    /** `tier` = 소스 티어 1~4 */
    data class TierAugment(val augment: Augment, val tier: Int)

    /** `list` = 등급(S→C) 순. 같은 등급 안은 데이터 순서(= 승률순) 유지 */
    data class AugmentGroup(val rarity: Rarity, val list: List<TierAugment>)

    /** 추천 증강을 칼바람 풀과 잇고 prismatic → gold → silver로 묶는다. 풀에 없는 증강은 버린다. */
    fun augmentGroups(row: TierRow?, data: GameData): List<AugmentGroup> {
        val pool = data.augmentPool.associateBy { it.id }
        val entries = row?.augments.orEmpty().mapNotNull { e ->
            data.tierlist.augIds.getOrNull(e.index)?.let(pool::get)?.let { TierAugment(it, e.sourceTier) }
        }
        return listOf(Rarity.Prismatic, Rarity.Gold, Rarity.Silver).mapNotNull { rarity ->
            // sortedBy는 안정 정렬 — 같은 티어 안 승률순이 남는다
            entries.filter { it.augment.rarity == rarity }.sortedBy { it.tier }
                .takeIf { it.isNotEmpty() }?.let { AugmentGroup(rarity, it) }
        }
    }
}
