package com.kiralcodes.ayyam

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** The words on screen. Same wording as the web app. */
object Strings {
    private val locale: Locale = Locale.UK

    const val title = "Ayyam"
    const val back = "Birthdays"
    const val add = "Add birthday"
    const val edit = "Edit"
    const val search = "Search"
    const val noMatches = "No matches"
    const val emptyTitle = "No birthdays yet"
    const val emptyBody = "Add a date of birth to see the exact age and a countdown to the next birthday."
    const val newTitle = "New Birthday"
    const val editTitle = "Edit Birthday"
    const val name = "Name"
    const val dob = "Date of birth"
    const val pick = "Select"
    const val cancel = "Cancel"
    const val save = "Save"
    const val ok = "OK"
    const val delete = "Delete"
    const val deleteAgain = "Tap again to delete"
    const val today = "Today"
    const val tomorrow = "Tomorrow"
    const val eName = "Type a name."
    const val eDate = "Pick a date."

    fun years(n: Int) = "$n " + if (n == 1) "year" else "years"
    fun months(n: Int) = "$n " + if (n == 1) "month" else "months"
    fun days(n: Long) = "$n " + if (n == 1L) "day" else "days"

    fun weekdayName(i: Int): String =
        // 0 = Sunday. java.time numbers Monday = 1 .. Sunday = 7.
        DayOfWeek.of(if (i == 0) 7 else i).getDisplayName(TextStyle.FULL, locale)

    fun shortDate(d: LocalDate) = "${d.dayOfMonth} ${d.month.getDisplayName(TextStyle.SHORT, locale)}"
    fun longDate(d: LocalDate) = "${d.dayOfMonth} ${d.month.getDisplayName(TextStyle.FULL, locale)} ${d.year}"

    fun initials(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (parts.isEmpty()) return "?"
        val first = parts.first().codePointAt(0).let { String(Character.toChars(it)) }
        val last = if (parts.size > 1) parts.last().codePointAt(0).let { String(Character.toChars(it)) } else ""
        return (first + last).uppercase(locale)
    }

    fun due(info: AyyamLogic.Info): String =
        if (info.isToday) today else if (info.daysUntil == 1L) tomorrow else "in ${info.daysUntil} days"

    fun rowSub(info: AyyamLogic.Info) =
        "Turns ${info.turning} \u00B7 ${weekdayName(info.weekdayNext)}, ${shortDate(info.next)}"

    fun exactAge(info: AyyamLogic.Info) = "${years(info.years)}, ${months(info.months)}, ${days(info.days.toLong())}"
    fun bornLine(birth: LocalDate, info: AyyamLogic.Info) = "Born ${weekdayName(info.weekdayBorn)}, ${longDate(birth)}"
    fun livedCount(info: AyyamLogic.Info) = "%,d days".format(Locale.US, info.daysLived)
    fun footer(n: Int) = "$n " + if (n == 1) "birthday saved" else "birthdays saved"
    fun preview(info: AyyamLogic.Info) = "${years(info.years)} old. Next birthday in ${days(info.daysUntil)}."

    fun problem(p: AyyamLogic.Problem) = when (p) {
        AyyamLogic.Problem.Invalid -> "That date does not exist."
        AyyamLogic.Problem.Future -> "That date is in the future."
        AyyamLogic.Problem.Old -> "Dates before 1900 are not supported."
    }
}
