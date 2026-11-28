package com.kiralcodes.ayyam

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Colours and type from the Stitch design "Festive Chrono Tapestry". */
object Palette {
    val Surface = Color(0xFFFDF8FF)
    val Low = Color(0xFFF7F1FF)
    val Container = Color(0xFFF1EBFF)
    val High = Color(0xFFEBE5FF)
    val Highest = Color(0xFFE6DFFA)
    val Ink = Color(0xFF1C192C)
    val Muted = Color(0xFF5C3F40)
    val Crimson = Color(0xFFE11D48)
    val CrimsonDeep = Color(0xFFB80035)
    val Rose = Color(0xFFF43F5E)
    val Amber = Color(0xFFFEA619)
    val AmberDeep = Color(0xFF855300)
    val AmberSoft = Color(0xFFFFF0D4)
    val Indigo = Color(0xFF4A40E0)
    val Error = Color(0xFFBA1A1A)
}

private val Syne = FontFamily(Font(R.font.syne, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800))))
private val Outfit = FontFamily(
    Font(R.font.outfit, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.outfit, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

private val Gradient = Brush.horizontalGradient(listOf(Palette.Crimson, Palette.Rose))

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
    onSave: (id: String?, name: String, y: Int, m: Int, d: Int, color: Int) -> Unit,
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
    var query by remember { mutableStateOf("") }
    var monthOnly by remember { mutableStateOf(false) }

    val sorted = remember(ui.people, today) { AyyamLogic.sort(ui.people, today) }
    val selected = ui.people.firstOrNull { it.id == ui.selected } ?: sorted.firstOrNull()
    val shown = sorted.filter { p ->
        val q = query.trim()
        val nameOk = q.isEmpty() || p.name.contains(q, ignoreCase = true)
        val next = AyyamLogic.describe(p.birth, today).next
        nameOk && (!monthOnly || (next.month == today.month && next.year == today.year))
    }

    CompositionLocalProvider(LocalLayoutDirection provides dir) {
        Box(Modifier.fillMaxSize().background(Palette.Surface)) {
            Glow()
            LazyColumn(
                Modifier.fillMaxSize().statusBarsPadding(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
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
                        Text(s.people, color = Palette.Ink, fontFamily = Syne, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, modifier = Modifier.padding(top = 14.dp))
                    }
                }
                if (sorted.size >= 2) {
                    item { Tools(s, query, { query = it }, monthOnly) { monthOnly = !monthOnly } }
                }
                if (sorted.isNotEmpty() && shown.isEmpty()) {
                    item { Text(s.noMatch, color = Palette.Muted, fontFamily = Outfit, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(8.dp)) }
                }
                items(shown, key = { it.id }) { p ->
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
                Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(20.dp),
            ) { editingId = null; editor = true }

            if (editor) {
                val person = ui.people.firstOrNull { it.id == editingId }
                Editor(
                    s = s, person = person, today = today, defaultColor = Store.palette[ui.people.size % Store.palette.size],
                    onCancel = { editor = false },
                    onSave = { name, y, m, d, color -> onSave(person?.id, name, y, m, d, color); editor = false },
                )
            }
        }
    }
}

@Composable
private fun Glow() {
    Canvas(Modifier.fillMaxSize()) {
        drawCircle(Brush.radialGradient(listOf(Palette.Amber.copy(alpha = 0.26f), Color.Transparent), Offset(size.width * 0.9f, 0f), 220.dp.toPx()), 220.dp.toPx(), Offset(size.width * 0.9f, 0f))
        drawCircle(Brush.radialGradient(listOf(Palette.Crimson.copy(alpha = 0.13f), Color.Transparent), Offset(0f, size.height * 0.35f), 200.dp.toPx()), 200.dp.toPx(), Offset(0f, size.height * 0.35f))
        drawCircle(Brush.radialGradient(listOf(Palette.Indigo.copy(alpha = 0.13f), Color.Transparent), Offset(size.width, size.height * 0.85f), 220.dp.toPx()), 220.dp.toPx(), Offset(size.width, size.height * 0.85f))
    }
}

@Composable
private fun TopBar(s: Strings, onToggleLang: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(
            Modifier.clip(RoundedCornerShape(50)).background(Palette.Low).padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Palette.Amber, Palette.Crimson, Palette.CrimsonDeep))),
                contentAlignment = Alignment.Center,
            ) { Text("أ", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.size(8.dp))
            Text(s.brand, color = Palette.Ink, fontFamily = Outfit, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Box(
            Modifier.height(44.dp).clip(RoundedCornerShape(50)).background(Palette.Highest).clickable(onClick = onToggleLang).padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(s.switchLang, color = Palette.Muted, fontFamily = Outfit, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun Hero(s: Strings, p: Person, today: LocalDate, now: LocalDateTime) {
    val info = AyyamLogic.describe(p.birth, today)
    val tint = Color(p.color)
    val progress = remember(p.id) { Animatable(0f) }
    LaunchedEffect(p.id, info.progress) { progress.animateTo(info.progress, tween(1400)) }
    val orbit by rememberInfiniteTransition(label = "orbit").animateFloat(0f, 360f, infiniteRepeatable(tween(50_000, easing = LinearEasing), RepeatMode.Restart), label = "o")
    val shape = RoundedCornerShape(topStart = 32.dp, topEnd = 16.dp, bottomEnd = 32.dp, bottomStart = 16.dp)

    Column(Modifier.fillMaxWidth().clip(shape).background(Color.White)) {
        Box(Modifier.fillMaxWidth().height(6.dp).background(Brush.horizontalGradient(listOf(Palette.Amber, Palette.Crimson, Palette.Indigo))))
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.clip(RoundedCornerShape(50)).background(tint).padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text(p.name, color = Color.White, fontFamily = Outfit, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.padding(top = 10.dp).widthIn(max = 300.dp).fillMaxWidth(0.82f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val stroke = 14f / 240f * w
                    val r = 92f / 240f * w
                    val center = Offset(w / 2f, w / 2f)
                    rotate(orbit, center) {
                        drawCircle(
                            Palette.Highest, radius = 112f / 240f * w, center = center,
                            style = Stroke(2.5f / 240f * w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f / 240f * w, 7f / 240f * w))),
                        )
                    }
                    val topLeft = Offset(center.x - r, center.y - r)
                    val arc = Size(r * 2, r * 2)
                    drawArc(Palette.Container, 0f, 360f, false, topLeft, arc, style = Stroke(stroke))
                    val sweep = 360f * progress.value
                    rotate(-90f, center) {
                        drawArc(
                            Brush.sweepGradient(listOf(Palette.Amber, Palette.Crimson, Palette.Indigo, Palette.Amber), center),
                            0f, sweep, false, topLeft, arc, style = Stroke(stroke, cap = StrokeCap.Round),
                        )
                    }
                    val a = (-90f + sweep) * (PI.toFloat() / 180f)
                    val c = Offset(center.x + r * cos(a), center.y + r * sin(a))
                    drawCircle(Color.White, radius = 10f / 240f * w, center = c, style = Fill)
                    drawCircle(Palette.Amber, radius = 7f / 240f * w, center = c, style = Fill)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(info.years.toString(), color = Palette.Crimson, fontFamily = Syne, fontSize = 76.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-2).sp, lineHeight = 80.sp)
                    Text(s.unitYear(info.years), color = Palette.Muted, fontFamily = Outfit, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.clip(RoundedCornerShape(50)).background(Palette.Low).padding(horizontal = 18.dp, vertical = 9.dp)) {
                Text(ageDetail(s, info), color = Palette.Muted, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(16.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Palette.Low).padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (info.isToday) {
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Brush.horizontalGradient(listOf(Palette.Crimson, Palette.Amber))).padding(10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(s.happyBirthday, color = Color.White, fontFamily = Syne, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Text(s.nextBirthday, color = Palette.Indigo, fontFamily = Outfit, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(s.nextLine(info), color = Palette.Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
                Countdown(s, info.next, now)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat(Modifier.weight(1f), s.bornShort, s.bornDay(info), big = false)
                Stat(Modifier.weight(1f), s.livedShort, s.livedCount(info), big = true)
            }
        }
    }
}

@Composable
private fun Stat(modifier: Modifier, label: String, value: String, big: Boolean) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(Palette.Low).padding(horizontal = 10.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (big) {
            Text(value, color = Palette.Indigo, fontFamily = Syne, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
            Text(label, color = Palette.Muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        } else {
            Text(label, color = Palette.Muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(value, color = Palette.Ink, fontFamily = Outfit, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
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
    val fills = listOf(Palette.Crimson, Palette.Amber, Palette.Indigo, Palette.Ink)
    val texts = listOf(Color.White, Color(0xFF2A1700), Color.White, Color.White)
    // The tiles read left to right in both languages, like a clock.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            parts.forEachIndexed { i, (value, label) ->
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(fills[i]).padding(top = 10.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("%02d".format(value), color = texts[i], fontFamily = Syne, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                    Text(label, color = texts[i].copy(alpha = 0.92f), fontFamily = Outfit, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun EmptyCard(s: Strings, onAdd: () -> Unit) {
    val shape = RoundedCornerShape(topStart = 32.dp, topEnd = 16.dp, bottomEnd = 32.dp, bottomStart = 16.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(Color.White)) {
        Box(Modifier.fillMaxWidth().height(6.dp).background(Brush.horizontalGradient(listOf(Palette.Amber, Palette.Crimson, Palette.Indigo))))
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(104.dp).clip(CircleShape).background(Brush.sweepGradient(listOf(Palette.Amber, Palette.Crimson, Palette.Indigo, Palette.Amber))),
                contentAlignment = Alignment.Center,
            ) { Text("?", color = Color.White, fontFamily = Syne, fontSize = 54.sp, fontWeight = FontWeight.ExtraBold) }
            Text(s.emptyTitle, color = Palette.Ink, fontFamily = Syne, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
            Text(s.emptyBody, color = Palette.Muted, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 18.dp))
            Box(Modifier.height(52.dp).clip(CircleShape).background(Gradient).clickable(onClick = onAdd).padding(horizontal = 26.dp), contentAlignment = Alignment.Center) {
                Text(s.emptyBtn, color = Color.White, fontFamily = Outfit, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        }
    }
}

@Composable
private fun Tools(s: Strings, query: String, onQuery: (String) -> Unit, monthOnly: Boolean, onMonth: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(50)).background(Palette.Container).padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) Text(s.search, color = Palette.Muted.copy(alpha = 0.7f), fontSize = 15.sp)
            BasicTextField(
                value = query, onValueChange = { onQuery(it.take(40)) }, singleLine = true,
                textStyle = TextStyle(color = Palette.Ink, fontSize = 15.sp), cursorBrush = SolidColor(Palette.Crimson),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Box(
            Modifier.height(46.dp).clip(RoundedCornerShape(50)).background(if (monthOnly) Palette.Crimson else Palette.Container).clickable(onClick = onMonth).padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(s.monthTab, color = if (monthOnly) Color.White else Palette.Ink, fontFamily = Outfit, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun PersonCard(
    s: Strings, p: Person, today: LocalDate, selected: Boolean, armed: Boolean,
    onTap: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit,
) {
    val info = AyyamLogic.describe(p.birth, today)
    val tint = Color(p.color)
    val shape = RoundedCornerShape(20.dp)
    val bg = if (info.isToday) Brush.horizontalGradient(listOf(Palette.Crimson, Palette.Rose, Palette.Amber)) else SolidColor(Color.White)
    val fg = if (info.isToday) Color.White else Palette.Ink
    val sub = if (info.isToday) Color.White else Palette.Muted
    Row(
        Modifier.fillMaxWidth().clip(shape).background(bg).border(2.dp, if (selected) tint else Color.Transparent, shape)
            .clickable(onClick = onTap).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(48.dp).clip(CircleShape).background(tint), contentAlignment = Alignment.Center) {
            Text(p.name.trim().take(1).uppercase(s.locale).ifEmpty { "?" }, color = Color.White, fontFamily = Syne, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
        }
        Column(Modifier.weight(1f)) {
            Text(p.name, color = fg, fontFamily = Outfit, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(s.sub(info), color = sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(
            Modifier.clip(RoundedCornerShape(50)).background(if (info.isToday) Color.White else Palette.AmberSoft).padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(s.badge(info), color = if (info.isToday) Palette.CrimsonDeep else Palette.AmberDeep, fontFamily = Outfit, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SmallBtn("✎", false, info.isToday, onEdit)
            SmallBtn(if (armed) s.sure else "✕", armed, info.isToday, onDelete)
        }
    }
}

@Composable
private fun SmallBtn(label: String, armed: Boolean, onDark: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.height(34.dp).widthIn(min = 34.dp).clip(RoundedCornerShape(12.dp))
            .background(if (armed) Palette.Crimson else if (onDark) Color.White.copy(alpha = 0.25f) else Palette.Container)
            .clickable(onClick = onClick).padding(horizontal = if (armed) 10.dp else 0.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (armed || onDark) Color.White else Palette.Muted, fontWeight = FontWeight.Bold, fontSize = if (armed) 13.sp else 15.sp)
    }
}

@Composable
private fun Fab(label: String, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(56.dp).clip(CircleShape).background(Gradient).clickable(onClick = onClick).padding(start = 18.dp, end = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("+", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Color.White, fontFamily = Outfit, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

/** A bottom sheet drawn inside the screen, like the web app's. */
@Composable
private fun Editor(
    s: Strings, person: Person?, today: LocalDate, defaultColor: Int,
    onCancel: () -> Unit, onSave: (String, Int, Int, Int, Int) -> Unit,
) {
    var name by remember { mutableStateOf(person?.name ?: "") }
    var day by remember { mutableStateOf(person?.d?.toString() ?: "") }
    var month by remember { mutableStateOf(person?.m?.toString() ?: "") }
    var year by remember { mutableStateOf(person?.y?.toString() ?: "") }
    var color by remember { mutableStateOf(person?.color ?: defaultColor) }
    var error by remember { mutableStateOf("") }

    val dd = day.trim().toIntOrNull()
    val mm = month.trim().toIntOrNull()
    val yy = year.trim().toIntOrNull()
    val previewInfo = if (dd != null && mm != null && yy != null && AyyamLogic.check(yy, mm, dd, today) == null) {
        AyyamLogic.describe(LocalDate.of(yy, mm, dd), today)
    } else null

    fun submit() {
        val n = name.trim()
        if (n.isEmpty()) { error = s.eName; return }
        if (dd == null || mm == null || yy == null) { error = s.eEmpty; return }
        val problem = AyyamLogic.check(yy, mm, dd, today)
        if (problem != null) { error = s.problem(problem); return }
        onSave(n.take(40), yy, mm, dd, color)
    }

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(Palette.Ink.copy(alpha = 0.45f)).clickable(onClick = onCancel))
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().imePadding().navigationBarsPadding()
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)).background(Palette.Surface)
                .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 22.dp),
        ) {
            Text(if (person == null) s.addTitle else s.editTitle, color = Palette.Ink, fontFamily = Syne, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(14.dp))
            Field(s.name, name, KeyboardType.Text, Modifier.fillMaxWidth()) { name = it.take(40) }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Field(s.day, day, KeyboardType.Number, Modifier.weight(1f)) { day = it.filter(Char::isDigit).take(2) }
                Field(s.month, month, KeyboardType.Number, Modifier.weight(1f)) { month = it.filter(Char::isDigit).take(2) }
                Field(s.year, year, KeyboardType.Number, Modifier.weight(1.4f)) { year = it.filter(Char::isDigit).take(4) }
            }
            if (previewInfo != null) {
                Box(Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brush.horizontalGradient(listOf(Color(0xFFFFF0F3), Color(0xFFFFF4DE)))).padding(14.dp)) {
                    Text(
                        "${previewInfo.years} ${s.previewOld} · ${s.previewNext} ${previewInfo.daysUntil} ${s.unitDay(previewInfo.daysUntil)}",
                        color = Palette.Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                    )
                }
            }
            Text(s.colour, color = Palette.Muted, fontFamily = Outfit, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Store.palette.forEach { c ->
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(Color(c))
                            .border(if (c == color) 3.dp else 0.dp, Color.White, CircleShape)
                            .clickable { color = c },
                    )
                }
            }
            if (error.isNotEmpty()) {
                Text(error, color = Palette.Error, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).height(52.dp).clip(CircleShape).background(Palette.High).clickable(onClick = onCancel), contentAlignment = Alignment.Center) {
                    Text(s.cancel, color = Palette.Ink, fontFamily = Outfit, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
                Box(Modifier.weight(1f).height(52.dp).clip(CircleShape).background(Gradient).clickable { submit() }, contentAlignment = Alignment.Center) {
                    Text(s.save, color = Color.White, fontFamily = Outfit, fontWeight = FontWeight.Bold, fontSize = 17.sp)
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
            focusedContainerColor = Palette.Container, unfocusedContainerColor = Palette.Container,
            focusedIndicatorColor = Palette.Crimson, unfocusedIndicatorColor = Color.Transparent,
            focusedTextColor = Palette.Ink, unfocusedTextColor = Palette.Ink,
            focusedLabelColor = Palette.Crimson, unfocusedLabelColor = Palette.Muted,
            cursorColor = Palette.Crimson,
        ),
    )
}

/** A short burst of confetti, drawn from a clock so it needs no state per piece. */
@Composable
private fun Confetti() {
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(3600)) }
    if (t.value >= 1f) return
    val colors = listOf(Palette.Crimson, Palette.Amber, Palette.Indigo, Color(0xFF059669), Palette.Ink)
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
