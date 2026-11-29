package com.augmentlab.core.settings

import com.augmentlab.core.data.AppLocale

/**
 * 파일별 번역 사전. RN `useTranslation({ko, en})` 대응.
 *
 *     private val L = L10n(
 *         ko = mapOf("title" to "내 빌드"),
 *         en = mapOf("title" to "My Builds"),
 *     )
 *     // 컴포저블 안: val t = L.t()   (infra.settings — 현재 언어를 읽는다)
 *     Text(t("title"))
 */
class L10n(private val ko: Map<String, String>, private val en: Map<String, String>) {
    /** 현재 언어 → en → "" 순으로 폴백한다. */
    fun t(locale: AppLocale): (String) -> String {
        val dict = if (locale == AppLocale.ko) ko else en
        return { key -> dict[key] ?: en[key] ?: "" }
    }
}
