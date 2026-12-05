package com.augmentlab.ui.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * iOS 시스템 기호(+·chevron·체크·X·탭바 아이콘)를 같은 크기·굵기의 단순 도형으로 다시 그린다.
 * SF Symbols는 Apple 플랫폼 밖에서 쓸 수 없어 글리프를 옮기지 않고, iOS 3x 캡처에서 잰 외곽·선 굵기만 맞춘다(2026-12-05).
 * 크기는 기호의 보이는 외곽(선 두께 포함)이다.
 */
/** [dy]: 아이콘 칸 가운데에서 내리는 양 — SF 기호는 가운데가 아니라 글자 기준선에 맞춰 놓인다 */
enum class Glyph(val width: Dp, val height: Dp, val stroke: Dp, val dy: Dp = 0.dp) {
    /** 탭바 `+` (18.3 · 선 2.3) */
    Plus(18.3.dp, 18.3.dp, 2.3.dp),
    /** 리스트 행 끝 chevron.right 13pt */
    RowChevron(6.3.dp, 11.dp, 1.6.dp),
    /** 내비 바 뒤로 chevron.left */
    BackChevron(11.dp, 18.7.dp, 2.4.dp),
    /** "전체 보기 ›" chevron — 12 칸 안 잉크 6.3×11.6 (라이트 3x 캡처) */
    LinkChevron(6.3.dp, 11.6.dp, 1.35.dp),
    /** 메뉴 Picker 값 옆 chevron.up.chevron.down */
    UpDown(8.dp, 13.dp, 1.7.dp),
    /** 툴바 X·✓ (챔피언 선택 시트) */
    Xmark(17.3.dp, 17.3.dp, 2.dp),
    Check(18.6.dp, 17.6.dp, 2.2.dp),
    /** 드래프트 유리 버튼(SF 18pt): xmark · list.bullet · checkmark · slider.horizontal.3 */
    Close(14.3.dp, 14.3.dp, 1.7.dp),
    /** 커스텀 시트 머리 "✕"(SF label 14) — 잉크 9.7×10, 선 1 (Roboto "✕"는 11×12로 굵다) */
    SheetClose(10.dp, 10.dp, 1.05.dp),
    ListBullet(17.7.dp, 13.dp, 1.7.dp),
    Checkmark(15.dp, 15.dp, 1.6.dp),
    Sliders(17.7.dp, 15.dp, 1.4.dp),
    /** 역할 칩 "전체" square.grid.2x2.fill — 24 칸을 꽉 채운다 */
    Grid(24.dp, 24.dp, 0.dp),
    /** 검색 돋보기 magnifyingglass */
    Search(16.dp, 16.3.dp, 2.dp),
    /** 메뉴 선택 체크 */
    MenuCheck(11.dp, 10.4.dp, 1.9.dp),
    /** 탭바 house.fill · chart.bar (person.crop.circle.fill은 MI account-circle이 같은 모양이라 그것을 쓴다) */
    House(26.7.dp, 23.7.dp, 2.4.dp),
    Bars(29.3.dp, 21.3.dp, 1.9.dp),
    /** 마이페이지 데이터 관리 externaldrive — MCI에 닮은 글리프가 없다 */
    Drive(19.7.dp, 14.dp, 1.5.dp),
    /** chevron.left.forwardslash.chevron.right · envelope — MCI는 비율이 달라(</> 좁음, 봉투 아래 사선 없음) 직접 그린다 */
    CodeTags(23.3.dp, 15.7.dp, 1.5.dp),
    Envelope(20.dp, 14.3.dp, 1.4.dp),
    /** gamecontroller — 위가 평평하고 아래 양쪽이 손잡이로 처진 외곽 + 왼쪽 + · 오른쪽 점 둘 */
    GameController(24.dp, 15.dp, 1.4.dp),
    /** 데이터 관리 square.and.arrow.up · square.and.arrow.down · trash — MCI는 트레이·채운 모양이라 SF 외곽선을 직접 그린다(3x 캡처 잉크 상자) */
    ShareUp(14.67.dp, 18.67.dp, 1.33.dp, (-0.6).dp),
    ShareDown(14.67.dp, 17.67.dp, 1.33.dp, (-0.35).dp),
    Trash(16.dp, 18.67.dp, 1.33.dp, (-2).dp),
    ;

    companion object {
        /** MCI 글리프 대신 직접 그리는 SF 이름 */
        val sf = mapOf(
            "externaldrive" to Drive, "chevron.left.forwardslash.chevron.right" to CodeTags, "envelope" to Envelope,
            "gamecontroller" to GameController, "square.and.arrow.up" to ShareUp, "square.and.arrow.down" to ShareDown, "trash" to Trash,
        )
    }
}

/** [glyph]를 [color]로 그린다. 장식이라 접근성 트리에서 뺀다 — 이름은 버튼에 준다. */
@Composable
fun GlyphIcon(glyph: Glyph, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.offset(y = glyph.dy).size(glyph.width, glyph.height).clearAndSetSemantics {}) { draw(glyph, color) }
}

private fun DrawScope.draw(g: Glyph, color: Color) {
    val w = size.width
    val h = size.height
    val s = g.stroke.toPx()
    val e = s / 2 // 선 두께 절반 — 외곽이 상자 안에 들어오게 안쪽으로 민다
    val line = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun stroke(build: Path.() -> Unit) = drawPath(Path().apply(build), color, style = line)
    when (g) {
        Glyph.Plus -> stroke { moveTo(w / 2, e); lineTo(w / 2, h - e); moveTo(e, h / 2); lineTo(w - e, h / 2) }
        Glyph.RowChevron, Glyph.LinkChevron -> stroke { moveTo(e, e); lineTo(w - e, h / 2); lineTo(e, h - e) }
        Glyph.BackChevron -> stroke { moveTo(w - e, e); lineTo(e, h / 2); lineTo(w - e, h - e) }
        Glyph.UpDown -> stroke {
            val mid = h / 2
            val gap = h * 0.12f
            moveTo(e, mid - gap); lineTo(w / 2, e); lineTo(w - e, mid - gap)
            moveTo(e, mid + gap); lineTo(w / 2, h - e); lineTo(w - e, mid + gap)
        }
        Glyph.Close, Glyph.SheetClose -> stroke { moveTo(e, e); lineTo(w - e, h - e); moveTo(w - e, e); lineTo(e, h - e) }
        Glyph.Checkmark -> stroke { moveTo(e, h * 0.55f); lineTo(w * 0.36f, h - e); lineTo(w - e, e) }
        Glyph.ListBullet -> {
            val dot = h * 0.11f // 지름 2.8
            for (i in 0..2) {
                val y = dot + i * (h - dot * 2) / 2
                drawCircle(color, dot, Offset(dot, y))
                drawLine(color, Offset(w * 0.27f + e, y), Offset(w - e, y), s, StrokeCap.Round)
            }
        }
        Glyph.Sliders -> {
            // 가로 줄 셋(간격 5.3) + 손잡이 고리(바깥 지름 4.4 · 구멍 2.2) — 위·아래는 오른쪽 2/3, 가운데는 왼쪽 1/3
            val ring = h * 0.147f // 고리 바깥 반지름 2.2
            val ringW = ring / 2
            listOf(0.667f, 0.32f, 0.667f).forEachIndexed { i, kx ->
                val y = ring + i * (h - ring * 2) / 2
                val cx = w * kx
                val inner = ring - ringW / 2 // 고리 선 가운데
                drawLine(color, Offset(e, y), Offset(cx - inner, y), s, StrokeCap.Butt)
                drawLine(color, Offset(cx + inner, y), Offset(w - e, y), s, StrokeCap.Butt)
                drawCircle(color, e, Offset(e, y))
                drawCircle(color, e, Offset(w - e, y))
                drawCircle(color, inner, Offset(cx, y), style = Stroke(ringW))
            }
        }
        Glyph.Xmark -> stroke { moveTo(e, e); lineTo(w - e, h - e); moveTo(w - e, e); lineTo(e, h - e) }
        Glyph.Check, Glyph.MenuCheck -> stroke { moveTo(e, h * 0.55f); lineTo(w * 0.36f, h - e); lineTo(w - e, e) }
        Glyph.Search -> {
            val r = w * 0.39f - e // 원 지름 ≈ 0.78w (선 바깥)
            drawCircle(color, r, Offset(e + r, e + r), style = line)
            stroke { moveTo(w * 0.67f, h * 0.67f); lineTo(w - e, h - e) }
        }
        Glyph.Grid -> {
            val gap = w * 0.11f
            val c = (w - gap) / 2
            val r = CornerRadius(c * 0.22f)
            for (x in 0..1) for (y in 0..1) drawRoundRect(color, Offset(x * (c + gap), y * (c + gap)), Size(c, c), r)
        }
        Glyph.Drive -> drive(color, s)
        Glyph.ShareUp, Glyph.ShareDown -> {
            val u = w / 14.67f
            val top = h - 12.67f * u // 상자 선 가운데 — 바닥에서 0.67, 높이 12
            shareBox(color, s, u, top)
            val c = w / 2
            if (g == Glyph.ShareUp) stroke {
                moveTo(c, top + 5.5f * u); lineTo(c, e)
                moveTo(c - 2.93f * u, e + 2.83f * u); lineTo(c, e); lineTo(c + 2.93f * u, e + 2.83f * u)
            } else stroke {
                val tip = top + 6.33f * u
                moveTo(c, e); lineTo(c, tip)
                moveTo(c - 2.93f * u, tip - 3.1f * u); lineTo(c, tip); lineTo(c + 2.93f * u, tip - 3.1f * u)
            }
        }
        Glyph.Trash -> {
            val u = w / 16f
            val lid = 4f * u
            stroke {
                // 손잡이(ㄇ, 모서리 1.2) · 뚜껑 막대
                val hr = 1.2f * u
                moveTo(5f * u, lid); lineTo(5f * u, 0.75f * u + hr); quadraticTo(5f * u, 0.75f * u, 5f * u + hr, 0.75f * u)
                lineTo(11f * u - hr, 0.75f * u); quadraticTo(11f * u, 0.75f * u, 11f * u, 0.75f * u + hr); lineTo(11f * u, lid)
                moveTo(e, lid); lineTo(w - e, lid)
                // 몸통: 아래로 0.4씩 좁아지고 바닥 모서리 2
                val bottom = 17.67f * u
                val br = 2f * u
                moveTo(2.33f * u, lid); lineTo(2.75f * u, bottom - br); quadraticTo(2.75f * u, bottom, 2.75f * u + br, bottom)
                lineTo(13.25f * u - br, bottom); quadraticTo(13.25f * u, bottom, 13.25f * u, bottom - br); lineTo(13.67f * u, lid)
            }
            val thin = Stroke(1f * u, cap = StrokeCap.Round)
            for (x in floatArrayOf(5.33f, 8f, 10.67f)) drawLine(color, Offset(x * u, 6.5f * u), Offset(x * u, 15.5f * u), thin.width, StrokeCap.Round)
        }
        Glyph.GameController -> gameController(color, s)
        Glyph.CodeTags -> {
            val u = w / 23.3f
            stroke {
                moveTo(6.6f * u, 2.4f * u); lineTo(1f * u, 7.9f * u); lineTo(6.6f * u, 13.4f * u)
                moveTo(w - 6.6f * u, 2.4f * u); lineTo(w - 1f * u, 7.9f * u); lineTo(w - 6.6f * u, 13.4f * u)
                moveTo(14.1f * u, e); lineTo(10f * u, h - e)
            }
        }
        Glyph.Envelope -> {
            val u = w / 20f
            drawRoundRect(color, Offset(e, e), Size(w - s, h - s), CornerRadius(2.3f * u), style = line)
            stroke {
                moveTo(e + 0.8f * u, e + 0.8f * u); lineTo(w / 2, 8.3f * u); lineTo(w - e - 0.8f * u, e + 0.8f * u)
                moveTo(7.4f * u, 6.4f * u); lineTo(e + 0.6f * u, h - e - 0.8f * u)
                moveTo(w - 7.4f * u, 6.4f * u); lineTo(w - e - 0.6f * u, h - e - 0.8f * u)
            }
        }
        Glyph.House -> house(color, s)
        Glyph.Bars -> bars(color, s)
    }
}

/** 위 가운데가 트인(4dp, 끝 각짐) 둥근 상자 — 선 가운데 x 0.67~14, 높이 12, 모서리 1.67 */
private fun DrawScope.shareBox(color: Color, s: Float, u: Float, top: Float) {
    val l = 0.67f * u
    val r = size.width - l
    val b = top + 12f * u
    val d = 2 * 1.67f * u
    val gap = 5.33f * u
    val path = Path().apply {
        moveTo(gap, top); lineTo(l + d / 2, top)
        arcTo(Rect(l, top, l + d, top + d), 270f, -90f, false); lineTo(l, b - d / 2)
        arcTo(Rect(l, b - d, l + d, b), 180f, -90f, false); lineTo(r - d / 2, b)
        arcTo(Rect(r - d, b - d, r, b), 90f, -90f, false); lineTo(r, top + d / 2)
        arcTo(Rect(r - d, top, r, top + d), 0f, -90f, false); lineTo(size.width - gap, top)
    }
    drawPath(path, color, style = Stroke(s, cap = StrokeCap.Butt, join = StrokeJoin.Round))
}

/** 위가 좁은 사다리꼴 지붕 + 아래 둥근 상자(가로선으로 나뉨) + 오른쪽 점 (iOS 19.7×14 외곽에서 잰 비율) */
private fun DrawScope.drive(color: Color, s: Float) {
    val u = size.width / 19.7f
    val e = s / 2
    val w = size.width
    val h = size.height
    val r = 2.6f * u
    val line = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawPath(
        Path().apply {
            moveTo(5f * u, e); lineTo(w - 5f * u, e); lineTo(w - e, 7.6f * u)
            lineTo(w - e, h - e - r); quadraticTo(w - e, h - e, w - e - r, h - e)
            lineTo(e + r, h - e); quadraticTo(e, h - e, e, h - e - r)
            lineTo(e, 7.6f * u); close()
        },
        color, style = line,
    )
    drawLine(color, Offset(e + 0.6f * u, 7.2f * u), Offset(w - e - 0.6f * u, 7.2f * u), s, StrokeCap.Round)
    drawCircle(color, 1f * u, Offset(15.5f * u, 10.3f * u))
}

/** iOS 24×15 외곽에서 잰 좌표(pt) — 위 평평한 변 7.5~16.5, 손잡이 아래 끝 y 14.2, 가운데 아랫선 y 11.5 */
private fun DrawScope.gameController(color: Color, s: Float) {
    val u = size.width / 24f
    val e = s / 2
    val w = size.width
    fun x(v: Float) = v * u
    drawPath(
        Path().apply {
            moveTo(x(7.5f), e); lineTo(w - x(7.5f), e)
            cubicTo(w - x(4.5f), e, w - x(3.4f), x(2.2f), w - x(2.5f), x(4.6f))
            lineTo(w - e - x(0.1f), x(11.4f))
            cubicTo(w - x(0.6f), x(14.6f), w - x(4f), x(14.8f), w - x(5.6f), x(12.8f))
            cubicTo(w - x(6.4f), x(11.8f), w - x(7.1f), x(11.5f), w - x(8.1f), x(11.5f))
            lineTo(x(8.1f), x(11.5f))
            cubicTo(x(7.1f), x(11.5f), x(6.4f), x(11.8f), x(5.6f), x(12.8f))
            cubicTo(x(4f), x(14.8f), x(0.6f), x(14.6f), e + x(0.1f), x(11.4f))
            lineTo(x(2.5f), x(4.6f))
            cubicTo(x(3.4f), x(2.2f), x(4.5f), e, x(7.5f), e)
            close()
        },
        color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    val plus = x(2f)
    drawLine(color, Offset(x(7.9f) - plus, x(5.8f)), Offset(x(7.9f) + plus, x(5.8f)), s * 0.93f, StrokeCap.Round)
    drawLine(color, Offset(x(7.9f), x(5.8f) - plus), Offset(x(7.9f), x(5.8f) + plus), s * 0.93f, StrokeCap.Round)
    drawCircle(color, x(1.05f), Offset(x(16.9f), x(4.4f)))
    drawCircle(color, x(1.05f), Offset(x(14.4f), x(7.1f)))
}

/** 지붕 선 + 굴뚝 + 문이 뚫린 몸체 (iOS 26.7×23.7 외곽에서 잰 비율) */
private fun DrawScope.house(color: Color, s: Float) {
    val u = size.width / 26.7f // 1pt
    val e = s / 2
    // 지붕: 처마 끝(1.3, 10) → 꼭대기(13.35, 1.2) → (25.4, 10)
    drawPath(
        Path().apply { moveTo(1.3f * u + e * 0.3f, 10f * u); lineTo(13.35f * u, 0.3f * u + e); lineTo(25.4f * u - e * 0.3f, 10f * u) },
        color, style = Stroke(s, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    // 굴뚝
    drawRoundRect(color, Offset(21f * u, 3f * u), Size(3f * u, 5f * u), CornerRadius(0.6f * u))
    // 몸체(지붕과 나란한 오각형, 아래 모서리 둥글게) − 문
    val body = Path().apply {
        fillType = PathFillType.EvenOdd
        moveTo(13.35f * u, 4.8f * u)
        lineTo(23.6f * u, 12.4f * u)
        lineTo(23.6f * u, 21.6f * u)
        quadraticTo(23.6f * u, 23.7f * u, 21.5f * u, 23.7f * u)
        lineTo(5.2f * u, 23.7f * u)
        quadraticTo(3.1f * u, 23.7f * u, 3.1f * u, 21.6f * u)
        lineTo(3.1f * u, 12.4f * u)
        close()
        addRect(androidx.compose.ui.geometry.Rect(10.6f * u, 13.6f * u, 16.6f * u, 22.1f * u))
    }
    drawPath(body, color)
}

/** 외곽선 막대 셋 — 왼쪽부터 15·18·21.3 높이 (chart.bar) */
private fun DrawScope.bars(color: Color, s: Float) {
    val u = size.width / 29.3f
    val e = s / 2
    val r = CornerRadius(2.2f * u)
    listOf(0f to 15f, 10.33f to 18f, 20.67f to 21.3f).forEach { (x, bh) ->
        val bw = if (x > 20f) 8.63f else 8.33f
        drawRoundRect(
            color, Offset(x * u + e, size.height - bh * u + e), Size(bw * u - s, bh * u - s), r,
            style = Stroke(s),
        )
    }
}
