@file:OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package com.liquidtodo.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth

private val MONTHS_LONG = listOf(
    "Gennaio", "Febbraio", "Marzo", "Aprile", "Maggio", "Giugno",
    "Luglio", "Agosto", "Settembre", "Ottobre", "Novembre", "Dicembre"
)

fun dayTitle(sel: LocalDate, today: LocalDate): String = when (sel.toEpochDay() - today.toEpochDay()) {
    0L -> "Oggi"
    1L -> "Domani"
    -1L -> "Ieri"
    else -> DAYS_LONG[sel.dayOfWeek.value - 1].replaceFirstChar { it.uppercase() }
}

@Composable
fun App() {
    val ctx = LocalContext.current
    val d by Store.state.collectAsState()
    val theme = APP_THEMES[d.themeIdx.coerceIn(0, APP_THEMES.lastIndex)]
    var tab by remember { mutableIntStateOf(0) }
    var selDay by remember { mutableStateOf(LocalDate.now()) }
    var calDlg by remember { mutableStateOf(false) }
    var taskDlg by remember { mutableStateOf<Task?>(null) }
    var newTask by remember { mutableStateOf(false) }
    var secDlg by remember { mutableStateOf<Section?>(null) }
    var newSec by remember { mutableStateOf(false) }
    var themeDlg by remember { mutableStateOf(false) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) perm.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    MaterialTheme(colorScheme = darkColorScheme()) {
        LiquidBackground(theme) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                Box(Modifier.weight(1f)) {
                    Crossfade(targetState = tab, label = "tab") { t ->
                        when (t) {
                            0 -> TodayScreen(
                                d, selDay, onSelect = { selDay = it }, onEdit = { taskDlg = it },
                                onTheme = { themeDlg = true }, onCalendar = { calDlg = true }
                            )
                            1 -> SectionsScreen(d, onEdit = { secDlg = it })
                            else -> StatsScreen(d)
                        }
                    }
                    if (tab < 2) {
                        Box(
                            Modifier.align(Alignment.BottomEnd).padding(18.dp).size(60.dp)
                                .bouncyClick { if (tab == 0) newTask = true else newSec = true }
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Color(0xDD60A5FA), Color(0xDDA78BFA))))
                                .border(1.2.dp, Color.White.copy(alpha = .7f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Text("+", fontSize = 32.sp, color = Color.White) }
                    }
                }
                BottomBar(tab) { tab = it }
            }

            if (newTask || taskDlg != null) {
                TaskEditor(
                    initial = taskDlg, sections = d.sections, defaultDay = selDay,
                    onSave = { Store.upsertTask(ctx, it); newTask = false; taskDlg = null },
                    onDelete = { Store.deleteTask(ctx, it.id); newTask = false; taskDlg = null },
                    onDismiss = { newTask = false; taskDlg = null }
                )
            }
            if (newSec || secDlg != null) {
                SectionEditor(
                    initial = secDlg, canDelete = d.sections.size > 1,
                    onSave = { Store.upsertSection(ctx, it); newSec = false; secDlg = null },
                    onDelete = { Store.deleteSection(ctx, it.id); newSec = false; secDlg = null },
                    onDismiss = { newSec = false; secDlg = null }
                )
            }
            if (calDlg) {
                CalendarDialog(
                    sel = selDay, d = d,
                    onPick = { selDay = it; calDlg = false },
                    onAdd = { selDay = it; calDlg = false; tab = 0; newTask = true },
                    onDismiss = { calDlg = false }
                )
            }
            if (themeDlg) {
                DialogCard({ themeDlg = false }) {
                    Text("Tema dell'app", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        APP_THEMES.forEachIndexed { i, t ->
                            GChip(t.name, d.themeIdx == i, t.blobs[0]) { Store.setTheme(ctx, i) }
                        }
                    }
                    GButton("Chiudi", Modifier.fillMaxWidth()) { themeDlg = false }
                }
            }
        }
    }
}

@Composable
fun BottomBar(tab: Int, onTab: (Int) -> Unit) {
    val items = listOf("✅" to "Oggi", "🗂️" to "Sezioni", "📊" to "Statistiche")
    Glass(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).navigationBarsPadding(), radius = 30.dp) {
        Row(Modifier.fillMaxWidth().padding(6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            items.forEachIndexed { i, (ic, label) ->
                val sel = tab == i
                val bg by animateColorAsState(if (sel) Color.White.copy(alpha = .26f) else Color.Transparent, label = "nb")
                val sc by animateFloatAsState(if (sel) 1.06f else 1f, spring(Spring.DampingRatioHighBouncy), label = "ns")
                Column(
                    Modifier.weight(1f).graphicsLayer { scaleX = sc; scaleY = sc }
                        .clip(RoundedCornerShape(22.dp)).background(bg).bouncyClick { onTab(i) }.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(ic, fontSize = 20.sp)
                    Text(label, fontSize = 11.sp, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun DayStrip(sel: LocalDate, today: LocalDate, onSelect: (LocalDate) -> Unit) {
    val lo = minOf(sel, today.minusDays(14)).minusDays(7)
    val hi = maxOf(sel, today.plusDays(30)).plusDays(7)
    val n = (hi.toEpochDay() - lo.toEpochDay()).toInt() + 1
    val st = rememberLazyListState()
    val idx = (sel.toEpochDay() - lo.toEpochDay()).toInt()
    LaunchedEffect(sel) { st.animateScrollToItem((idx - 2).coerceAtLeast(0)) }
    LazyRow(state = st, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(n, key = { it }) { i ->
            val dt = lo.plusDays(i.toLong())
            val s = dt == sel
            val isToday = dt == today
            val shape = RoundedCornerShape(18.dp)
            val bg by animateColorAsState(if (s) Color.White.copy(alpha = .34f) else Color.White.copy(alpha = .08f), label = "dc")
            Column(
                Modifier.width(52.dp).bouncyClick { onSelect(dt) }.clip(shape).background(bg)
                    .border(1.dp, Color.White.copy(alpha = if (s) .8f else if (isToday) .5f else .15f), shape)
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(DAYS_SHORT[dt.dayOfWeek.value - 1], color = Color.White.copy(alpha = .75f), fontSize = 11.sp)
                Text("${dt.dayOfMonth}", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun TodayScreen(
    d: Data, sel: LocalDate, onSelect: (LocalDate) -> Unit, onEdit: (Task) -> Unit,
    onTheme: () -> Unit, onCalendar: () -> Unit
) {
    val ctx = LocalContext.current
    val today = LocalDate.now()
    var all by remember { mutableStateOf(false) }
    val groups = remember(d, sel, all) { buildToday(d, sel, all) }
    val dayRows = remember(d, sel) { buildToday(d, sel, false).flatMap { it.second } }
    val total = dayRows.size
    val doneN = dayRows.count { it.done }
    val frac = if (total == 0) 0f else doneN / total.toFloat()
    val place = remember { spring<IntOffset>(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow) }
    val exactOk = remember(d) { Reminders.canExact(ctx) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "head") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "${DAYS_LONG[sel.dayOfWeek.value - 1]} ${sel.dayOfMonth} ${MONTHS[sel.monthValue - 1]}" +
                            if (sel.year != today.year) " ${sel.year}" else "",
                        color = Color.White.copy(alpha = .7f), fontSize = 14.sp
                    )
                    Text(dayTitle(sel, today), color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                    Text("$doneN di $total completate", color = Color.White.copy(alpha = .8f), fontSize = 13.sp)
                }
                Ring(frac, 78.dp, "${(frac * 100).toInt()}%")
                Spacer(Modifier.width(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.bouncyClick(onCalendar)) { IconChip("📅", Color.White, 40.dp) }
                    Box(Modifier.bouncyClick(onTheme)) { IconChip("🎨", Color.White, 40.dp) }
                }
            }
        }
        item(key = "strip") { DayStrip(sel, today, onSelect) }
        item(key = "filter") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GChip("Giorno selezionato", !all) { all = false }
                GChip("Tutte le attività", all) { all = true }
            }
        }
        if (!exactOk) {
            item(key = "exact") {
                Glass(Modifier.fillMaxWidth().clickable {
                    if (Build.VERSION.SDK_INT >= 31) ctx.startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).setData(android.net.Uri.parse("package:" + ctx.packageName))
                    )
                }, radius = 18.dp) {
                    Text("⏰ Tocca per attivare i promemoria precisi", Modifier.padding(12.dp), color = Color.White, fontSize = 13.sp)
                }
            }
        }
        if (groups.isEmpty()) {
            item(key = "empty") {
                Glass(Modifier.fillMaxWidth()) {
                    Text("Niente in programma ✨\nTocca + per aggiungere un'attività a questo giorno.", Modifier.padding(20.dp), color = Color.White)
                }
            }
        }
        groups.forEach { (s, rows) ->
            item(key = "h:" + s.id) {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconChip(s.icon, Color(s.color), 30.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(s.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Text("${rows.count { it.done }}/${rows.size}", color = Color.White.copy(alpha = .7f), fontSize = 13.sp)
                }
            }
            items(rows, key = { "t:" + it.task.id }) { r ->
                TaskRow(r, sel, Modifier.animateItemPlacement(place), onEdit)
            }
        }
    }
}

@Composable
fun TaskRow(r: TRow, sel: LocalDate, modifier: Modifier, onEdit: (Task) -> Unit) {
    val ctx = LocalContext.current
    val col = Color(r.section.color)
    val alpha by animateFloatAsState(if (r.done) .55f else 1f, label = "alpha")
    val sub = remember(r.task, r.progress) { r.task.subtitle(r.progress) }
    Glass(modifier.fillMaxWidth(), radius = 22.dp, tint = col) {
        Row(
            Modifier.fillMaxWidth().clickable { onEdit(r.task) }.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconChip(r.section.icon, col, 42.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).graphicsLayer { this.alpha = alpha }) {
                Text(
                    r.task.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                    textDecoration = if (r.done) TextDecoration.LineThrough else TextDecoration.None
                )
                if (r.task.desc.isNotBlank()) {
                    Text(r.task.desc, color = Color.White.copy(alpha = .7f), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (sub.isNotEmpty()) Text(sub, color = Color.White.copy(alpha = .75f), fontSize = 12.sp)
            }
            CheckCircle(r.done, col) {
                if (sel.isAfter(LocalDate.now())) Toast.makeText(ctx, "Non puoi spuntare un giorno futuro", Toast.LENGTH_SHORT).show()
                else Store.toggle(ctx, r.task.id, sel)
            }
        }
    }
}

@Composable
fun CalendarDialog(sel: LocalDate, d: Data, onPick: (LocalDate) -> Unit, onAdd: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    var month by remember { mutableStateOf(YearMonth.from(sel)) }
    var pick by remember { mutableStateOf(sel) }
    val today = LocalDate.now()
    val doneDays = remember(d) { d.comps.map { it.day }.toSet() }
    val dueDays = remember(d) { d.tasks.filter { it.repeat == Repeat.ONCE }.mapNotNull { it.dueDay }.toSet() }
    DialogCard(onDismiss) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            GChip("‹", false) { month = month.minusMonths(1) }
            Text(
                "${MONTHS_LONG[month.monthValue - 1]} ${month.year}", color = Color.White, fontWeight = FontWeight.Bold,
                fontSize = 18.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)
            )
            GChip("›", false) { month = month.plusMonths(1) }
        }
        Row(Modifier.fillMaxWidth()) {
            DAYS_SHORT.forEach { Text(it, Modifier.weight(1f), color = Color.White.copy(alpha = .6f), fontSize = 11.sp, textAlign = TextAlign.Center) }
        }
        val offset = month.atDay(1).dayOfWeek.value - 1
        val len = month.lengthOfMonth()
        val rows = (offset + len + 6) / 7
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val n = r * 7 + c - offset + 1
                    if (n < 1 || n > len) {
                        Box(Modifier.weight(1f).height(46.dp))
                    } else {
                        val dt = month.atDay(n)
                        val isPick = dt == pick
                        val e = dt.toEpochDay()
                        Box(
                            Modifier.weight(1f).height(46.dp).padding(2.dp).bouncyClick { pick = dt }
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isPick) Color.White.copy(alpha = .35f) else Color.Transparent)
                                .border(1.dp, if (dt == today) Color.White.copy(alpha = .7f) else Color.Transparent, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$n", color = Color.White, fontSize = 15.sp, fontWeight = if (isPick) FontWeight.Bold else FontWeight.Normal)
                                val dot = when {
                                    e in doneDays -> Color(0xFF34D399)
                                    e in dueDays -> Color(0xFFFACC15)
                                    else -> Color.Transparent
                                }
                                Box(Modifier.size(5.dp).clip(CircleShape).background(dot))
                            }
                        }
                    }
                }
            }
        }
        Text("🟢 giorno con attività completate   🟡 scadenza", color = Color.White.copy(alpha = .55f), fontSize = 11.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GButton("Oggi", Modifier.weight(1f), primary = false) { onPick(today) }
            GButton("Vai al ${pick.dayOfMonth} ${MONTHS[pick.monthValue - 1]}", Modifier.weight(1f)) { onPick(pick) }
        }
        GButton("＋ Aggiungi attività il ${pick.dayOfMonth} ${MONTHS[pick.monthValue - 1]}", Modifier.fillMaxWidth(), primary = false) { onAdd(pick) }
    }
}

@Composable
fun SectionsScreen(d: Data, onEdit: (Section) -> Unit) {
    val place = remember { spring<IntOffset>(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow) }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "head") {
            Column {
                Text("Sezioni", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                Text("I diversi tipi di to-do list. Tocca per modificare.", color = Color.White.copy(alpha = .7f), fontSize = 13.sp)
            }
        }
        items(d.sections, key = { it.id }) { s ->
            val n = d.tasks.count { it.sectionId == s.id }
            Glass(Modifier.fillMaxWidth().animateItemPlacement(place), tint = Color(s.color)) {
                Row(Modifier.fillMaxWidth().clickable { onEdit(s) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconChip(s.icon, Color(s.color), 50.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("$n attività", color = Color.White.copy(alpha = .75f), fontSize = 13.sp)
                    }
                    Text("›", color = Color.White, fontSize = 26.sp)
                }
            }
        }
    }
}
