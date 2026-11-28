package com.kiralcodes.ayyam

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.graphics.Color
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

private fun LocalDateTime.millis(): Long = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

/** Two alarms: the reminder at the chosen time, and a refresh of the widgets just after midnight. */
object Alarms {
    const val ACTION_NOTIFY = "com.kiralcodes.ayyam.NOTIFY"
    const val ACTION_WIDGETS = "com.kiralcodes.ayyam.WIDGETS"
    const val ACTION_FLIP = "com.kiralcodes.ayyam.FLIP"

    private fun intent(context: Context, action: String, code: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, code, Intent(context, ReminderReceiver::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    /** Inexact on purpose: exact alarms need a special permission, and a reminder a few minutes late is fine. */
    fun scheduleAll(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val now = LocalDateTime.now()
        val settings = ReminderStore.load(context)
        val notify = intent(context, ACTION_NOTIFY, 1)
        if (settings.active) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, Reminders.nextFire(now, settings).millis(), notify)
        } else {
            am.cancel(notify)
        }
        am.setAndAllowWhileIdle(AlarmManager.RTC, Reminders.nextMidnight(now).millis(), intent(context, ACTION_WIDGETS, 2))
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Alarms.ACTION_NOTIFY) Notifier.post(context)
        Widgets.updateAll(context)
        Alarms.scheduleAll(context)
    }
}

object Notifier {
    private const val CHANNEL = "birthdays"

    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun post(context: Context) {
        val settings = ReminderStore.load(context)
        if (!settings.active || !canPost(context)) return
        val notices = Reminders.notices(Store.load(context).people, LocalDate.now(), settings)
        if (notices.isEmpty()) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Birthdays", NotificationManager.IMPORTANCE_DEFAULT))
        notices.forEach { n ->
            val notification = Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(Strings.title)
                .setContentText(n.text)
                .setContentIntent(Widgets.openApp(context))
                .setAutoCancel(true)
                .build()
            manager.notify(n.id, notification)
        }
    }
}

/** A tap on the small widget: turn to the next page. Nothing else, so it stays cheap. */
class FlipReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Alarms.ACTION_FLIP) Widgets.flipNow(context)
    }
}

class SmallWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        Widgets.updateAll(context)
        Alarms.scheduleAll(context)
    }
}

class WideWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        Widgets.updateAll(context)
        Alarms.scheduleAll(context)
    }
}

object Widgets {
    fun openApp(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val today = LocalDate.now()
        val sorted = AyyamLogic.sort(Store.load(context).people, today)
        for (id in manager.getAppWidgetIds(ComponentName(context, SmallWidget::class.java))) {
            manager.updateAppWidget(id, small(context, sorted, today))
        }
        for (id in manager.getAppWidgetIds(ComponentName(context, WideWidget::class.java))) {
            manager.updateAppWidget(id, wide(context, sorted, today))
        }
    }

    private val ink = Color.parseColor("#1F1A17")
    private val muted = Color.parseColor("#7A6E63")
    private val onRed = Color.parseColor("#FFF4E0")
    private val onRedSoft = Color.parseColor("#FFE0D6")

    private fun month(info: AyyamLogic.Info) = info.next.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase(Locale.ENGLISH)

    /** One page of the small widget: a mini calendar page for [person], or the empty note when it is null. */
    fun smallPage(context: Context, person: Person?, today: LocalDate): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_small)
        if (person == null) {
            views.setInt(R.id.root, "setBackgroundResource", R.drawable.widget_bg)
            views.setViewVisibility(R.id.header, View.GONE)
            views.setViewVisibility(R.id.day, View.GONE)
            views.setTextViewText(R.id.name, Strings.widgetEmptyTitle)
            views.setTextViewText(R.id.sub, Strings.widgetEmptyBody)
            views.setTextColor(R.id.name, ink)
            views.setTextColor(R.id.sub, muted)
        } else {
            val info = AyyamLogic.describe(person.birth, today)
            views.setTextViewText(R.id.name, person.name)
            views.setViewVisibility(R.id.day, View.VISIBLE)
            if (info.isToday) {
                views.setInt(R.id.root, "setBackgroundResource", R.drawable.widget_bg_today)
                views.setViewVisibility(R.id.header, View.GONE)
                views.setTextViewText(R.id.day, Strings.today)
                views.setTextViewTextSize(R.id.day, TypedValue.COMPLEX_UNIT_SP, 34f)
                views.setTextViewText(R.id.sub, "Turns ${info.turning}")
                views.setTextColor(R.id.day, onRed)
                views.setTextColor(R.id.name, onRed)
                views.setTextColor(R.id.sub, onRedSoft)
            } else {
                views.setInt(R.id.root, "setBackgroundResource", R.drawable.widget_bg)
                views.setViewVisibility(R.id.header, View.VISIBLE)
                views.setTextViewText(R.id.month, month(info))
                views.setTextViewText(R.id.day, info.next.dayOfMonth.toString())
                views.setTextViewTextSize(R.id.day, TypedValue.COMPLEX_UNIT_SP, 38f)
                views.setTextViewText(R.id.sub, Strings.widgetDue(info) + " \u00B7 Turns ${info.turning}")
                views.setTextColor(R.id.day, ink)
                views.setTextColor(R.id.name, ink)
                views.setTextColor(R.id.sub, muted)
            }
        }
        return views
    }

    /** Whose pages the small widget flips through: everyone whose birthday is today if anyone, otherwise the next three. */
    fun smallPeople(sorted: List<Person>, today: LocalDate): List<Person> {
        val todays = sorted.filter { AyyamLogic.describe(it.birth, today).isToday }
        return if (todays.isNotEmpty()) todays.take(3) else sorted.take(3)
    }

    /**
     * [sorted] is soonest first (see AyyamLogic.sort). With one page it is just that page and a tap opens the app.
     * With more it is a ViewFlipper that turns a page every few seconds while the home screen is on, and a tap turns one now.
     */
    fun small(context: Context, sorted: List<Person>, today: LocalDate): RemoteViews {
        val people = smallPeople(sorted, today)
        if (people.size < 2) {
            val views = smallPage(context, people.firstOrNull(), today)
            views.setOnClickPendingIntent(R.id.root, openApp(context))
            return views
        }
        val views = RemoteViews(context.packageName, R.layout.widget_small_flip)
        for (person in people) views.addView(R.id.flipper, smallPage(context, person, today))
        views.setOnClickPendingIntent(R.id.flip_root, flipIntent(context))
        return views
    }

    private fun flipIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context, 3, Intent(context, FlipReceiver::class.java).setAction(Alarms.ACTION_FLIP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    /** Turns the small widget to its next page right now, without rebuilding it. */
    fun flipNow(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, SmallWidget::class.java))
        val views = RemoteViews(context.packageName, R.layout.widget_small_flip)
        views.showNext(R.id.flipper)
        manager.partiallyUpdateAppWidget(ids, views)
    }

    fun wide(context: Context, sorted: List<Person>, today: LocalDate): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_wide)
        val rows = listOf(
            intArrayOf(R.id.row1, R.id.edge1, R.id.mon1, R.id.day1, R.id.name1, R.id.sub1, R.id.due1),
            intArrayOf(R.id.row2, R.id.edge2, R.id.mon2, R.id.day2, R.id.name2, R.id.sub2, R.id.due2),
            intArrayOf(R.id.row3, R.id.edge3, R.id.mon3, R.id.day3, R.id.name3, R.id.sub3, R.id.due3),
        )
        rows.forEachIndexed { i, r ->
            val p = sorted.getOrNull(i)
            if (p == null) {
                // Keep the row's space unless the list is empty, so two people sit close together like three do.
                views.setViewVisibility(r[0], if (sorted.isEmpty()) View.GONE else View.INVISIBLE)
            } else {
                val info = AyyamLogic.describe(p.birth, today)
                views.setViewVisibility(r[0], View.VISIBLE)
                views.setInt(r[1], "setBackgroundColor", Palette.tag(p.tag).toArgb())
                views.setTextViewText(r[2], month(info))
                views.setTextViewText(r[3], info.next.dayOfMonth.toString())
                views.setTextViewText(r[4], p.name)
                views.setTextViewText(r[5], "Turns ${info.turning}")
                views.setTextViewText(r[6], Strings.widgetDue(info))
                views.setInt(r[6], "setBackgroundResource", if (info.isToday) R.drawable.widget_pill_today else R.drawable.widget_pill)
                views.setTextColor(r[6], if (info.isToday) onRed else ink)
            }
        }
        views.setViewVisibility(R.id.empty, if (sorted.isEmpty()) View.VISIBLE else View.GONE)
        views.setOnClickPendingIntent(R.id.root, openApp(context))
        return views
    }
}
