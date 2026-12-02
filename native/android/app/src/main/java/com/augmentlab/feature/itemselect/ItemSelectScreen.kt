package com.augmentlab.feature.itemselect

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.augmentlab.app.shell.ItemSelectParams
import com.augmentlab.app.shell.LocalBuildStore
import com.augmentlab.app.shell.LocalGameData
import com.augmentlab.app.shell.LocalRouter
import com.augmentlab.core.data.Item
import com.augmentlab.core.data.resolveIds
import com.augmentlab.core.items.ItemFilter
import com.augmentlab.core.settings.L10n
import com.augmentlab.infra.images.ImagePrefetch
import com.augmentlab.infra.settings.t
import com.augmentlab.ui.design.LocalPalette
import com.augmentlab.ui.design.Sf
import com.augmentlab.ui.design.Spacing
import com.augmentlab.ui.design.TypeStyle
import com.augmentlab.ui.design.rnText
import com.augmentlab.ui.items.ItemFilterBar
import com.augmentlab.ui.items.ItemFilterBarWidth
import com.augmentlab.ui.surface.GlassButton
import kotlinx.coroutines.launch

internal val L = L10n(
    ko = mapOf(
        "title" to "아이템 선택", "stats" to "스탯", "augments" to "증강", "save" to "저장",
        "saveError" to "빌드 저장에 실패했어요", "ok" to "확인",
        "exitConfirm" to "저장하지 않고 나갈까요?", "exitOk" to "나가기", "exitCancel" to "계속",
    ),
    en = mapOf(
        "title" to "Item Select", "stats" to "Stats", "augments" to "Augments", "save" to "Save",
        "saveError" to "Failed to save the build", "ok" to "OK",
        "exitConfirm" to "Leave without saving?", "exitOk" to "Leave", "exitCancel" to "Continue",
    ),
)

/**
 * 아이템 선택 (RN `item-select-screen.tsx` + `use-item-select.ts`). spec item-select.md. 가로, 왼쪽 7 : 오른쪽 3.
 * 왼쪽: 세로 필터 탭 + 8열 그리드 + 떠 있는 6칸 트레이. 오른쪽: 챔피언·합산 스탯·헤드라이너·증강.
 * 파라미터 방어 파싱(깨진 picked → 빈 목록, headliner → null)은 라우트가 이미 했다.
 *
 * 가로 크기가 들어온 뒤에 그리고, **한 번 그리면 내리지 않는다** — 본문이 빠지면 담아 둔 아이템이 날아간다.
 */
@Composable
fun ItemSelectScreen(params: ItemSelectParams) {
    BoxWithConstraints(Modifier.fillMaxSize().background(LocalPalette.current.surface.base)) {
        var ready by remember { mutableStateOf(false) }
        val landscape = maxWidth > maxHeight
        LaunchedEffect(landscape) { if (landscape) ready = true }
        if (ready) ItemSelectContent(params)
    }
}

@Composable
private fun ItemSelectContent(params: ItemSelectParams) {
    val router = LocalRouter.current
    val store = LocalBuildStore.current
    val data = LocalGameData.current
    val context = LocalContext.current
    val palette = LocalPalette.current
    val t = L.t()

    val pool = data.itemPool // 칼바람 상점 111개
    val poolById = remember(pool) { pool.associateBy { it.id } }
    val champion = data.championsById[params.championId]

    var filter by remember { mutableStateOf<ItemFilter?>(null) }
    var selectedIds by remember { mutableStateOf(emptyList<String>()) }
    var saving by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }

    // 진입 시 아이템 아이콘을 디스크 캐시에 받아 둔다(첫 설치에 빈 박스가 깜빡이던 경우).
    LaunchedEffect(pool) { pool.forEach { launch { ImagePrefetch.prefetch(context, listOf(data.cdn.itemImageUrl(it.imageKey))) } } }

    val shown = filter?.let { f -> pool.filter(f::matches) } ?: pool
    val selectedItems = resolveIds(selectedIds, poolById)

    fun toggle(item: Item) {
        selectedIds = when {
            item.id in selectedIds -> selectedIds - item.id
            selectedIds.size >= Item.MAX_PER_BUILD -> selectedIds
            else -> selectedIds + item.id
        }
    }

    // 아이템 0개도 저장한다. 저장은 동기라 RN `useAlive` 확인이 필요 없다(기다리는 사이 나갈 틈이 없다).
    fun save() {
        if (saving) return
        saving = true
        val build = runCatching {
            store.save(
                championId = params.championId,
                augmentIds = params.picked.map { it.id },
                itemIds = selectedIds,
                transmutedIds = params.picked.filter { it.transmuted }.map { it.id },
                headliner = params.headliner,
            )
        }.getOrElse {
            saveFailed = true
            saving = false
            return
        }
        router.closeDraft.openBuild(build.id)
    }

    // 저장 외의 유일한 출구 — 빌드는 저장하지 않는다.
    fun exit() = router.closeDraft.confirmExit(t("exitConfirm"), cancel = t("exitCancel"), ok = t("exitOk"))

    // 시스템 뒤로가기 = 나가기 확인(android-mapping §6). 칼바람 위에 쌓였을 때는 나중에 그려진 이쪽이 받는다.
    BackHandler { exit() }

    // 오른쪽이 빠지면 헤더 오른쪽 끝 저장 버튼이 제스처 영역에 걸린다. 위·아래는 가로라 쓰지 않는다.
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
        Row(
            Modifier.fillMaxWidth().padding(start = Spacing.two, end = Spacing.three, top = Spacing.double, bottom = Spacing.two),
            horizontalArrangement = Arrangement.spacedBy(Spacing.three),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassButton(onClick = ::exit, icon = Sf("xmark"), contentDescription = t("exitOk"))
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.two), verticalAlignment = Alignment.Bottom) {
                Text(t("title"), style = rnText(TypeStyle.Heading), color = palette.text.primary)
                Text("${selectedIds.size} / ${Item.MAX_PER_BUILD}", style = rnText(TypeStyle.Label), color = palette.text.secondary)
            }
            Spacer(Modifier.weight(1f))
            GlassButton(onClick = ::save, icon = Sf("checkmark"), tint = true, contentDescription = t("save"))
        }

        Row(Modifier.weight(1f)) {
            Box(Modifier.weight(7f)) {
                Row(Modifier.fillMaxSize()) {
                    ItemFilterBar(filter, { filter = it })
                    ItemGrid(shown, selectedIds, ::toggle, Modifier.weight(1f))
                }
                // 필터 탭을 뺀 그리드 영역 가운데
                Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = ItemFilterBarWidth, bottom = Spacing.two),
                    contentAlignment = Alignment.Center,
                ) {
                    ItemSlotTray(selectedItems) { item -> selectedIds = selectedIds - item.id }
                }
            }
            ItemDetailPanel(champion, selectedItems, params.picked, params.headliner, Modifier.weight(3f))
        }
    }

    if (saveFailed) {
        AlertDialog(
            onDismissRequest = { saveFailed = false },
            title = { Text(t("saveError")) },
            confirmButton = { TextButton(onClick = { saveFailed = false }) { Text(t("ok"), color = palette.text.primary) } },
            containerColor = palette.surface.raised,
        )
    }
}
