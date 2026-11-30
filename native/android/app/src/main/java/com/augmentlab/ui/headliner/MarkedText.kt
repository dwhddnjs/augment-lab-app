package com.augmentlab.ui.headliner

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.augmentlab.core.text.parseMarked

/**
 * "[s]스킬[/s] [e]강화[/e]!" → 표시한 구간만 `colors(표시)` 색을 입힌 글 (RN `aram/components/marked-text.tsx`).
 * 표시 밖(과 색이 없는 표시)은 감싼 `Text`의 색을 따른다. AnnotatedString이라 앞뒤 글과 한 `Text`로 이어 붙일 수 있다.
 * - 펜타킬 스킬 카드: `markedText(s, SkillCardColors::mark)`
 * - HEARTSTEEL 스티커 문구: `markedText(s) { StatTextColors.color(it, dark = true) }` (카드 위라 다크 고정)
 */
fun markedText(text: String, colors: (String) -> Color?): AnnotatedString = buildAnnotatedString {
    for (part in parseMarked(text)) {
        val color = part.mark?.let(colors)
        if (color == null) append(part.text) else withStyle(SpanStyle(color = color)) { append(part.text) }
    }
}
