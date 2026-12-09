package com.augmentlab.core.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json

/**
 * 한 로케일의 번들 데이터 스냅샷과 조회 인덱스. RN `use-augments`·`use-items`·`use-champions`… 훅을 합친 것.
 * `read(파일 이름)` → JSON 원문. 앱은 `{ assets.open("data/$it").bufferedReader().use { r -> r.readText() } }`,
 * 테스트는 저장소 파일을 넘긴다. core는 android.* 를 모른다.
 */
class GameData(val locale: AppLocale, read: (String) -> String) {
    val version: VersionInfo
    val cdn: Cdn

    /** 전체 증강 — 저장된 빌드 **조회용**(지금 풀에 없는 증강도 포함) */
    val augments: List<Augment>
    val augmentsById: Map<String, Augment>
    /** 칼바람에서 실제로 뽑히는 증강만(`modes`에 "aram"). 뽑기·목록은 반드시 이걸 쓴다. */
    val augmentPool: List<Augment>

    val champions: List<Champion>
    val championsById: Map<String, Champion>
    val championsByKey: Map<String, Champion>
    val championSpells: Map<String, ChampionSpells>

    /** 전체 아이템 — 조회용 */
    val items: List<Item>
    val itemsById: Map<String, Item>
    /** 칼바람 상점 아이템만(`aram-item-ids.json`으로 거름, items 순서 유지) */
    val itemPool: List<Item>

    val headlinerTexts: HeadlinerTexts
    val tierlist: TierlistFile
    val tierItemsById: Map<String, TierItem>

    init {
        val l = locale.name
        version = json.decodeFromString(read("version.json"))
        cdn = Cdn(version.ddragonVersion)

        augments = json.decodeFromString(read("augments.$l.json"))
        augmentsById = augments.byFirst { it.id }
        augmentPool = augments.filter { "aram" in it.modes }
        Cdn.registerAugmentIcons(augments)

        champions = json.decodeFromString(read("champions.$l.json"))
        championsById = champions.byFirst { it.id }
        championsByKey = champions.byFirst { it.key }
        championSpells = json.decodeFromString(read("champion-spells.$l.json"))

        items = json.decodeFromString(read("items.$l.json"))
        itemsById = items.byFirst { it.id }.let { m -> m + ITEM_ID_ALIASES.mapNotNull { (old, new) -> m[new]?.takeIf { old !in m }?.let { old to it } } }
        val poolIds = json.decodeFromString<List<String>>(read("aram-item-ids.json")).toSet()
        itemPool = items.filter { it.id in poolIds }

        headlinerTexts = json.decodeFromString(read("headliners.$l.json"))
        tierlist = json.decodeFromString(read("tierlist.json"))
        tierItemsById = json.decodeFromString<List<TierItem>>(read("tierlist-items.$l.json")).byFirst { it.id }
    }

    /** 증강 표시 이름. 전환으로 얻은 증강은 앞에 "전환: " / "Transmute: " (RN `useAugmentName`) */
    fun displayName(augment: Augment): String =
        if (!augment.transmuted) augment.name
        else (if (locale == AppLocale.ko) "전환: " else "Transmute: ") + augment.name

    companion object {
        /** 모르는 키는 무시한다(iOS Codable과 같다). */
        val json = Json { ignoreUnknownKeys = true }
    }
}

/** 같은 키가 둘이면 앞의 것(iOS `uniquingKeysWith: { a, _ in a }`). */
private fun <T> List<T>.byFirst(key: (T) -> String): Map<String, T> {
    val m = LinkedHashMap<String, T>(size)
    for (x in this) m.putIfAbsent(key(x), x)
    return m
}

/** id 목록을 실제 객체로. 데이터 갱신으로 사라진 id는 조용히 버린다 — 저장된 빌드가 죽으면 안 된다 (RN `resolveIds`). */
fun <T> resolveIds(ids: List<String>?, table: Map<String, T>): List<T> = ids.orEmpty().mapNotNull { table[it] }

/** 현재 로케일 데이터를 들고, 로케일이 바뀌면 다시 읽는다. 앱 루트가 하나 만들어 내려준다(A-06a). */
class GameDataStore(locale: AppLocale, private val load: (AppLocale) -> GameData) {
    private val state = MutableStateFlow(load(locale))
    val data: StateFlow<GameData> = state.asStateFlow()

    /** 실패하면 지금 데이터를 유지한다. */
    fun setLocale(locale: AppLocale) {
        if (locale == state.value.locale) return
        runCatching { load(locale) }.onSuccess { state.value = it }
    }
}

/** 라이엇이 id를 바꾼 아이템(옛 → 새) — 옛 id로 저장된 빌드도 새 아이템으로 읽는다. 웹·iOS GameData와 같은 표 */
// ponytail: 코드에 둔 표라 원격 데이터만으론 못 늘린다. id 변경이 잦아지면 data/ JSON으로
internal val ITEM_ID_ALIASES = mapOf("3097" to "3095") // 16.24.1 폭풍갈퀴
