import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.sentry)
}

// 업로드 키: native/android/keystore.properties(gitignore). 없으면 release는 서명 없이 빌드된다.
val keystore = rootProject.file("keystore.properties").takeIf { it.exists() }
    ?.let { f -> Properties().apply { f.inputStream().use(::load) } }

android {
    namespace = "com.augmentlab"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
        applicationId = "com.porcana" // Play 리스팅(porcana)을 이어받는다 — 영구 고정, 바꾸면 새 앱
        minSdk = 26
        targetSdk = 36
        versionCode = 19 // Play 프로덕션 2.0.0(17) 뒤. 18(2.0.1)은 올렸을 수도 있어 건너뜀. 올릴 때마다 +1
        versionName = "2.0.2" // iOS와 같게
        // 서버 API 주소(spec/api.md) — S-50에서 실제 DuckDNS 주소. 비어 있으면 로그인·동기화가 not_configured
        // (남의 서브도메인을 자리표시로 두면 이메일·토큰이 거기로 간다)
        buildConfigField("String", "API_URL", "\"\"")
    }

    signingConfigs {
        if (keystore != null) create("upload") {
            storeFile = file(keystore.getProperty("storeFile"))
            storePassword = keystore.getProperty("storePassword")
            keyAlias = keystore.getProperty("keyAlias")
            keyPassword = keystore.getProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("upload")?.let { signingConfig = it }
        }
        // 로컬 서버 확인: ./gradlew assembleDebug -PapiUrl=http://10.0.2.2:<서버 dev 포트> (에뮬레이터에서 맥 = 10.0.2.2, debug만 평문 허용 — src/debug)
        debug {
            providers.gradleProperty("apiUrl").orNull?.let { buildConfigField("String", "API_URL", "\"$it\"") }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

// 데이터 JSON은 iOS와 공용(저장소 data/) → assets/data/ 로 넣는다(srcDirs는 assets 루트에 깔려서 복사 태스크로).
// 새 JSON은 glob이 알아서 잡는다.
abstract class CopyDataJson : DefaultTask() {
    @get:InputFiles abstract val json: ConfigurableFileCollection
    @get:OutputDirectory abstract val out: DirectoryProperty
    @TaskAction fun copy() {
        val dir = out.get().asFile.resolve("data").apply { deleteRecursively(); mkdirs() }
        json.forEach { it.copyTo(dir.resolve(it.name)) }
    }
}
val copyData = tasks.register<CopyDataJson>("copyDataJson") {
    json.from(fileTree(rootProject.file("../../data")) { include("*.json") })
}
androidComponents {
    onVariants { variant -> variant.sources.assets?.addGeneratedSourceDirectory(copyData, CopyDataJson::out) }
}

// R8 매핑 업로드: SENTRY_AUTH_TOKEN이 있을 때만(iOS dSYM과 같은 토큰·프로젝트). 없으면 경고만 내고 빌드는 통과 —
// 매핑 UUID는 그래도 AAB에 박히니 나중에 RELEASE.md 절차로 올리면 된다.
val sentryToken = providers.environmentVariable("SENTRY_AUTH_TOKEN").isPresent
if (!sentryToken && gradle.startParameter.taskNames.any { "Release" in it || it == "release" }) {
    logger.warn("SENTRY_AUTH_TOKEN 없음 — R8 매핑을 Sentry에 올리지 않는다(native/android/RELEASE.md 6번으로 나중에)")
}
sentry {
    org.set("aram-augment-lab")
    projectName.set("augment-lab-app")
    autoUploadProguardMapping.set(sentryToken)
    uploadNativeSymbols.set(false)
    includeSourceContext.set(false)
    autoInstallation.enabled.set(false)
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.posthog.android)
    implementation(libs.sentry.android)
    implementation(libs.play.review)

    testImplementation(libs.junit)
}
