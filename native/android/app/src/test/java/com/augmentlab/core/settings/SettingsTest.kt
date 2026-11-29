package com.augmentlab.core.settings

import com.augmentlab.core.data.AppLocale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsTest {
    @Test fun defaultsWhenEmpty() {
        val s = AppSettings(MemoryKeyValueStore(), listOf("en-US"))
        assertEquals(ThemePreference.system, s.theme)
        assertEquals(AppLocale.en, s.locale)
    }

    @Test fun deviceLanguageDefault() {
        val cases = listOf(
            listOf("ko-KR") to AppLocale.ko, listOf("ko") to AppLocale.ko, listOf("ko-Kore-KR") to AppLocale.ko,
            listOf("kok-IN") to AppLocale.en, listOf("ja-JP", "ko-KR") to AppLocale.en, emptyList<String>() to AppLocale.en,
        )
        for ((langs, expected) in cases) assertEquals("$langs", expected, AppSettings(MemoryKeyValueStore(), langs).locale)
    }

    @Test fun correctsUnknownValues() {
        val s = AppSettings(MemoryKeyValueStore(mapOf("theme:v1" to "sepia", "locale:v1" to "fr")), listOf("ko-KR"))
        assertEquals(ThemePreference.system, s.theme)
        assertEquals(AppLocale.ko, s.locale)
    }

    @Test fun savedValueBeatsDevice() {
        val s = AppSettings(MemoryKeyValueStore(mapOf("theme:v1" to "dark", "locale:v1" to "en")), listOf("ko-KR"))
        assertEquals(ThemePreference.dark, s.theme)
        assertEquals(AppLocale.en, s.locale)
    }

    @Test fun roundTrip() {
        val store = MemoryKeyValueStore()
        val s = AppSettings(store, listOf("en"))
        s.theme = ThemePreference.light
        s.locale = AppLocale.ko
        assertEquals(mapOf("theme:v1" to "light", "locale:v1" to "ko"), store.values)

        val again = AppSettings(store, listOf("en"))
        assertEquals(ThemePreference.light, again.theme)
        assertEquals(AppLocale.ko, again.locale)
    }

    @Test fun readErrorKeepsCurrent() {
        val store = MemoryKeyValueStore()
        val s = AppSettings(store, listOf("en"))
        s.theme = ThemePreference.dark
        s.locale = AppLocale.ko
        store.failReads = true
        s.reload()
        assertEquals(ThemePreference.dark, s.theme)
        assertEquals(AppLocale.ko, s.locale)
    }

    @Test fun reloadAfterResetFallsBackToDefaults() {
        val store = MemoryKeyValueStore()
        val s = AppSettings(store, listOf("en"))
        s.theme = ThemePreference.dark
        s.locale = AppLocale.ko
        store.values.clear()
        s.reload()
        assertEquals(ThemePreference.system, s.theme)
        assertEquals(AppLocale.en, s.locale)
    }

    @Test fun writeErrorStillUpdatesMemory() {
        val store = MemoryKeyValueStore().apply { failWrites = true }
        val s = AppSettings(store, listOf("en"))
        s.locale = AppLocale.ko
        s.theme = ThemePreference.dark
        assertEquals(AppLocale.ko, s.locale)
        assertEquals(ThemePreference.dark, s.theme)
        assertTrue(store.values.isEmpty())
    }

    @Test fun translationFallback() {
        val L = L10n(ko = mapOf("a" to "가"), en = mapOf("a" to "A", "b" to "B"))
        val ko = L.t(AppLocale.ko)
        assertEquals("가", ko("a"))
        assertEquals("B", ko("b"))
        assertEquals("", ko("c"))
        assertEquals("A", L.t(AppLocale.en)("a"))
    }
}
