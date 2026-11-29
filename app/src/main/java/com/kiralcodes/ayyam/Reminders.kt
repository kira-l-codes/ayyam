package com.kiralcodes.ayyam

import android.content.Context
import java.time.LocalDate
import java.time.LocalDateTime

/** What the user chose on the Notifications screen. */
data class ReminderSettings(
    val enabled: Boolean = true,
    val onDay: Boolean = true,
    val dayBefore: Boolean = true,
    val hour: Int = 9,
    val minute: Int = 0,
) {
    /** True when a reminder can actually fire. */
    val active: Boolean get() = enabled && (onDay || dayBefore)
}

/** Reminder rules. Pure functions: "now" and "today" are always passed in. */
object Reminders {
    data class Notice(val personId: String, val kind: String, val text: String) {
        val id: Int get() = (personId + ":" + kind).hashCode()
    }

    fun todayText(name: String, turning: Int) = "$name turns $turning today"
    fun tomorrowText(name: String, turning: Int) = "$name turns $turning tomorrow"

    /** The notification wording follows the type: "Sam turns 7 today", "Omar & Lina: 9th anniversary today". */
    fun line(p: Person, info: AyyamLogic.Info, whenText: String): String {
        val t = p.kind
        return when (t.mode) {
            Mode.Age -> "${p.name} turns ${info.turning} $whenText"
            Mode.Years -> if (t.ordinal) "${p.name}: ${AyyamLogic.ordinal(info.turning)} ${t.name.lowercase()} $whenText"
                          else "${p.name}: ${t.name.lowercase()}, ${Strings.years(info.turning)} $whenText"
            Mode.Countdown -> "${p.name}: ${t.name.lowercase()} $whenText"
        }
    }

    /** The notifications that belong to [today]: birthdays today, and birthdays tomorrow. */
    fun notices(people: List<Person>, today: LocalDate, s: ReminderSettings): List<Notice> {
        if (!s.active) return emptyList()
        val out = ArrayList<Notice>()
        for (p in AyyamLogic.sort(people, today)) {
            val info = p.info(today)
            if (s.onDay && info.isToday) out.add(Notice(p.id, "day", line(p, info, "today")))
            if (s.dayBefore && info.daysUntil == 1L) out.add(Notice(p.id, "before", line(p, info, "tomorrow")))
        }
        return out
    }

    /** The next time the reminder should go off, strictly after [now]. */
    fun nextFire(now: LocalDateTime, s: ReminderSettings): LocalDateTime {
        val t = now.toLocalDate().atTime(s.hour, s.minute)
        return if (t.isAfter(now)) t else t.plusDays(1)
    }

    /** One minute past midnight: when the widgets move on to the next day. */
    fun nextMidnight(now: LocalDateTime): LocalDateTime = now.toLocalDate().plusDays(1).atTime(0, 1)

    fun timeText(hour: Int, minute: Int): String {
        val h12 = if (hour % 12 == 0) 12 else hour % 12
        return "%d:%02d %s".format(h12, minute, if (hour < 12) "AM" else "PM")
    }

    fun summary(s: ReminderSettings) = if (s.active) "On \u00B7 ${timeText(s.hour, s.minute)}" else "Off"
}

object ReminderStore {
    private const val PREFS = "ayyam"

    fun load(context: Context): ReminderSettings {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val d = ReminderSettings()
        return ReminderSettings(
            enabled = p.getBoolean("rem.enabled", d.enabled),
            onDay = p.getBoolean("rem.onDay", d.onDay),
            dayBefore = p.getBoolean("rem.dayBefore", d.dayBefore),
            hour = p.getInt("rem.hour", d.hour).coerceIn(0, 23),
            minute = p.getInt("rem.minute", d.minute).coerceIn(0, 59),
        )
    }

    fun save(context: Context, s: ReminderSettings) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("rem.enabled", s.enabled).putBoolean("rem.onDay", s.onDay).putBoolean("rem.dayBefore", s.dayBefore)
            .putInt("rem.hour", s.hour).putInt("rem.minute", s.minute).apply()
    }
}
