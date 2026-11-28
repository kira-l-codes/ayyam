package com.kiralcodes.ayyam

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDateTime

/**
 * The screens, drawn on the JVM and saved as PNGs, so the layout can be looked at without a phone.
 * Fixed people and a fixed clock: nothing here depends on the day the tests run.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val output: File
        get() = File(System.getProperty("screens.dir") ?: "build/outputs/screens").apply { mkdirs() }

    private fun shoot(name: String) {
        compose.mainClock.advanceTimeBy(2_000)
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        FileOutputStream(File(output, "$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val people = listOf(
        Person("a", "Sam", 2020, 9, 9, Store.palette[0]),
        Person("b", "ماما", 1965, 12, 3, Store.palette[1]),
        Person("c", "Lidya", 2000, 2, 29, Store.palette[2]),
        Person("d", "Samy", 1999, 11, 28, Store.palette[3]),
    )
    private val clock = LocalDateTime.of(2026, 11, 28, 16, 40, 0)

    @Test fun editorWithPreview() { show("a", "en", editor = true); shoot("06-editor-en") }

    private fun show(selected: String?, lang: String, list: List<Person> = people, at: LocalDateTime = clock, editor: Boolean = false) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            AyyamScreen(
                ui = AyyamUi(list, selected, lang), now = { at },
                onSelect = {}, onToggleLang = {}, onSave = { _, _, _, _, _, _ -> }, onDelete = {},
                editorOpenForTest = editor,
            )
        }
    }

    @Test fun englishHero() { show("a", "en"); shoot("01-hero-en") }
    @Test fun arabicHero() { show("b", "ar"); shoot("02-hero-ar") }
    @Test fun birthdayToday() { show("d", "en"); shoot("03-birthday") }
    @Test fun emptyState() { show(null, "ar", emptyList()); shoot("04-empty") }
    @Test fun editor() { show("a", "ar", editor = true); shoot("05-editor") }
}
