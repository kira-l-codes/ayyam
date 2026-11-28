package com.kiralcodes.ayyam

import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** The words on screen, in the two languages the app speaks. Same wording as the web app. */
class Strings(val lang: String) {
    private val ar = lang == "ar"
    val locale: Locale = if (ar) Locale.forLanguageTag("ar-LB-u-nu-latn") else Locale.UK
    private fun p(en: String, arabic: String) = if (ar) arabic else en

    val brand = p("Ayyam", "أيام")
    val switchLang = p("العربية", "English")
    val people = p("People", "الأشخاص")
    val add = p("Add", "إضافة")
    val addTitle = p("Add a birthday", "أضف عيد ميلاد")
    val editTitle = p("Edit birthday", "تعديل عيد الميلاد")
    val name = p("Name", "الاسم")
    val day = p("Day", "اليوم")
    val month = p("Month", "الشهر")
    val year = p("Year", "السنة")
    val cancel = p("Cancel", "إلغاء")
    val save = p("Save", "حفظ")
    val emptyTitle = p("Whose birthday?", "عيد ميلاد مين؟")
    val emptyBody = p(
        "Add a date and Ayyam tells you the age and how long until the next one.",
        "حط التاريخ وأيام بتخبرك شو العمر وقديش باقي للعيد الجاي.",
    )
    val emptyBtn = p("Add the first one", "أضف أول شخص")
    val nextBirthday = p("Next birthday", "عيد الميلاد الجاي")
    val happyBirthday = p("Happy birthday!", "كل عام وإنت بخير!")
    val todayCard = p("Birthday today", "عيد الميلاد اليوم")
    val exact = p("to the day", "بالضبط")
    val sure = p("Sure?", "متأكد؟")
    val delete = p("Delete", "حذف")
    val edit = p("Edit", "تعديل")
    val search = p("Search by name", "ابحث بالاسم")
    val monthTab = p("This month", "هالشهر")
    val colour = p("Colour", "اللون")
    val noMatch = p("Nobody matches.", "ما في حدا بيطابق.")
    val bornShort = p("Born on", "وُلد يوم")
    val livedShort = p("Days lived", "يوم من العمر")
    val previewOld = p("years old", "سنة")
    val previewNext = p("next birthday in", "العيد الجاي بعد")
    val left = p("left", "باقي")
    val tomorrow = p("tomorrow", "بكرا")
    val eName = p("Type a name.", "اكتب الاسم.")
    val eEmpty = p("Enter day, month and year.", "اكتب اليوم والشهر والسنة.")
    val eInvalid = p("That date does not exist.", "هالتاريخ مش موجود.")
    val eFuture = p("That date is in the future.", "هالتاريخ بالمستقبل.")
    val eOld = p("Dates before 1900 are not supported.", "التواريخ قبل 1900 مش مدعومة.")

    fun unitYear(n: Int) = if (ar) "سنة" else if (n == 1) "year" else "years"
    fun unitMonth(n: Int) = if (ar) "شهر" else if (n == 1) "month" else "months"
    fun unitDay(n: Long) = if (ar) "يوم" else if (n == 1L) "day" else "days"
    val and = p("and", "و")
    val countDays = p("days", "يوم")
    val countHours = p("hours", "ساعة")
    val countMin = p("min", "دقيقة")
    val countSec = p("sec", "ثانية")

    fun weekdayName(i: Int): String =
        // 0 = Sunday. java.time numbers Monday = 1 .. Sunday = 7.
        java.time.DayOfWeek.of(if (i == 0) 7 else i).getDisplayName(TextStyle.FULL, locale)

    fun longDate(d: LocalDate): String =
        "${d.dayOfMonth} ${d.month.getDisplayName(TextStyle.FULL, locale)} ${d.year}"

    fun nextLine(info: AyyamLogic.Info): String {
        val sep = if (ar) "، " else ", "
        val turning = p("turning", "رح يصير")
        return weekdayName(info.weekdayNext) + sep + longDate(info.next) + " · " + turning + " " + info.turning
    }

    fun bornDay(info: AyyamLogic.Info) = weekdayName(info.weekdayBorn)
    fun livedCount(info: AyyamLogic.Info) = "%,d".format(Locale.US, info.daysLived)
    fun badge(info: AyyamLogic.Info): String =
        if (info.isToday) todayCard else if (info.daysUntil == 1L) tomorrow else "${info.daysUntil} ${unitDay(info.daysUntil)} $left"
    fun sub(info: AyyamLogic.Info) = p("Turns", "رح يصير") + " ${info.turning} · " + weekdayName(info.weekdayNext)

    fun due(info: AyyamLogic.Info): String {
        if (info.isToday) return todayCard
        val turns = p("Turns", "رح يصير")
        if (info.daysUntil == 1L) return "$turns ${info.turning} " + p("tomorrow", "بكرا")
        return "$turns ${info.turning} " + p("in", "بعد") + " ${info.daysUntil} " + unitDay(info.daysUntil)
    }

    fun problem(p: AyyamLogic.Problem) = when (p) {
        AyyamLogic.Problem.Invalid -> eInvalid
        AyyamLogic.Problem.Future -> eFuture
        AyyamLogic.Problem.Old -> eOld
    }
}
