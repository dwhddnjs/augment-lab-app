package com.augmentlab.ui.account

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.augmentlab.infra.account.AccountState
import com.augmentlab.infra.account.LocalAccountStore
import com.augmentlab.infra.analytics.analyticsPrivate
import com.augmentlab.infra.settings.SharedPreferencesStore
import com.augmentlab.infra.settings.t
import com.augmentlab.infra.sync.LocalSyncService
import com.augmentlab.ui.common.IosAlert
import com.augmentlab.ui.common.IosSection
import com.augmentlab.ui.common.IosSeparator
import com.augmentlab.ui.common.SettingsRow
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Mci
import com.augmentlab.ui.design.Sf
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

/**
 * 마이페이지 계정 섹션(spec auth.md §6) — 로그아웃 상태: "로그인" 행 → 시트 / 로그인 상태: 이메일·로그아웃·계정 삭제.
 * 구글 로그인에서 돌아온 딥링크(`augmentlab://auth?ticket|error`, Router가 마이페이지 탭으로 보낸다)도 여기서 받는다.
 */
@Composable
fun AccountSection() {
    val account = LocalAccountStore.current
    val sync = LocalSyncService.current
    val state by account.account.collectAsState()
    val callback by account.authCallback.collectAsState()
    val context = LocalContext.current
    val p = LocalPalette.current
    val t = L.t()
    val scope = rememberCoroutineScope()
    val pending = remember { PendingVerifier(SharedPreferencesStore(context.applicationContext)) }
    var loginOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var alert by remember { mutableStateOf<String?>(null) }
    fun toast(key: String) = Toast.makeText(context, t(key), Toast.LENGTH_SHORT).show()

    // 구글에서 돌아옴 → ticket + verifier로 세션
    LaunchedEffect(callback) {
        val cb = callback ?: return@LaunchedEffect
        account.consumeAuthCallback()
        loginOpen = false
        val verifier = pending.take() ?: account.pendingVerifier
        account.pendingVerifier = null
        val ticket = cb.ticket
        if (ticket == null) {
            alert = errorText(t, cb.error ?: "google_failed")
            return@LaunchedEffect
        }
        if (verifier == null) {
            alert = t("expired_flow")
            return@LaunchedEffect
        }
        try {
            account.signInWith("/v1/auth/ticket", mapOf("ticket" to ticket, "verifier" to verifier))
            toast("signedIn")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            alert = errorText(t, e) ?: t("unknown")
        }
    }

    // 401로 풀렸으면 한 번 알린다
    val expired = (state as? AccountState.SignedOut)?.expired == true
    LaunchedEffect(expired) {
        if (!expired) return@LaunchedEffect
        alert = t("expired")
        account.dismissExpired()
    }

    val icon = p.text.primary
    IosSection(t("account")) {
        when (val s = state) {
            is AccountState.SignedIn -> {
                SettingsRow(s.user.email, Sf("envelope"), icon, Modifier.analyticsPrivate())
                IosSeparator()
                SettingsRow(t("signOut"), Mci("logout"), icon) {
                    if (busy) return@SettingsRow
                    busy = true
                    scope.launch {
                        sync.flush()
                        account.signOut()
                        busy = false
                        toast("signedOut")
                    }
                }
                IosSeparator()
                SettingsRow(t("deleteAccount"), Sf("trash"), p.status.danger, labelColor = p.status.danger) { if (!busy) confirmDelete = true }
            }
            is AccountState.SignedOut ->
                SettingsRow(t("signIn"), Mci("account-circle"), icon, description = t("signInNote")) { loginOpen = true }
        }
    }

    if (loginOpen) LoginSheet(account, pending, onSignedIn = {
        loginOpen = false
        toast("signedIn")
    }, onDismiss = { loginOpen = false })

    if (confirmDelete) IosAlert(
        t("deleteTitle"), t("delete"),
        onConfirm = {
            confirmDelete = false
            busy = true
            scope.launch {
                try {
                    account.deleteAccount()
                    toast("deleted")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    alert = errorText(t, e) ?: t("unknown")
                } finally {
                    busy = false
                }
            }
        },
        message = t("deleteMessage"), cancel = t("cancel"), onCancel = { confirmDelete = false }, destructive = true,
    )

    alert?.let { IosAlert(it, t("ok"), onConfirm = { alert = null }) }
}
