@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.kiralcodes.ayyam

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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
    onSave: (id: String?, name: String, y: Int, m: Int, d: Int, tag: Int, type: String) -> Unit,
    onDelete: (String) -> Unit,
    types: List<EventType> = emptyList(),
    onSaveType: (EventType) -> Unit = {},
    onDeleteType: (String) -> Unit = {},
    settings: ReminderSettings = ReminderSettings(),
    onSettings: (ReminderSettings) -> Unit = {},
    openIdForTest: String? = null,
    editorOpenForTest: Boolean = false,
    typeEditorOpenForTest: Boolean = false,
    filterForTest: String? = null,
    heroIndexForTest: Int = 0,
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
    // The widgets and reminders read the same list from storage; here it is set from what the screen was given.
    Types.custom = types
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
    var filter by remember { mutableStateOf(filterForTest) }
    var heroIndex by remember { mutableStateOf(heroIndexForTest) }
    val bannerHidden = laterAtOpen == UpdateController.opens
    val opened = people.firstOrNull { it.id == openId }

    BackHandler(enabled = editor || opened != null || settingsOpen || updatesOpen) {
        if (editor) editor = false else if (opened != null) openId = null else if (updatesOpen) updatesOpen = false else settingsOpen = false
    }

    val screen = when {
        updatesOpen && opened == null -> "updates"
        settingsOpen && opened == null -> "settings"
        opened == null -> "list"
        else -> "detail:" + opened.id
    }

    Box(Modifier.fillMaxSize().background(Palette.Bg)) {
        // Screens slide in from the right when you go deeper and slide away to the right when you come back.
        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                if (targetState != "list") {
                    (slideInHorizontally(tween(300)) { it / 4 } + fadeIn(tween(300))) togetherWith fadeOut(tween(200))
                } else {
                    fadeIn(tween(300)) togetherWith (slideOutHorizontally(tween(300)) { it / 4 } + fadeOut(tween(250)))
                }
            },
            label = "screen",
        ) { key ->
            when {
                key == "updates" ->
                    UpdatesScreen(updates, updateAuto, currentVersion, onUpdateAuto, onCheckUpdate, onInstallUpdate, onCancelUpdate, onBack = { updatesOpen = false })
                key == "settings" ->
                    NotificationsScreen(people, today, settings, onSettings, onBack = { settingsOpen = false })
                key == "list" ->
                    ListScreen(
                        people, today, Reminders.summary(settings),
                        filter = filter, onFilter = { filter = it; heroIndex = 0 }, heroIndex = heroIndex, onHeroIndex = { heroIndex = it },
                        onOpen = { openId = it }, onAdd = { editingId = null; editor = true }, onNotifications = { settingsOpen = true },
                        updates = updates, currentVersion = currentVersion, bannerHidden = bannerHidden,
                        onUpdates = { updatesOpen = true },
                        onBannerUpdate = { updatesOpen = true; onInstallUpdate() },
                        onBannerLater = { laterAtOpen = UpdateController.opens },
                    )
                key.startsWith("detail:") -> {
                    val p = people.firstOrNull { it.id == key.removePrefix("detail:") }
                    if (p != null) {
                        DetailScreen(
                            p = p, today = today, now = tick,
                            onBack = { openId = null },
                            onEdit = { editingId = p.id; editor = true },
                            onDelete = { openId = null; onDelete(p.id) },
                        )
                    }
                }
            }
        }
        if (editor) {
            val person = people.firstOrNull { it.id == editingId }
            Editor(
                person = person, today = today, types = Types.all(), people = people,
                startType = person?.type ?: filter?.takeIf { f -> Types.all().any { it.id == f } } ?: "birthday",
                typeEditorOpenForTest = typeEditorOpenForTest,
                onSaveType = onSaveType, onDeleteType = onDeleteType,
                onCancel = { editor = false },
                onSave = { name, y, m, d, tag, type -> onSave(person?.id, name, y, m, d, tag, type); editor = false },
            )
        }
    }
}

@Composable
private fun ListScreen(
    people: List<Person>, today: LocalDate, reminderSummary: String,
    filter: String?, onFilter: (String?) -> Unit, heroIndex: Int, onHeroIndex: (Int) -> Unit,
    onOpen: (String) -> Unit, onAdd: () -> Unit, onNotifications: () -> Unit,
    updates: UpdateUiState, currentVersion: String, bannerHidden: Boolean, onUpdates: () -> Unit, onBannerUpdate: () -> Unit, onBannerLater: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val sorted = remember(people, today) { AyyamLogic.sort(people, today) }
    val usedTypes = Types.all().filter { t -> sorted.any { it.type == t.id } }
    val active = filter?.takeIf { f -> sorted.any { it.type == f } }
    val pool = if (active != null) sorted.filter { it.type == active } else sorted
    val q = query.trim()
    val searching = q.isNotEmpty()
    val shown = if (searching) pool.filter { it.name.contains(q, ignoreCase = true) } else pool
    val heroes = pool.take(5)
    val context = LocalContext.current
    val seen = remember { HashSet<String>() }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 16.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(Strings.title, color = Palette.Text, fontFamily = Display, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                val src = remember { MutableInteractionSource() }
                Box(Modifier.pressScale(src).size(44.dp).clip(CircleShape).background(Palette.Accent).clickable(interactionSource = src, indication = null, onClick = onAdd), contentAlignment = Alignment.Center) {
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
            if (heroes.isNotEmpty() && !searching) {
                item {
                    HeroPager(heroes, heroIndex, today, showNext = active == null, onIndex = onHeroIndex, onOpen = onOpen, onWish = { shareWishes(context, it) })
                }
            }
            if (usedTypes.size >= 2) {
                item {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip("${Strings.allChip} ${sorted.size}", active == null) { onFilter(null) }
                        usedTypes.forEach { t ->
                            Chip("${t.icon} ${t.name} ${sorted.count { it.type == t.id }}", active == t.id) { onFilter(if (active == t.id) null else t.id) }
                        }
                    }
                }
            }
            if (sorted.size >= 2) {
                item {
                    Box(Modifier.padding(top = 12.dp, bottom = 4.dp).fillMaxWidth().height(44.dp).clip(RoundedCornerShape(22.dp)).background(Palette.Chip).padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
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
            // Grouped by the month of the next occasion: this month first, then each month after.
            val groups = shown.groupBy { p -> p.info(today).next.let { n -> n.year * 12 + n.monthValue } }
            var rowIndex = 0
            groups.forEach { (key, members) ->
                val sample = members.first().info(today).next
                val label = if (searching) Strings.matches else Strings.monthLabel(sample, today)
                item(key = "h$key") { MonthHeader(label) }
                val startAt = rowIndex
                items(members.size, key = { members[it].id }) { i ->
                    val p = members[i]
                    Rise(id = "$active|${p.id}", index = startAt + i, seen = seen) { PersonRow(p, today) { onOpen(p.id) } }
                }
                rowIndex += members.size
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

/** Presses make things shrink a little, so a tap always feels answered. */
@Composable
private fun Modifier.pressScale(source: MutableInteractionSource, to: Float = 0.96f): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) to else 1f, tween(120), label = "press")
    return this.graphicsLayer { scaleX = scale; scaleY = scale }
}

/** A row rises into place, one after another. Rows already seen (scrolled back into view) do not play it again. */
@Composable
private fun Rise(id: String, index: Int, seen: MutableSet<String>, content: @Composable () -> Unit) {
    val progress = remember(id) { Animatable(if (id in seen) 1f else 0f) }
    LaunchedEffect(id) {
        if (progress.value < 1f) progress.animateTo(1f, tween(380, delayMillis = index.coerceAtMost(9) * 45))
        seen.add(id)
    }
    Box(Modifier.graphicsLayer { alpha = progress.value; translationY = (1f - progress.value) * 14.dp.toPx() }) { content() }
}

@Composable
private fun Chip(text: String, on: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    val bg by animateColorAsState(if (on) Palette.Accent else Palette.Chip, tween(200), label = "chipBg")
    val src = remember { MutableInteractionSource() }
    Box(
        Modifier.pressScale(src, 0.94f).clip(RoundedCornerShape(20.dp)).background(bg)
            .clickable(enabled = enabled, interactionSource = src, indication = null, onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text, color = (if (on) Color.White else Palette.Text).copy(alpha = if (enabled) 1f else 0.45f), fontSize = 14.sp,
            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1,
        )
    }
}

/** The next few occasions as a stack of tear-off pages: swipe, or use the arrows and dots, and the page turns. */
@Composable
private fun HeroPager(
    items: List<Person>, index: Int, today: LocalDate, showNext: Boolean,
    onIndex: (Int) -> Unit, onOpen: (String) -> Unit, onWish: (Person) -> Unit,
) {
    val n = items.size
    val idx = if (index in 0 until n) index else 0
    var drag by remember { mutableStateOf(0f) }
    fun go(to: Int) { if (n > 1) onIndex(((to % n) + n) % n) }
    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier.fillMaxWidth().pointerInput(n, idx) {
                detectHorizontalDragGestures(
                    onDragStart = { drag = 0f },
                    onDragEnd = { if (drag < -80f) go(idx + 1) else if (drag > 80f) go(idx - 1) },
                    onHorizontalDrag = { _, dx -> drag += dx },
                )
            },
        ) {
            AnimatedContent(
                targetState = idx,
                transitionSpec = {
                    val forward = targetState > initialState || (initialState == n - 1 && targetState == 0)
                    val sign = if (forward) 1 else -1
                    (slideInHorizontally(tween(320)) { sign * it / 3 } + fadeIn(tween(320)) + scaleIn(tween(320), initialScale = 0.94f)) togetherWith
                        (slideOutHorizontally(tween(260)) { -sign * it / 3 } + fadeOut(tween(200)) + scaleOut(tween(260), targetScale = 0.94f))
                },
                label = "hero",
            ) { i ->
                val p = items.getOrNull(i) ?: items[0]
                HeroPage(p, today, label = if (i == 0 && showNext) Strings.nextLabel else null, onOpen = { onOpen(p.id) }, onWish = { onWish(p) })
            }
        }
        if (n > 1) {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                PagerArrow("\u2039") { go(idx - 1) }
                Row(Modifier.padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(n) { i ->
                        val w by animateDpAsState(if (i == idx) 22.dp else 8.dp, tween(250), label = "dot")
                        val c by animateColorAsState(if (i == idx) Palette.Accent else Palette.Line, tween(250), label = "dotc")
                        Box(Modifier.width(w).height(8.dp).clip(RoundedCornerShape(4.dp)).background(c).clickable { go(i) })
                    }
                }
                PagerArrow("\u203A") { go(idx + 1) }
            }
        }
    }
}

@Composable
private fun PagerArrow(glyph: String, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    Box(
        Modifier.pressScale(src, 0.88f).size(34.dp).shadow(1.dp, CircleShape).clip(CircleShape).background(Palette.Paper)
            .clickable(interactionSource = src, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(glyph, color = Palette.Accent, fontSize = 24.sp, modifier = Modifier.padding(bottom = 2.dp)) }
}

/** One occasion as a tear-off page. On the day itself the page turns red. */
@Composable
private fun HeroPage(p: Person, today: LocalDate, label: String?, onOpen: () -> Unit, onWish: () -> Unit) {
    val t = p.kind
    val info = p.info(today)
    val shape = RoundedCornerShape(18.dp)
    val isToday = info.isToday
    val paper = if (isToday) Palette.Accent else Palette.Paper
    val ink = if (isToday) Color(0xFFFFF4E0) else Palette.Text
    val canWish = Strings.wishFor(t, "x") != null
    val src = remember { MutableInteractionSource() }
    Box(Modifier.fillMaxWidth().pressScale(src, 0.98f).shadow(3.dp, shape).clip(shape).background(paper).clickable(interactionSource = src, indication = null, onClick = onOpen)) {
        if (isToday) Confetti(Modifier.matchParentSize())
        Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 22.dp, start = 20.dp, end = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(if (isToday) Color(0xFF8E2312) else Palette.Line))
                Text(
                    (t.icon + " " + (if (label != null) "$label \u00B7 " else "") + t.name).uppercase(), color = ink.copy(alpha = 0.7f), fontSize = 12.sp,
                    fontWeight = FontWeight.Medium, letterSpacing = 1.2.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false).padding(horizontal = 8.dp),
                )
                Box(Modifier.size(10.dp).clip(CircleShape).background(if (isToday) Color(0xFF8E2312) else Palette.Line))
            }
            Text(info.next.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.UK).uppercase(), color = ink.copy(alpha = 0.75f), fontSize = 14.sp, letterSpacing = 3.sp, modifier = Modifier.padding(top = 6.dp))
            Text(info.next.dayOfMonth.toString(), color = ink, fontFamily = Display, fontSize = 96.sp, fontWeight = FontWeight.Bold, lineHeight = 100.sp)
            Text(p.name, color = ink, fontFamily = Display, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(Strings.heroLine(t, info), color = ink.copy(alpha = 0.8f), fontFamily = Display, fontStyle = FontStyle.Italic, fontSize = 18.sp, modifier = Modifier.padding(top = 2.dp))
            Spacer(Modifier.height(14.dp))
            if (isToday && canWish) {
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

/** Flat paper cut-outs, scattered the same way every time, drifting a little. */
@Composable
private fun Confetti(modifier: Modifier) {
    val colors = listOf(Color(0xFFF2B134), Color(0xFFFFF4E0), Color(0xFF8FB996), Color(0xFFF7C9BC))
    val drift by rememberInfiniteTransition(label = "confetti").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "drift",
    )
    Canvas(modifier) {
        val rnd = java.util.Random(7)
        repeat(26) { i ->
            val x = rnd.nextFloat() * size.width
            val y = rnd.nextFloat() * size.height - drift * (3 + (i % 4) * 2).dp.toPx()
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
    val info = p.info(today)
    val src = remember { MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).pressScale(src, 0.985f).clip(RoundedCornerShape(14.dp)).background(Palette.Paper)
            .clickable(interactionSource = src, indication = null, onClick = onClick).height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(64.dp).padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(info.next.dayOfMonth.toString(), color = Palette.Text, fontFamily = Display, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp)
            Text(Strings.weekdayName(info.weekdayNext).take(3).uppercase(), color = Palette.Muted, fontSize = 11.sp, letterSpacing = 1.sp)
        }
        Box(Modifier.width(1.dp).fillMaxHeight().padding(vertical = 10.dp).background(Palette.Line))
        Column(Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(p.name, color = Palette.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(Strings.rowSub(p.kind, info), color = Palette.Muted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(Strings.due(info), color = if (info.isToday) Palette.Accent else Palette.Muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(end = 12.dp))
        Box(Modifier.width(8.dp).fillMaxHeight().background(Palette.tag(p.tag)))
    }
}

@Composable
private fun DetailScreen(p: Person, today: LocalDate, now: LocalDateTime, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val t = p.kind
    val info = p.info(today)
    var armed by remember(p.id) { mutableStateOf(false) }
    val context = LocalContext.current
    val shape = RoundedCornerShape(18.dp)
    val canWish = Strings.wishFor(t, "x") != null
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("\u2039 ${Strings.back}", color = Palette.Accent, fontSize = 17.sp, modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable(onClick = onBack).padding(vertical = 10.dp, horizontal = 4.dp))
            Text(Strings.edit, color = Palette.Accent, fontSize = 17.sp, modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable(onClick = onEdit).padding(vertical = 10.dp, horizontal = 4.dp))
        }
        Column(Modifier.fillMaxWidth().shadow(3.dp, shape).clip(shape).background(Palette.Paper).padding(vertical = 22.dp, horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text((t.icon + " " + t.name).uppercase(), color = Palette.Muted, fontSize = 12.sp, letterSpacing = 1.5.sp)
            when (t.mode) {
                Mode.Countdown -> {
                    if (info.isToday) {
                        Text(Strings.today, color = Palette.Accent, fontFamily = Display, fontSize = 64.sp, fontWeight = FontWeight.Bold, lineHeight = 72.sp)
                    } else {
                        Text(info.daysUntil.toString(), color = Palette.Text, fontFamily = Display, fontSize = 84.sp, fontWeight = FontWeight.Bold, lineHeight = 88.sp)
                        Text(if (info.daysUntil == 1L) "day to go" else "days to go", color = Palette.Muted, fontSize = 14.sp, letterSpacing = 2.sp)
                    }
                }
                else -> {
                    Text(info.years.toString(), color = Palette.Text, fontFamily = Display, fontSize = 84.sp, fontWeight = FontWeight.Bold, lineHeight = 88.sp)
                    val unit = if (t.mode == Mode.Age) (if (info.years == 1) "year old" else "years old") else (if (info.years == 1) "year" else "years")
                    Text(unit, color = Palette.Muted, fontSize = 14.sp, letterSpacing = 2.sp)
                }
            }
            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(Palette.tag(p.tag)))
                Text(p.name, color = Palette.Text, fontFamily = Display, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(start = 10.dp))
            }
            val subLine = when (t.mode) {
                Mode.Age -> Strings.bornLine(p.birth, info)
                Mode.Years -> "${t.label}: ${Strings.weekdayName(info.weekdayBorn)}, ${Strings.longDate(p.birth)}"
                Mode.Countdown -> (if (p.birth.isAfter(today)) "Starts " else "Since ") + "${Strings.weekdayName(info.weekdayBorn)}, ${Strings.longDate(p.birth)}"
            }
            Text(subLine, color = Palette.Muted, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
        }
        MonthHeader(if (t.mode == Mode.Age) Strings.nextBirthday else "Next " + t.name.lowercase())
        Text(
            Strings.longDate(info.next) + " \u00B7 " + Strings.weekdayName(info.weekdayNext) + (if (t.mode == Mode.Countdown) "" else " \u00B7 " + Strings.count(t, info)),
            color = Palette.Text, fontSize = 16.sp, modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
        )
        if (info.isToday) {
            Text(Strings.today, color = Palette.Accent, fontFamily = Display, fontSize = 32.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        } else {
            val zone = ZoneId.systemDefault()
            val secs = (Duration.between(now.atZone(zone), info.next.atStartOfDay(zone)).toMillis().coerceAtLeast(0)) / 1000
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tile((secs / 86400).toString(), "days", Modifier.weight(1f))
                Tile("%02d".format((secs / 3600) % 24), "hours", Modifier.weight(1f))
                Tile("%02d".format((secs / 60) % 60), "min", Modifier.weight(1f))
                Tile("%02d".format(secs % 60), "sec", Modifier.weight(1f))
            }
        }
        if (t.mode != Mode.Countdown) {
            MonthHeader(if (t.mode == Mode.Age) "Life in numbers" else "Since")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tile(Strings.livedCount(info).removeSuffix(" days"), if (t.mode == Mode.Age) "days lived" else "days since", Modifier.weight(1f), small = true)
                Tile(Strings.weekdayName(info.weekdayBorn), if (t.mode == Mode.Age) "born on" else "weekday", Modifier.weight(1f), small = true)
                Tile(info.daysUntil.toString(), "days to go", Modifier.weight(1f), small = true)
            }
            Text(Strings.exactAge(info), color = Palette.Muted, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
        }
        Spacer(Modifier.height(24.dp))
        if (canWish) {
            val src = remember { MutableInteractionSource() }
            Box(
                Modifier.fillMaxWidth().pressScale(src).height(54.dp).clip(RoundedCornerShape(27.dp)).background(Palette.Accent)
                    .clickable(interactionSource = src, indication = null) { shareWishes(context, p) },
                contentAlignment = Alignment.Center,
            ) {
                Text(Strings.sendWishes, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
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

/** The system share sheet with a ready message; the user picks the app. Only types with a greeting (birthday, anniversary, graduation) have one. */
private fun shareWishes(context: android.content.Context, p: Person) {
    val first = p.name.trim().split(Regex("\\s+")).firstOrNull().orEmpty()
    val text = Strings.wishFor(p.kind, first) ?: return
    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(android.content.Intent.EXTRA_TEXT, text)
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
private fun Editor(
    person: Person?, today: LocalDate, types: List<EventType>, people: List<Person>, startType: String, typeEditorOpenForTest: Boolean,
    onSaveType: (EventType) -> Unit, onDeleteType: (String) -> Unit,
    onCancel: () -> Unit, onSave: (String, Int, Int, Int, Int, String) -> Unit,
) {
    var typeId by remember { mutableStateOf(startType) }
    val kind = types.firstOrNull { it.id == typeId } ?: Types.builtin[0]
    var tag by remember { mutableStateOf(person?.tag ?: kind.tag) }
    var tagTouched by remember { mutableStateOf(person != null) }
    var name by remember { mutableStateOf(person?.name ?: "") }
    var date by remember { mutableStateOf(person?.birth) }
    var picking by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var typeSheet by remember { mutableStateOf(typeEditorOpenForTest) }
    var editingType by remember { mutableStateOf<EventType?>(null) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }

    val problem = date?.let { AyyamLogic.check(it.year, it.monthValue, it.dayOfMonth, today, kind.mode) }
    val previewInfo = if (date != null && problem == null) AyyamLogic.describe(date!!, today, kind.mode) else null

    fun submit() {
        val n = name.trim()
        val d = date
        if (n.isEmpty()) { error = Strings.eName; return }
        if (d == null) { error = Strings.eDate; return }
        val bad = AyyamLogic.check(d.year, d.monthValue, d.dayOfMonth, today, kind.mode)
        if (bad != null) { error = Strings.problem(bad); return }
        onSave(n.take(40), d.year, d.monthValue, d.dayOfMonth, tag, kind.id)
    }

    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible = shown, enter = fadeIn(tween(220)), exit = fadeOut(tween(150))) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)).clickable(onClick = onCancel))
        }
        AnimatedVisibility(
            visible = shown, modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(tween(260)) { it / 3 } + fadeIn(tween(220)), exit = slideOutVertically(tween(180)) { it / 3 } + fadeOut(tween(150)),
        ) {
            Column(
                Modifier.fillMaxWidth().imePadding().navigationBarsPadding()
                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)).background(Palette.Bg)
                    .verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            ) {
                Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(Strings.cancel, color = Palette.Accent, fontSize = 17.sp, modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable(onClick = onCancel).padding(vertical = 10.dp, horizontal = 4.dp))
                    Text(if (person == null) Strings.newTitle else Strings.editTitle, color = Palette.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text(Strings.save, color = Palette.Accent, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable { submit() }.padding(vertical = 10.dp, horizontal = 4.dp))
                }
                Text(Strings.typeLabel, color = Palette.Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    types.forEach { t ->
                        Chip("${t.icon} ${t.name}", t.id == typeId) {
                            typeId = t.id
                            if (!tagTouched) tag = t.tag
                            error = ""
                        }
                    }
                    Box(
                        Modifier.clip(RoundedCornerShape(20.dp)).border(1.5.dp, Palette.Muted, RoundedCornerShape(20.dp))
                            .clickable { editingType = null; typeSheet = true }.padding(horizontal = 14.dp, vertical = 8.dp),
                    ) { Text(Strings.newTypeChip, color = Palette.Muted, fontSize = 14.sp) }
                }
                Spacer(Modifier.height(14.dp))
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
                        Text(kind.label, color = Palette.Text, fontSize = 17.sp, modifier = Modifier.weight(1f, fill = false))
                        Text(date?.let { Strings.longDate(it) } ?: Strings.pick, color = Palette.Accent, fontSize = 17.sp, modifier = Modifier.padding(start = 12.dp))
                    }
                }
                Text(Strings.colour, color = Palette.Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 16.dp, top = 14.dp))
                Row(Modifier.padding(start = 16.dp, top = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Palette.Tags.forEachIndexed { i, c ->
                        Box(
                            Modifier.size(36.dp).clip(CircleShape).background(c).then(if (i == tag) Modifier.border(3.dp, Palette.Text, CircleShape) else Modifier).clickable { tag = i; tagTouched = true },
                        )
                    }
                }
                if (!kind.builtin) {
                    Text(Strings.editType, color = Palette.Accent, fontSize = 16.sp, modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable { editingType = kind; typeSheet = true }.padding(start = 16.dp, top = 12.dp))
                }
                Text(previewInfo?.let { Strings.previewFor(kind, it) } ?: "", color = Palette.Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 16.dp, top = 14.dp).defaultMinSize(minHeight = 18.dp))
                if (error.isNotEmpty()) {
                    Text(error, color = Palette.Danger, fontSize = 15.sp, modifier = Modifier.padding(start = 16.dp, top = 4.dp))
                }
            }
        }
        if (picking) {
            val state = rememberDatePickerState(
                initialSelectedDateMillis = date?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
                yearRange = 1900..(if (kind.mode == Mode.Countdown) today.year + 30 else today.year),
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
        if (typeSheet) {
            val existing = editingType
            TypeEditor(
                existing = existing,
                used = existing != null && people.any { it.type == existing.id },
                otherNames = types.filter { it.id != existing?.id }.map { it.name.lowercase() },
                onCancel = { typeSheet = false },
                onSave = { t ->
                    onSaveType(t)
                    typeId = t.id
                    if (!tagTouched) tag = t.tag
                    typeSheet = false
                },
                onDelete = {
                    val id = existing?.id
                    if (id != null) { onDeleteType(id); if (typeId == id) typeId = "birthday" }
                    typeSheet = false
                },
            )
        }
    }
}

/** Make or change a type of occasion: name, date label, how it counts, icon and colour. */
@Composable
private fun TypeEditor(
    existing: EventType?, used: Boolean, otherNames: List<String>,
    onCancel: () -> Unit, onSave: (EventType) -> Unit, onDelete: () -> Unit,
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var label by remember { mutableStateOf(existing?.label ?: "") }
    var mode by remember { mutableStateOf(existing?.mode ?: Mode.Years) }
    var icon by remember { mutableStateOf(existing?.icon ?: Types.icons[0]) }
    var tag by remember { mutableStateOf(existing?.tag ?: 0) }
    var error by remember { mutableStateOf("") }

    fun submit() {
        val n = name.trim().take(24)
        if (n.isEmpty()) { error = Strings.eTypeName; return }
        if (n.lowercase() in otherNames) { error = Strings.eTypeClash; return }
        val id = existing?.id ?: ("c" + System.currentTimeMillis().toString(36))
        onSave(EventType(id, n, label.trim().take(24).ifEmpty { "Date" }, icon, if (used) existing!!.mode else mode, tag))
    }

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)).clickable(onClick = onCancel))
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().imePadding().navigationBarsPadding()
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)).background(Palette.Bg)
                .verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        ) {
            Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Back", color = Palette.Accent, fontSize = 17.sp, modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable(onClick = onCancel).padding(vertical = 10.dp, horizontal = 4.dp))
                Text(if (existing == null) Strings.newType else Strings.editType, color = Palette.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(Strings.save, color = Palette.Accent, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable { submit() }.padding(vertical = 10.dp, horizontal = 4.dp))
            }
            Group {
                TypeField(Strings.name, name, "Moving day") { name = it.take(24) }
                Divider()
                TypeField(Strings.dateLabel, label, "Date") { label = it.take(24) }
            }
            Text(Strings.countAs, color = Palette.Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Mode.entries.forEach { m -> Chip(Strings.modeName(m), m == mode, enabled = !used || m == mode) { mode = m } }
            }
            Text(Strings.modeNote(mode), color = Palette.Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp))
            Text(Strings.iconLabel, color = Palette.Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Types.icons.forEach { ic -> Chip(ic, ic == icon) { icon = ic } }
            }
            Text(Strings.colour, color = Palette.Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 16.dp, top = 14.dp))
            Row(Modifier.padding(start = 16.dp, top = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Palette.Tags.forEachIndexed { i, c ->
                    Box(Modifier.size(36.dp).clip(CircleShape).background(c).then(if (i == tag) Modifier.border(3.dp, Palette.Text, CircleShape) else Modifier).clickable { tag = i })
                }
            }
            if (error.isNotEmpty()) Text(error, color = Palette.Danger, fontSize = 15.sp, modifier = Modifier.padding(start = 16.dp, top = 10.dp))
            if (existing != null) {
                if (used) {
                    Text(Strings.typeInUse, color = Palette.Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp))
                } else {
                    Box(Modifier.fillMaxWidth().padding(top = 8.dp).height(48.dp).clickable(onClick = onDelete), contentAlignment = Alignment.Center) {
                        Text(Strings.deleteType, color = Palette.Danger, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun TypeField(label: String, value: String, placeholder: String, onChange: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Palette.Text, fontSize = 17.sp, modifier = Modifier.width(120.dp))
        BasicTextField(
            value = value, onValueChange = onChange, singleLine = true,
            textStyle = TextStyle(color = Palette.Text, fontSize = 17.sp, textAlign = TextAlign.End), cursorBrush = SolidColor(Palette.Accent),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterEnd) {
                    if (value.isEmpty()) Text(placeholder, color = Palette.Muted, fontSize = 17.sp, textAlign = TextAlign.End)
                    inner()
                }
            },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun NotificationsScreen(
    people: List<Person>, today: LocalDate, settings: ReminderSettings,
    onSettings: (ReminderSettings) -> Unit, onBack: () -> Unit,
) {
    var timeOpen by remember { mutableStateOf(false) }
    val time = Reminders.timeText(settings.hour, settings.minute)
    val first = AyyamLogic.sort(people, today).firstOrNull { it.type == "birthday" }
    val name = first?.name ?: "Sarah Jenkins"
    val turning = first?.let { it.info(today).turning } ?: 28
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
