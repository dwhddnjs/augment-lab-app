package com.augmentlab.infra.data

import android.content.Context

/** 새 데이터 릴리스를 뒤에서 받아 두기(spec/data-release.md) — 스텁(A-70). A-73이 채운다 */
@Suppress("unused", "UNUSED_PARAMETER")
class DataUpdater(context: Context) {
    fun start() {}
    fun onForeground() {}
}
