package com.augmentlab.ui.cards

/**
 * iOS 카드 글자(UILabel·CoreText)가 줄을 끊는 자리를 SF 폭 표([IosCardMetrics])로 계산한다.
 * Roboto는 글자 폭이 SF와 달라 같은 칸에서 다른 자리에 끊긴다(영어 Flashy "Your Flash has 1 Ammo"가 Android에서만 "Ammo"를 내렸다).
 * 앞에서부터 채우고 낱말 사이·낱말 속 하이픈 뒤·슬래시 뒤에서만 끊는다. 줄 폭은 끝 공백을 뺀 글자 폭 + 커닝(굵기가 바뀌는 자리는 커닝 없음).
 * 돌려주는 건 새 줄이 시작하는 자리(강제 줄바꿈 뒤는 뺀다). 표에 없는 글자·크기거나 한 덩이가 칸보다 넓으면 null — 그땐 Android가 끊는 대로 둔다.
 */
internal fun iosCardBreaks(text: String, bold: (Int) -> Boolean, size: Float, width: Float): List<Int>? {
    val cols = IosCardMetrics.ADVANCE[size] ?: return null
    val (pairs, kerns) = IosCardMetrics.KERN.getValue(size)
    val adv = FloatArray(text.length)
    val kern = FloatArray(text.length)
    for (i in text.indices) {
        if (text[i] == '\n') continue
        val k = IosCardMetrics.CHARS.indexOf(text[i]).takeIf { it >= 0 } ?: return null
        adv[i] = cols[if (bold(i)) 1 else 0][k] * size
        if (i > 0 && text[i - 1] != '\n' && !bold(i) && !bold(i - 1)) {
            val p = pairIndex(pairs, text[i - 1], text[i])
            if (p >= 0) kern[i] = kerns[p] * size
        }
    }
    fun lineWidth(from: Int, to: Int): Float {
        var end = to
        while (end > from && text[end - 1].isWhitespace()) end--
        var w = 0f
        for (i in from until end) w += adv[i] + if (i > from) kern[i] else 0f
        return w
    }
    fun canBreak(p: Int): Boolean {
        val a = text[p - 1]; val b = text[p]
        return (a == ' ' && b != ' ') || (a == '-' && p >= 2 && text[p - 2].isLetter() && b.isLetter()) || (a == '/' && !b.isDigit())
    }
    val starts = mutableListOf<Int>()
    var from = 0
    while (from < text.length) {
        val hard = text.indexOf('\n', from).let { if (it < 0) text.length else it + 1 }
        var end = -1
        for (p in from + 1..hard) {
            if (p < hard && !canBreak(p)) continue
            if (lineWidth(from, p) <= width + FIT_EPSILON) end = p else break
        }
        if (end < 0) return null
        if (end < hard) starts += end
        from = end
    }
    return starts
}

private fun pairIndex(pairs: String, a: Char, b: Char): Int {
    var lo = 0; var hi = pairs.length / 2 - 1
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        val c = compareValuesBy(pairs[mid * 2] to pairs[mid * 2 + 1], a to b, { it.first }, { it.second })
        if (c == 0) return mid else if (c < 0) lo = mid + 1 else hi = mid - 1
    }
    return -1
}

/** CoreText는 칸 폭과 같아도 들어간다고 본다 — 부동소수 오차만 */
private const val FIT_EPSILON = 0.001f
