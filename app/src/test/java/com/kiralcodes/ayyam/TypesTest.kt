package com.kiralcodes.ayyam

import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/** Occasion types: the shared vectors for the new modes, ordinals, storage and wording. */
class TypesTest {
    private val vectors = JSONObject(File("../docs/vectors.json").readText())

    @After fun reset() { Types.custom = emptyList() }

    @Test fun countdownVectorsMatch() {
        val rows = vectors.getJSONArray("countdown")
        assertTrue(rows.length() > 8)
        for (i in 0 until rows.length()) {
            val c = rows.getJSONObject(i)
            val e = c.getJSONObject("expect")
            val label = "${c.getString("start")} on ${c.getString("today")}"
            val r = AyyamLogic.describe(LocalDate.parse(c.getString("start")), LocalDate.parse(c.getString("today")), Mode.Countdown)
            assertEquals("$label next", e.getString("next"), r.next.toString())
            assertEquals("$label daysUntil", e.getLong("daysUntil"), r.daysUntil)
            assertEquals("$label isToday", e.getBoolean("isToday"), r.isToday)
            assertEquals("$label weekdayStart", e.getInt("weekdayStart"), r.weekdayBorn)
            assertEquals("$label weekdayNext", e.getInt("weekdayNext"), r.weekdayNext)
            assertTrue("$label progress", r.progress in 0f..1f)
        }
    }

    @Test fun ordinalsMatch() {
        val rows = vectors.getJSONArray("ordinals")
        for (i in 0 until rows.length()) {
            val r = rows.getJSONArray(i)
            assertEquals(r.getInt(0).toString(), r.getString(1), AyyamLogic.ordinal(r.getInt(0)))
        }
    }

    @Test fun countdownDatesMayBeInTheFuture() {
        val ok = vectors.getJSONArray("countdownValid")
        for (i in 0 until ok.length()) {
            val v = ok.getJSONObject(i)
            assertNull(v.toString(), AyyamLogic.check(v.getInt("y"), v.getInt("m"), v.getInt("d"), LocalDate.parse(v.getString("today")), Mode.Countdown))
        }
        val bad = vectors.getJSONArray("countdownInvalid")
        for (i in 0 until bad.length()) {
            val v = bad.getJSONObject(i)
            val want = if (v.getString("error") == "old") AyyamLogic.Problem.Old else AyyamLogic.Problem.Invalid
            assertEquals(v.toString(), want, AyyamLogic.check(v.getInt("y"), v.getInt("m"), v.getInt("d"), LocalDate.parse(v.getString("today")), Mode.Countdown))
        }
        val today = LocalDate.of(2026, 11, 28)
        assertEquals(AyyamLogic.Problem.Future, AyyamLogic.check(2030, 6, 15, today, Mode.Years))
        assertEquals(AyyamLogic.Problem.Future, AyyamLogic.check(2030, 6, 15, today, Mode.Age))
    }

    @Test fun anniversaryCountsTheNthOccurrence() {
        val r = AyyamLogic.describe(LocalDate.of(2017, 12, 12), LocalDate.of(2026, 11, 29), Mode.Years)
        assertEquals(9, r.turning)
        assertEquals(8, r.years)
        assertEquals(13L, r.daysUntil)
    }

    @Test fun oldDataWithoutATypeLoadsAsBirthdays() {
        val text = """{"v":2,"people":[{"id":"a","name":"Old","y":2000,"m":1,"d":1,"tag":2}]}"""
        val data = Store.decode(text)!!
        assertEquals("birthday", data.people[0].type)
        assertEquals(2, data.people[0].tag)
        assertTrue(data.types.isEmpty())
    }

    @Test fun typesAndTypedEntriesRoundTrip() {
        val move = EventType("cmove1", "Moving day", "Date moved", "\u2605", Mode.Years, 4)
        val data = AyyamData(
            listOf(Person("a", "Omar & Lina", 2017, 12, 12, 2, "anniversary"), Person("b", "Beirut", 2024, 1, 18, 4, "cmove1"), Person("c", "Sam", 2020, 9, 9)),
            listOf(move),
        )
        assertEquals(data, Store.decode(Store.encode(data)))
        assertEquals(3, JSONObject(Store.encode(data)).getInt("v"))
    }

    @Test fun anEntryWithAnUnknownTypeFallsBackToBirthday() {
        val text = """{"v":3,"people":[{"id":"a","name":"X","y":2000,"m":1,"d":1,"type":"cgone"}],"types":[]}"""
        assertEquals("birthday", Store.decode(text)!!.people[0].type)
    }

    @Test fun loadingDoesNotJudgeFutureDatesButStillDropsImpossibleOnes() {
        val text = """{"v":3,"people":[
            {"id":"a","name":"Wedding","y":2030,"m":6,"d":1,"type":"cwed1"},
            {"id":"b","name":"Nope","y":2030,"m":2,"d":31,"type":"anniversary"}],
            "types":[{"id":"cwed1","name":"Wedding","label":"Date","icon":"\u2665","mode":"countdown","tag":0}]}"""
        val data = Store.decode(text)
        assertNotNull(data)
        assertEquals(listOf("a"), data!!.people.map { it.id })
    }

    @Test fun badCustomTypesAreDropped() {
        val text = """{"v":3,"people":[],"types":[{"id":"bad id","name":"X"},{"id":"cok1","name":""},{"id":"cfine","name":"Fine","mode":"nonsense"}]}"""
        val data = Store.decode(text)!!
        assertEquals(listOf("cfine"), data.types.map { it.id })
        assertEquals(Mode.Years, data.types[0].mode)
    }

    @Test fun wordingFollowsTheType() {
        val today = LocalDate.of(2026, 11, 29)
        val ann = Person("a", "Omar & Lina", 2017, 12, 12, 2, "anniversary")
        val grad = Person("b", "Rana", 2021, 12, 20, 1, "graduation")
        val sam = Person("c", "Sam", 2020, 9, 9)
        assertEquals("\u2665 Anniversary \u00B7 9th", Strings.rowSub(ann.kind, ann.info(today)))
        assertEquals("\u270E Graduation \u00B7 5 years", Strings.rowSub(grad.kind, grad.info(today)))
        assertEquals("\u273A Birthday \u00B7 Turns 7", Strings.rowSub(sam.kind, sam.info(today)))
        assertEquals("9th anniversary", Strings.heroLine(ann.kind, ann.info(today)))
        assertNull(Strings.wishFor(Types.of("remembrance"), "X"))
        assertEquals("Happy anniversary, Omar! \uD83E\uDD42", Strings.wishFor(ann.kind, "Omar"))
        Types.custom = listOf(EventType("cmove1", "Moving day", "Date moved", "\u2605", Mode.Countdown, 4))
        val move = Person("d", "Beirut", 2027, 3, 1, 4, "cmove1")
        assertEquals("\u2605 Moving day \u00B7 1 Mar", Strings.rowSub(move.kind, move.info(today)))
        assertFalse(move.info(today).isToday)
    }

    @Test fun remindersFollowTheType() {
        val on = ReminderSettings()
        val today = LocalDate.of(2026, 12, 12)
        val ann = Person("a", "Omar & Lina", 2017, 12, 12, 2, "anniversary")
        assertEquals(listOf("Omar & Lina: 9th anniversary today"), Reminders.notices(listOf(ann), today, on).map { it.text })
        val grad = Person("b", "Rana", 2021, 12, 13, 1, "graduation")
        assertEquals(listOf("Rana: graduation, 5 years tomorrow"), Reminders.notices(listOf(grad), today, on).map { it.text })
    }

    @Test fun sortMixesTypesByNextDate() {
        val today = LocalDate.of(2026, 11, 29)
        Types.custom = listOf(EventType("cwed1", "Wedding", "Date", "\u2665", Mode.Countdown, 0))
        val list = listOf(Person("w", "Wedding", 2027, 3, 1, 0, "cwed1"), Person("s", "Sam", 1990, 12, 1), Person("a", "Ann", 2017, 12, 12, 0, "anniversary"))
        assertEquals(listOf("s", "a", "w"), AyyamLogic.sort(list, today).map { it.id })
    }
}
