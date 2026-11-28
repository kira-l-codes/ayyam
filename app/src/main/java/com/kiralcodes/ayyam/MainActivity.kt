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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContext = applicationContext
        setContent {
            var data by remember { mutableStateOf(Store.load(appContext)) }
            fun update(next: AyyamData) {
                data = next
                Store.save(appContext, next)
            }
            AyyamScreen(
                people = data.people,
                now = { LocalDateTime.now() },
                onSave = { id, name, y, m, d ->
                    if (id == null) {
                        val newId = "p" + System.currentTimeMillis().toString(36) + (1000..9999).random()
                        update(AyyamData(data.people + Person(newId, name, y, m, d)))
                    } else {
                        update(AyyamData(data.people.map { if (it.id == id) it.copy(name = name, y = y, m = m, d = d) else it }))
                    }
                },
                onDelete = { id -> update(AyyamData(data.people.filter { it.id != id })) },
            )
        }
    }
}
