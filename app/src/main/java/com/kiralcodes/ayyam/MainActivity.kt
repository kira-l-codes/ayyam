package com.kiralcodes.ayyam

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import java.time.LocalDateTime
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContext = applicationContext
        setContent {
            var data by remember { mutableStateOf(Store.load(appContext)) }
            val lang = data.lang ?: if (Locale.getDefault().language == "ar") "ar" else "en"
            fun update(next: AyyamData) {
                data = next
                Store.save(appContext, next)
            }
            AyyamScreen(
                ui = AyyamUi(data.people, data.selected, lang),
                now = { LocalDateTime.now() },
                onSelect = { update(data.copy(selected = it)) },
                onToggleLang = { update(data.copy(lang = if (lang == "ar") "en" else "ar")) },
                onSave = { id, name, y, m, d ->
                    if (id == null) {
                        val newId = "p" + System.currentTimeMillis().toString(36) + (1000..9999).random()
                        val color = Store.palette[data.people.size % Store.palette.size]
                        update(data.copy(people = data.people + Person(newId, name, y, m, d, color), selected = newId))
                    } else {
                        update(data.copy(people = data.people.map { if (it.id == id) it.copy(name = name, y = y, m = m, d = d) else it }, selected = id))
                    }
                },
                onDelete = { id ->
                    val rest = data.people.filter { it.id != id }
                    update(data.copy(people = rest, selected = if (data.selected == id) rest.firstOrNull()?.id else data.selected))
                },
            )
        }
    }
}
