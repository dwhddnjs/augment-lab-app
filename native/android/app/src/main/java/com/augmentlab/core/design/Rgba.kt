package com.augmentlab.core.design

/**
 * RN 토큰 색 문자열 → sRGB 성분(0~1). "#RRGGBB", "#RRGGBBAA"(RN처럼 hex 뒤에 알파 2자리를 붙인 것), "rgba(r,g,b,a)".
 * 잘못된 문자열이면 null — 토큰 오타가 조용히 검정으로 그려지지 않게 호출부가 막는다.
 */
data class Rgba(val r: Float, val g: Float, val b: Float, val a: Float = 1f) {
    companion object {
        fun parse(s: String): Rgba? {
            val t = s.trim()
            if (t.startsWith("#")) {
                val hex = t.drop(1)
                if (hex.length != 6 && hex.length != 8 || !hex.all { it in "0123456789abcdefABCDEF" }) return null
                val v = hex.toLong(16)
                val n = if (hex.length == 8) v else (v shl 8) or 0xFF
                return Rgba(ch(n shr 24), ch(n shr 16), ch(n shr 8), ch(n))
            }
            if (t.startsWith("rgba(") && t.endsWith(")")) {
                val p = t.removePrefix("rgba(").removeSuffix(")").split(",").map { it.trim().toFloatOrNull() ?: return null }
                if (p.size != 4) return null
                return Rgba(p[0] / 255f, p[1] / 255f, p[2] / 255f, p[3])
            }
            return null
        }

        private fun ch(v: Long) = (v and 0xFF) / 255f
    }
}
