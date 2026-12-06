package com.augmentlab.core.text

// 순수 텍스트 함수 — RN `lib/hangul.ts`·`lib/augment-text.ts`·`items/text.ts`·`headliners/marked.ts`. spec/data.md §4·§5.
// 정규식은 RN 원본 패턴을 문자 그대로 옮겼다(spec 요약보다 원본이 정확하다 — iOS I-02b 교훈).

/** JS `\s`와 같은 공백 집합. Java `\s`는 ASCII만 잡아 NBSP 등이 빠진다. */
private const val WS = "\\t\\n\\u000B\\f\\r \\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF"

private val CHOSEONG = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ"
private val CHOSEONG_QUERY = Regex("^[ㄱ-ㅎ$WS]+$")

private fun jsTrim(s: String) = s.trim { it in " \t\n\u000B\u000C\r      　﻿" || it in ' '..' ' }

private fun toChoseong(s: String) = buildString {
    for (c in s) append(if (c in '가'..'힣') CHOSEONG[(c - '가') / 588] else c)
}

/** 이름 부분일치 + 한글 초성 검색. `아ㅌ`처럼 섞인 질의는 일치하지 않는다. */
fun matchName(name: String, query: String): Boolean {
    val t = jsTrim(query)
    val q = t.lowercase()
    if (q.isEmpty()) return true
    if (q in name.lowercase()) return true
    return CHOSEONG_QUERY.matches(t) && t in toChoseong(name)
}

private val AUGMENT_STEPS: List<Pair<Regex, String>> = listOf(
    Regex("<br[$WS]*/?>", RegexOption.IGNORE_CASE) to "\n",
    Regex("<[^>]+>") to "",
    Regex("\\(%i:[^%]*%\\)") to "",
    Regex("%i:[^%]*%") to "",
    Regex("@[^@]+@%?") to "",
    Regex("\\{\\{[^}]*\\}\\}") to "",
    Regex("\\|[a-zA-Z]+") to "",
    Regex("[;][^|<$WS]+") to "",
    Regex("\\([$WS]*\\)") to "",
    Regex("[$WS]+([.,%)])") to "$1",
    Regex("[ \\t]{2,}") to " ",
    Regex("\\n{2,}") to "\n",
)

/** 증강 설명 정리 — 13단계를 순서 그대로(마지막 trim 포함). */
fun cleanAugmentDescription(raw: String): String =
    jsTrim(AUGMENT_STEPS.fold(raw) { s, (re, rep) -> s.replace(re, rep) })

private val STATS_BLOCK = Regex("<stats>[\\s\\S]*?</stats>", RegexOption.IGNORE_CASE)

/** 아이템 고유 효과만 남긴다 — `<stats>` 블록을 지운 뒤 증강과 같은 정리. */
fun cleanItemDescription(raw: String): String = cleanAugmentDescription(raw.replace(STATS_BLOCK, ""))

/** JS `String.replace(문자열, 값)`처럼 **처음 한 번만** 바꾼다(`{n}` `{spell}` `{patch}` `{date}`). */
fun fillFirst(text: String, token: String, value: String): String = text.replaceFirst(token, value)

/** 헤드라이너 색 표기 조각. `mark`가 null이면 평문. */
data class MarkedPart(val text: String, val mark: String? = null)

// JS `\w`는 ASCII — Java 기본 `\w`도 ASCII라 그대로 둔다.
private val MARK = Regex("""\[(\w+)\](.*?)\[/\1\]""")

/** `[s]스킬[/s]` 같은 같은 키 구간을 조각으로. 중첩·짝 안 맞는 표기는 평문으로 남는다. */
fun parseMarked(text: String): List<MarkedPart> {
    val parts = mutableListOf<MarkedPart>()
    var last = 0
    for (m in MARK.findAll(text)) {
        if (m.range.first > last) parts += MarkedPart(text.substring(last, m.range.first))
        parts += MarkedPart(m.groupValues[2], m.groupValues[1])
        last = m.range.last + 1
    }
    if (last < text.length) parts += MarkedPart(text.substring(last))
    return parts
}

fun stripMarks(text: String): String = parseMarked(text).joinToString("") { it.text }
