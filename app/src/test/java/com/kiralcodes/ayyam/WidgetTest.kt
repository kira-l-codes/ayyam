package com.kiralcodes.ayyam

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/** The two widgets, filled in and drawn on the JVM, with a fixed list and a fixed day. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class WidgetTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val today = LocalDate.of(2026, 11, 28)
    private val people = AyyamLogic.sort(
        listOf(
            Person("a", "Sarah Jenkins", 1996, 12, 2),
            Person("b", "David Chen", 1994, 12, 5),
            Person("c", "Elena Rostova", 2001, 12, 17),
            Person("d", "Marcus Vance", 1985, 1, 9),
        ),
        today,
    )

    private fun inflate(views: RemoteViews): View = views.apply(context, FrameLayout(context))

    private fun text(root: View, id: Int) = root.findViewById<TextView>(id).text.toString()

    @Test fun smallShowsTheNearestBirthday() {
        val v = inflate(Widgets.small(context, people, today))
        assertEquals("DEC", text(v, R.id.month))
        assertEquals("2", text(v, R.id.day))
        assertEquals("Sarah Jenkins", text(v, R.id.name))
        assertEquals("In 4 days \u00B7 Turns 30", text(v, R.id.sub))
        assertEquals(View.VISIBLE, v.findViewById<View>(R.id.header).visibility)
    }

    @Test fun smallSaysTodayAndTomorrow() {
        val todayPeople = listOf(Person("a", "Liam", 1991, 11, 28))
        val t = inflate(Widgets.small(context, todayPeople, today))
        assertEquals("Today", text(t, R.id.day))
        assertEquals("Turns 35", text(t, R.id.sub))
        assertEquals(View.GONE, t.findViewById<View>(R.id.header).visibility)
        val tomorrowPeople = listOf(Person("a", "Liam", 1991, 11, 29))
        assertEquals("Tomorrow \u00B7 Turns 35", text(inflate(Widgets.small(context, tomorrowPeople, today)), R.id.sub))
    }

    @Test fun smallWhenEmpty() {
        val v = inflate(Widgets.small(context, emptyList(), today))
        assertEquals("No birthdays yet", text(v, R.id.name))
        assertEquals("Open Ayyam to add one", text(v, R.id.sub))
        assertEquals(View.GONE, v.findViewById<View>(R.id.day).visibility)
    }

    @Test fun wideListsTheNearestThree() {
        val v = inflate(Widgets.wide(context, people, today))
        assertEquals("Sarah Jenkins", text(v, R.id.name1))
        assertEquals("David Chen", text(v, R.id.name2))
        assertEquals("Elena Rostova", text(v, R.id.name3))
        assertEquals("DEC", text(v, R.id.mon2))
        assertEquals("5", text(v, R.id.day2))
        assertEquals("Turns 32", text(v, R.id.sub2))
        assertEquals("In 7 days", text(v, R.id.due2))
        assertEquals(View.GONE, v.findViewById<View>(R.id.empty).visibility)
    }

    @Test fun wideHidesMissingRows() {
        val v = inflate(Widgets.wide(context, people.take(1), today))
        assertEquals(View.VISIBLE, v.findViewById<View>(R.id.row1).visibility)
        assertEquals(View.GONE, v.findViewById<View>(R.id.row2).visibility)
        assertEquals(View.GONE, v.findViewById<View>(R.id.row3).visibility)
        val empty = inflate(Widgets.wide(context, emptyList(), today))
        assertEquals(View.VISIBLE, empty.findViewById<View>(R.id.empty).visibility)
    }

    private val output: File
        get() = File(System.getProperty("screens.dir") ?: "build/outputs/screens").apply { mkdirs() }

    private fun draw(name: String, v: View, wDp: Int, hDp: Int) {
        val d = context.resources.displayMetrics.density
        val pad = (16 * d).toInt()
        val w = (wDp * d).toInt()
        val h = (hDp * d).toInt()
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        v.layout(0, 0, w, h)
        val bitmap = Bitmap.createBitmap(w + pad * 2, h + pad * 2, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#E4D9D4"))
        canvas.translate(pad.toFloat(), pad.toFloat())
        v.draw(canvas)
        FileOutputStream(File(output, "$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun drawSmall() {
        draw("07-widget-small", inflate(Widgets.small(context, people, today)), 160, 160)
        draw("08-widget-small-today", inflate(Widgets.small(context, listOf(Person("e", "Liam O'Connor", 1991, 11, 28)), today)), 160, 160)
        draw("08b-widget-small-empty", inflate(Widgets.small(context, emptyList(), today)), 160, 160)
    }

    @Test fun drawWide() {
        val tagged = people.mapIndexed { i, p -> p.copy(tag = listOf(0, 1, 2, 3)[i]) }
        draw("09-widget-wide", inflate(Widgets.wide(context, tagged, today)), 330, 160)
        val withToday = listOf(Person("t", "Liam O'Connor", 1991, 11, 28, 0)) + tagged.take(2)
        draw("09b-widget-wide-today", inflate(Widgets.wide(context, AyyamLogic.sort(withToday, today), today)), 330, 160)
        draw("09c-widget-wide-empty", inflate(Widgets.wide(context, emptyList(), today)), 330, 160)
    }
}
