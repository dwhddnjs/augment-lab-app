package com.augmentlab.core.text

import com.augmentlab.core.data.AppLocale
import com.augmentlab.core.data.RepoData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// 기대값은 RN 함수를 `npx tsx`로 실행해 뽑은 골든 값이다(2026-11-30). 아이템 3153 원문은 패치에 흔들리지 않게 고정했다.
class TextTest {
    @Test fun matchNameGolden() {
        val cases = listOf("아트록스" to "ㅇㅌ", "아트록스" to "ㅇㅌㄹㅅ", "아트록스" to "아ㅌ", "아트록스" to " 트록 ", "Aatrox" to "AAT", "아트록스" to "", "아트록스" to "ㅌ ㄹ", "미스 포츈" to "ㅁ ㅍ", "Kai'Sa" to "ㄱ")
        assertEquals(listOf(true, true, false, true, true, true, false, false, false), cases.map { (n, q) -> matchName(n, q) })
    }

    @Test fun augmentCleanGolden() {
        val inputs = listOf("Deal <scaleAD>@Dmg@%</scaleAD> bonus (%i:scaleAP%) damage<br>Next  line .", "Gain power|ap and {{ tip }} speed;blue ( ) now ,ok<br/><BR />\n\n\nend %i:icon% x", "  @A*100@ heal  ( ) .  ")
        assertEquals(listOf("Deal bonus damage\nNext line.", "Gain power and speed now,ok\nend x", "heal."), inputs.map(::cleanAugmentDescription))
    }

    @Test fun item3153Golden() {
        val raw = "<mainText><stats><attention>40</attention> Attack Damage<br><attention>25%</attention> Attack Speed<br><attention>10%</attention> Life Steal</stats><br><br><passive>Mist's Edge</passive><br>Attacks deal <physicalDamage>a percentage</physicalDamage> of enemy's current Health as <physicalDamage>bonus physical damage</physicalDamage> <OnHit>On-Hit</OnHit>.<br><br><passive>Clawing Shadows</passive><br>Attacking a champion 3 times <status>Slows</status> them by 30% for 1 second.</mainText>"
        assertEquals("Mist's Edge\nAttacks deal a percentage of enemy's current Health as bonus physical damage On-Hit.\nClawing Shadows\nAttacking a champion 3 times Slows them by 30% for 1 second.", cleanItemDescription(raw))
    }

    @Test fun markedGolden() {
        val inputs = listOf("[s]스킬[/s] [e]강화[/e]!", "앞 [k]처치[/k] 뒤", "[a]짝 없음[/b] 평문", "[x]열림만", "[h]a[/h][h]b[/h]", "[e]중[s]첩[/s][/e]")
        assertEquals(listOf(listOf(MarkedPart("스킬", "s"), MarkedPart(" "), MarkedPart("강화", "e"), MarkedPart("!")), listOf(MarkedPart("앞 "), MarkedPart("처치", "k"), MarkedPart(" 뒤")), listOf(MarkedPart("[a]짝 없음[/b] 평문")), listOf(MarkedPart("[x]열림만")), listOf(MarkedPart("a", "h"), MarkedPart("b", "h")), listOf(MarkedPart("중[s]첩[/s]", "e"))), inputs.map(::parseMarked))
        assertEquals(listOf("스킬 강화!", "앞 처치 뒤", "[a]짝 없음[/b] 평문", "[x]열림만", "ab", "중[s]첩[/s]"), inputs.map(::stripMarks))
    }

    @Test fun fillReplacesFirstOnly() {
        assertEquals("3개 {n}", fillFirst("{n}개 {n}", "{n}", "3"))
    }

    // 실제 헤드라이너 문구는 마크가 전부 짝이 맞아야 한다(평문 조각에 대괄호가 남지 않는다 — RN check-headliners와 같은 기준)
    @Test fun headlinerMarksArePaired() = AppLocale.entries.forEach { l ->
        val t = RepoData.gameData(l).headlinerTexts
        val texts = t.stickers.values.map { it.full } + listOf(t.skillTitle, t.skillBonus, t.skillBonusShort)
        texts.forEach { s -> assertTrue(s, parseMarked(s).none { it.mark == null && it.text.contains("[/") }) }
    }
}
