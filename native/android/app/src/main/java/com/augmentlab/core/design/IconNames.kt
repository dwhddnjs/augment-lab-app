package com.augmentlab.core.design

/**
 * iOS SF Symbol 이름 → Android 글리프(android-mapping.md §3). iOS 코드를 옮길 때 SF 이름을 그대로 쓸 수 있게 한다.
 * 탭바 3개만 MaterialIcons, 나머지는 MCI. 표에 없는 이름은 MCI 이름으로 본다.
 */
object SfSymbols {
    val mci = mapOf(
        "xmark" to "close", "checkmark" to "check", "chevron.right" to "chevron-right", "chevron.left" to "arrow-left",
        "list.bullet" to "format-list-bulleted", "square.grid.2x2.fill" to "view-grid", "slider.horizontal.3" to "tune-variant",
        "plus" to "plus", "circle.lefthalf.filled" to "circle-half-full", "globe" to "web", "externaldrive" to "harddisk",
        "info.circle" to "information-outline", "gamecontroller" to "gamepad-variant-outline",
        "chevron.left.forwardslash.chevron.right" to "code-tags", "envelope" to "email-outline", "hand.raised" to "shield-lock-outline",
        "square.and.arrow.up" to "tray-arrow-up", "square.and.arrow.down" to "tray-arrow-down", "trash" to "trash-can-outline",
    )
    val mi = mapOf("house" to "home", "chart.bar" to "bar-chart", "person.crop.circle" to "account-circle")
}
