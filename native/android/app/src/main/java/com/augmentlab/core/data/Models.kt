package com.augmentlab.core.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

// 번들 JSON 모델 — RN `src/features/*/types.ts`와 1:1. 형태는 docs/migration/spec/data.md §1.

/** 앱 언어. RN `Locale = 'ko' | 'en'`. */
@Serializable
enum class AppLocale { ko, en }

@Serializable
enum class Rarity {
    @SerialName("silver") Silver,
    @SerialName("gold") Gold,
    @SerialName("prismatic") Prismatic,
}

@Serializable
data class Augment(
    val id: String,
    val name: String,
    val description: String,
    val rarity: Rarity,
    /** CDragon 상대 경로. URL은 `Cdn.augmentImageUrls`. */
    val iconPath: String,
    /** 값이 없는 항목이 1개 있다(`one-trick`은 빈 문자열). */
    val augmentNameId: String? = null,
    /** 빈 배열이면 어느 풀에도 없다(미출시·제거). 조회용으로만 남는다. */
    val modes: List<String> = emptyList(),
    /** 전환 증강으로 얻었다. 드래프트 결과에만 붙고 데이터 JSON에는 없다. */
    val transmuted: Boolean = false,
    /** 원본 CDN에 없는 컬러 아이콘(우리 발행 `/data/v1/img/…`, spec data-release.md §1). 있으면 이미지 체인 맨 앞 */
    val iconUrl: String? = null,
)

@Serializable
data class ChampionStats(
    val hp: Double, val hpperlevel: Double, val mp: Double, val mpperlevel: Double, val movespeed: Double,
    val armor: Double, val armorperlevel: Double, val spellblock: Double, val spellblockperlevel: Double,
    val attackrange: Double, val hpregen: Double, val hpregenperlevel: Double, val mpregen: Double,
    val mpregenperlevel: Double, val crit: Double, val critperlevel: Double, val attackdamage: Double,
    val attackdamageperlevel: Double, val attackspeedperlevel: Double, val attackspeed: Double,
)

@Serializable
data class Champion(
    val id: String,
    /** 숫자 문자열. 티어리스트(`TierRow.key`)와 잇는 키다. */
    val key: String,
    val name: String,
    val title: String,
    val blurb: String,
    val tags: List<String>,
    val stats: ChampionStats,
    /** ddragon 이미지 파일 키(예: "Aatrox.png") */
    val imageKey: String,
)

@Serializable
data class ChampionSpell(
    val name: String,
    /** ddragon img/spell 파일 키(예: "ApheliosW.png") */
    val image: String,
)

@Serializable
data class ChampionSpells(val q: ChampionSpell, val w: ChampionSpell, val e: ChampionSpell, val r: ChampionSpell)

@Serializable
data class Item(
    val id: String,
    val name: String,
    val description: String,
    val plaintext: String,
    val gold: Gold,
    val tags: List<String>,
    /**
     * 정규화된 스탯. flat 키는 절대값, 비율 키는 0.4 = 40% (RN `ItemStats`). 계산은 A-02c.
     * kotlinx.serialization이 LinkedHashMap으로 읽어 **원문 키 순서가 남는다** — RN `formatItemStats`가
     * `Object.entries` 순서로 출력하므로 `stats.keys`를 그대로 쓴다(iOS의 `statOrder`는 필요 없다).
     */
    val stats: Map<String, Double>,
    val imageKey: String,
) {
    @Serializable
    data class Gold(val base: Int, val total: Int, val sell: Int, val purchasable: Boolean)

    companion object {
        /** 한 빌드에 담는 아이템 수 (RN `MAX_ITEMS`) */
        const val MAX_PER_BUILD = 6
    }
}

@Serializable
data class HeadlinerTexts(
    /** 키 = 헤드라이너 ID (규칙은 A-12a) */
    val headliners: Map<String, Entry>,
    val stickers: Map<String, Sticker>,
    /** q/w/e/r → 스킬 이름 */
    val skills: Map<String, String>,
    /** `{spell}` 자리에 스킬 이름. [e]강화 [s]스킬명 [h]회복 [b]보호막은 색으로 그린다. */
    val skillTitle: String,
    val skillBonus: String,
    val skillBonusShort: String,
    /** `{n}` 자리에 개수 */
    val anvils: String,
) {
    @Serializable data class Entry(val name: String, val description: String)
    @Serializable data class Sticker(val name: String, val full: String)
}

/** 표시 등급. 챔피언은 S~D, 증강은 S~C. */
@Serializable
enum class Tier { S, A, B, C, D }

/** 증강 한 줄 — JSON은 `[augIds 인덱스, 승률×10000, 소스 티어 1~4]` 배열 */
@Serializable(with = AugEntrySerializer::class)
data class AugEntry(val index: Int, val winRate: Int, val sourceTier: Int)

object AugEntrySerializer : KSerializer<AugEntry> {
    private val list = ListSerializer(Int.serializer())
    override val descriptor = list.descriptor
    override fun deserialize(decoder: Decoder): AugEntry =
        decoder.decodeSerializableValue(list).let { AugEntry(it[0], it[1], it[2]) }
    override fun serialize(encoder: Encoder, value: AugEntry) =
        encoder.encodeSerializableValue(list, listOf(value.index, value.winRate, value.sourceTier))
}

@Serializable
data class TierRow(
    /** `Champion.key`(숫자 문자열) — `Champion.id`가 아니다 */
    val key: String,
    /** 승률 */
    val score: Double,
    /** 픽률 */
    val sub: Double,
    val tier: Tier,
    val augments: List<AugEntry>,
    val build: List<String>,
    val situational: List<String>,
    /** 스펠 id 0개 또는 2개 (`TierlistFile.spellIcons` 키) */
    val spells: List<Int>,
    val spellPick: Double,
)

@Serializable
data class TierlistFile(
    val patch: String,
    val date: String,
    val generatedAt: String,
    val augIds: List<String>,
    val spellIcons: Map<String, String>,
    /** 이미 티어순으로 정렬돼 있다 — 다시 정렬하지 않는다 */
    val aram: List<TierRow>,
)

@Serializable
data class TierItem(val id: String, val name: String, val iconPath: String)

@Serializable
data class VersionInfo(val ddragonVersion: String, val patch: String, val generatedAt: String)
