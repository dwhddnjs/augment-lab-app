package com.augmentlab.core.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.augmentlab.core.data.AppLocale
import java.util.Locale

/** 테마 선택. 앱 전체 스타일을 강제로 바꾼다(storage.md §5). */
enum class ThemePreference {
    system, light, dark;

    companion object {
        const val KEY = "theme:v1"

        /** 저장값 보정: 없거나 모르는 값은 dark — 첫 설치·초기화 뒤 기본은 다크(시스템은 사용자가 고를 때만). iOS와 같다. */
        fun fromStored(stored: String?) = entries.firstOrNull { it.name == stored } ?: dark
    }
}

/** `locale:v1` 읽기·쓰기. 없으면 기기 언어(ko면 ko, 아니면 en) — RN은 항상 ko였다(의도적 변경). */
class LocaleStore(private val store: KeyValueStore, private val preferredLanguages: List<String>) {
    /** 첫 선호 언어의 언어 코드로 판정한다. `kok`(콘칸어)는 ko가 아니다. */
    val deviceDefault: AppLocale
        get() = if (preferredLanguages.firstOrNull()?.let { Locale.forLanguageTag(it).language } == "ko") AppLocale.ko else AppLocale.en

    /** 저장값 → 없거나 모르는 값이면 기기 언어. 읽기 오류면 `current` 유지. */
    fun load(current: AppLocale): AppLocale = try {
        val stored = store.get(KEY)
        AppLocale.entries.firstOrNull { it.name == stored } ?: deviceDefault
    } catch (_: Exception) {
        current
    }

    /** 쓰기 실패는 무시한다(RN과 같음). */
    fun save(locale: AppLocale) {
        runCatching { store.set(KEY, locale.name) }
    }

    companion object {
        const val KEY = "locale:v1"
    }
}

/**
 * 테마·언어 전역 상태. 앱 루트에서 하나 만들어 넘긴다(A-06a, `infra.settings.ProvideAppSettings`).
 * Compose 스냅샷 상태라 읽는 화면은 바뀌면 바로 다시 그린다.
 */
class AppSettings(
    private val store: KeyValueStore,
    preferredLanguages: List<String> = listOf(Locale.getDefault().toLanguageTag()),
) {
    private val localeStore = LocaleStore(store, preferredLanguages)

    private var themeState by mutableStateOf(ThemePreference.dark)
    private var localeState by mutableStateOf(localeStore.deviceDefault)

    /** 넣으면 즉시 반영하고 저장한다(쓰기 실패는 무시). */
    var theme: ThemePreference
        get() = themeState
        set(next) {
            themeState = next
            runCatching { store.set(ThemePreference.KEY, next.name) }
        }

    var locale: AppLocale
        get() = localeState
        set(next) {
            localeState = next
            localeStore.save(next)
        }

    init {
        reload()
    }

    /**
     * 저장값을 다시 읽는다. 시작할 때, 데이터 초기화·백업 복원 뒤에 부른다.
     * 저장값이 없으면 기본값으로 돌아간다. 읽기 오류면 현재 값 유지.
     */
    fun reload() {
        runCatching { themeState = ThemePreference.fromStored(store.get(ThemePreference.KEY)) }
        localeState = localeStore.load(localeState)
    }
}
