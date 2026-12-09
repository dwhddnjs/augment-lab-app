package com.augmentlab.infra.analytics

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import com.posthog.PostHog
import com.posthog.android.PostHogAndroid
import com.posthog.android.PostHogAndroidConfig
import com.posthog.android.replay.PostHogMaskModifier.postHogMask
import io.sentry.Breadcrumb
import io.sentry.Sentry
import io.sentry.SentryLevel
import io.sentry.android.core.SentryAndroid
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToLong

/**
 * 사용자 지표(PostHog)와 크래시 리포트(Sentry). RN `lib/analytics.ts`·iOS `Analytics.swift`와 같은 설정·같은 화면 이름(app-shell §7).
 * PostHog = 화면 이동·체류·세션 리플레이, Sentry = 크래시·에러. PostHog 에러 수집은 켜지 않는다.
 * 두 키 모두 앱에 들어가도 되는 공개 값이다. 디버그 빌드에선 아무것도 만들지 않는다 — 개발 중 기록이 지표에 섞이지 않게.
 * 메인 스레드에서만 부른다.
 */
object Analytics {
    private var enabled = false
    private var current: Pair<String, Long>? = null // 화면 이름, 시작 시각(ms)

    /** 개인정보(이메일·코드)가 보이는 뷰 수 — [analyticsPrivate]. Sentry 콜백은 다른 스레드에서 읽는다 */
    internal val privateVisible = AtomicInteger()

    /** 앱 시작 때 한 번(A-06a). */
    fun start(context: Context) {
        // BuildConfig를 켜지 않고 디버그 여부를 런타임에 본다(debuggable = 디버그 빌드).
        if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) return
        enabled = true

        SentryAndroid.init(context) { options ->
            options.dsn = "https://95f5d2e79f0d3ceb7c4e5e9753c5b866@o4512466062082048.ingest.us.sentry.io/4512466068242433"
            // 에러 순간의 화면 캡처 — 어떤 UI 상태에서 터졌는지 바로 보인다.
            options.isAttachScreenshot = true
            // 계정 화면(이메일·코드)이 보이는 동안은 캡처하지 않는다 — analyticsPrivate()
            options.setBeforeScreenshotCaptureCallback { _, _, _ -> privateVisible.get() == 0 }
        }

        val config = PostHogAndroidConfig(
            "phc_zZqj3uAVvnDFr5nHXAWQT4zbv2E9iV24oguBxBhdeDXC", "https://us.i.posthog.com",
        ).apply {
            sessionReplay = true
            // 화면 대부분에 개인정보가 없다(챔피언·증강·아이템뿐). 기본값(전부 가림)이면 리플레이가 빈 상자만 보인다.
            // 이메일·코드가 보이는 뷰만 analyticsPrivate()로 가린다.
            sessionReplayConfig.maskAllTextInputs = false
            sessionReplayConfig.maskAllImages = false
            // 자동 화면 수집은 Activity 이름을 보낸다. 화면 이름은 trackScreen으로만 RN과 같게 보낸다.
            captureScreenViews = false
            // 터치 자동 수집은 RN에도 없었다.
            captureElementInteractions = false
            captureRageClicks = false
            captureDeadClicks = false
            // 생명주기 이벤트(Installed/Updated/Opened/Became Active/Backgrounded)는 켠다.
            captureApplicationLifecycleEvents = true
        }
        PostHogAndroid.setup(context, config)
    }

    /** 화면 전환 기록. 이름은 RN 라우트 문자열 그대로(`/(tabs)/(home)`, `/build/[id]` …) — 대시보드 연속성. */
    fun trackScreen(name: String) {
        if (!enabled) return
        leaveScreen()
        current = name to now()
        PostHog.screen(name)
        Sentry.configureScope { it.setTag("screen", name) }
        Sentry.addBreadcrumb(Breadcrumb().apply { category = "navigation"; message = name; level = SentryLevel.INFO })
    }

    /** 백그라운드 시간은 체류시간에서 뺀다 — 나갈 때 한 번 보내고, 돌아오면 다시 잰다(Activity onStop). */
    fun appDidEnterBackground() {
        if (!enabled) return
        leaveScreen()
    }

    /** Activity onStart */
    fun appDidBecomeActive() {
        current = current?.copy(second = now())
    }

    /** PostHog 모바일엔 화면 체류시간 지표가 없어 직접 잰다. */
    private fun leaveScreen() {
        val (name, at) = current ?: return
        PostHog.capture("screen_left", properties = mapOf("screen" to name, "duration_s" to ((now() - at) / 1000.0).roundToLong()))
    }

    private fun now() = System.nanoTime() / 1_000_000
}

/** 이메일·로그인 코드처럼 개인정보가 보이는 뷰 — 세션 리플레이에서 가리고, 보이는 동안 에러 화면 캡처를 붙이지 않는다. */
@Composable
fun Modifier.analyticsPrivate(): Modifier {
    DisposableEffect(Unit) {
        Analytics.privateVisible.incrementAndGet()
        onDispose { Analytics.privateVisible.decrementAndGet() }
    }
    return postHogMask()
}
