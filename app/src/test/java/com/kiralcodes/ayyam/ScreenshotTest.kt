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
        Person("a", "Sarah Jenkins", 1996, 12, 2, 1),
        Person("b", "David Chen", 1994, 12, 5, 3),
        Person("c", "Elena Rostova", 2001, 12, 17, 2),
        Person("d", "Marcus Vance", 1985, 1, 9),
        Person("e", "Liam O'Connor", 1991, 11, 28),
    )
    private val clock = LocalDateTime.of(2026, 11, 28, 16, 40, 0)

    private fun show(list: List<Person> = people, open: String? = null, editor: Boolean = false) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            AyyamScreen(
                people = list, now = { clock }, onSave = { _, _, _, _, _, _ -> }, onDelete = {},
                openIdForTest = open, editorOpenForTest = editor,
            )
        }
    }

    @Test fun list() { show(); shoot("01-list") }
    @Test fun listNoToday() { show(people.take(4)); shoot("01b-list-upcoming") }
    @Test fun detail() { show(open = "a"); shoot("02-detail") }
    @Test fun birthdayToday() { show(open = "e"); shoot("03-detail-today") }
    @Test fun emptyState() { show(emptyList()); shoot("04-empty") }
    @Test fun notifications() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            AyyamScreen(
                people = people, now = { clock }, onSave = { _, _, _, _, _, _ -> }, onDelete = {},
                settingsOpenForTest = true,
            )
        }
        shoot("06-notifications")
    }

    private val offer = ReleaseInfo(
        "1.2.0",
        "- Update from inside the app: no more trips to GitHub\n- A banner on the list when a new version is out\n- A new Updates screen with a switch for automatic checks",
        "https://github.com/kira-l-codes/ayyam/releases/download/v1.2.0/app-release.apk", 1_526_784, null,
    )
    private val checked = LocalDateTime.of(2026, 11, 28, 9, 41).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun showUpdates(state: UpdateUiState, name: String, open: Boolean) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            AyyamScreen(
                people = people, now = { clock }, onSave = { _, _, _, _, _, _ -> }, onDelete = {},
                updates = state, currentVersion = "1.1.0", updatesOpenForTest = open,
            )
        }
        shoot(name)
    }

    @Test fun updateBanner() = showUpdates(UpdateUiState(UpdatePhase.AVAILABLE, offer, lastCheckedMs = checked), "10-update-banner", false)
    @Test fun updatesIdle() = showUpdates(UpdateUiState(UpdatePhase.UP_TO_DATE, null, lastCheckedMs = checked), "11-updates-idle", true)
    @Test fun updatesFound() = showUpdates(UpdateUiState(UpdatePhase.AVAILABLE, offer, lastCheckedMs = checked), "12-updates-found", true)
    @Test fun updatesDownloading() = showUpdates(UpdateUiState(UpdatePhase.DOWNLOADING, offer, 838_861, 1_526_784, lastCheckedMs = checked), "13-updates-downloading", true)
    @Test fun updatesNeedPermission() = showUpdates(UpdateUiState(UpdatePhase.NEEDS_PERMISSION, offer, lastCheckedMs = checked), "14-updates-permission", true)

    @Test fun editor() { show(editor = true); shoot("05-editor") }
}
