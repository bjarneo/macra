@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package app.macra.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import app.macra.MacraViewModel
import app.macra.Tab
import app.macra.Ui
import app.macra.data.Data
import app.macra.data.Entry
import app.macra.data.Goals
import app.macra.data.Meal
import app.macra.data.Nutr
import app.macra.data.isDue
import app.macra.data.mealAt
import app.macra.data.per
import java.time.LocalTime
import kotlin.math.abs
import kotlin.math.roundToInt

data class MacroView(val name: String, val color: Color, val pct: Float, val main: String, val unit: String)

fun macroViews(tot: Nutr, d: Data, T: Tokens): List<MacroView> {
    val g = d.goals
    return listOf(Triple("Protein", tot.p, g.p) to T.p, Triple("Carbs", tot.c, g.c) to T.c, Triple("Fat", tot.fat, g.fat) to T.f).map { (t, color) ->
        val (name, eaten, goal) = t
        val left = goal - eaten
        MacroView(name, color, pct(eaten, goal.toDouble()), fmt(abs(left)), if (left >= -0.5) "g left" else "g over")
    }
}

fun pct(v: Double, of: Double): Float = if (of <= 0) 0f else (v / of * 100).toFloat().coerceIn(0f, 100f)

@Composable
fun DiaryScreen(d: Data, u: Ui, vm: MacraViewModel, onPickDate: () -> Unit) {
    val T = LocalT.current
    val goalK = d.goals.kcal.toDouble()
    val log = d.days[u.day].orEmpty()
    val tot = d.dayTotal(u.day)
    val kLeft = goalK - tot.kcal
    val isToday = u.day == u.today
    val now = LocalTime.now()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt(dateTitle(u.day, u.today), 30f, 800, modifier = Modifier.weight(1f).padding(start = 4.dp), ls = -0.035f, lh = 1.1f, maxLines = 1)
            if (!isToday) OutlineBtn("Today", null, { vm.jumpTo(u.today) }, Modifier.padding(end = 8.dp), height = 48)
            IconBtn("calendar_month", onPickDate, bg = T.surface, desc = "Go to date")
        }

        WeekStrip(d, u, vm)

        LedgerCard(kLeft < -0.5, fmt(abs(kLeft)), pct(tot.kcal, goalK), goalK, macroViews(tot, d, T))

        if (!d.settings.keepTargets && d.goals == Goals() && d.days.size <= 1) TargetsHint(vm)

        Meal.entries.forEach { meal ->
            val list = log[meal].orEmpty()
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(T.surface)) {
                // The red button marks the meal for this time of day.
                val current = isToday && meal == mealAt(now)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClickLabel = "Add food", role = Role.Button) { vm.openSearch(meal) }
                        .padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Txt(meal.label, 17f, 750, modifier = Modifier.alignByBaseline(), ls = -0.01f)
                        if (list.isNotEmpty()) Txt("${fmt(d.total(list).kcal)} kcal", 13f, color = T.muted, modifier = Modifier.alignByBaseline(), tnum = true)
                    }
                    PlusMark(if (current) T.acc else T.surface2, if (current) T.onAcc else T.ink)
                }
                if (list.isEmpty() && (!isToday || meal.isDue(now))) {
                    d.lastMeal(u.day, meal)?.let { (from, entries) -> RepeatRow(d, u, meal, from, entries, vm) }
                }
                list.forEach { e ->
                    val f = d.food(e.food)
                    val n = f.per(e.g.toDouble())
                    Divider()
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.openEdit(meal, e) }.padding(horizontal = 18.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Txt(f.name, 15f, 500, maxLines = 1, ellipsis = true)
                            Txt("${e.g} g · P ${fmt(n.p)} · C ${fmt(n.c)} · F ${fmt(n.fat)}", 12f, color = T.muted, tnum = true, maxLines = 1)
                        }
                        Txt(fmt(n.kcal), 15f, 650, tnum = true)
                    }
                }
            }
        }

        WaterCard(d, u, vm)

        Card(radius = 20, pad = PaddingValues(18.dp), gap = 14) {
            Txt("Nutrients", 17f, 750)
            listOf(
                listOf(Triple("Fibre", "${fmt(tot.fib)} g", "target 30 g"), Triple("Sugars", "${fmt(tot.sug)} g", "limit 50 g")),
                listOf(Triple("Saturated fat", "${fmt(tot.sat)} g", "limit 25 g"), Triple("Sodium", "${fmt(tot.na)} mg", "limit 2,300 mg")),
            ).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { (name, v, sub) ->
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Label(name)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Txt(v, 16f, 700, modifier = Modifier.alignByBaseline(), tnum = true, maxLines = 1)
                                Txt(sub, 12f, color = T.muted, modifier = Modifier.alignByBaseline(), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlusMark(bg: Color, fg: Color) {
    Box(Modifier.size(48.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) { Sym("add", 24, fg) }
}

/** Offers the same meal from the latest day that has it. */
@Composable
private fun RepeatRow(d: Data, u: Ui, meal: Meal, from: Long, entries: List<Entry>, vm: MacraViewModel) {
    val T = LocalT.current
    val day = dateTitle(from, u.today)
    Divider()
    Row(
        Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Txt("Same as ${if (from >= u.today - 1) day.lowercase() else day}", 15f, 500, maxLines = 1, ellipsis = true)
            Txt(
                "${fmt(d.total(entries).kcal)} kcal · " + entries.joinToString(" · ") { d.food(it.food).name.substringBefore(',') },
                12f, color = T.muted, tnum = true, maxLines = 1, ellipsis = true,
            )
        }
        OutlineBtn("Add all", null, { vm.repeatMeal(meal, from) }, height = 48)
    }
}

/** Shown until the user changes the default targets, accepts them, or logs a second day. */
@Composable
private fun TargetsHint(vm: MacraViewModel) {
    val T = LocalT.current
    Card(radius = 20, pad = PaddingValues(18.dp), gap = 14) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Txt("These targets are examples", 17f, 750, ls = -0.01f)
            Txt("Set your own calories and macros, so that the numbers fit you.", 14f, color = T.muted, lh = 1.4f)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlineBtn("Set targets", null, { vm.setTab(Tab.Settings) }, height = 48, color = T.bg, border = T.ink, bg = T.ink)
            OutlineBtn("Keep these", null, { vm.setSettings { it.copy(keepTargets = true) } }, height = 48)
        }
    }
}

@Composable
private fun WeekStrip(d: Data, u: Ui, vm: MacraViewModel) {
    val T = LocalT.current
    Row(
        Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                var acc = 0f
                detectHorizontalDragGestures(
                    onDragStart = { acc = 0f },
                    onDragEnd = {
                        if (acc > 80f) vm.shiftWeek(-1) else if (acc < -80f) vm.shiftWeek(1)
                    },
                ) { _, dx -> acc += dx }
            },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (day in u.anchor - 6..u.anchor) {
            val sel = day == u.day
            val has = d.dayEntries(day).isNotEmpty()
            val dt = date(day)
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (sel) T.ink else if (day == u.today) T.surface else Color.Transparent)
                    .selectable(sel, role = Role.Tab) { vm.selectDay(day) }
                    .clearAndSetSemantics {
                        contentDescription = "${dowFull(dt)} ${dayMonth(dt)}" + if (has) ", has entries" else ""
                        selected = sel
                        role = Role.Tab
                        onClick { vm.selectDay(day); true }
                    }
                    .padding(top = 8.dp, bottom = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val fg = if (sel) T.bg else T.ink
                Txt(dow(dt), 12f, 600, if (sel) T.bg else T.muted, maxLines = 1)
                Txt(dt.dayOfMonth.toString(), 17f, 750, fg, tnum = true)
                Box(Modifier.size(5.dp).clip(CircleShape).background(if (has) T.ring else Color.Transparent))
            }
        }
    }
}

@Composable
private fun LedgerCard(over: Boolean, kBig: String, kPct: Float, goalK: Double, macros: List<MacroView>) {
    val T = LocalT.current
    Card(gap = 18) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Txt(kBig, 68f, 800, modifier = Modifier.alignBy(LastBaseline), ls = -0.035f, lh = 1f, tnum = true, maxLines = 1)
            Column(Modifier.weight(1f).alignBy(LastBaseline)) {
                Txt(if (over) "kcal over" else "kcal left", 17f, 700)
                Txt("${if (over) "target" else "of"} ${fmt(goalK)}", 14f, color = T.muted, tnum = true)
            }
        }
        Meter(kPct, T.ring, 10.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            macros.forEach { m ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Dot(m.color)
                        Label(m.name)
                    }
                    // With large text, the unit goes to a second line.
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Txt(m.main, 24f, 750, modifier = Modifier.alignByBaseline(), ls = -0.03f, tnum = true, maxLines = 1)
                        Txt(m.unit, 12f, 600, T.muted, Modifier.alignByBaseline(), maxLines = 1)
                    }
                    Meter(m.pct, m.color, 4.dp)
                }
            }
        }
    }
}

@Composable
private fun WaterCard(d: Data, u: Ui, vm: MacraViewModel) {
    val T = LocalT.current
    val ml = d.water[u.day] ?: 0
    val goal = d.goals.water
    val n = (goal / 250).coerceAtLeast(1)
    val filled = (ml / 250.0).roundToInt()
    Card(radius = 20, pad = PaddingValues(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 18.dp), gap = 8) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Sym("water_drop", 22, T.w)
            Txt("Water", 17f, 750, modifier = Modifier.weight(1f))
            Txt(litres(ml), 17f, 750, tnum = true)
            Txt("/ ${litres(goal)}", 13f, color = T.muted, tnum = true)
            IconBtn("add", vm::addWater, Modifier.padding(start = 4.dp), bg = T.surface2, desc = "Add 250 ml of water")
        }
        Segments(n, filled, T.w, T.surface2, 32.dp, 7.dp, 4.dp, Modifier.padding(end = 8.dp).clearAndSetSemantics { }) { i ->
            vm.setWater(if (i + 1 == filled) i * 250 else (i + 1) * 250)
        }
    }
}
