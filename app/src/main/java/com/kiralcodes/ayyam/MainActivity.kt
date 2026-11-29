package com.kiralcodes.ayyam

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import java.time.LocalDateTime

class MainActivity : ComponentActivity() {
    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    /** Android 13 and later: reminders need the user's yes. Asked at most once on its own; the toggle asks again. */
    private fun askForNotifications(force: Boolean) {
        if (Build.VERSION.SDK_INT < 33 || Notifier.canPost(this)) return
        val prefs = getSharedPreferences("ayyam", MODE_PRIVATE)
        if (!force && prefs.getBoolean("rem.asked", false)) return
        prefs.edit().putBoolean("rem.asked", true).apply()
        askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onResume() {
        super.onResume()
        UpdateController.resumed(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContext = applicationContext
        Alarms.scheduleAll(appContext)
        Widgets.updateAll(appContext)
        UpdateController.start(appContext)
        setContent {
            var data by remember { mutableStateOf(Store.load(appContext)) }
            var settings by remember { mutableStateOf(ReminderStore.load(appContext)) }
            var updateAuto by remember { mutableStateOf(UpdateStore.auto(appContext)) }
            fun update(next: AyyamData) {
                data = next
                Store.save(appContext, next)
                Widgets.updateAll(appContext)
                if (settings.active) askForNotifications(force = false)
            }
            AyyamScreen(
                people = data.people,
                now = { LocalDateTime.now() },
                settings = settings,
                updates = UpdateController.state,
                updateAuto = updateAuto,
                onUpdateAuto = { on -> updateAuto = on; UpdateStore.saveAuto(appContext, on) },
                onCheckUpdate = { UpdateController.check(appContext, manual = true) },
                onInstallUpdate = { UpdateController.install(this@MainActivity) },
                onCancelUpdate = { UpdateController.cancelDownload() },
                onSettings = { next ->
                    settings = next
                    ReminderStore.save(appContext, next)
                    Alarms.scheduleAll(appContext)
                    if (next.active) askForNotifications(force = true)
                },
                types = data.types,
                onSaveType = { t ->
                    val exists = data.types.any { it.id == t.id }
                    update(data.copy(types = if (exists) data.types.map { if (it.id == t.id) t else it } else data.types + t))
                },
                onDeleteType = { id ->
                    // A type that entries use cannot be deleted; the screen does not offer it, and this is the second lock.
                    if (data.people.none { it.type == id }) update(data.copy(types = data.types.filter { it.id != id }))
                },
                onSave = { id, name, y, m, d, tag, type ->
                    if (id == null) {
                        val newId = "p" + System.currentTimeMillis().toString(36) + (1000..9999).random()
                        update(data.copy(people = data.people + Person(newId, name, y, m, d, tag, type)))
                    } else {
                        update(data.copy(people = data.people.map { if (it.id == id) it.copy(name = name, y = y, m = m, d = d, tag = tag, type = type) else it }))
                    }
                },
                onDelete = { id -> update(data.copy(people = data.people.filter { it.id != id })) },
            )
        }
    }
}
