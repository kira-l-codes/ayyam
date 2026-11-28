package com.kiralcodes.ayyam

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class StoreTest {
    @Test
    fun roundTripKeepsEverything() {
        val data = AyyamData(listOf(Person("a", "Sam \"S\"", 2020, 9, 9, 3), Person("b", "ماما", 1965, 12, 3)))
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
        val text = """{"v":2,"people":[
            {"id":"a","name":"Ok","y":2000,"m":1,"d":1},
            {"id":"b","name":"Bad","y":2001,"m":2,"d":30}]}"""
        val data = Store.decode(text)
        assertNotNull(data)
        assertEquals(listOf("a"), data!!.people.map { it.id })
    }

    @Test
    fun aLeapDayThatExistsIsKept() {
        val text = """{"v":2,"people":[{"id":"a","name":"Leap","y":2000,"m":2,"d":29}]}"""
        assertEquals(1, Store.decode(text)!!.people.size)
    }

    @Test
    fun savedDataFromEarlierVersionsStillLoadsAndExtraFieldsAreIgnored() {
        val text = """{"v":1,"people":[{"id":"a","name":"Old","y":2000,"m":1,"d":1,"color":"#FF6B57"}],"selected":"a","lang":"ar"}"""
        assertEquals(AyyamData(listOf(Person("a", "Old", 2000, 1, 1))), Store.decode(text))
    }
}
