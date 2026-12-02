package com.augmentlab.feature.custom.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import com.augmentlab.app.shell.LocalBuildStore
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.app.shell.LocalRouter
import com.augmentlab.core.custom.CustomDraft
import com.augmentlab.core.custom.CustomDraft.PickTarget
import com.augmentlab.core.settings.L10n
import com.augmentlab.feature.custom.pick.AugmentPickGrid
import com.augmentlab.feature.custom.pick.ItemPickGrid
import com.augmentlab.feature.custom.pick.PickDrag
import com.augmentlab.feature.custom.pick.PickGhost
import com.augmentlab.feature.custom.pick.rememberPickDrag
import com.augmentlab.feature.custom.selected.ChampionChangeOverlay
import com.augmentlab.feature.custom.selected.ChampionStatOverlay
import com.augmentlab.feature.custom.selected.SelectedPanel
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Sf
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.surface.GlassButton

private val L = L10n(
    ko = mapOf(
        "exitConfirm" to "커스텀을 종료할까요?", "exitMessage" to "담은 증강과 아이템은 저장되지 않습니다.",
        "exitOk" to "종료", "exitCancel" to "계속", "save" to "저장", "settings" to "설정",
        "saveError" to "빌드 저장에 실패했어요", "saveEmpty" to "저장할 내용이 없어요", "ok" to "확인",
    ),
    en = mapOf(
        "exitConfirm" to "Exit Custom?", "exitMessage" to "Your picks won't be saved.",
        "exitOk" to "Exit", "exitCancel" to "Continue", "save" to "Save", "settings" to "Settings",
        "saveError" to "Failed to save the build", "saveEmpty" to "Nothing to save yet", "ok" to "OK",
    ),
)

/** 본문 좌우(그리드·패널 안쪽 여백)와 같은 헤더 좌우 여백 */
private val HEADER_PAD = Spacing.two

/**
 * 커스텀 모드 (RN `custom-screen.tsx`). spec/custom.md §1·§2. 전체 증강·아이템 풀에서 직접 골라 담는 가로 화면, 좌 6.5 : 우 4.5.
 * 왼쪽 카드를 길게 눌러 오른쪽으로 끌면 담긴다(빠른 모드면 탭). 헤더 토글이 왼쪽 판과 담기는 칸을 함께 바꾼다.
 *
 * 가로 크기가 들어온 뒤에 그리고, **한 번 그리면 내리지 않는다** — 상태가 전부 본문에 있어 빠지면 담은 것이 날아간다(아이템 선택과 같다).
 * `championId`는 초기값일 뿐이다 — 모르는 ID면 챔피언 없음(저장만 막힌다).
 */
@Composable
fun CustomScreen(championId: String) {
    BoxWithConstraints(Modifier.fillMaxSize().background(LocalPalette.current.surface.base)) {
        var ready by remember { mutableStateOf(false) }
        val landscape = maxWidth > maxHeight
        LaunchedEffect(landscape) { if (landscape) ready = true }
        if (ready) CustomContent(championId)
    }
}

private enum class SaveAlert(val key: String) { Empty("saveEmpty"), Failed("saveError") }

@Composable
private fun CustomContent(initialChampionId: String) {
    val router = LocalRouter.current
    val store = LocalBuildStore.current
    val data = LocalGameData.current
    val palette = LocalPalette.current
    val density = LocalDensity.current
    val t = L.t()

    val draftState = remember { mutableStateOf(CustomDraft(initialChampionId)) }
    val draft = draftState.value
    val drag = rememberPickDrag(draftState)
    val champion = draft.champion(data)

    var drawerOpen by remember { mutableStateOf(false) }
    var changingChampion by remember { mutableStateOf(false) }
    var showingStats by remember { mutableStateOf(false) }
    var alert by remember { mutableStateOf<SaveAlert?>(null) }
    var saving by remember { mutableStateOf(false) }
    // 본문 실측 폭(px) → 좌우 폭과 드롭 경계를 같은 숫자에서 낸다(weight로 두면 어긋난다)
    var bodyWidth by remember { mutableIntStateOf(0) }
    val leftPx = PickDrag.leftWidth(bodyWidth.toFloat())

    // 리스트가 화면 끝까지 흐르고, 마지막 줄만 내비게이션 바만큼 띄운다
    val bottomInset = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding()

    fun exit() = router.closeDraft.confirmExit(t("exitConfirm"), t("exitMessage"), cancel = t("exitCancel"), ok = t("exitOk"))

    // 저장은 동기라 기다리는 사이 나갈 틈이 없다. 두 번 눌림만 막는다.
    fun save() {
        if (saving) return
        val payload = draftState.value.savePayload(data) ?: run { alert = SaveAlert.Empty; return }
        saving = true
        val build = runCatching {
            store.save(payload.championId, payload.augmentIds, payload.itemIds, custom = true)
        }.getOrElse {
            alert = SaveAlert.Failed
            saving = false
            return
        }
        router.closeDraft.openBuild(build.id)
    }

    // 시스템 뒤로가기: 나가기 확인. 서랍(SettingsDrawer 안)·오버레이 것이 뒤에 선언돼 먼저 받는다.
    BackHandler { exit() }

    SettingsDrawer(
        open = drawerOpen,
        onOpenChange = { drawerOpen = it },
        panel = { CustomSettingsPanel(draft) { draftState.value = it } },
    ) {
        Box(Modifier.fillMaxSize().background(palette.surface.base)) {
            // 위·아래 안전 영역은 쓰지 않는다 — 가로라 위는 0이고, 아래는 리스트 안에서 띄운다
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
                Box(Modifier.fillMaxWidth().padding(horizontal = HEADER_PAD).padding(top = Spacing.two, bottom = Spacing.one)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.two), verticalAlignment = Alignment.CenterVertically) {
                        GlassButton(onClick = ::exit, icon = Sf("xmark"), contentDescription = t("exitOk"))
                        Spacer(Modifier.weight(1f))
                        GlassButton(onClick = ::save, icon = Sf("checkmark"), tint = true, contentDescription = t("save"))
                        GlassButton(onClick = { drawerOpen = true }, icon = Sf("slider.horizontal.3"), contentDescription = t("settings"))
                    }
                    HeaderCenter(
                        draft.query, draft.target,
                        onQuery = { draftState.value = draftState.value.copy(query = it) },
                        onToggle = { draftState.value = draftState.value.toggleTarget() },
                        modifier = Modifier.matchParentSize(),
                    )
                }

                Row(
                    Modifier.fillMaxWidth().weight(1f).onGloballyPositioned {
                        bodyWidth = it.size.width
                        drag.boundary = it.positionInRoot().x + PickDrag.leftWidth(it.size.width.toFloat())
                    },
                ) {
                    if (bodyWidth > 0) {
                        val left = Modifier.width(with(density) { leftPx.toDp() }).fillMaxHeight()
                        if (draft.target == PickTarget.Augment) AugmentPickGrid(draftState, drag, bottomInset, left)
                        else ItemPickGrid(draftState, drag, bottomInset, left)
                        SelectedPanel(
                            champion = champion,
                            picked = draft.picked,
                            items = draft.items,
                            target = draft.target,
                            dropping = drag.dropping,
                            bottomInset = bottomInset,
                            onSwitchTarget = { draftState.value = draftState.value.toggleTarget() },
                            onRemove = { draftState.value = draftState.value.remove(it) },
                            onRemoveItem = { draftState.value = draftState.value.removeItem(it) },
                            onShowStats = { showingStats = true },
                            onChangeChampion = { changingChampion = true },
                            onClear = { draftState.value = draftState.value.clear() }, // 확인창 없음(spec)
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }

            // 그리드 안에 두면 왼쪽 패널 경계에서 잘린다 — 화면 맨 위에 둔다
            PickGhost(drag)

            // 라우트가 아니라 화면 안에 띄운다 → 담은 것이 사라지지 않는다
            if (changingChampion) {
                BackHandler { changingChampion = false }
                ChampionChangeOverlay(
                    draft.championId,
                    onSelect = {
                        draftState.value = draftState.value.copy(championId = it)
                        changingChampion = false
                    },
                    onClose = { changingChampion = false },
                )
            }
            if (showingStats && champion != null) {
                BackHandler { showingStats = false }
                ChampionStatOverlay(champion, draft.items, onClose = { showingStats = false })
            }
        }
    }

    alert?.let { a ->
        AlertDialog(
            onDismissRequest = { alert = null },
            title = { Text(t(a.key)) },
            confirmButton = { TextButton(onClick = { alert = null }) { Text(t("ok"), color = palette.text.primary) } },
            containerColor = palette.surface.raised,
        )
    }
}
