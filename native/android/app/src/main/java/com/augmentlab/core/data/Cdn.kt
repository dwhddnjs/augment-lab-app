package com.augmentlab.core.data

/** DDragon·CommunityDragon URL (RN `src/lib/ddragon.ts`). spec/data.md §3. URL은 문자열(Coil이 그대로 받는다). */
class Cdn(val ddragonVersion: String) {
    private val versioned = "$DDRAGON/cdn/$ddragonVersion"

    fun championSquareUrl(imageKey: String) = "$versioned/img/champion/$imageKey"
    fun itemImageUrl(imageKey: String) = "$versioned/img/item/$imageKey"
    fun spellImageUrl(imageKey: String) = "$versioned/img/spell/$imageKey"

    companion object {
        const val DDRAGON = "https://ddragon.leagueoflegends.com"
        const val CDRAGON = "https://raw.communitydragon.org/latest"

        /** 와이드 스플래시(버전 없음) — 빌드 상세 배너 */
        fun championSplashUrl(championId: String) = "$DDRAGON/cdn/img/champion/splash/${championId}_0.jpg"

        /** 챔피언을 가운데 둔 스플래시(버전 없음) — 세로 카드 */
        fun championCenteredUrl(championId: String) = "$DDRAGON/cdn/img/champion/centered/${championId}_0.jpg"

        /** ddragon에 없는 아이콘(소환사 주문·일부 아이템·증강 small) */
        fun cdragonIconUrl(iconPath: String) = "$CDRAGON/plugins/rcp-be-lol-game-data/global/default${stripAssetPrefix(iconPath)}"

        /**
         * 증강 아이콘 폴백 순서 large → base → small. 로더·프리웜이 같은 순서를 쓴다.
         * 앱에 넣어 둔 아이콘(`localAugmentIcon`)이면 받을 게 없어 빈 목록.
         */
        fun augmentImageUrls(iconPath: String): List<String> {
            if (localAugmentIcon(iconPath) != null) return emptyList()
            val game = "$CDRAGON/game${stripAssetPrefix(iconPath)}"
            return listOf(game.replace(SMALL, "_large$1"), game.replace(SMALL, "$1"), cdragonIconUrl(iconPath))
        }

        /** CDragon에 컬러 원본이 없어 앱에 넣어 둔 증강 아이콘 10개 → drawable 이름(`R.drawable.augments_<이름>`) */
        fun localAugmentIcon(iconPath: String): String? {
            val file = iconPath.substringAfterLast('/').lowercase()
            if (!file.endsWith("_small.png")) return null
            val name = file.removeSuffix("_small.png")
            return if (name in LOCAL_AUGMENT_NAMES) "augments_$name" else null
        }

        val LOCAL_AUGMENT_NAMES = setOf(
            "armoredimpact", "bees", "bigshot", "bluenote", "enchantedbuttery",
            "heavyisthecrown", "stillhere", "takeemdowndowndown", "theboomandthebass", "totentanz",
        )

        /** 역할 아이콘. 6개 역할 밖이면 null. */
        fun championClassIconUrl(tag: String): String? =
            if (tag in CHAMPION_TAGS) "$CDRAGON/plugins/rcp-fe-lol-static-assets/global/default/npe-ft-role-icon-${tag.lowercase()}.png"
            else null

        private val SMALL = Regex("""_small(\.\w+)$""", RegexOption.IGNORE_CASE)
        private val ASSET_PREFIX = Regex("^/lol-game-data/assets", RegexOption.IGNORE_CASE)

        /** `/lol-game-data/assets` 접두사(대소문자 무시)를 떼고 전체를 소문자로. */
        private fun stripAssetPrefix(iconPath: String) = iconPath.replace(ASSET_PREFIX, "").lowercase()
    }
}

/** 챔피언 역할 표시 순서 (RN `CHAMPION_TAGS`) */
val CHAMPION_TAGS = listOf("Fighter", "Assassin", "Mage", "Tank", "Marksman", "Support")

/** 역할 라벨 (RN `CHAMPION_TAG_LABELS`) */
fun championTagLabel(tag: String, locale: AppLocale): String =
    if (locale != AppLocale.ko) tag
    else mapOf(
        "Fighter" to "전사", "Mage" to "마법사", "Assassin" to "암살자",
        "Tank" to "탱커", "Marksman" to "원거리", "Support" to "서포터",
    )[tag] ?: tag
