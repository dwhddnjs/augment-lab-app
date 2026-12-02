package com.augmentlab.app.cleanup

import android.content.Context
import com.augmentlab.core.settings.KeyValueStore
import com.augmentlab.infra.settings.SharedPreferencesStore
import io.sentry.Sentry
import java.io.File
import kotlin.concurrent.thread

/**
 * porcana(같은 `com.porcana`)를 업데이트로 덮어 깔았을 때 RN porcana가 남긴 데이터를 첫 실행 1회 지운다.
 * 이관이 아니라 삭제다(A-45). 허용 목록에 있는 경로만 지운다 — 증강연구소 자신의 저장소
 * (`files/builds:v1`, prefs `augmentlab`, Coil `cache/coil3_disk_cache`, Sentry·PostHog 캐시)와 이름이 겹치지 않는다.
 *
 * 목록 근거(porcana-app 1.3.0 package.json·소스, 각 라이브러리 Android 기본 경로):
 * - AsyncStorage 2.2 → `databases/RKStorage` — zustand 설정과 Supabase 로그인 세션 토큰(`lib/supabase/client.ts`)
 * - expo-updates → `files/.expo-internal/`(받은 업데이트), `databases/updates.db`, prefs `dev.expo.updates.prefs`
 * - expo-eas-client(expo-updates 의존) → prefs `dev.expo.EASSharedPreferences`
 * - Google Sign-In → prefs `com.google.android.gms.signin`(계정 정보)
 * - react-native-mmkv → `files/mmkv/`(코드에선 안 쓰지만 초기화되면 생긴다)
 * - expo-image(Glide) → `cache/image_manager_disk_cache/`, RN 네트워크(OkHttp) → `cache/http-cache/`
 * - A-42 리허설(에뮬레이터 설치본 대조)에서 더 찾은 것: expo-updates 잠금·로그(`cache/updates.db.lck`,
 *   `files/dev.expo.modules.core.logging.dev.expo.updates`), expo-modules-core prefs `expo.modules.kotlin.PersistentDataManager`,
 *   expo fetch(OkHttp) `files/okhttp/`, WebView 데이터(`app_webview/` 쿠키 · `cache/WebView/` · prefs `WebViewChromiumPrefs`).
 *   증강연구소는 WebView를 쓰지 않는다(GitHub는 VIEW 인텐트). Coil도 OkHttp지만 캐시는 `cache/coil3_disk_cache`라 겹치지 않는다.
 * 실제 설치본의 `run-as com.porcana find .` 대조는 A-42 리허설에서 한다.
 */
object PorcanaCleanup {
    /** 증강연구소 prefs에 둔다. 백업 키(`builds:v1`·`theme:v1`·`locale:v1`)가 아니라 내보내기에 안 들어간다. */
    const val FLAG = "cleanup:porcana:v1"

    internal val DATABASES = listOf("RKStorage", "updates.db")
    internal val PREFS = listOf(
        "dev.expo.updates.prefs", "dev.expo.EASSharedPreferences", "com.google.android.gms.signin",
        "expo.modules.kotlin.PersistentDataManager", "WebViewChromiumPrefs",
    )
    /** 폴더·파일 모두 (`deleteRecursively`) */
    internal val DIRS = listOf(
        "files/.expo-internal", "files/mmkv", "cache/image_manager_disk_cache", "cache/http-cache",
        "cache/updates.db.lck", "files/dev.expo.modules.core.logging.dev.expo.updates", "files/okhttp",
        "app_webview", "cache/WebView",
    )

    /** 부팅에서 한 번 부른다. 지우기는 백그라운드 스레드(Glide 캐시가 수백 MB일 수 있다). 실패해도 앱은 계속 뜬다. */
    fun run(context: Context) {
        val app = context.applicationContext
        thread(name = "porcana-cleanup") { runOnce(app.dataDir, SharedPreferencesStore(app)) }
    }

    /** 플래그가 없으면 지운다. 남은 게 없을 때만 플래그를 세운다 — 못 지운 건(로그인 토큰 포함) 다음 실행에 다시 시도. */
    internal fun runOnce(dataDir: File, store: KeyValueStore, report: (Throwable) -> Unit = { Sentry.captureException(it) }) {
        if (store.get(FLAG) == "true") return
        try {
            val left = purge(dataDir)
            if (left.isEmpty()) store.set(FLAG, "true") else report(IllegalStateException("porcana cleanup left: $left"))
        } catch (e: Exception) {
            report(e)
        }
    }

    /** `dataDir`(= `/data/data/com.porcana`) 아래 허용 목록만 지우고, 지우지 못한 경로를 돌려준다. */
    internal fun purge(dataDir: File): List<String> {
        val targets = DATABASES.flatMap { db -> listOf("", "-journal", "-wal", "-shm").map { "databases/$db$it" } } +
            PREFS.flatMap { listOf("shared_prefs/$it.xml", "shared_prefs/$it.xml.bak") } +
            DIRS
        return targets.filter { path -> File(dataDir, path).let { it.exists() && !it.deleteRecursively() } }
    }
}
