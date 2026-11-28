package com.kiralcodes.ayyam

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StringsTest {
    private val today = LocalDate.of(2026, 11, 28)

    @Test
    fun initialsUseTheFirstAndLastWord() {
        assertEquals("SJ", Strings.initials("sarah  jane jenkins"))
        assertEquals("S", Strings.initials("Sam"))
        assertEquals("?", Strings.initials("   "))
    }

    @Test
    fun dueTextSaysTodayTomorrowOrDays() {
        assertEquals("Today", Strings.due(AyyamLogic.describe(LocalDate.of(1992, 11, 28), today)))
        assertEquals("Tomorrow", Strings.due(AyyamLogic.describe(LocalDate.of(1992, 11, 29), today)))
        assertEquals("in 285 days", Strings.due(AyyamLogic.describe(LocalDate.of(2020, 9, 9), today)))
    }

    @Test
    fun exactAgeUsesSingularAndPlural() {
        assertEquals("6 years, 2 months, 19 days", Strings.exactAge(AyyamLogic.describe(LocalDate.of(2020, 9, 9), today)))
        assertEquals("1 year, 1 month, 1 day", Strings.exactAge(AyyamLogic.describe(LocalDate.of(2025, 10, 27), today)))
    }
}
