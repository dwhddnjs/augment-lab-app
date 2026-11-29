package com.augmentlab.infra.settings

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.augmentlab.core.settings.AppSettings
import com.augmentlab.core.settings.KeyValueStore
import com.augmentlab.core.settings.L10n
import com.augmentlab.core.settings.ThemePreference
import com.augmentlab.ui.design.ProvidePalette

/** 앱에서 쓰는 구현. 키 이름은 iOS UserDefaults·RN AsyncStorage와 같다. */
class SharedPreferencesStore(context: Context) : KeyValueStore {
    private val prefs = context.getSharedPreferences("augmentlab", Context.MODE_PRIVATE)
    override fun get(key: String): String? = prefs.getString(key, null)
    override fun set(key: String, value: String) = prefs.edit().putString(key, value).apply()
    override fun remove(key: String) = prefs.edit().remove(key).apply()
}

val LocalAppSettings = staticCompositionLocalOf<AppSettings> { error("ProvideAppSettings를 루트에 걸어야 한다") }

/**
 * 앱 루트에 한 번 건다(A-06a). 설정을 넣고, 테마를 팔레트와 상태바 아이콘 색에 강제한다.
 * `system`이면 기기 값을 따른다(모르면 light — `isSystemInDarkTheme`가 false). 드래프트는 상태바를 따로 덮어쓴다(A-06b).
 *
 *     val settings = remember { AppSettings(SharedPreferencesStore(context)) }
 *     ProvideAppSettings(settings) { RootView() }
 */
@Composable
fun ProvideAppSettings(settings: AppSettings, content: @Composable () -> Unit) {
    val dark = when (settings.theme) {
        ThemePreference.system -> isSystemInDarkTheme()
        ThemePreference.light -> false
        ThemePreference.dark -> true
    }
    val view = LocalView.current
    if (!view.isInEditMode) SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).run {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
    CompositionLocalProvider(LocalAppSettings provides settings) { ProvidePalette(dark, content) }
}

/** 현재 언어 번역 함수: `val t = L.t()` */
@Composable @ReadOnlyComposable
fun L10n.t(): (String) -> String = t(LocalAppSettings.current.locale)
