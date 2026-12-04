package com.augmentlab.core.design

/**
 * iOS SF Symbol 이름 → Android 글리프(android-mapping.md §3). iOS 코드를 옮길 때 SF 이름을 그대로 쓸 수 있게 한다.
 * 탭바 3개만 MaterialIcons, 나머지는 MCI. 표에 없는 이름은 MCI 이름으로 본다.
 */
object SfSymbols {
    /** MCI 글리프가 iOS 기호보다 크거나 작을 때 배율(같은 아이콘 칸에서 잰 외곽, 2026-12-05) */
    val scale = mapOf("gamecontroller" to 1.15f, "hand.raised" to 0.865f)
    val mci = mapOf(
        "xmark" to "close", "checkmark" to "check", "chevron.right" to "chevron-right", "chevron.left" to "arrow-left",
        "list.bullet" to "format-list-bulleted", "square.grid.2x2.fill" to "view-grid", "slider.horizontal.3" to "tune-variant",
        "plus" to "plus", "circle.lefthalf.filled" to "circle-half-full", "globe" to "web", "externaldrive" to "harddisk",
        "info.circle" to "information-outline", "gamecontroller" to "gamepad-variant-outline",
        "chevron.left.forwardslash.chevron.right" to "xml", "envelope" to "email-outline", "hand.raised" to "hand-back-left-outline",
        "square.and.arrow.up" to "tray-arrow-up", "square.and.arrow.down" to "tray-arrow-down", "trash" to "trash-can-outline",
    )
    val mi = mapOf("house" to "home", "chart.bar" to "bar-chart", "person.crop.circle" to "account-circle")
}
