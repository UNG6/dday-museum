package com.ung6.ddaymuseum.logic

import com.ung6.ddaymuseum.data.CountMode
import com.ung6.ddaymuseum.data.DDay
import com.ung6.ddaymuseum.data.Phrase
import com.ung6.ddaymuseum.data.Repeat
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DDayCalcTest {
    private val today = LocalDate.of(2026, 12, 20)
    private fun d(date: String, mode: CountMode = CountMode.BASIC, repeat: Repeat = Repeat.NONE, phrase: Phrase = Phrase(), start: String? = null) =
        DDay(id = "x", name = "수능", date = date, countMode = mode, repeat = repeat, phrase = phrase, startDate = start)

    @Test fun basicFuture() {
        val v = DDayCalc.view(d("2027-11-18"), today)
        assertEquals(333, v.diff)
        assertEquals("D-333", v.label)
        assertEquals("수능까지", v.caption)
        assertEquals("2027년 11월 18일 목요일", v.dateText)
    }

    @Test fun basicToday() {
        val v = DDayCalc.view(d("2026-12-20"), today)
        assertEquals("D-DAY", v.label)
        // 당일에는 '수능까지'가 아니라 이름만
        assertEquals("수능", v.caption)
    }

    @Test fun basicPast() {
        val v = DDayCalc.view(d("2026-12-10"), today)
        assertEquals("D+10", v.label)
        assertEquals("수능", v.caption)
    }

    @Test fun day1CountsStartDayAsOne() {
        assertEquals("11일째", DDayCalc.view(d("2026-12-10", CountMode.DAY1), today).label)
        assertEquals("1일째", DDayCalc.view(d("2026-12-20", CountMode.DAY1), today).label)
        assertEquals("D-5", DDayCalc.view(d("2026-12-25", CountMode.DAY1), today).label)
    }

    @Test fun months() {
        assertEquals("11개월 3일", DDayCalc.view(d("2026-01-17", CountMode.MONTHS), today).label)
        assertEquals("5일 남음", DDayCalc.view(d("2026-12-25", CountMode.MONTHS), today).label)
    }

    @Test fun yearlyRepeatUsesNextOccurrence() {
        val v = DDayCalc.view(d("2020-12-25", repeat = Repeat.YEARLY), today)
        assertEquals(LocalDate.of(2026, 12, 25), v.target)
        assertEquals("D-5", v.label)
    }

    @Test fun monthlyRepeatClampsShortMonths() {
        val v = DDayCalc.view(d("2026-01-31", repeat = Repeat.MONTHLY), LocalDate.of(2026, 2, 1))
        assertEquals(LocalDate.of(2026, 2, 28), v.target)
    }

    @Test fun customPhraseWithPlaceholders() {
        val p = Phrase(before = "{이름}까지 {N}일, 힘내!", on = "오늘이야!", after = "탐정 {N}일차")
        assertEquals("수능까지 333일, 힘내!", DDayCalc.view(d("2027-11-18", phrase = p), today).label)
        assertEquals("오늘이야!", DDayCalc.view(d("2026-12-20", phrase = p), today).label)
        assertEquals("탐정 10일차", DDayCalc.view(d("2026-12-10", phrase = p), today).label)
    }

    @Test fun percentFromStartDate() {
        val v = DDayCalc.view(d("2027-01-01", start = "2026-12-01", phrase = Phrase(before = "{퍼센트}")), today)
        assertEquals(61, v.percent)
        assertEquals("61%", v.label)
    }

    @Test fun weeksAndWeekday() {
        val v = DDayCalc.view(d("2027-01-03", phrase = Phrase(before = "{주} {요일}")), today)
        assertEquals("2주 일요일", v.label)
    }
}
