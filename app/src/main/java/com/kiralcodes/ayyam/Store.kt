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
    val color: Int,
) {
    val birth: LocalDate get() = LocalDate.of(y, m, d)
}

/** What the app keeps on the phone. Same shape as the web app's storage. */
data class AyyamData(
    val people: List<Person> = emptyList(),
    val selected: String? = null,
    val lang: String? = null,
)

object Store {
    private const val PREFS = "ayyam"
    private const val KEY = "state"

    /** Same six colours as the web app (the Stitch design palette). */
    val palette = listOf(0xFFE11D48.toInt(), 0xFFF59E0B.toInt(), 0xFF4A40E0.toInt(), 0xFF059669.toInt(), 0xFFDB2777.toInt(), 0xFF0284C7.toInt())

    fun encode(data: AyyamData): String {
        val people = JSONArray()
        data.people.forEach { p ->
            people.put(
                JSONObject().put("id", p.id).put("name", p.name).put("y", p.y).put("m", p.m).put("d", p.d)
                    .put("color", "#%06X".format(p.color and 0xFFFFFF)),
            )
        }
        val out = JSONObject().put("v", 1).put("people", people)
        out.put("selected", data.selected ?: JSONObject.NULL)
        out.put("lang", data.lang ?: JSONObject.NULL)
        return out.toString()
    }

    /** Returns null when the text cannot be read at all. Entries with impossible dates are dropped. */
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
                val color = parseColor(o.optString("color", ""))
                people.add(Person(id, name, y, m, d, color))
            }
            val lang = root.optString("lang", "").takeIf { it == "ar" || it == "en" }
            val selected = root.optString("selected", "").takeIf { it.isNotEmpty() && it != "null" }
            AyyamData(people, selected, lang)
        } catch (e: Exception) {
            null
        }
    }

    private fun parseColor(s: String): Int =
        if (Regex("#[0-9A-Fa-f]{6}").matches(s)) (0xFF000000 or s.substring(1).toLong(16)).toInt() else palette[0]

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
