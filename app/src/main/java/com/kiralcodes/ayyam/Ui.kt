package com.kiralcodes.ayyam

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.CompositionLocalProvider
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object Palette {
    val Cream = Color(0xFFFFF4DF)
    val Paper = Color(0xFFFFFBF2)
    val Ink = Color(0xFF2B2118)
    val Muted = Color(0xFF7A6A58)
    val Coral = Color(0xFFFF6B57)
    val Sun = Color(0xFFFFC93C)
    val Teal = Color(0xFF1FB5A8)
    val Error = Color(0xFFB3261E)
}

/** Everything the screen needs, so a screenshot test can feed it fixed state. */
data class AyyamUi(
    val people: List<Person>,
    val selected: String?,
    val lang: String,
)

@Composable
fun AyyamScreen(
    ui: AyyamUi,
    now: () -> LocalDateTime,
    onSelect: (String) -> Unit,
    onToggleLang: () -> Unit,
    onSave: (id: String?, name: String, y: Int, m: Int, d: Int) -> Unit,
    onDelete: (String) -> Unit,
    editorOpenForTest: Boolean = false,
) {
    val s = remember(ui.lang) { Strings(ui.lang) }
    val dir = if (ui.lang == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
    var tick by remember { mutableStateOf(now()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            tick = now()
        }
    }
    val today = tick.toLocalDate()
    var editor by remember { mutableStateOf(editorOpenForTest) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var armed by remember { mutableStateOf<String?>(null) }

    val sorted = remember(ui.people, today) { AyyamLogic.sort(ui.people, today) }
    val selected = ui.people.firstOrNull { it.id == ui.selected } ?: sorted.firstOrNull()

    CompositionLocalProvider(LocalLayoutDirection provides dir) {
        Box(Modifier.fillMaxSize().background(Palette.Cream)) {
            Blobs()
            LazyColumn(
                Modifier.fillMaxSize().statusBarsPadding(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { TopBar(s, onToggleLang) }
                item {
                    if (selected == null) {
                        EmptyCard(s) { editingId = null; editor = true }
                    } else {
                        Hero(s, selected, today, tick)
                    }
                }
                if (sorted.isNotEmpty()) {
                    item {
                        Text(
                            s.people.uppercase(s.locale), color = Palette.Muted, fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp, letterSpacing = 0.6.sp, modifier = Modifier.padding(start = 4.dp, top = 14.dp),
                        )
                    }
                }
                items(sorted, key = { it.id }) { p ->
                    PersonCard(
                        s = s, p = p, today = today, selected = p.id == selected?.id, armed = armed == p.id,
                        onTap = { armed = null; onSelect(p.id) },
                        onEdit = { editingId = p.id; editor = true },
                        onDelete = { if (armed == p.id) { armed = null; onDelete(p.id) } else armed = p.id },
                    )
                }
            }
            if (selected != null && AyyamLogic.describe(selected.birth, today).isToday) {
                androidx.compose.runtime.key(selected.id, today) { Confetti() }
            }
            Fab(
                s.add,
                Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(22.dp),
            ) { editingId = null; editor = true }
        }

        if (editor) {
            val person = ui.people.firstOrNull { it.id == editingId }
            Editor(
                s = s, person = person, today = today,
                onCancel = { editor = false },
                onSave = { name, y, m, d -> onSave(person?.id, name, y, m, d); editor = false },
            )
        }
    }
}

@Composable
private fun Blobs() {
    Canvas(Modifier.fillMaxSize()) {
        drawCircle(Palette.Sun.copy(alpha = 0.55f), radius = 160.dp.toPx(), center = Offset(size.width + 10.dp.toPx(), -40.dp.toPx()))
        drawCircle(Color(0xFFBDEFE9).copy(alpha = 0.55f), radius = 130.dp.toPx(), center = Offset(-30.dp.toPx(), size.height * 0.72f))
        drawCircle(Color(0xFFFFC9BF).copy(alpha = 0.55f), radius = 90.dp.toPx(), center = Offset(size.width * 0.8f, size.height + 10.dp.toPx()))
    }
}

@Composable
private fun TopBar(s: Strings, onToggleLang: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).rotate(-6f).clip(RoundedCornerShape(13.dp)).background(Palette.Coral),
                contentAlignment = Alignment.Center,
            ) { Text("أ", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.size(10.dp))
            Text(s.brand, color = Palette.Ink, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
        Box(
            Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onToggleLang)
                .border(2.dp, Palette.Ink, RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 7.dp),
        ) {
            Text(s.switchLang, color = Palette.Ink, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Hero(s: Strings, p: Person, today: LocalDate, now: LocalDateTime) {
    val info = AyyamLogic.describe(p.birth, today)
    val tint = Color(p.color)
    val progress = remember(p.id) { Animatable(0f) }
    LaunchedEffect(p.id, info.progress) { progress.animateTo(info.progress, tween(1400)) }

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp)).background(Palette.Paper)
            .background(tint.copy(alpha = 0.22f)).padding(horizontal = 18.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.clip(RoundedCornerShape(50)).background(tint).padding(horizontal = 16.dp, vertical = 6.dp)) {
            Text(p.name, color = Palette.Ink, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.padding(top = 14.dp).widthIn(max = 300.dp).fillMaxWidth(0.78f).aspectRatio(1f), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 16.dp.toPx()
                val inset = stroke / 2f + 6.dp.toPx()
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                drawArc(Palette.Ink.copy(alpha = 0.08f), 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                val sweep = 360f * progress.value
                drawArc(tint, -90f, sweep, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                val radius = arcSize.width / 2f
                val a = (-90f + sweep) * (PI.toFloat() / 180f)
                val c = Offset(size.width / 2f + radius * cos(a), size.height / 2f + radius * sin(a))
                drawCircle(Palette.Ink, radius = 6.dp.toPx(), center = c, style = Fill)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(info.years.toString(), color = Palette.Ink, fontSize = 104.sp, fontWeight = FontWeight.Black, letterSpacing = (-3).sp, lineHeight = 104.sp)
                Text(s.unitYear(info.years), color = Palette.Muted, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(ageDetail(s, info), color = Palette.Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White.copy(alpha = 0.7f)).padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (info.isToday) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Palette.Sun).padding(12.dp), contentAlignment = Alignment.Center) {
                    Text(s.happyBirthday, color = Palette.Ink, fontWeight = FontWeight.Black, fontSize = 20.sp)
                }
                Spacer(Modifier.height(10.dp))
            }
            Text(s.nextBirthday.uppercase(s.locale), color = Palette.Muted, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, letterSpacing = 0.6.sp)
            Text(s.nextLine(info), color = Palette.Ink, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
            Countdown(s, info.next, now)
        }
        Spacer(Modifier.height(12.dp))
        Chip(s.bornOn(info))
        Spacer(Modifier.height(8.dp))
        Chip(s.lived(info))
    }
}

private fun ageDetail(s: Strings, info: AyyamLogic.Info): String {
    if (info.months == 0 && info.days == 0) return s.exact
    val parts = ArrayList<String>()
    if (info.months > 0) parts.add("${info.months} ${s.unitMonth(info.months)}")
    if (info.days > 0 || info.months == 0) parts.add("${info.days} ${s.unitDay(info.days.toLong())}")
    return parts.joinToString(" ${s.and} ")
}

@Composable
private fun Countdown(s: Strings, next: LocalDate, now: LocalDateTime) {
    val zone = ZoneId.systemDefault()
    val ms = Duration.between(now.atZone(zone), next.atStartOfDay(zone)).toMillis().coerceAtLeast(0)
    val total = ms / 1000
    val parts = listOf(total / 86400 to s.countDays, (total / 3600) % 24 to s.countHours, (total / 60) % 60 to s.countMin, total % 60 to s.countSec)
    // The tiles read left to right in both languages, like a clock.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            parts.forEach { (value, label) ->
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Palette.Ink).padding(top = 10.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("%02d".format(value), color = Palette.Cream, fontSize = 26.sp, fontWeight = FontWeight.Black)
                    Text(label, color = Palette.Cream.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun Chip(text: String) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.8f)).padding(horizontal = 12.dp, vertical = 7.dp)) {
        Text(text, color = Palette.Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EmptyCard(s: Strings, onAdd: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Palette.Paper).padding(horizontal = 20.dp, vertical = 34.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("?", color = Palette.Coral, fontSize = 80.sp, fontWeight = FontWeight.Black)
        Text(s.emptyTitle, color = Palette.Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
        Text(s.emptyBody, color = Palette.Muted, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 18.dp))
        Box(Modifier.clip(RoundedCornerShape(18.dp)).background(Palette.Teal).clickable(onClick = onAdd).padding(horizontal = 22.dp, vertical = 14.dp)) {
            Text(s.emptyBtn, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
        }
    }
}

@Composable
private fun PersonCard(
    s: Strings, p: Person, today: LocalDate, selected: Boolean, armed: Boolean,
    onTap: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit,
) {
    val info = AyyamLogic.describe(p.birth, today)
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Color(p.color))
            .border(3.dp, if (selected) Palette.Ink else Color.Transparent, shape)
            .clickable(onClick = onTap).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(58.dp).clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.78f)), contentAlignment = Alignment.Center) {
            Text(info.years.toString(), color = Palette.Ink, fontSize = 28.sp, fontWeight = FontWeight.Black)
        }
        Column(Modifier.weight(1f)) {
            Text(p.name, color = Palette.Ink, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(s.due(info), color = Palette.Ink.copy(alpha = 0.85f), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
        SmallBtn("✎", false, onEdit)
        SmallBtn(if (armed) s.sure else "✕", armed, onDelete)
    }
}

@Composable
private fun SmallBtn(label: String, armed: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.height(36.dp).widthIn(min = 36.dp).clip(RoundedCornerShape(12.dp))
            .background(if (armed) Palette.Ink else Color.White.copy(alpha = 0.6f))
            .clickable(onClick = onClick).padding(horizontal = if (armed) 10.dp else 0.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (armed) Color.White else Palette.Ink, fontWeight = FontWeight.ExtraBold, fontSize = if (armed) 13.sp else 16.sp)
    }
}

@Composable
private fun Fab(label: String, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.clip(CircleShape).background(Palette.Coral).clickable(onClick = onClick).padding(start = 18.dp, end = 22.dp, top = 13.dp, bottom = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("+", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun Editor(
    s: Strings, person: Person?, today: LocalDate,
    onCancel: () -> Unit, onSave: (String, Int, Int, Int) -> Unit,
) {
    var name by remember { mutableStateOf(person?.name ?: "") }
    var day by remember { mutableStateOf(person?.d?.toString() ?: "") }
    var month by remember { mutableStateOf(person?.m?.toString() ?: "") }
    var year by remember { mutableStateOf(person?.y?.toString() ?: "") }
    var error by remember { mutableStateOf("") }

    fun submit() {
        val n = name.trim()
        if (n.isEmpty()) { error = s.eName; return }
        val d = day.trim().toIntOrNull()
        val m = month.trim().toIntOrNull()
        val y = year.trim().toIntOrNull()
        if (d == null || m == null || y == null) { error = s.eEmpty; return }
        val problem = AyyamLogic.check(y, m, d, today)
        if (problem != null) { error = s.problem(problem); return }
        onSave(n.take(40), y, m, d)
    }

    Dialog(onDismissRequest = onCancel) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Palette.Paper).padding(20.dp)) {
            Text(if (person == null) s.addTitle else s.editTitle, color = Palette.Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            Field(s.name, name, KeyboardType.Text, Modifier.fillMaxWidth()) { name = it.take(40) }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Field(s.day, day, KeyboardType.Number, Modifier.weight(1f)) { day = it.filter(Char::isDigit).take(2) }
                Field(s.month, month, KeyboardType.Number, Modifier.weight(1f)) { month = it.filter(Char::isDigit).take(2) }
                Field(s.year, year, KeyboardType.Number, Modifier.weight(1.4f)) { year = it.filter(Char::isDigit).take(4) }
            }
            if (error.isNotEmpty()) {
                Text(error, color = Palette.Error, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 10.dp))
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(Palette.Ink.copy(alpha = 0.08f)).clickable(onClick = onCancel).padding(14.dp), contentAlignment = Alignment.Center) {
                    Text(s.cancel, color = Palette.Ink, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                }
                Box(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(Palette.Teal).clickable { submit() }.padding(14.dp), contentAlignment = Alignment.Center) {
                    Text(s.save, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                }
            }
        }
    }
}

@Composable
private fun Field(label: String, value: String, type: KeyboardType, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, singleLine = true, modifier = modifier,
        keyboardOptions = KeyboardOptions(keyboardType = type),
        shape = RoundedCornerShape(16.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
            focusedIndicatorColor = Palette.Teal, unfocusedIndicatorColor = Palette.Ink.copy(alpha = 0.12f),
            focusedTextColor = Palette.Ink, unfocusedTextColor = Palette.Ink,
            focusedLabelColor = Palette.Teal, unfocusedLabelColor = Palette.Muted,
        ),
    )
}

/** A short burst of confetti, drawn from a clock so it needs no state per piece. */
@Composable
private fun Confetti() {
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(3600)) }
    if (t.value >= 1f) return
    val colors = listOf(Palette.Coral, Palette.Sun, Palette.Teal, Color(0xFFFF8FB1), Palette.Ink)
    Canvas(Modifier.fillMaxSize()) {
        val secs = t.value * 3.6f
        val unit = density
        for (i in 0 until 70) {
            val seed = (i * 7919 % 97) / 97f
            val vx = (seed - 0.5f) * 420f * unit
            val vy = (-(((i * 31) % 53) / 53f) * 330f - 120f) * unit
            val x = size.width / 2f + vx * secs
            val y = size.height * 0.3f + vy * secs + 420f * unit * secs * secs
            rotate(degrees = (seed * 720f) * secs, pivot = Offset(x, y)) {
                drawRect(colors[i % colors.size], Offset(x, y), Size((10f + seed * 8f) * unit / 2f, (6f + seed * 4f) * unit / 2f))
            }
        }
    }
}
