package com.augmentlab.core.settings

/** 작은 설정값 저장소. 키 이름은 RN·백업 형식 그대로 쓴다(storage.md §1). 구현은 실패하면 예외를 던진다. */
interface KeyValueStore {
    fun get(key: String): String?
    fun set(key: String, value: String)
    fun remove(key: String)
}

/** 테스트·프리뷰용. `failReads`·`failWrites`로 읽기·쓰기 오류를 흉내 낸다. */
class MemoryKeyValueStore(initial: Map<String, String> = emptyMap()) : KeyValueStore {
    class Failure : Exception()

    val values = initial.toMutableMap()
    var failReads = false
    var failWrites = false

    override fun get(key: String): String? {
        if (failReads) throw Failure()
        return values[key]
    }

    override fun set(key: String, value: String) {
        if (failWrites) throw Failure()
        values[key] = value
    }

    override fun remove(key: String) {
        if (failWrites) throw Failure()
        values.remove(key)
    }
}
