package com.kiralcodes.ayyam

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** How a type of occasion counts. Age = "turns N", Years = the Nth time or N years since, Countdown = the date only. */
enum class Mode(val id: String) {
    Age("age"), Years("years"), Countdown("countdown");

    companion object {
        fun of(id: String?): Mode = entries.firstOrNull { it.id == id } ?: Years
    }
}

/** A type of occasion: the four built in, or one the user made. */
data class EventType(
    val id: String,
    val name: String,
    val label: String,
    val icon: String,
    val mode: Mode,
    val tag: Int,
    val ordinal: Boolean = false,
    val builtin: Boolean = false,
)

object Types {
    val builtin = listOf(
        EventType("birthday", "Birthday", "Date of birth", "\u273A", Mode.Age, 0, builtin = true),
        EventType("anniversary", "Anniversary", "Anniversary date", "\u2665", Mode.Years, 2, ordinal = true, builtin = true),
        EventType("graduation", "Graduation", "Graduation date", "\u270E", Mode.Years, 1, builtin = true),
        EventType("remembrance", "Remembrance", "Date", "\u2727", Mode.Years, 3, builtin = true),
    )
    val icons = listOf("\u2605", "\u2302", "\u2708", "\u2709", "\u2764", "\u2731", "\u265B", "\u2740", "\u2600", "\u263E", "\u266B", "\u2691")

    /** The types the user made. Set whenever the data is loaded or saved, so widgets and reminders see them too. */
    @Volatile var custom: List<EventType> = emptyList()

    fun all(): List<EventType> = builtin + custom
    fun of(id: String): EventType = all().firstOrNull { it.id == id } ?: builtin[0]
}

data class Person(
    val id: String,
    val name: String,
    val y: Int,
    val m: Int,
    val d: Int,
    val tag: Int = 0,
    val type: String = "birthday",
) {
    val birth: LocalDate get() = LocalDate.of(y, m, d)
    val kind: EventType get() = Types.of(type)
    fun info(today: LocalDate): AyyamLogic.Info = AyyamLogic.describe(birth, today, kind.mode)
}

/** What the app keeps on the phone. Same shape as the web app's storage. */
data class AyyamData(val people: List<Person> = emptyList(), val types: List<EventType> = emptyList())

object Store {
    private const val PREFS = "ayyam"
    private const val KEY = "state"

    fun encode(data: AyyamData): String {
        val people = JSONArray()
        data.people.forEach { p ->
            people.put(JSONObject().put("id", p.id).put("name", p.name).put("y", p.y).put("m", p.m).put("d", p.d).put("tag", p.tag).put("type", p.type))
        }
        val types = JSONArray()
        data.types.forEach { t ->
            types.put(JSONObject().put("id", t.id).put("name", t.name).put("label", t.label).put("icon", t.icon).put("mode", t.mode.id).put("tag", t.tag))
        }
        return JSONObject().put("v", 3).put("people", people).put("types", types).toString()
    }

    private fun decodeType(o: JSONObject): EventType? {
        val id = o.optString("id", "")
        val name = o.optString("name", "").trim()
        if (!Regex("^c[a-z0-9]{3,20}$").matches(id) || name.isEmpty()) return null
        val label = o.optString("label", "").trim().ifEmpty { "Date" }
        val icon = o.optString("icon", "").ifEmpty { Types.icons[0] }
        return EventType(id, name.take(24), label.take(24), icon.take(2), Mode.of(o.optString("mode", "years")), o.optInt("tag", 0).coerceIn(0, 4))
    }

    /** Returns null when the text cannot be read at all. Entries with impossible dates are dropped; extra fields from older versions are ignored, and an entry with no type is a birthday. */
    fun decode(text: String?): AyyamData? {
        if (text.isNullOrBlank()) return AyyamData()
        return try {
            val root = JSONObject(text)
            val typeArray = root.optJSONArray("types") ?: JSONArray()
            val customs = ArrayList<EventType>()
            for (i in 0 until typeArray.length()) {
                val t = typeArray.optJSONObject(i)?.let { decodeType(it) } ?: continue
                if (customs.none { it.id == t.id }) customs.add(t)
            }
            val known = Types.builtin + customs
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
                val type = known.firstOrNull { it.id == o.optString("type", "birthday") } ?: Types.builtin[0]
                if (AyyamLogic.check(y, m, d, LocalDate.of(9999, 12, 31), type.mode) != null) continue
                people.add(Person(id, name, y, m, d, o.optInt("tag", 0).coerceIn(0, 4), type.id))
            }
            AyyamData(people, customs)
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
            Types.custom = emptyList()
            return AyyamData()
        }
        Types.custom = data.types
        return data
    }

    fun save(context: Context, data: AyyamData) {
        Types.custom = data.types
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, encode(data)).apply()
    }
}
