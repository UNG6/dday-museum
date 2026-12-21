package com.ung6.ddaymuseum.logic

import com.ung6.ddaymuseum.data.CountMode
import com.ung6.ddaymuseum.data.DDay
import com.ung6.ddaymuseum.data.Phrase
import com.ung6.ddaymuseum.data.Repeat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

/** D-day 하나를 오늘 기준으로 계산한 결과. */
data class DDayView(
    /** 실제로 세는 날짜(반복이면 다음 회차). */
    val target: LocalDate,
    /** 목표일 - 오늘. 양수 = 남음, 0 = 당일, 음수 = 지남. */
    val diff: Long,
    /** 화면에 크게 보이는 문구(D-335, 100일째 …). */
    val label: String,
    /** 홈 대표 칸 윗줄: '2028 수능까지' / '실버 팰리스'. */
    val caption: String,
    /** '2027년 11월 19일 금요일' */
    val dateText: String,
    /** 시작일이 있으면 0~100. */
    val percent: Int?,
) {
    val isPast get() = diff < 0
}

object DDayCalc {

    fun parse(s: String): LocalDate = LocalDate.parse(s)

    /** 반복이면 오늘 이후(오늘 포함)의 가장 가까운 회차. */
    fun targetDate(d: DDay, today: LocalDate): LocalDate {
        val base = parse(d.date)
        if (d.repeat == Repeat.NONE || !base.isBefore(today)) return base
        var t = base
        var i = 0L
        while (t.isBefore(today)) {
            i++
            t = when (d.repeat) {
                Repeat.YEARLY -> base.plusYears(i)
                Repeat.MONTHLY -> base.plusMonths(i)
                Repeat.WEEKLY -> base.plusWeeks(i)
                Repeat.NONE -> return base
            }
        }
        return t
    }

    fun view(d: DDay, today: LocalDate = LocalDate.now()): DDayView {
        val target = targetDate(d, today)
        val diff = ChronoUnit.DAYS.between(today, target)
        val pct = d.startDate?.let { percent(parse(it), target, today) }
        val vars = vars(d, target, today, diff, pct)
        val template = when {
            diff > 0 -> d.phrase.before.ifBlank { defaultBefore(d.countMode) }
            diff == 0L -> d.phrase.on.ifBlank { defaultOn(d.countMode) }
            else -> d.phrase.after.ifBlank { defaultAfter(d.countMode) }
        }
        return DDayView(
            target = target,
            diff = diff,
            label = fill(template, vars),
            caption = if (diff >= 0) "${d.name}까지" else d.name,
            dateText = dateText(target),
            percent = pct,
        )
    }

    /** 세는 방식에 따른 {N}. DAY1은 지난 쪽에서 당일을 1일로 센다. */
    fun count(mode: CountMode, diff: Long): Long =
        if (mode == CountMode.DAY1 && diff <= 0) abs(diff) + 1 else abs(diff)

    private fun defaultBefore(m: CountMode) = when (m) {
        CountMode.MONTHS -> "{개월} 남음"
        else -> "D-{N}"
    }

    private fun defaultOn(m: CountMode) = when (m) {
        CountMode.DAY1 -> "1일째"
        else -> "D-DAY"
    }

    private fun defaultAfter(m: CountMode) = when (m) {
        CountMode.BASIC -> "D+{N}"
        CountMode.DAY1 -> "{N}일째"
        CountMode.MONTHS -> "{개월}"
    }

    fun vars(d: DDay, target: LocalDate, today: LocalDate, diff: Long, pct: Int?): Map<String, String> {
        val n = count(d.countMode, diff)
        val (from, to) = if (diff >= 0) today to target else target to today
        val p = Period.between(from, to)
        val months = p.toTotalMonths()
        val days = p.days
        val monthsText = when {
            months == 0L -> "${days}일"
            days == 0 -> "${months}개월"
            else -> "${months}개월 ${days}일"
        }
        val weeks = abs(diff) / 7
        val wd = abs(diff) % 7
        val weeksText = if (wd == 0L) "${weeks}주" else "${weeks}주 ${wd}일"
        return mapOf(
            "이름" to d.name,
            "N" to n.toString(),
            "날짜" to "${target.year}.${target.monthValue}.${target.dayOfMonth}",
            "요일" to dayName(target.dayOfWeek),
            "주" to weeksText,
            "개월" to monthsText,
            "퍼센트" to (pct?.let { "$it%" } ?: ""),
        )
    }

    fun fill(template: String, vars: Map<String, String>): String {
        var s = template
        for ((k, v) in vars) s = s.replace("{$k}", v)
        return s
    }

    fun percent(start: LocalDate, target: LocalDate, today: LocalDate): Int {
        val total = ChronoUnit.DAYS.between(start, target).toDouble()
        if (total <= 0) return 100
        val done = ChronoUnit.DAYS.between(start, today).toDouble()
        return (done / total * 100).roundToInt().coerceIn(0, 100)
    }

    fun dayName(d: DayOfWeek) = when (d) {
        DayOfWeek.MONDAY -> "월요일"
        DayOfWeek.TUESDAY -> "화요일"
        DayOfWeek.WEDNESDAY -> "수요일"
        DayOfWeek.THURSDAY -> "목요일"
        DayOfWeek.FRIDAY -> "금요일"
        DayOfWeek.SATURDAY -> "토요일"
        DayOfWeek.SUNDAY -> "일요일"
    }

    fun dateText(d: LocalDate) = "${d.year}년 ${d.monthValue}월 ${d.dayOfMonth}일 ${dayName(d.dayOfWeek)}"

    /** 기본 문구 고르기용 목록(기능 상세의 기본 문구). */
    val presets = listOf(
        "D-{N}", "{N}일 남음", "{이름}까지 {N}일", "D+{N}", "{N}일째", "{이름} {N}일", "{개월}", "D-DAY",
    )

    val placeholders = listOf("{이름}", "{N}", "{날짜}", "{요일}", "{주}", "{개월}", "{퍼센트}")

    fun phraseOrDefault(p: Phrase, m: CountMode) = Phrase(
        before = p.before.ifBlank { defaultBefore(m) },
        on = p.on.ifBlank { defaultOn(m) },
        after = p.after.ifBlank { defaultAfter(m) },
    )
}
