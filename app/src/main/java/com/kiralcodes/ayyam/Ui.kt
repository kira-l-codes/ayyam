@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.kiralcodes.ayyam

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Colours from the approved Stitch design "Ayyam Birthday Tracker": greys plus one blue accent. */
object Palette {
    val Bg = Color(0xFFF6F3F5)
    val Card = Color.White
    val Text = Color(0xFF1B1B1D)
    val Muted = Color(0xFF717786)
    val Line = Color(0xFFE4E2E4)
    val Chip = Color(0xFFE4E2E4)
    val Accent = Color(0xFF0058BC)
    val Danger = Color(0xFFBA1A1A)
}

@Composable
fun AyyamScreen(
    people: List<Person>,
    now: () -> LocalDateTime,
    onSave: (id: String?, name: String, y: Int, m: Int, d: Int) -> Unit,
    onDelete: (String) -> Unit,
    settings: ReminderSettings = ReminderSettings(),
    onSettings: (ReminderSettings) -> Unit = {},
    openIdForTest: String? = null,
    editorOpenForTest: Boolean = false,
    settingsOpenForTest: Boolean = false,
    updates: UpdateUiState = UpdateUiState(),
    updateAuto: Boolean = true,
    onUpdateAuto: (Boolean) -> Unit = {},
    onCheckUpdate: () -> Unit = {},
    onInstallUpdate: () -> Unit = {},
    onCancelUpdate: () -> Unit = {},
    currentVersion: String = BuildConfig.VERSION_NAME,
    updatesOpenForTest: Boolean = false,
) {
    var tick by remember { mutableStateOf(now()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            tick = now()
        }
    }
    val today = tick.toLocalDate()
    var openId by remember { mutableStateOf(openIdForTest) }
    var editor by remember { mutableStateOf(editorOpenForTest) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var settingsOpen by remember { mutableStateOf(settingsOpenForTest) }
    var updatesOpen by remember { mutableStateOf(updatesOpenForTest) }
    var laterAtOpen by remember { mutableStateOf(-1) }
    val bannerHidden = laterAtOpen == UpdateController.opens
    val opened = people.firstOrNull { it.id == openId }

    BackHandler(enabled = editor || opened != null || settingsOpen || updatesOpen) {
        if (editor) editor = false else if (opened != null) openId = null else if (updatesOpen) updatesOpen = false else settingsOpen = false
    }

    Box(Modifier.fillMaxSize().background(Palette.Bg)) {
        if (updatesOpen && opened == null) {
            UpdatesScreen(updates, updateAuto, currentVersion, onUpdateAuto, onCheckUpdate, onInstallUpdate, onCancelUpdate, onBack = { updatesOpen = false })
        } else if (settingsOpen && opened == null) {
            NotificationsScreen(people, today, settings, onSettings, onBack = { settingsOpen = false })
        } else if (opened == null) {
            ListScreen(
                people, today, Reminders.summary(settings),
                onOpen = { openId = it }, onAdd = { editingId = null; editor = true }, onNotifications = { settingsOpen = true },
                updates = updates, currentVersion = currentVersion, bannerHidden = bannerHidden,
                onUpdates = { updatesOpen = true },
                onBannerUpdate = { updatesOpen = true; onInstallUpdate() },
                onBannerLater = { laterAtOpen = UpdateController.opens },
            )
        } else {
            DetailScreen(
                p = opened, today = today, now = tick,
                onBack = { openId = null },
                onEdit = { editingId = opened.id; editor = true },
                onDelete = { openId = null; onDelete(opened.id) },
            )
        }
        if (editor) {
            val person = people.firstOrNull { it.id == editingId }
            Editor(
                person = person, today = today,
                onCancel = { editor = false },
                onSave = { name, y, m, d -> onSave(person?.id, name, y, m, d); editor = false },
            )
        }
    }
}

@Composable
private fun ListScreen(
    people: List<Person>, today: LocalDate, reminderSummary: String, onOpen: (String) -> Unit, onAdd: () -> Unit, onNotifications: () -> Unit,
    updates: UpdateUiState, currentVersion: String, bannerHidden: Boolean, onUpdates: () -> Unit, onBannerUpdate: () -> Unit, onBannerLater: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val sorted = remember(people, today) { AyyamLogic.sort(people, today) }
    val q = query.trim()
    val shown = sorted.filter { q.isEmpty() || it.name.contains(q, ignoreCase = true) }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(Strings.title, color = Palette.Text, fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)
                Box(Modifier.size(44.dp).clickable(onClick = onAdd), contentAlignment = Alignment.Center) {
                    Text("+", color = Palette.Accent, fontSize = 32.sp)
                }
            }
        }
        val offer = updates.info
        if (offer != null && updates.phase == UpdatePhase.AVAILABLE && !bannerHidden) {
            item { UpdateBanner(offer, onBannerUpdate, onBannerLater) }
        }
        if (sorted.isEmpty()) {
            item { Empty(onAdd) }
        } else {
            if (sorted.size >= 2) {
                item {
                    Box(Modifier.padding(top = 4.dp, bottom = 8.dp).fillMaxWidth().height(40.dp).clip(RoundedCornerShape(10.dp)).background(Palette.Chip).padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) Text(Strings.search, color = Palette.Muted, fontSize = 17.sp)
                        BasicTextField(
                            value = query, onValueChange = { query = it.take(40) }, singleLine = true,
                            textStyle = TextStyle(color = Palette.Text, fontSize = 17.sp), cursorBrush = SolidColor(Palette.Accent),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            item { Section("Upcoming (${sorted.size})") }
            item {
                Group {
                    if (shown.isEmpty()) {
                        Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(Strings.noMatches, color = Palette.Muted, fontSize = 15.sp)
                        }
                    }
                    shown.forEachIndexed { i, p ->
                        if (i > 0) Divider()
                        PersonRow(p, today) { onOpen(p.id) }
                    }
                }
            }
            item {
                Spacer(Modifier.height(20.dp))
                Group {
                    Row(
                        Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).clickable(onClick = onNotifications).padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(NoticeStrings.title, color = Palette.Text, fontSize = 17.sp)
                        Text("$reminderSummary  \u203A", color = Palette.Muted, fontSize = 17.sp)
                    }
                    Divider()
                    Row(
                        Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).clickable(onClick = onUpdates).padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(UpdateStrings.title, color = Palette.Text, fontSize = 17.sp)
                        val hasUpdate = updates.info != null && updates.phase != UpdatePhase.UP_TO_DATE
                        Text(
                            if (hasUpdate) UpdateStrings.updateAvailable + "  \u203A" else "v$currentVersion  \u203A",
                            color = if (hasUpdate) Palette.Accent else Palette.Muted, fontSize = 17.sp,
                        )
                    }
                }
            }
            item { Text(Strings.footer(sorted.size), color = Palette.Muted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(14.dp)) }
        }
    }
}

@Composable
private fun Empty(onAdd: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 64.dp, start = 24.dp, end = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(Palette.Chip), contentAlignment = Alignment.Center) {
            Text("31", color = Palette.Muted, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
        Text(Strings.emptyTitle, color = Palette.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
        Text(Strings.emptyBody, color = Palette.Muted, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 24.dp))
        Box(Modifier.height(48.dp).clip(RoundedCornerShape(10.dp)).background(Palette.Accent).clickable(onClick = onAdd).padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
            Text(Strings.add, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun Section(text: String) {
    Text(text.uppercase(), color = Palette.Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp, modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 6.dp))
}

@Composable
private fun Group(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(Modifier.fillMaxWidth().shadow(1.dp, shape).clip(shape).background(Palette.Card)) { content() }
}

@Composable
private fun Divider() {
    Box(Modifier.padding(start = 16.dp).fillMaxWidth().height(1.dp).background(Palette.Line))
}

@Composable
private fun Avatar(name: String, size: Int) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(Palette.Chip), contentAlignment = Alignment.Center) {
        Text(Strings.initials(name), color = Palette.Text, fontSize = (size * 0.36f).sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun PersonRow(p: Person, today: LocalDate, onClick: () -> Unit) {
    val info = AyyamLogic.describe(p.birth, today)
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Avatar(p.name, 40)
        Column(Modifier.weight(1f)) {
            Text(p.name, color = Palette.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(Strings.rowSub(info), color = Palette.Muted, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(Strings.due(info), color = if (info.isToday) Palette.Accent else Palette.Muted, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun DetailScreen(p: Person, today: LocalDate, now: LocalDateTime, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val info = AyyamLogic.describe(p.birth, today)
    var armed by remember(p.id) { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("\u2039 ${Strings.back}", color = Palette.Accent, fontSize = 17.sp, modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable(onClick = onBack).padding(vertical = 10.dp, horizontal = 4.dp))
            Text(Strings.edit, color = Palette.Accent, fontSize = 17.sp, modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable(onClick = onEdit).padding(vertical = 10.dp, horizontal = 4.dp))
        }
        Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Avatar(p.name, 84)
            Text(p.name, color = Palette.Text, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
            Text(Strings.years(info.years), color = Palette.Text, fontSize = 44.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp, modifier = Modifier.padding(top = 4.dp))
            Text(Strings.bornLine(p.birth, info), color = Palette.Muted, fontSize = 15.sp, textAlign = TextAlign.Center)
        }
        Section("Age")
        Group {
            KeyValue("Exact age", Strings.exactAge(info))
            Divider(); KeyValue("Days lived", Strings.livedCount(info))
            Divider(); KeyValue("Born on", Strings.weekdayName(info.weekdayBorn))
        }
        Section("Next birthday")
        Group {
            KeyValue("Date", Strings.longDate(info.next))
            Divider(); KeyValue("Day of week", Strings.weekdayName(info.weekdayNext))
            Divider(); KeyValue("Turning", info.turning.toString())
            Divider(); KeyValue("Countdown", countdownText(info, now), accent = info.isToday)
        }
        Spacer(Modifier.height(24.dp))
        Group {
            Box(
                Modifier.fillMaxWidth().height(52.dp).clickable { if (armed) onDelete() else armed = true },
                contentAlignment = Alignment.Center,
            ) {
                Text(if (armed) Strings.deleteAgain else Strings.delete, color = Palette.Danger, fontSize = 17.sp, fontWeight = if (armed) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
}

private fun countdownText(info: AyyamLogic.Info, now: LocalDateTime): String {
    if (info.isToday) return Strings.today
    val zone = ZoneId.systemDefault()
    val ms = Duration.between(now.atZone(zone), info.next.atStartOfDay(zone)).toMillis().coerceAtLeast(0)
    val t = ms / 1000
    return "%dd %02dh %02dm %02ds".format(t / 86400, (t / 3600) % 24, (t / 60) % 60, t % 60)
}

@Composable
private fun KeyValue(label: String, value: String, accent: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = Palette.Text, fontSize = 17.sp)
        Text(
            value, color = if (accent) Palette.Accent else Palette.Muted, fontSize = 17.sp, textAlign = TextAlign.End,
            fontWeight = if (accent) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.weight(1f, fill = false).padding(start = 16.dp),
        )
    }
}

/** A bottom sheet drawn inside the screen, like the web app's. */
@Composable
private fun Editor(person: Person?, today: LocalDate, onCancel: () -> Unit, onSave: (String, Int, Int, Int) -> Unit) {
    var name by remember { mutableStateOf(person?.name ?: "") }
    var date by remember { mutableStateOf(person?.birth) }
    var picking by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    val problem = date?.let { AyyamLogic.check(it.year, it.monthValue, it.dayOfMonth, today) }
    val previewInfo = if (date != null && problem == null) AyyamLogic.describe(date!!, today) else null

    fun submit() {
        val n = name.trim()
        val d = date
        if (n.isEmpty()) { error = Strings.eName; return }
        if (d == null) { error = Strings.eDate; return }
        val bad = AyyamLogic.check(d.year, d.monthValue, d.dayOfMonth, today)
        if (bad != null) { error = Strings.problem(bad); return }
        onSave(n.take(40), d.year, d.monthValue, d.dayOfMonth)
    }

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)).clickable(onClick = onCancel))
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().imePadding().navigationBarsPadding()
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)).background(Palette.Bg)
                .verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        ) {
            Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(Strings.cancel, color = Palette.Accent, fontSize = 17.sp, modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable(onClick = onCancel).padding(vertical = 10.dp, horizontal = 4.dp))
                Text(if (person == null) Strings.newTitle else Strings.editTitle, color = Palette.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(Strings.save, color = Palette.Accent, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable { submit() }.padding(vertical = 10.dp, horizontal = 4.dp))
            }
            Group {
                Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(Strings.name, color = Palette.Text, fontSize = 17.sp, modifier = Modifier.width(120.dp))
                    BasicTextField(
                        value = name, onValueChange = { name = it.take(40) }, singleLine = true,
                        textStyle = TextStyle(color = Palette.Text, fontSize = 17.sp, textAlign = TextAlign.End), cursorBrush = SolidColor(Palette.Accent),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterEnd) {
                                if (name.isEmpty()) Text(Strings.name, color = Palette.Muted, fontSize = 17.sp, textAlign = TextAlign.End)
                                inner()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                Divider()
                Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).clickable { picking = true }.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(Strings.dob, color = Palette.Text, fontSize = 17.sp)
                    Text(date?.let { Strings.longDate(it) } ?: Strings.pick, color = Palette.Accent, fontSize = 17.sp)
                }
            }
            Text(previewInfo?.let { Strings.preview(it) } ?: "", color = Palette.Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 16.dp, top = 14.dp).defaultMinSize(minHeight = 18.dp))
            if (error.isNotEmpty()) {
                Text(error, color = Palette.Danger, fontSize = 15.sp, modifier = Modifier.padding(start = 16.dp, top = 4.dp))
            }
        }
        if (picking) {
            val state = rememberDatePickerState(
                initialSelectedDateMillis = date?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
                yearRange = 1900..today.year,
            )
            MaterialTheme(colorScheme = lightColorScheme(primary = Palette.Accent, onPrimary = Color.White, surface = Color.White, surfaceContainerHigh = Color.White)) {
                DatePickerDialog(
                    onDismissRequest = { picking = false },
                    confirmButton = {
                        TextButton(onClick = {
                            state.selectedDateMillis?.let { date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                            picking = false
                        }) { Text(Strings.ok) }
                    },
                    dismissButton = { TextButton(onClick = { picking = false }) { Text(Strings.cancel) } },
                ) { DatePicker(state = state) }
            }
        }
    }
}

@Composable
private fun NotificationsScreen(
    people: List<Person>, today: LocalDate, settings: ReminderSettings,
    onSettings: (ReminderSettings) -> Unit, onBack: () -> Unit,
) {
    var timeOpen by remember { mutableStateOf(false) }
    val time = Reminders.timeText(settings.hour, settings.minute)
    val first = AyyamLogic.sort(people, today).firstOrNull()
    val name = first?.name ?: "Sarah Jenkins"
    val turning = first?.let { AyyamLogic.describe(it.birth, today).turning } ?: 28
    val sub = settings.enabled

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("\u2039 ${Strings.back}", color = Palette.Accent, fontSize = 17.sp, modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable(onClick = onBack).padding(vertical = 10.dp, horizontal = 4.dp))
        }
        Text(NoticeStrings.title, color = Palette.Text, fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp, modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 12.dp))
        Group {
            ToggleRow(NoticeStrings.reminders, null, settings.enabled, true) { onSettings(settings.copy(enabled = it)) }
            Divider(); ToggleRow(NoticeStrings.onDay, NoticeStrings.onDaySub(time), settings.onDay, sub) { onSettings(settings.copy(onDay = it)) }
            Divider(); ToggleRow(NoticeStrings.dayBefore, NoticeStrings.dayBeforeSub(time), settings.dayBefore, sub) { onSettings(settings.copy(dayBefore = it)) }
            Divider()
            Row(
                Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).clickable(enabled = sub) { timeOpen = true }.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(NoticeStrings.time, color = if (sub) Palette.Text else Palette.Muted, fontSize = 17.sp)
                Text("$time  \u203A", color = Palette.Muted, fontSize = 17.sp)
            }
        }
        Text(NoticeStrings.footnote, color = Palette.Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp))
        Section(NoticeStrings.previews)
        PreviewCard(Reminders.todayText(name, turning), "now")
        Spacer(Modifier.height(10.dp))
        PreviewCard(Reminders.tomorrowText(name, turning), time)
    }
    if (timeOpen) {
        val state = rememberTimePickerState(settings.hour, settings.minute, false)
        AlertDialog(
            onDismissRequest = { timeOpen = false },
            confirmButton = { TextButton(onClick = { onSettings(settings.copy(hour = state.hour, minute = state.minute)); timeOpen = false }) { Text(Strings.ok) } },
            dismissButton = { TextButton(onClick = { timeOpen = false }) { Text(Strings.cancel) } },
            text = { TimePicker(state) },
        )
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String?, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = if (enabled) Palette.Text else Palette.Muted, fontSize = 17.sp)
            if (subtitle != null) Text(subtitle, color = Palette.Muted, fontSize = 13.sp)
        }
        Switch(
            checked = checked, onCheckedChange = onChange, enabled = enabled,
            colors = SwitchDefaults.colors(checkedTrackColor = Palette.Accent, checkedThumbColor = Color.White),
        )
    }
}

@Composable
private fun PreviewCard(text: String, stamp: String) {
    Group {
        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(Palette.Accent), contentAlignment = Alignment.Center) {
                Text("A", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            Column(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(Strings.title, color = Palette.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(stamp, color = Palette.Muted, fontSize = 13.sp)
                }
                Text(text, color = Palette.Muted, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.height(44.dp).clip(RoundedCornerShape(10.dp)).background(Palette.Accent).clickable(onClick = onClick).padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
        Text(text, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun UpdateBanner(info: ReleaseInfo, onUpdate: () -> Unit, onLater: () -> Unit) {
    val line = UpdateLogic.notesLines(info.notes).firstOrNull()
    Column(Modifier.padding(bottom = 12.dp)) {
        Group {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(UpdateStrings.available(info.version), color = Palette.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                if (line != null) Text(line, color = Palette.Muted, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(UpdateStrings.update, onUpdate)
                    Text(UpdateStrings.later, color = Palette.Accent, fontSize = 17.sp, modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable(onClick = onLater).padding(horizontal = 16.dp, vertical = 10.dp))
                }
            }
        }
    }
}

@Composable
private fun UpdatesScreen(
    state: UpdateUiState, auto: Boolean, currentVersion: String, onAuto: (Boolean) -> Unit,
    onCheck: () -> Unit, onInstall: () -> Unit, onCancel: () -> Unit, onBack: () -> Unit,
) {
    val info = state.info
    val showCard = info != null && (state.phase == UpdatePhase.AVAILABLE || state.phase == UpdatePhase.DOWNLOADING ||
        state.phase == UpdatePhase.NEEDS_PERMISSION || state.phase == UpdatePhase.ERROR)
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("\u2039 ${Strings.back}", color = Palette.Accent, fontSize = 17.sp, modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable(onClick = onBack).padding(vertical = 10.dp, horizontal = 4.dp))
        }
        Text(UpdateStrings.title, color = Palette.Text, fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp, modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 12.dp))
        if (showCard && info != null) {
            Group {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(UpdateStrings.versionTitle(info.version), color = Palette.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    Text(UpdateStrings.updateAvailable, color = Palette.Accent, fontSize = 15.sp, modifier = Modifier.padding(top = 2.dp, bottom = 8.dp))
                    UpdateLogic.notesLines(info.notes).forEach { line ->
                        Text("\u2022  $line", color = Palette.Muted, fontSize = 15.sp, modifier = Modifier.padding(vertical = 2.dp))
                    }
                    Spacer(Modifier.height(16.dp))
                    if (state.phase == UpdatePhase.DOWNLOADING) {
                        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Palette.Chip)) {
                            Box(Modifier.fillMaxWidth(UpdateLogic.fraction(state.done, state.total)).height(6.dp).background(Palette.Accent))
                        }
                        Text(UpdateStrings.downloading(state.done, state.total), color = Palette.Muted, fontSize = 15.sp, modifier = Modifier.padding(top = 8.dp))
                        Text(UpdateStrings.cancel, color = Palette.Accent, fontSize = 17.sp, modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable(onClick = onCancel).padding(top = 10.dp, bottom = 4.dp))
                    } else {
                        if (state.phase == UpdatePhase.NEEDS_PERMISSION) {
                            Text(UpdateStrings.allowNote, color = Palette.Text, fontSize = 15.sp, modifier = Modifier.padding(bottom = 12.dp))
                        }
                        PrimaryButton(UpdateStrings.install, onInstall, Modifier.fillMaxWidth())
                    }
                }
            }
            Text(UpdateStrings.confirmNote, color = Palette.Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 8.dp))
            Spacer(Modifier.height(12.dp))
        }
        Group {
            KeyValue(UpdateStrings.currentVersion, currentVersion)
            Divider(); ToggleRow(UpdateStrings.auto, null, auto, true, onAuto)
            Divider()
            Row(
                Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).clickable(onClick = onCheck).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(UpdateStrings.checkNow, color = Palette.Accent, fontSize = 17.sp)
                Text(
                    if (state.phase == UpdatePhase.CHECKING) UpdateStrings.checking else UpdateLogic.lastCheckedText(state.lastCheckedMs, LocalDateTime.now()),
                    color = Palette.Muted, fontSize = 15.sp,
                )
            }
        }
        if (state.phase == UpdatePhase.UP_TO_DATE) {
            Text(UpdateStrings.upToDate, color = Palette.Muted, fontSize = 15.sp, modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp))
        }
        if (state.phase == UpdatePhase.ERROR && state.message.isNotEmpty()) {
            Text(state.message, color = Palette.Danger, fontSize = 15.sp, modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp))
        }
        Text(UpdateStrings.footer, color = Palette.Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp))
    }
}
