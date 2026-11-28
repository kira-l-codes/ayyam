package com.kiralcodes.ayyam

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class RemindersTest {
    private val on = ReminderSettings()
    private val today = LocalDate.of(2026, 11, 28)

    private fun person(id: String, name: String, y: Int, m: Int, d: Int) = Person(id, name, y, m, d)

    @Test fun birthdayTodayGetsAnOnTheDayNotice() {
        val n = Reminders.notices(listOf(person("a", "Liam", 1991, 11, 28)), today, on)
        assertEquals(listOf("Liam turns 35 today"), n.map { it.text })
    }

    @Test fun birthdayTomorrowGetsADayBeforeNotice() {
        val n = Reminders.notices(listOf(person("a", "Sarah", 1996, 11, 29)), today, on)
        assertEquals(listOf("Sarah turns 30 tomorrow"), n.map { it.text })
    }

    @Test fun otherDaysGetNothing() {
        val n = Reminders.notices(listOf(person("a", "Sarah", 1996, 12, 2), person("b", "Old", 1990, 11, 27)), today, on)
        assertTrue(n.isEmpty())
    }

    @Test fun eachSwitchTurnsItsOwnNoticeOff() {
        val people = listOf(person("a", "A", 1990, 11, 28), person("b", "B", 1990, 11, 29))
        assertEquals(listOf("B turns 36 tomorrow"), Reminders.notices(people, today, on.copy(onDay = false)).map { it.text })
        assertEquals(listOf("A turns 36 today"), Reminders.notices(people, today, on.copy(dayBefore = false)).map { it.text })
        assertTrue(Reminders.notices(people, today, on.copy(enabled = false)).isEmpty())
        assertTrue(Reminders.notices(people, today, on.copy(onDay = false, dayBefore = false)).isEmpty())
    }

    @Test fun someoneBornTodayIsNotCelebratedToday() {
        assertTrue(Reminders.notices(listOf(person("a", "Newborn", 2026, 11, 28)), today, on).isEmpty())
    }

    @Test fun leapDayBirthdayIsRemindedOnTwentyEighthInCommonYears() {
        val p = listOf(person("a", "Leap", 2000, 2, 29))
        assertEquals(listOf("Leap turns 27 today"), Reminders.notices(p, LocalDate.of(2027, 2, 28), on).map { it.text })
        assertEquals(listOf("Leap turns 27 tomorrow"), Reminders.notices(p, LocalDate.of(2027, 2, 27), on).map { it.text })
        assertEquals(listOf("Leap turns 28 today"), Reminders.notices(p, LocalDate.of(2028, 2, 29), on).map { it.text })
    }

    @Test fun newYearsDayIsTheDayAfterNewYearsEve() {
        val p = listOf(person("a", "Jan", 1990, 1, 1))
        assertEquals(listOf("Jan turns 37 tomorrow"), Reminders.notices(p, LocalDate.of(2026, 12, 31), on).map { it.text })
    }

    @Test fun noticeIdsDifferByPersonAndKind() {
        val a = Reminders.Notice("a", "day", "x").id
        assertTrue(a != Reminders.Notice("a", "before", "x").id)
        assertTrue(a != Reminders.Notice("b", "day", "x").id)
    }

    @Test fun nextFireIsToday_whenTheTimeHasNotPassed() {
        val now = LocalDateTime.of(2026, 11, 28, 8, 59, 59)
        assertEquals(LocalDateTime.of(2026, 11, 28, 9, 0), Reminders.nextFire(now, on))
    }

    @Test fun nextFireIsTomorrow_whenTheTimeIsNowOrPast() {
        assertEquals(LocalDateTime.of(2026, 11, 29, 9, 0), Reminders.nextFire(LocalDateTime.of(2026, 11, 28, 9, 0, 0), on))
        assertEquals(LocalDateTime.of(2026, 11, 29, 9, 0), Reminders.nextFire(LocalDateTime.of(2026, 11, 28, 17, 0, 0), on))
        assertEquals(LocalDateTime.of(2027, 1, 1, 9, 0), Reminders.nextFire(LocalDateTime.of(2026, 12, 31, 23, 59, 0), on))
    }

    @Test fun nextFireFollowsTheChosenTime() {
        val s = on.copy(hour = 21, minute = 30)
        assertEquals(LocalDateTime.of(2026, 11, 28, 21, 30), Reminders.nextFire(LocalDateTime.of(2026, 11, 28, 12, 0), s))
    }

    @Test fun widgetsRefreshJustAfterMidnight() {
        assertEquals(LocalDateTime.of(2026, 11, 29, 0, 1), Reminders.nextMidnight(LocalDateTime.of(2026, 11, 28, 23, 59)))
        assertEquals(LocalDateTime.of(2026, 11, 29, 0, 1), Reminders.nextMidnight(LocalDateTime.of(2026, 11, 28, 0, 0)))
    }

    @Test fun timeText() {
        assertEquals("9:00 AM", Reminders.timeText(9, 0))
        assertEquals("12:05 AM", Reminders.timeText(0, 5))
        assertEquals("12:00 PM", Reminders.timeText(12, 0))
        assertEquals("9:30 PM", Reminders.timeText(21, 30))
    }

    @Test fun summary() {
        assertEquals("On \u00B7 9:00 AM", Reminders.summary(on))
        assertEquals("Off", Reminders.summary(on.copy(enabled = false)))
        assertEquals("Off", Reminders.summary(on.copy(onDay = false, dayBefore = false)))
    }
}
