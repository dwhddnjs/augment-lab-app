package com.augmentlab.core.data

import java.io.File

/**
 * 받아 둔 게임 데이터 릴리스(spec/data-release.md) — 스텁(A-70). A-73이 채운다.
 * 있으면 그 데이터, 없으면 null(→ 번들). 스텁은 항상 null.
 */
@Suppress("unused", "UNUSED_PARAMETER")
class DataRelease(dir: File) {
    fun load(locale: AppLocale): GameData? = null
}
