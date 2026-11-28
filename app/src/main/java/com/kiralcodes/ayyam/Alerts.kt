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
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

private fun LocalDateTime.millis(): Long = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

/** Two alarms: the reminder at the chosen time, and a refresh of the widgets just after midnight. */
object Alarms {
    const val ACTION_NOTIFY = "com.kiralcodes.ayyam.NOTIFY"
    const val ACTION_WIDGETS = "com.kiralcodes.ayyam.WIDGETS"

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

    /** [sorted] is soonest first (see AyyamLogic.sort). */
    fun small(context: Context, sorted: List<Person>, today: LocalDate): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_small)
        val first = sorted.firstOrNull()
        if (first == null) {
            views.setTextViewText(R.id.name, Strings.widgetEmptyTitle)
            views.setTextViewText(R.id.due, "")
            views.setTextViewText(R.id.sub, Strings.widgetEmptyBody)
        } else {
            val info = AyyamLogic.describe(first.birth, today)
            views.setTextViewText(R.id.name, first.name)
            views.setTextViewText(R.id.due, Strings.due(info))
            views.setTextViewText(R.id.sub, Strings.widgetSub(info))
        }
        views.setOnClickPendingIntent(R.id.root, openApp(context))
        return views
    }

    fun wide(context: Context, sorted: List<Person>, today: LocalDate): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_wide)
        val rows = listOf(
            Triple(R.id.row1, R.id.name1, Pair(R.id.sub1, R.id.due1)),
            Triple(R.id.row2, R.id.name2, Pair(R.id.sub2, R.id.due2)),
            Triple(R.id.row3, R.id.name3, Pair(R.id.sub3, R.id.due3)),
        )
        rows.forEachIndexed { i, (row, name, ids) ->
            val p = sorted.getOrNull(i)
            if (p == null) {
                views.setViewVisibility(row, android.view.View.GONE)
            } else {
                val info = AyyamLogic.describe(p.birth, today)
                views.setViewVisibility(row, android.view.View.VISIBLE)
                views.setTextViewText(name, p.name)
                views.setTextViewText(ids.first, Strings.widgetSub(info))
                views.setTextViewText(ids.second, Strings.due(info))
            }
        }
        views.setViewVisibility(R.id.empty, if (sorted.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE)
        views.setOnClickPendingIntent(R.id.root, openApp(context))
        return views
    }
}
