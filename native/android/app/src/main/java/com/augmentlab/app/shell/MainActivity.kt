package com.augmentlab.app.shell

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import com.augmentlab.BuildConfig
import com.augmentlab.app.boot.Boot
import com.augmentlab.core.data.DataRelease
import com.augmentlab.core.data.GameData
import com.augmentlab.core.data.GameDataStore
import com.augmentlab.core.settings.AppSettings
import com.augmentlab.core.storage.BuildStore
import com.augmentlab.core.storage.FileKeyValueStore
import com.augmentlab.infra.account.AccountStore
import com.augmentlab.infra.account.LocalAccountStore
import com.augmentlab.infra.analytics.Analytics
import com.augmentlab.infra.data.DataUpdater
import com.augmentlab.infra.settings.ProvideAppSettings
import com.augmentlab.infra.settings.SharedPreferencesStore
import com.augmentlab.infra.sync.LocalSyncService
import com.augmentlab.infra.sync.SyncService

/**
 * 앱 진입점(iOS `AugmentLabApp`). 전역 저장소를 하나씩 만들어 [Router]에 묶고 [AppRoot]를 그린다.
 * 회전·테마·언어 변경은 Manifest `configChanges`라 Activity가 다시 만들어지지 않는다.
 */
class MainActivity : ComponentActivity() {
    private lateinit var router: Router
    private lateinit var account: AccountStore
    private lateinit var sync: SyncService
    private lateinit var updater: DataUpdater

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Analytics.start(applicationContext)
        val prefs = SharedPreferencesStore(applicationContext)
        val settings = AppSettings(prefs)
        // 이관(A-04c) → 설정 다시 읽기. 설정을 화면이 읽기 전에 끝난다.
        Boot.start(applicationContext, settings)
        // 받아 둔 데이터 릴리스(A-73)가 있으면 그것, 없으면 번들. 번들 JSON이 깨졌다 = 빌드가 잘못됐다 → 여기서 죽는다.
        val release = DataRelease(filesDir)
        val gameData = GameDataStore(settings.locale) { locale ->
            release.load(locale) ?: GameData(locale) { name -> assets.open("data/$name").bufferedReader().use { it.readText() } }
        }
        val builds = BuildStore(FileKeyValueStore(filesDir))
        account = AccountStore(prefs, BuildConfig.API_URL)
        sync = SyncService(account, builds, prefs)
        updater = DataUpdater(applicationContext)
        router = Router(settings, gameData, builds)
        router.onAuthCallback = account::receive
        if (savedInstanceState == null) open(intent)
        sync.start()
        updater.start()

        setContent {
            // 데이터(챔피언·증강·아이템 이름)는 로케일을 따라 다시 읽는다
            LaunchedEffect(settings.locale) { gameData.setLocale(settings.locale) }
            CompositionLocalProvider(LocalAccountStore provides account, LocalSyncService provides sync) {
                ProvideAppSettings(settings) { AppRoot(router) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        open(intent)
    }

    // 체류시간에서 백그라운드 시간을 뺀다 (§7 screen_left). Activity가 하나라 프로세스 생명주기와 같다.
    override fun onStart() {
        super.onStart()
        Analytics.appDidBecomeActive()
        sync.onForeground()
        updater.onForeground()
    }

    override fun onStop() {
        super.onStop()
        Analytics.appDidEnterBackground()
        sync.onBackground()
    }

    /** 딥링크 `augmentlab://…`(로그인 콜백 `augmentlab://auth?ticket=` 포함) */
    private fun open(intent: Intent?) {
        intent?.dataString?.let(Route::parse)?.let(router::open)
    }
}
