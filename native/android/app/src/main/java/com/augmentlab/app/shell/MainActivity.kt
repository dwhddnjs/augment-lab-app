package com.augmentlab.app.shell

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import com.augmentlab.app.boot.Boot
import com.augmentlab.core.data.GameData
import com.augmentlab.core.data.GameDataStore
import com.augmentlab.core.settings.AppSettings
import com.augmentlab.core.storage.BuildStore
import com.augmentlab.core.storage.FileKeyValueStore
import com.augmentlab.infra.analytics.Analytics
import com.augmentlab.infra.settings.ProvideAppSettings
import com.augmentlab.infra.settings.SharedPreferencesStore

/**
 * 앱 진입점(iOS `AugmentLabApp`). 전역 저장소를 하나씩 만들어 [Router]에 묶고 [AppRoot]를 그린다.
 * 회전·테마·언어 변경은 Manifest `configChanges`라 Activity가 다시 만들어지지 않는다.
 */
class MainActivity : ComponentActivity() {
    private lateinit var router: Router

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Analytics.start(applicationContext)
        val settings = AppSettings(SharedPreferencesStore(applicationContext))
        // 이관(A-04c) → 설정 다시 읽기. 설정을 화면이 읽기 전에 끝난다.
        Boot.start(applicationContext, settings)
        // 번들 JSON이 깨졌다 = 빌드가 잘못됐다. 데이터 없이 띄울 화면이 없으니 여기서 죽는다.
        val gameData = GameDataStore(settings.locale) { locale -> GameData(locale) { name -> assets.open("data/$name").bufferedReader().use { it.readText() } } }
        router = Router(settings, gameData, BuildStore(FileKeyValueStore(filesDir)))
        if (savedInstanceState == null) open(intent)

        setContent {
            // 데이터(챔피언·증강·아이템 이름)는 로케일을 따라 다시 읽는다
            LaunchedEffect(settings.locale) { gameData.setLocale(settings.locale) }
            ProvideAppSettings(settings) { AppRoot(router) }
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
    }

    override fun onStop() {
        super.onStop()
        Analytics.appDidEnterBackground()
    }

    /** 딥링크 `augmentlab://…` */
    private fun open(intent: Intent?) {
        intent?.dataString?.let(Route::parse)?.let(router::open)
    }
}
