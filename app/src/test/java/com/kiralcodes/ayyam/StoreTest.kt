package com.kiralcodes.ayyam

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class StoreTest {
    @Test
    fun roundTripKeepsEverything() {
        val data = AyyamData(
            people = listOf(Person("a", "Sam \"S\"", 2020, 9, 9, 0xFFFF6B57.toInt()), Person("b", "ماما", 1965, 12, 3, 0xFFFFC93C.toInt())),
            selected = "b",
            lang = "ar",
        )
        assertEquals(data, Store.decode(Store.encode(data)))
    }

    @Test
    fun emptyStorageIsAFreshStart() {
        assertEquals(AyyamData(), Store.decode(null))
        assertEquals(AyyamData(), Store.decode(""))
    }

    @Test
    fun unreadableTextIsReportedNotSwallowed() {
        assertNull(Store.decode("{not json"))
    }

    @Test
    fun impossibleDatesAreDroppedAndTheRestStay() {
        val text = """{"v":1,"people":[
            {"id":"a","name":"Ok","y":2000,"m":1,"d":1,"color":"#FF6B57"},
            {"id":"b","name":"Bad","y":2001,"m":2,"d":30,"color":"#FF6B57"}],"selected":"b","lang":"en"}"""
        val data = Store.decode(text)
        assertNotNull(data)
        assertEquals(listOf("a"), data!!.people.map { it.id })
    }

    @Test
    fun aLeapDayThatExistsIsKept() {
        val text = """{"v":1,"people":[{"id":"a","name":"Leap","y":2000,"m":2,"d":29,"color":"#1FB5A8"}]}"""
        assertEquals(1, Store.decode(text)!!.people.size)
    }

    @Test
    fun unknownLanguageFallsBackToNone() {
        assertNull(Store.decode("""{"v":1,"people":[],"lang":"fr"}""")!!.lang)
    }
}
