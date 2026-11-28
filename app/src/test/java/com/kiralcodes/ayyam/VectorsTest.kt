package com.kiralcodes.ayyam

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/** Runs every row of docs/vectors.json, the same rows the web app's tests run. */
class VectorsTest {
    // Gradle runs unit tests from the module directory, so the shared file sits one level up.
    private val vectors = JSONObject(File("../docs/vectors.json").readText())

    @Test
    fun everyVectorMatches() {
        val cases = vectors.getJSONArray("cases")
        assertTrue("vectors file is empty", cases.length() > 30)
        for (i in 0 until cases.length()) {
            val c = cases.getJSONObject(i)
            val e = c.getJSONObject("expect")
            val birth = LocalDate.parse(c.getString("birth"))
            val today = LocalDate.parse(c.getString("today"))
            val label = "${c.getString("birth")} on ${c.getString("today")}"
            val r = AyyamLogic.describe(birth, today)
            assertEquals("$label years", e.getInt("years"), r.years)
            assertEquals("$label months", e.getInt("months"), r.months)
            assertEquals("$label days", e.getInt("days"), r.days)
            assertEquals("$label daysLived", e.getLong("daysLived"), r.daysLived)
            assertEquals("$label next", e.getString("next"), r.next.toString())
            assertEquals("$label daysUntil", e.getLong("daysUntil"), r.daysUntil)
            assertEquals("$label turning", e.getInt("turning"), r.turning)
            assertEquals("$label isToday", e.getBoolean("isToday"), r.isToday)
            assertEquals("$label last", e.getString("last"), r.last.toString())
            assertEquals("$label weekdayBorn", e.getInt("weekdayBorn"), r.weekdayBorn)
            assertEquals("$label weekdayNext", e.getInt("weekdayNext"), r.weekdayNext)
            assertTrue("$label progress", r.progress in 0f..1f)
        }
    }

    @Test
    fun invalidAndFutureDatesAreRefusedForTheRightReason() {
        val bad = vectors.getJSONArray("invalid")
        for (i in 0 until bad.length()) {
            val v = bad.getJSONObject(i)
            val today = LocalDate.parse(v.getString("today"))
            val want = when (v.getString("error")) {
                "invalid" -> AyyamLogic.Problem.Invalid
                "future" -> AyyamLogic.Problem.Future
                else -> AyyamLogic.Problem.Old
            }
            assertEquals(v.toString(), want, AyyamLogic.check(v.getInt("y"), v.getInt("m"), v.getInt("d"), today))
        }
        val good = vectors.getJSONArray("valid")
        for (i in 0 until good.length()) {
            val v = good.getJSONObject(i)
            assertNull(v.toString(), AyyamLogic.check(v.getInt("y"), v.getInt("m"), v.getInt("d"), LocalDate.parse(v.getString("today"))))
        }
    }

    @Test
    fun leapDayIsCelebratedOn28thInACommonYear() {
        val born = LocalDate.of(2000, 2, 29)
        assertEquals(LocalDate.of(2027, 2, 28), AyyamLogic.describe(born, LocalDate.of(2027, 1, 10)).next)
        assertEquals(LocalDate.of(2028, 2, 29), AyyamLogic.describe(born, LocalDate.of(2027, 3, 1)).next)
    }

    @Test
    fun bornTodayIsNotABirthday() {
        val day = LocalDate.of(2026, 11, 28)
        val r = AyyamLogic.describe(day, day)
        assertEquals(false, r.isToday)
        assertEquals(365L, r.daysUntil)
        assertEquals(0f, r.progress, 0f)
    }

    @Test
    fun birthdayTodayFillsTheRing() {
        val r = AyyamLogic.describe(LocalDate.of(2020, 9, 9), LocalDate.of(2026, 9, 9))
        assertEquals(true, r.isToday)
        assertEquals(1f, r.progress, 0f)
    }

    @Test
    fun soonestBirthdayComesFirst() {
        val today = LocalDate.of(2026, 11, 28)
        val people = listOf(
            Person("1", "B", 1990, 3, 1, 0), Person("2", "A", 1990, 12, 1, 0), Person("3", "C", 1990, 11, 28, 0),
        )
        assertEquals(listOf("C", "A", "B"), AyyamLogic.sort(people, today).map { it.name })
    }
}
