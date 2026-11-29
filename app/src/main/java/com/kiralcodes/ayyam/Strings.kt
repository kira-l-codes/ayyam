package com.kiralcodes.ayyam

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** The words on screen. Same wording as the web app. */
object Strings {
    private val locale: Locale = Locale.UK

    const val title = "Ayyam"
    const val back = "Occasions"
    const val add = "Add occasion"
    const val edit = "Edit"
    const val search = "Search"
    const val noMatches = "No matches"
    const val emptyTitle = "No occasions yet"
    const val emptyBody = "Add a birthday, an anniversary or any date to see how long it has been and a countdown to the next one."
    const val newTitle = "New occasion"
    const val editTitle = "Edit occasion"
    const val name = "Name"
    const val dob = "Date of birth"
    const val pick = "Select"
    const val cancel = "Cancel"
    const val save = "Save"
    const val ok = "OK"
    const val delete = "Delete"
    const val deleteAgain = "Tap again to delete"
    const val nextBirthday = "Next birthday"
    const val nextLabel = "Next"
    const val sendWishes = "Send wishes"
    const val matches = "Matches"
    const val colour = "Colour"
    fun turns(n: Int) = "Turns $n"
    fun wishText(name: String) = if (name.isEmpty()) "Happy birthday! \uD83C\uDF82" else "Happy birthday, $name! \uD83C\uDF82"
    fun monthLabel(next: LocalDate, today: LocalDate): String =
        if (next.year == today.year && next.monthValue == today.monthValue) "This month"
        else next.month.getDisplayName(TextStyle.FULL, locale) + (if (next.year != today.year) " ${next.year}" else "")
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
    fun footer(n: Int) = "$n " + if (n == 1) "occasion saved" else "occasions saved"
    const val widgetLabel = "NEXT OCCASION"
    const val widgetEmptyTitle = "No occasions yet"
    const val widgetEmptyBody = "Open Ayyam to add one"
    fun widgetDue(info: AyyamLogic.Info): String = due(info).replaceFirstChar { it.uppercase() }
    fun widgetSub(info: AyyamLogic.Info) = "${shortDate(info.next)} \u00B7 Turns ${info.turning}"

    // Wording that follows the type of occasion.
    fun count(t: EventType, info: AyyamLogic.Info): String = when (t.mode) {
        Mode.Age -> turns(info.turning)
        Mode.Years -> if (t.ordinal) AyyamLogic.ordinal(info.turning) else years(info.turning)
        Mode.Countdown -> shortDate(info.next)
    }
    fun heroLine(t: EventType, info: AyyamLogic.Info): String = when (t.mode) {
        Mode.Age -> turns(info.turning)
        Mode.Years -> if (t.ordinal) AyyamLogic.ordinal(info.turning) + " " + t.name.lowercase() else years(info.turning)
        Mode.Countdown -> weekdayName(info.weekdayNext) + ", " + shortDate(info.next)
    }
    fun rowSub(t: EventType, info: AyyamLogic.Info) = "${t.icon} ${t.name} \u00B7 ${count(t, info)}"
    fun wishFor(t: EventType, first: String): String? {
        val who = if (first.isEmpty()) "" else ", $first"
        return when (t.id) {
            "birthday" -> wishText(first)
            "anniversary" -> "Happy anniversary$who! \uD83E\uDD42"
            "graduation" -> "Congratulations$who! \uD83C\uDF93"
            else -> null
        }
    }
    fun previewFor(t: EventType, info: AyyamLogic.Info): String = when (t.mode) {
        Mode.Age -> preview(info)
        Mode.Years -> "${years(info.years)} so far. ${if (t.ordinal) AyyamLogic.ordinal(info.turning) else years(info.turning)} in ${days(info.daysUntil)}."
        Mode.Countdown -> "Next on ${shortDate(info.next)}, in ${days(info.daysUntil)}."
    }
    const val newType = "New type"
    const val editType = "Edit type"
    const val typeLabel = "Type"
    const val newTypeChip = "+ New type"
    const val countAs = "Count as"
    const val dateLabel = "Date label"
    const val iconLabel = "Icon"
    const val deleteType = "Delete this type"
    const val typeInUse = "Entries use this type, so it cannot be deleted or change how it counts."
    const val eTypeName = "Type a name for the type."
    const val eTypeClash = "A type with that name already exists."
    const val allChip = "All"
    fun modeName(m: Mode) = when (m) { Mode.Age -> "Age"; Mode.Years -> "Years since"; Mode.Countdown -> "Countdown" }
    fun modeNote(m: Mode) = when (m) {
        Mode.Age -> "Shows the age and \u201Cturns N\u201D, like a birthday."
        Mode.Years -> "Shows the years passed and the Nth time (9 years)."
        Mode.Countdown -> "Just the date and the countdown. No count."
    }

    fun preview(info: AyyamLogic.Info) = "${years(info.years)} old. Next birthday in ${days(info.daysUntil)}."

    fun problem(p: AyyamLogic.Problem) = when (p) {
        AyyamLogic.Problem.Invalid -> "That date does not exist."
        AyyamLogic.Problem.Future -> "That date is in the future."
        AyyamLogic.Problem.Old -> "Dates before 1900 are not supported."
    }
}

/** The words for notifications and widgets. */
object NoticeStrings {
    const val title = "Notifications"
    const val reminders = "Birthday reminders"
    const val onDay = "On the day"
    const val dayBefore = "A day before"
    const val time = "Time"
    const val previews = "Previews"
    const val footnote = "Reminders are scheduled on this device."
    const val permissionOff = "Notifications are turned off for Ayyam in system settings."
    fun onDaySub(time: String) = "Notify at $time"
    fun dayBeforeSub(time: String) = "Notify at $time the day before"
}
