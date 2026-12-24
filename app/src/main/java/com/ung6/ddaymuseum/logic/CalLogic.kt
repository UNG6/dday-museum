package com.ung6.ddaymuseum.logic

import com.ung6.ddaymuseum.data.AppData
import com.ung6.ddaymuseum.data.CalEvent
import com.ung6.ddaymuseum.data.CalImage
import com.ung6.ddaymuseum.data.DDay
import com.ung6.ddaymuseum.data.Repeat
import java.time.LocalDate
import java.time.YearMonth

/** 달력 계산: 반복 일정이 그 달 어느 날에 오는지, 그림 격자의 칸 위치. */
object CalLogic {

    /** 반복을 풀어서 이 달에 오는 날짜들. */
    fun datesIn(dateStr: String, repeat: Repeat, ym: YearMonth): List<LocalDate> {
        val base = LocalDate.parse(dateStr)
        val first = ym.atDay(1)
        val last = ym.atEndOfMonth()
        if (base.isAfter(last)) return emptyList()
        return when (repeat) {
            Repeat.NONE -> if (YearMonth.from(base) == ym) listOf(base) else emptyList()
            Repeat.YEARLY -> {
                if (base.monthValue != ym.monthValue) emptyList()
                else listOf(ym.atDay(minOf(base.dayOfMonth, ym.lengthOfMonth())))
            }
            Repeat.MONTHLY -> listOf(ym.atDay(minOf(base.dayOfMonth, ym.lengthOfMonth())))
            Repeat.WEEKLY -> {
                var d = if (base.isBefore(first)) {
                    val shift = ((base.dayOfWeek.value - first.dayOfWeek.value) + 7) % 7
                    first.plusDays(shift.toLong())
                } else base
                buildList { while (!d.isAfter(last)) { add(d); d = d.plusWeeks(1) } }
            }
        }.filter { !it.isBefore(base) }
    }

    /** 이 달 날짜별 일정. */
    fun eventsByDay(events: List<CalEvent>, ym: YearMonth): Map<Int, List<CalEvent>> {
        val out = mutableMapOf<Int, MutableList<CalEvent>>()
        events.forEach { e -> datesIn(e.date, e.repeat, ym).forEach { out.getOrPut(it.dayOfMonth) { mutableListOf() }.add(e) } }
        return out.mapValues { (_, l) -> l.sortedBy { it.time ?: "" } }
    }

    /** 이 달 날짜별 D-day(숨긴 것 빼고, 일정에서 만든 D-day는 일정 쪽에서 보이므로 뺀다). */
    fun ddaysByDay(data: AppData, ym: YearMonth): Map<Int, List<DDay>> {
        val out = mutableMapOf<Int, MutableList<DDay>>()
        data.ddays.filter { !it.hidden && it.eventId == null }.forEach { d ->
            datesIn(d.date, d.repeat, ym).forEach { out.getOrPut(it.dayOfMonth) { mutableListOf() }.add(d) }
        }
        return out
    }

    /** 일요일 시작이면 0, 월요일 시작이면 1을 기준으로 1일이 몇 번째 칸인지. */
    fun firstCell(ym: YearMonth, mondayFirst: Boolean): Int {
        val dow = ym.atDay(1).dayOfWeek.value // 월=1 … 일=7
        return if (mondayFirst) dow - 1 else dow % 7
    }

    fun rows(ym: YearMonth, img: CalImage): Int {
        if (img.rows in 4..6) return img.rows
        val cells = firstCell(ym, img.mondayFirst) + ym.lengthOfMonth()
        return (cells + 6) / 7
    }

    /** 그림 위 날짜 칸의 위치(그림에 대한 비율): left, top, width, height. */
    fun cellRect(ym: YearMonth, img: CalImage, day: Int): FloatArray {
        val idx = firstCell(ym, img.mondayFirst) + day - 1
        val rows = rows(ym, img)
        val cw = (img.right - img.left) / 7f
        val ch = (img.bottom - img.top) / rows
        val col = idx % 7
        val row = idx / 7
        return floatArrayOf(img.left + col * cw, img.top + row * ch, cw, ch)
    }
}
