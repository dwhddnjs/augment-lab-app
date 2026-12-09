package com.augmentlab.ui.account

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.augmentlab.BuildConfig
import com.augmentlab.infra.account.AccountStore
import com.augmentlab.infra.account.ApiError
import com.augmentlab.infra.account.Session
import com.augmentlab.infra.analytics.analyticsPrivate
import com.augmentlab.infra.settings.LocalAppSettings
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.design.Glyph
import com.augmentlab.ui.design.GlyphIcon
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.ios
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.surface.PressedOpacity
import com.augmentlab.ui.surface.pressable
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

private val SheetRadius = 38.dp
private val ControlHeight = 50.dp
private val CloseSize = 36.dp
private const val RESEND_SECONDS = 60
private const val CODE_LENGTH = 6
/** 누를 수 없는 버튼(웹 `:disabled` opacity 0.5와 같다) */
private const val DISABLED_ALPHA = 0.5f

internal val sessionJson = Json { ignoreUnknownKeys = true }

/** 서버 Session JSON → 로그인 */
internal suspend fun AccountStore.signInWith(path: String, body: Map<String, String>) {
    val el = api.request("POST", path, buildJsonObject { body.forEach { (k, v) -> put(k, JsonPrimitive(v)) } })
    signIn(sessionJson.decodeFromJsonElement(Session.serializer(), el ?: throw ApiError(0, "unknown")))
}

/**
 * 로그인 시트(spec auth.md §2·§3) — Google 버튼 · 또는 · 이메일 → 6자리 코드(SMS/메일 자동 채우기 힌트, 다 차면 바로 확인),
 * 60초 다시 보내기(429면 Retry-After초). 아래로 밀기·바깥 탭·뒤로가기로 닫힌다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LoginSheet(account: AccountStore, pending: PendingVerifier, onSignedIn: () -> Unit, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    val t = L.t()
    val locale = LocalAppSettings.current.locale
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var codeStep by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var wait by remember { mutableIntStateOf(0) }
    LaunchedEffect(wait) {
        if (wait > 0) {
            delay(1_000)
            wait--
        }
    }

    fun run(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = errorText(t, e)
                if (e is ApiError && e.status == 429) e.retryAfter?.let { wait = it }
            } finally {
                busy = false
            }
        }
    }

    fun send() = run {
        account.api.request("POST", "/v1/auth/email/start", buildJsonObject {
            put("email", JsonPrimitive(email.trim()))
            put("locale", JsonPrimitive(locale.name))
        })
        codeStep = true
        code = ""
        wait = RESEND_SECONDS
    }

    fun verify(value: String) = run {
        account.signInWith("/v1/auth/email/verify", mapOf("email" to email.trim(), "code" to value, "platform" to "android"))
        onSignedIn()
    }

    fun google() = run {
        if (BuildConfig.API_URL.isEmpty()) throw ApiError(0, "not_configured")
        val verifier = newVerifier()
        pending.save(verifier)
        account.pendingVerifier = verifier
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(googleStartUrl(BuildConfig.API_URL, challengeOf(verifier)))))
        } catch (_: ActivityNotFoundException) {
            throw ApiError(0, "google_failed")
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = SheetRadius, topEnd = SheetRadius),
        containerColor = p.surface.base,
        scrimColor = p.ios.sheetScrim,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        Column(
            Modifier.fillMaxWidth().analyticsPrivate().navigationBarsPadding().imePadding().padding(Spacing.four),
            verticalArrangement = Arrangement.spacedBy(Spacing.three),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("signIn"), Modifier.weight(1f), color = p.text.primary, style = rnText(TypeStyle.Heading))
                Box(
                    Modifier.size(CloseSize).background(p.surface.raised, CircleShape)
                        .pressable(PressedOpacity.ROW, onClickLabel = t("close"), onClick = onDismiss)
                        .semantics { contentDescription = t("close") },
                    contentAlignment = Alignment.Center,
                ) { GlyphIcon(Glyph.sf.getValue("xmark"), p.text.secondary) }
            }
            Text(t("lead"), color = p.text.secondary, style = rnText(TypeStyle.Body))
            SheetButton(t("google"), primary = false, enabled = !busy) { google() }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.two)) {
                Box(Modifier.weight(1f).height(1.dp).background(p.border.subtle))
                Text(t("or"), color = p.text.tertiary, style = rnText(TypeStyle.Caption))
                Box(Modifier.weight(1f).height(1.dp).background(p.border.subtle))
            }
            if (!codeStep) {
                Field(
                    label = t("email"), value = email, placeholder = t("emailPlaceholder"),
                    keyboard = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Send),
                    onDone = { if (email.isNotBlank()) send() },
                    content = ContentType.EmailAddress,
                ) { email = it }
                SheetButton(t("sendCode"), primary = true, enabled = !busy && email.contains('@')) { send() }
            } else {
                Text(t("codeSent").replace("{email}", email.trim()), color = p.text.secondary, style = rnText(TypeStyle.Body))
                Field(
                    label = t("code"), value = code, placeholder = "",
                    keyboard = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                    onDone = { if (code.length == CODE_LENGTH) verify(code) },
                    content = ContentType.SmsOtpCode,
                    centered = true,
                ) { v ->
                    code = v.filter(Char::isDigit).take(CODE_LENGTH)
                    if (code.length == CODE_LENGTH && !busy) verify(code)
                }
                SheetButton(t("verify"), primary = true, enabled = !busy && code.length == CODE_LENGTH) { verify(code) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    LinkText(t("changeEmail"), enabled = !busy) {
                        codeStep = false
                        error = null
                    }
                    LinkText(if (wait > 0) t("resendIn").replace("{n}", "$wait") else t("resend"), enabled = !busy && wait == 0) { send() }
                }
            }
            error?.let {
                Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = p.status.danger, style = rnText(TypeStyle.Label))
            }
        }
    }
}

@Composable
private fun SheetButton(label: String, primary: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = CircleShape
    Box(
        Modifier.fillMaxWidth().height(ControlHeight)
            .then(if (primary) Modifier.background(p.accent.default, shape) else Modifier.background(p.surface.raised, shape).border(1.dp, p.border.default, shape))
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .pressable(PressedOpacity.ROW, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (primary) p.accent.onAccent else p.text.primary, style = rnText(TypeStyle.Body).copy(fontWeight = FontWeight.SemiBold))
    }
}

@Composable
private fun LinkText(label: String, enabled: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    Text(
        label, Modifier.padding(vertical = Spacing.one).pressable(PressedOpacity.ROW, enabled = enabled, onClick = onClick),
        color = if (enabled) p.accent.default else p.text.disabled, style = rnText(TypeStyle.Label),
    )
}

@Composable
private fun Field(
    label: String,
    value: String,
    placeholder: String,
    keyboard: KeyboardOptions,
    onDone: () -> Unit,
    content: ContentType,
    centered: Boolean = false,
    onChange: (String) -> Unit,
) {
    val p = LocalPalette.current
    val style = rnText(TypeStyle.Body).copy(color = p.text.primary, textAlign = if (centered) TextAlign.Center else TextAlign.Start)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.two)) {
        Text(label, color = p.text.secondary, style = rnText(TypeStyle.Label))
        BasicTextField(
            value, onChange,
            Modifier.fillMaxWidth().height(ControlHeight)
                .background(p.surface.raised, RoundedCornerShape(Radius.md))
                .border(1.dp, p.border.default, RoundedCornerShape(Radius.md))
                .semantics { contentType = content; contentDescription = label },
            textStyle = style,
            singleLine = true,
            cursorBrush = SolidColor(p.accent.default),
            keyboardOptions = keyboard,
            keyboardActions = KeyboardActions(onAny = { onDone() }),
            decorationBox = { field ->
                Box(Modifier.fillMaxWidth().padding(horizontal = Spacing.three), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) Text(placeholder, color = p.text.tertiary, style = style)
                    field()
                }
            },
        )
    }
}
