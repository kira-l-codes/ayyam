@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.kiralcodes.ayyam

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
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

/** Paper-calendar look: cream pages, dark ink, one tomato red. */
val Display: FontFamily = FontFamily.Serif

object Palette {
    val Bg = Color(0xFFF5EDDD)
    val Paper = Color(0xFFFFFAEE)
    val Card = Paper
    val Text = Color(0xFF1F1A17)
    val Muted = Color(0xFF7A6E63)
    val Line = Color(0xFFE2D6BF)
    val Chip = Color(0xFFEBE0C9)
    val Accent = Color(0xFFD63A22)
    val Danger = Color(0xFFB3261E)
    val Tags = listOf(Color(0xFFD63A22), Color(0xFFF2B134), Color(0xFF8FB996), Color(0xFF5B8DB8), Color(0xFF8C6BB1))
    fun tag(i: Int): Color = Tags[i.coerceIn(0, Tags.size - 1)]
}

@Composable
fun AyyamScreen(
    people: List<Person>,
    now: () -> LocalDateTime,
    onSave: (id: String?, name: String, y: Int, m: Int, d: Int, tag: Int) -> Unit,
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
                onSave = { name, y, m, d, tag -> onSave(person?.id, name, y, m, d, tag); editor = false },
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
    val searching = q.isNotEmpty()
    val shown = if (searching) sorted.filter { it.name.contains(q, ignoreCase = true) } else sorted.drop(1)
    val hero = sorted.firstOrNull()
    val context = LocalContext.current

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 16.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(Strings.title, color = Palette.Text, fontFamily = Display, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Box(Modifier.size(44.dp).clip(CircleShape).background(Palette.Accent).clickable(onClick = onAdd), contentAlignment = Alignment.Center) {
                    Text("+", color = Color.White, fontSize = 28.sp, modifier = Modifier.padding(bottom = 2.dp))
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
            if (hero != null && !searching) {
                item {
                    HeroPage(hero, today, onOpen = { onOpen(hero.id) }, onWish = { shareWishes(context, hero) })
                }
            }
            if (sorted.size >= 2) {
                item {
                    Box(Modifier.padding(top = 16.dp, bottom = 4.dp).fillMaxWidth().height(44.dp).clip(RoundedCornerShape(22.dp)).background(Palette.Chip).padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) Text(Strings.search, color = Palette.Muted, fontSize = 16.sp)
                        BasicTextField(
                            value = query, onValueChange = { query = it.take(40) }, singleLine = true,
                            textStyle = TextStyle(color = Palette.Text, fontSize = 16.sp), cursorBrush = SolidColor(Palette.Accent),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            if (shown.isEmpty() && searching) {
                item { Text(Strings.noMatches, color = Palette.Muted, fontSize = 15.sp, modifier = Modifier.padding(16.dp)) }
            }
            // Grouped by the month of the next birthday: this month first, then each month after.
            val groups = shown.groupBy { AyyamLogic.describe(it.birth, today).next.let { n -> n.year * 12 + n.monthValue } }
            groups.forEach { (key, members) ->
                val sample = AyyamLogic.describe(members.first().birth, today).next
                val label = if (searching) Strings.matches else Strings.monthLabel(sample, today)
                item(key = "h$key") { MonthHeader(label) }
                items(members.size, key = { members[it].id }) { i ->
                    PersonRow(members[i], today) { onOpen(members[i].id) }
                }
                if (searching) return@forEach
            }
            item {
                Spacer(Modifier.height(24.dp))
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

/** The next birthday as one tear-off page. On the day itself the page turns red. */
@Composable
private fun HeroPage(p: Person, today: LocalDate, onOpen: () -> Unit, onWish: () -> Unit) {
    val info = AyyamLogic.describe(p.birth, today)
    val shape = RoundedCornerShape(18.dp)
    val isToday = info.isToday
    val paper = if (isToday) Palette.Accent else Palette.Paper
    val ink = if (isToday) Color(0xFFFFF4E0) else Palette.Text
    Box(Modifier.fillMaxWidth().shadow(3.dp, shape).clip(shape).background(paper).clickable(onClick = onOpen)) {
        if (isToday) Confetti(Modifier.matchParentSize())
        Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 22.dp, start = 20.dp, end = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(if (isToday) Color(0xFF8E2312) else Palette.Line))
                Text(Strings.nextBirthday.uppercase(), color = ink.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.2.sp)
                Box(Modifier.size(10.dp).clip(CircleShape).background(if (isToday) Color(0xFF8E2312) else Palette.Line))
            }
            Text(info.next.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.UK).uppercase(), color = ink.copy(alpha = 0.75f), fontSize = 14.sp, letterSpacing = 3.sp, modifier = Modifier.padding(top = 6.dp))
            Text(info.next.dayOfMonth.toString(), color = ink, fontFamily = Display, fontSize = 96.sp, fontWeight = FontWeight.Bold, lineHeight = 100.sp)
            Text(p.name, color = ink, fontFamily = Display, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(Strings.turns(info.turning), color = ink.copy(alpha = 0.8f), fontFamily = Display, fontStyle = FontStyle.Italic, fontSize = 18.sp, modifier = Modifier.padding(top = 2.dp))
            Spacer(Modifier.height(14.dp))
            if (isToday) {
                Box(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(25.dp)).background(Palette.Paper).clickable(onClick = onWish), contentAlignment = Alignment.Center) {
                    Text(Strings.sendWishes, color = Palette.Accent, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Stamp(Strings.due(info))
            }
        }
    }
}

/** A rubber stamp: a tilted outline with the words inside. */
@Composable
private fun Stamp(text: String) {
    Box(Modifier.rotate(-3f).border(2.dp, Palette.Accent, RoundedCornerShape(6.dp)).padding(horizontal = 14.dp, vertical = 6.dp)) {
        Text(text.uppercase(), color = Palette.Accent, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
    }
}

/** Flat paper cut-outs, scattered the same way every time. */
@Composable
private fun Confetti(modifier: Modifier) {
    val colors = listOf(Color(0xFFF2B134), Color(0xFFFFF4E0), Color(0xFF8FB996), Color(0xFFF7C9BC))
    Canvas(modifier) {
        val rnd = java.util.Random(7)
        repeat(26) { i ->
            val x = rnd.nextFloat() * size.width
            val y = rnd.nextFloat() * size.height
            val s = (6 + rnd.nextInt(9)).dp.toPx()
            rotate(rnd.nextFloat() * 90f, Offset(x, y)) {
                drawRect(colors[i % colors.size].copy(alpha = 0.85f), Offset(x, y), androidx.compose.ui.geometry.Size(s, s * 0.55f))
            }
        }
    }
}

@Composable
private fun MonthHeader(text: String) {
    Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 6.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text.uppercase(), color = Palette.Accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Box(Modifier.padding(start = 10.dp).weight(1f).height(1.dp).background(Palette.Line))
    }
}

@Composable
private fun Empty(onAdd: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().padding(top = 24.dp).shadow(3.dp, shape).clip(shape).background(Palette.Paper).padding(horizontal = 24.dp, vertical = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("?", color = Palette.Line, fontFamily = Display, fontSize = 96.sp, fontWeight = FontWeight.Bold)
        Text(Strings.emptyTitle, color = Palette.Text, fontFamily = Display, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
        Text(Strings.emptyBody, color = Palette.Muted, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 24.dp))
        Box(Modifier.height(52.dp).clip(RoundedCornerShape(26.dp)).background(Palette.Accent).clickable(onClick = onAdd).padding(horizontal = 28.dp), contentAlignment = Alignment.Center) {
            Text(Strings.add, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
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
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(Palette.Paper).clickable(onClick = onClick).height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(64.dp).padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(info.next.dayOfMonth.toString(), color = Palette.Text, fontFamily = Display, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp)
            Text(Strings.weekdayName(info.weekdayNext).take(3).uppercase(), color = Palette.Muted, fontSize = 11.sp, letterSpacing = 1.sp)
        }
        Box(Modifier.width(1.dp).fillMaxHeight().padding(vertical = 10.dp).background(Palette.Line))
        Column(Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(p.name, color = Palette.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(Strings.turns(info.turning), color = Palette.Muted, fontFamily = Display, fontStyle = FontStyle.Italic, fontSize = 15.sp)
        }
        Text(Strings.due(info), color = if (info.isToday) Palette.Accent else Palette.Muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(end = 12.dp))
        Box(Modifier.width(8.dp).fillMaxHeight().background(Palette.tag(p.tag)))
    }
}

@Composable
private fun DetailScreen(p: Person, today: LocalDate, now: LocalDateTime, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val info = AyyamLogic.describe(p.birth, today)
    var armed by remember(p.id) { mutableStateOf(false) }
    val context = LocalContext.current
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("\u2039 ${Strings.back}", color = Palette.Accent, fontSize = 17.sp, modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable(onClick = onBack).padding(vertical = 10.dp, horizontal = 4.dp))
            Text(Strings.edit, color = Palette.Accent, fontSize = 17.sp, modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable(onClick = onEdit).padding(vertical = 10.dp, horizontal = 4.dp))
        }
        Column(Modifier.fillMaxWidth().shadow(3.dp, shape).clip(shape).background(Palette.Paper).padding(vertical = 22.dp, horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(info.years.toString(), color = Palette.Text, fontFamily = Display, fontSize = 84.sp, fontWeight = FontWeight.Bold, lineHeight = 88.sp)
            Text(if (info.years == 1) "year old" else "years old", color = Palette.Muted, fontSize = 14.sp, letterSpacing = 2.sp)
            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(Palette.tag(p.tag)))
                Text(p.name, color = Palette.Text, fontFamily = Display, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(start = 10.dp))
            }
            Text(Strings.bornLine(p.birth, info), color = Palette.Muted, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
        }
        MonthHeader(Strings.nextBirthday)
        Text(Strings.longDate(info.next) + " \u00B7 " + Strings.weekdayName(info.weekdayNext) + " \u00B7 " + Strings.turns(info.turning), color = Palette.Text, fontSize = 16.sp, modifier = Modifier.padding(start = 4.dp, bottom = 10.dp))
        if (info.isToday) {
            Text(Strings.today, color = Palette.Accent, fontFamily = Display, fontSize = 32.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        } else {
            val zone = ZoneId.systemDefault()
            val t = (Duration.between(now.atZone(zone), info.next.atStartOfDay(zone)).toMillis().coerceAtLeast(0)) / 1000
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tile((t / 86400).toString(), "days", Modifier.weight(1f))
                Tile("%02d".format((t / 3600) % 24), "hours", Modifier.weight(1f))
                Tile("%02d".format((t / 60) % 60), "min", Modifier.weight(1f))
                Tile("%02d".format(t % 60), "sec", Modifier.weight(1f))
            }
        }
        MonthHeader("Life in numbers")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tile(Strings.livedCount(info).removeSuffix(" days"), "days lived", Modifier.weight(1f), small = true)
            Tile(Strings.weekdayName(info.weekdayBorn), "born on", Modifier.weight(1f), small = true)
            Tile(info.daysUntil.toString(), "days to go", Modifier.weight(1f), small = true)
        }
        Text(Strings.exactAge(info), color = Palette.Muted, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
        Spacer(Modifier.height(24.dp))
        Box(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(27.dp)).background(Palette.Accent).clickable { shareWishes(context, p) }, contentAlignment = Alignment.Center) {
            Text(Strings.sendWishes, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.fillMaxWidth().padding(top = 10.dp).height(50.dp).clip(RoundedCornerShape(25.dp)).border(1.5.dp, Palette.Line, RoundedCornerShape(25.dp)).clickable(onClick = onEdit), contentAlignment = Alignment.Center) {
            Text(Strings.edit, color = Palette.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
        Box(Modifier.fillMaxWidth().padding(top = 6.dp).height(48.dp).clickable { if (armed) onDelete() else armed = true }, contentAlignment = Alignment.Center) {
            Text(if (armed) Strings.deleteAgain else Strings.delete, color = Palette.Danger, fontSize = 15.sp, fontWeight = if (armed) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
}

@Composable
private fun Tile(value: String, label: String, modifier: Modifier, small: Boolean = false) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(Palette.Paper).padding(vertical = if (small) 12.dp else 14.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Palette.Text, fontFamily = Display, fontSize = if (small) 20.sp else 28.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(label, color = Palette.Muted, fontSize = 12.sp, maxLines = 1)
    }
}

/** The system share sheet with a ready message; the user picks the app. */
private fun shareWishes(context: android.content.Context, p: Person) {
    val first = p.name.trim().split(Regex("\\s+")).firstOrNull().orEmpty()
    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(android.content.Intent.EXTRA_TEXT, Strings.wishText(first))
    }
    val chooser = android.content.Intent.createChooser(send, Strings.sendWishes).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    try { context.startActivity(chooser) } catch (_: Exception) { }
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
private fun Editor(person: Person?, today: LocalDate, onCancel: () -> Unit, onSave: (String, Int, Int, Int, Int) -> Unit) {
    var tag by remember { mutableStateOf(person?.tag ?: 0) }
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
        onSave(n.take(40), d.year, d.monthValue, d.dayOfMonth, tag)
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
            Text(Strings.colour, color = Palette.Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 16.dp, top = 14.dp))
            Row(Modifier.padding(start = 16.dp, top = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Palette.Tags.forEachIndexed { i, c ->
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).background(c).then(if (i == tag) Modifier.border(3.dp, Palette.Text, CircleShape) else Modifier).clickable { tag = i },
                    )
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
