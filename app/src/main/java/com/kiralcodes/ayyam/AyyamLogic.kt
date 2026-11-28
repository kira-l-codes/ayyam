package com.kiralcodes.ayyam

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * Ayyam's date math. Pure functions, no clock: "today" is always passed in.
 * The rules are written in docs/CONTRACT.md and checked against docs/vectors.json,
 * the same file the web app's tests read, so the two clients cannot drift apart.
 */
object AyyamLogic {
    const val MIN_YEAR = 1900

    enum class Problem { Invalid, Future, Old }

    data class Info(
        val years: Int,
        val months: Int,
        val days: Int,
        val daysLived: Long,
        val next: LocalDate,
        val last: LocalDate,
        val daysUntil: Long,
        val turning: Int,
        val isToday: Boolean,
        val progress: Float,
        val weekdayBorn: Int,
        val weekdayNext: Int,
    )

    /** Sunday = 0, as on the web. */
    fun weekday(date: LocalDate): Int = date.dayOfWeek.value % 7

    /** Null when the date is fine. */
    fun check(y: Int, m: Int, d: Int, today: LocalDate): Problem? {
        if (y < 1 || y > 9999 || m < 1 || m > 12 || d < 1) return Problem.Invalid
        if (d > YearMonth.of(y, m).lengthOfMonth()) return Problem.Invalid
        val date = LocalDate.of(y, m, d)
        if (date.isAfter(today)) return Problem.Future
        if (y < MIN_YEAR) return Problem.Old
        return null
    }

    /** The birthday in [year]. A 29 February birthday falls on 28 February in a common year. */
    fun occurrence(birth: LocalDate, year: Int): LocalDate {
        val length = YearMonth.of(year, birth.monthValue).lengthOfMonth()
        return LocalDate.of(year, birth.monthValue, minOf(birth.dayOfMonth, length))
    }

    fun describe(birth: LocalDate, today: LocalDate): Info {
        // The most whole months that fit (a clamped add, so 31 Jan + 1 month = 28 Feb), then the leftover days.
        var months = (today.year - birth.year) * 12 + (today.monthValue - birth.monthValue)
        if (birth.plusMonths(months.toLong()).isAfter(today)) months -= 1
        val anchor = birth.plusMonths(months.toLong())

        var year = maxOf(today.year, birth.year + 1)
        var next = occurrence(birth, year)
        if (next.isBefore(today)) {
            year += 1
            next = occurrence(birth, year)
        }
        val last = if (year - 1 > birth.year) occurrence(birth, year - 1) else birth
        val isToday = next == today
        val span = ChronoUnit.DAYS.between(last, next)
        val done = ChronoUnit.DAYS.between(last, today)
        val progress = if (isToday) 1f else if (span > 0) (done.toFloat() / span.toFloat()).coerceIn(0f, 1f) else 0f

        return Info(
            years = months / 12,
            months = months % 12,
            days = ChronoUnit.DAYS.between(anchor, today).toInt(),
            daysLived = ChronoUnit.DAYS.between(birth, today),
            next = next,
            last = last,
            daysUntil = ChronoUnit.DAYS.between(today, next),
            turning = next.year - birth.year,
            isToday = isToday,
            progress = progress,
            weekdayBorn = weekday(birth),
            weekdayNext = weekday(next),
        )
    }

    /** Soonest birthday first; ties keep name order so the list never jumps around. */
    fun sort(people: List<Person>, today: LocalDate): List<Person> =
        people.sortedWith(
            compareBy<Person> { describe(it.birth, today).daysUntil }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name },
        )

}
