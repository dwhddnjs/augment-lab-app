package com.augmentlab.feature.mypage

import com.augmentlab.ui.account.AccountSection
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.augmentlab.ui.design.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.app.shell.LocalRouter
import com.augmentlab.app.shell.StackRoute
import com.augmentlab.core.data.AppLocale
import com.augmentlab.core.settings.L10n
import com.augmentlab.core.settings.ThemePreference
import com.augmentlab.infra.settings.LocalAppSettings
import com.augmentlab.infra.settings.t
import com.augmentlab.app.shell.LocalTabBarInset
import com.augmentlab.ui.common.IosList
import com.augmentlab.ui.common.IosMenu
import com.augmentlab.ui.common.IosRow
import com.augmentlab.ui.common.IosSection
import com.augmentlab.ui.common.IosSeparator
import com.augmentlab.ui.common.SettingsRow
import com.augmentlab.ui.design.Glyph
import com.augmentlab.ui.design.GlyphIcon
import com.augmentlab.ui.design.IconRef
import com.augmentlab.ui.surface.PressedOpacity
import com.augmentlab.ui.surface.pressable
import com.augmentlab.ui.design.Icon
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Sf
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.ios
import com.augmentlab.ui.design.rnText
import com.augmentlab.app.shell.LocalHeaderInset

// RN `features/mypage/screens/mypage-screen.tsx`. spec mypage.md §1. 큰 제목 "마이페이지"는 셸이 단다.

private const val GITHUB_URL = "https://github.com/dwhddnjs/aram-augment-lab-app"
/** ko 방침. en은 뒤에 `en/` */
private const val PRIVACY_URL = "https://dwhddnjs.github.io/augment-lab-app/privacy/"
/** RN `mypage-screen.tsx`의 피드백 주소 그대로 */
private const val FEEDBACK_EMAIL = "syd1215no@gmail.com"

private val L = L10n(
    ko = mapOf(
        "general" to "일반", "theme" to "테마", "system" to "시스템", "light" to "라이트", "dark" to "다크",
        "language" to "언어", "dataManage" to "데이터 관리", "info" to "정보", "version" to "앱 버전", "patch" to "패치 버전",
        "github" to "GitHub", "feedback" to "피드백 보내기", "privacy" to "개인정보처리방침",
        "disclaimer" to "이 앱은 Riot Games가 제작·후원·승인하지 않은 비공식 앱입니다. League of Legends 및 Riot Games는 Riot Games, Inc.의 상표 또는 등록 상표입니다.",
    ),
    en = mapOf(
        "general" to "General", "theme" to "Theme", "system" to "System", "light" to "Light", "dark" to "Dark",
        "language" to "Language", "dataManage" to "Manage Data", "info" to "About", "version" to "App Version", "patch" to "Game Patch",
        "github" to "GitHub", "feedback" to "Send feedback", "privacy" to "Privacy Policy",
        "disclaimer" to "This app is unofficial and is not endorsed by, sponsored by, or affiliated with Riot Games. League of Legends and Riot Games are trademarks or registered trademarks of Riot Games, Inc.",
    ),
)

@Composable
fun MyPageScreen() {
    val router = LocalRouter.current
    val settings = LocalAppSettings.current
    val data = LocalGameData.current
    val p = LocalPalette.current
    val t = L.t()
    val context = LocalContext.current
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "1.0.0" }
    val icon = p.text.primary

    Column(
        Modifier.fillMaxSize().background(p.surface.base).verticalScroll(rememberScrollState())
            .padding(start = Spacing.three, end = Spacing.three, top = LocalHeaderInset.current + IosList.ListTopLarge, bottom = LocalTabBarInset.current + Spacing.three),
        verticalArrangement = Arrangement.spacedBy(IosList.SectionGap),
    ) {
        AccountSection()
        IosSection(t("general")) {
            PickerRow(
                Sf("circle.lefthalf.filled"), t("theme"), settings.theme, rowsBelow = 2,
                ThemePreference.entries.map { it to t(it.name) },
            ) { settings.theme = it }
            IosSeparator()
            PickerRow(
                Sf("globe"), t("language"), settings.locale, rowsBelow = 1,
                listOf(AppLocale.ko to "한국어", AppLocale.en to "English"),
            ) { settings.locale = it }
            IosSeparator()
            SettingsRow(t("dataManage"), Sf("externaldrive"), icon) { router.push(StackRoute.Data) }
        }
        IosSection(t("info"), footer = t("disclaimer")) {
            SettingsRow(t("version"), Sf("info.circle"), icon, value = version)
            IosSeparator()
            SettingsRow(t("patch"), Sf("gamecontroller"), icon, value = data.version.patch)
            IosSeparator()
            SettingsRow(t("github"), Sf("chevron.left.forwardslash.chevron.right"), icon) { openInAppBrowser(context, GITHUB_URL) }
            IosSeparator()
            SettingsRow(t("feedback"), Sf("envelope"), icon) { open(context, Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$FEEDBACK_EMAIL"))) }
            IosSeparator()
            SettingsRow(t("privacy"), Sf("hand.raised"), icon) {
                openInAppBrowser(context, if (settings.locale == AppLocale.ko) PRIVACY_URL else "${PRIVACY_URL}en/")
            }
        }
    }
}

/** 메뉴 Picker 행 — 행 어디를 눌러도 iOS 26 메뉴가 행 위에 뜬다(I-41-04). 값은 accent + 위아래 화살표. */
@Composable
private fun <T> PickerRow(icon: IconRef, label: String, selected: T, rowsBelow: Int, options: List<Pair<T, String>>, onSelect: (T) -> Unit) {
    val p = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    val row = rnText(IosList.ROW, IosList.ROW_LINE, FontWeight.Normal)
    Box {
        IosRow(Modifier.pressable(PressedOpacity.ROW, role = Role.DropdownList) { open = true }, icon = { Icon(icon, ROW_ICON, tint = p.ios.label) }) {
            Text(label, Modifier.weight(1f), color = p.ios.label, style = row)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.one), verticalAlignment = Alignment.CenterVertically) {
                Text(options.first { it.first == selected }.second, color = p.accent.default, style = row)
                // SF 기호 칸이 글리프보다 2 넓다 — 오른쪽 끝을 iOS(368)에 맞춘다
                GlyphIcon(Glyph.UpDown, p.accent.default, Modifier.padding(end = UpDownTrail))
            }
        }
        IosMenu(open, { open = false }, options, selected, rowsBelow, onSelect)
    }
}

/** SettingsRow 아이콘과 같은 크기 */
private val ROW_ICON = 21.dp
private val UpDownTrail = 2.dp

/**
 * 앱 안 브라우저(Custom Tabs). androidx.browser 없이 프로토콜 extra(세션 키)만 넣는다 — 지원 브라우저면 탭으로, 아니면 일반 브라우저로 열린다.
 */
private fun openInAppBrowser(context: Context, url: String) =
    open(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)).putExtras(Bundle().apply { putBinder("android.support.customtabs.extra.SESSION", null) }))

/** 열 앱이 없으면(메일 앱 없음 등) 조용히 무시 — RN `Linking.openURL`도 실패만 던진다. */
private fun open(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
    }
}
