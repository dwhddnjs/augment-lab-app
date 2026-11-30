package com.augmentlab.feature.datamanage

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.augmentlab.app.shell.LocalRouter
import com.augmentlab.core.backup.Backup
import com.augmentlab.core.backup.BackupFile
import com.augmentlab.core.backup.BackupStorage
import com.augmentlab.core.settings.L10n
import com.augmentlab.core.storage.BuildStore
import com.augmentlab.core.storage.Builds
import com.augmentlab.core.storage.FileKeyValueStore
import com.augmentlab.infra.settings.SharedPreferencesStore
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.common.SettingsRow
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Radius
import com.augmentlab.ui.design.Sf
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.hairline
import com.augmentlab.ui.design.rnText

// RN `features/mypage/screens/data-manage-screen.tsx` + `lib/backup.ts`. spec mypage.md §2, storage.md §3.
// 제목 "데이터 관리"·뒤로는 셸이 단다.

private val L = L10n(
    ko = mapOf(
        "backupSection" to "백업 · 복원",
        "backupFooter" to "백업 파일(.alab)에는 저장된 빌드와 테마·언어 설정이 담깁니다. 앱을 지우기 전에 백업해 두면 재설치 후 그대로 되돌릴 수 있어요.",
        "backup" to "백업", "backupDesc" to "지금 데이터를 .alab 파일로 내보냅니다",
        "restore" to "복원", "restoreDesc" to "백업 파일을 불러와 현재 데이터를 덮어씁니다",
        "resetSection" to "초기화", "resetFooter" to "되돌릴 수 없습니다. 지우기 전에 백업을 먼저 권합니다.",
        "reset" to "초기화", "resetDesc" to "저장된 빌드와 설정을 모두 지웁니다",
        "restoreConfirmTitle" to "데이터를 복원할까요?",
        "restoreConfirmBody" to "백업 파일의 빌드 {n}개로 교체됩니다. 지금 기기에 있는 데이터는 사라집니다.",
        "restoreOk" to "복원", "restoreDone" to "복원했습니다",
        "restoreFail" to "복원하지 못했습니다", "restoreFailBody" to "증강연구소 백업 파일(.alab)이 맞는지 확인해 주세요.",
        "backupFail" to "백업하지 못했습니다", "backupFailBody" to "잠시 후 다시 시도해 주세요.",
        "resetConfirmTitle" to "모든 데이터를 삭제할까요?",
        "resetConfirmBody" to "저장된 빌드와 테마·언어 설정이 모두 지워집니다. 되돌릴 수 없어요.",
        "resetOk" to "삭제", "resetDone" to "삭제했습니다",
        "cancel" to "취소", "ok" to "확인",
    ),
    en = mapOf(
        "backupSection" to "Backup & Restore",
        "backupFooter" to "A backup file (.alab) holds your saved builds and theme/language settings. Back up before deleting the app to restore everything after reinstalling.",
        "backup" to "Back Up", "backupDesc" to "Export your current data as an .alab file",
        "restore" to "Restore", "restoreDesc" to "Load a backup file and overwrite current data",
        "resetSection" to "Erase", "resetFooter" to "This can't be undone. Back up first.",
        "reset" to "Erase", "resetDesc" to "Deletes all saved builds and settings",
        "restoreConfirmTitle" to "Restore data?",
        "restoreConfirmBody" to "{n} build(s) from the backup will replace what's on this device.",
        "restoreOk" to "Restore", "restoreDone" to "Restored",
        "restoreFail" to "Couldn't restore", "restoreFailBody" to "Make sure the file is an Augment Lab backup (.alab).",
        "backupFail" to "Couldn't back up", "backupFailBody" to "Please try again in a moment.",
        "resetConfirmTitle" to "Erase all data?",
        "resetConfirmBody" to "Saved builds and theme/language settings will be deleted. This can't be undone.",
        "resetOk" to "Erase", "resetDone" to "Erased",
        "cancel" to "Cancel", "ok" to "OK",
    ),
)

/** 섹션 머리·꼬리 footnote 13 (마이페이지와 같다) */
private const val NOTE_TEXT = 13f
private const val NOTE_LINE = 18f
/** 구분선 시작 = 행 좌우 16 + SettingsRow 아이콘 칸 26 + 간격 12 */
private val DividerInset = Spacing.three + 26.dp + Spacing.double

/** 띄울 알림 하나. 확인류는 [onConfirm]이 있다. */
private data class Dialog(
    val title: String,
    val body: String? = null,
    val confirm: String? = null,
    val destructive: Boolean = false,
    val onConfirm: (() -> Unit)? = null,
)

@Composable
fun DataManageScreen() {
    val router = LocalRouter.current
    val context = LocalContext.current
    val p = LocalPalette.current
    val t = L.t()
    // 앱 루트(MainActivity)와 같은 저장소 위치. ponytail: 루트가 위치를 바꾸면 여기도 — Router가 BackupStorage를 들면 지운다(승격 후보).
    val storage = remember {
        BackupStorage(FileKeyValueStore(context.filesDir), SharedPreferencesStore(context.applicationContext), router.builds, router.settings)
    }
    // 선택기·저장 창·복원 확인이 떠 있는 동안, 그리고 적용이 끝날 때까지 다른 행을 막는다(RN은 확인창이 뜨면 풀렸다 — 고침).
    var busy by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<Dialog?>(null) }

    val save = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(storage.exportText().toByteArray()) }
            }.onFailure { dialog = Dialog(t("backupFail"), t("backupFailBody")) }
        }
        busy = false
    }

    fun restoreConfirmed(file: BackupFile) {
        dialog = runCatching { storage.apply(file) }.fold(
            onSuccess = { Dialog(t("restoreDone")) },
            onFailure = { Dialog(t("restoreFail"), t("restoreFailBody")) },
        )
        busy = false
    }

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) { busy = false; return@rememberLauncherForActivityResult } // 취소 — 아무것도 바꾸지 않는다
        val file = runCatching { Backup.parse(context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }) }.getOrNull()
        if (file == null) { // 우리 파일이 아니거나 손상 — 저장소는 그대로. 문구는 코드와 상관없이 하나(RN과 같다)
            dialog = Dialog(t("restoreFail"), t("restoreFailBody"))
            busy = false
            return@rememberLauncherForActivityResult
        }
        val count = Builds.parse(file.data[BuildStore.KEY]).size
        dialog = Dialog(t("restoreConfirmTitle"), t("restoreConfirmBody").replace("{n}", "$count"), t("restoreOk"), destructive = true) {
            restoreConfirmed(file)
        }
    }

    Column(
        Modifier.fillMaxSize().background(p.surface.base).verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.three, vertical = Spacing.two),
    ) {
        Group(t("backupSection"), t("backupFooter")) {
            SettingsRow(t("backup"), Sf("square.and.arrow.up"), p.accent.default, description = t("backupDesc")) {
                if (busy) return@SettingsRow
                busy = true
                // 시스템 "저장" 창(android-mapping §8). .alab 이름이 바뀌지 않게 octet-stream으로 넘긴다.
                save.launch(
                    Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE, Backup.fileName(System.currentTimeMillis())),
                )
            }
            Divider()
            SettingsRow(t("restore"), Sf("square.and.arrow.down"), p.accent.default, description = t("restoreDesc")) {
                if (busy) return@SettingsRow
                busy = true
                pick.launch(arrayOf("*/*")) // 형식 필터 없음 — .alab은 등록된 형식이 없다
            }
        }
        Group(t("resetSection"), t("resetFooter")) {
            SettingsRow(t("reset"), Sf("trash"), p.status.danger, description = t("resetDesc"), labelColor = p.status.danger) {
                if (busy) return@SettingsRow
                dialog = Dialog(t("resetConfirmTitle"), t("resetConfirmBody"), t("resetOk"), destructive = true) {
                    // 실패는 RN처럼 조용히
                    runCatching { storage.reset() }.onSuccess { dialog = Dialog(t("resetDone")) }
                }
            }
        }
    }

    dialog?.let { d ->
        val dismiss = {
            dialog = null
            if (d.onConfirm != null) busy = false // 복원 확인을 취소 — 가드를 푼다
        }
        AlertDialog(
            onDismissRequest = dismiss,
            title = { Text(d.title) },
            text = d.body?.let { { Text(it) } },
            containerColor = p.surface.raised,
            titleContentColor = p.text.primary,
            textContentColor = p.text.secondary,
            confirmButton = {
                TextButton({
                    dialog = null
                    d.onConfirm?.invoke()
                }) { Text(d.confirm ?: t("ok"), color = if (d.destructive) p.status.danger else p.accent.default) }
            },
            dismissButton = d.onConfirm?.let { { TextButton(dismiss) { Text(t("cancel"), color = p.accent.default) } } },
        )
    }
}

/** insetGrouped 섹션. ponytail: 마이페이지(feature/mypage)와 같은 private 복사본 — 화면끼리 참조 금지. `ui/common` 승격 후보. */
@Composable
private fun Group(title: String, footer: String, rows: @Composable () -> Unit) {
    val p = LocalPalette.current
    val note = rnText(NOTE_TEXT, NOTE_LINE, FontWeight.Normal)
    Text(title, Modifier.padding(start = Spacing.three, top = Spacing.three, bottom = Spacing.one + Spacing.half), color = p.text.secondary, style = note)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.lg)).background(p.surface.raised)) { rows() }
    Text(footer, Modifier.padding(start = Spacing.three, end = Spacing.three, top = Spacing.one + Spacing.half), color = p.text.secondary, style = note)
}

/** 행 사이 구분선 — 글자 아래부터(행 좌우 16 + 아이콘 칸 26 + 간격 12) */
@Composable
private fun Divider() {
    Box(Modifier.padding(start = DividerInset).fillMaxWidth().height(hairline()).background(LocalPalette.current.border.default))
}
