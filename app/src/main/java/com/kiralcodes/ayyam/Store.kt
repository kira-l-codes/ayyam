package com.kiralcodes.ayyam

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class Person(
    val id: String,
    val name: String,
    val y: Int,
    val m: Int,
    val d: Int,
    val tag: Int = 0,
) {
    val birth: LocalDate get() = LocalDate.of(y, m, d)
}

/** What the app keeps on the phone. Same shape as the web app's storage. */
data class AyyamData(val people: List<Person> = emptyList())

object Store {
    private const val PREFS = "ayyam"
    private const val KEY = "state"

    fun encode(data: AyyamData): String {
        val people = JSONArray()
        data.people.forEach { p ->
            people.put(JSONObject().put("id", p.id).put("name", p.name).put("y", p.y).put("m", p.m).put("d", p.d).put("tag", p.tag))
        }
        return JSONObject().put("v", 2).put("people", people).toString()
    }

    /** Returns null when the text cannot be read at all. Entries with impossible dates are dropped; extra fields from older versions are ignored. */
    fun decode(text: String?): AyyamData? {
        if (text.isNullOrBlank()) return AyyamData()
        return try {
            val root = JSONObject(text)
            val array = root.optJSONArray("people") ?: JSONArray()
            val people = ArrayList<Person>()
            for (i in 0 until array.length()) {
                val o = array.optJSONObject(i) ?: continue
                val id = o.optString("id", "")
                val name = o.optString("name", "")
                val y = o.optInt("y", -1)
                val m = o.optInt("m", -1)
                val d = o.optInt("d", -1)
                if (id.isEmpty() || !o.has("name")) continue
                if (AyyamLogic.check(y, m, d, LocalDate.of(9999, 12, 31)) != null) continue
                people.add(Person(id, name, y, m, d, o.optInt("tag", 0).coerceIn(0, 4)))
            }
            AyyamData(people)
        } catch (e: Exception) {
            null
        }
    }

    fun load(context: Context): AyyamData {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY, null)
        val data = decode(raw)
        if (data == null) {
            // Keep the unreadable text so nothing is lost silently, and start clean.
            prefs.edit().putString("$KEY.unreadable", raw).remove(KEY).apply()
            return AyyamData()
        }
        return data
    }

    fun save(context: Context, data: AyyamData) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, encode(data)).apply()
    }
}
