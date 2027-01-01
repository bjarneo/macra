package app.macra.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.macra.MacraViewModel
import app.macra.data.Data
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(d: Data, vm: MacraViewModel, onToggle: (String) -> Unit, onExport: () -> Unit) {
    val T = LocalT.current
    val ctx = LocalContext.current
    val version = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() }
    val s = d.settings
    val g = d.goals
    val goalKg = d.profile.goalKg
    val startKg = d.weights.lastOrNull()?.kg ?: 75.0
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Txt("Settings", 30f, 800, modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp), ls = -0.035f, lh = 1.1f)

        Label("Daily targets", Modifier.padding(start = 4.dp, top = 4.dp))
        Group {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Txt("Energy", 16f, 650)
                    Txt("The sum of protein, carbs, and fat", 12f, color = T.muted)
                }
                Txt("${fmt(g.kcal.toDouble())} kcal", 18f, 800, ls = -0.02f, tnum = true)
            }
            GoalRow("Protein", T.p, "${g.p}", "g", { by -> vm.setGoals { it.copy(p = it.p + 5 * by) } }) { v -> vm.setGoals { it.copy(p = v.roundToInt()) } }
            GoalRow("Carbs", T.c, "${g.c}", "g", { by -> vm.setGoals { it.copy(c = it.c + 5 * by) } }) { v -> vm.setGoals { it.copy(c = v.roundToInt()) } }
            GoalRow("Fat", T.f, "${g.fat}", "g", { by -> vm.setGoals { it.copy(fat = it.fat + 5 * by) } }) { v -> vm.setGoals { it.copy(fat = v.roundToInt()) } }
            GoalRow("Water", T.w, r2(g.water / 1000.0), "L", { by -> vm.setGoals { it.copy(water = it.water + 250 * by) } }, decimal = true) { v ->
                vm.setGoals { it.copy(water = (v * 1000).roundToInt()) }
            }
            GoalRow("Goal weight", null, goalKg?.let(::kg1) ?: "", "kg", { by -> vm.setGoalWeight((goalKg ?: startKg) + if (goalKg == null) 0.0 else 0.5 * by) }, decimal = true) { v ->
                vm.setGoalWeight(v)
            }
        }

        Label("Display", Modifier.padding(start = 4.dp, top = 12.dp))
        Group {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Txt("Theme", 16f, 650, modifier = Modifier.weight(1f))
                Seg(listOf("Dark" to "Dark", "Light" to "Light"), s.theme, { v -> vm.setSettings { it.copy(theme = v) } })
            }
        }

        Label("Reminders", Modifier.padding(start = 4.dp, top = 12.dp))
        Group {
            listOf(
                Triple("meals", "Meals", "08:00, 12:30, and 19:00") to s.remMeals,
                Triple("water", "Water", "Every 2 hours, 08:00 to 20:00") to s.remWater,
                Triple("weigh", "Weigh-in", "07:30") to s.remWeigh,
            ).forEachIndexed { i, (t, on) ->
                if (i > 0) Divider()
                ToggleRow(t.second, t.third, on) { onToggle(t.first) }
            }
        }

        Label("Data", Modifier.padding(start = 4.dp, top = 12.dp))
        Group {
            ToggleRow("Sync weight with Health Connect", null, s.healthConnect) { onToggle("health") }
            Divider()
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onExport).padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Txt("Export CSV", 16f, 650, modifier = Modifier.weight(1f))
                Sym("download", 24, T.muted)
            }
        }
        if (version != null) {
            Txt("Macra $version", 12f, color = T.muted, modifier = Modifier.fillMaxWidth().padding(top = 16.dp), align = TextAlign.Center)
        }
    }
}

@Composable
private fun Group(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(LocalT.current.surface)) { content() }
}

@Composable
private fun ToggleRow(label: String, sub: String?, on: Boolean, onClick: () -> Unit) {
    val T = LocalT.current
    Row(
        Modifier.fillMaxWidth().toggleable(on, role = Role.Switch) { onClick() }.padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Txt(label, 16f, 650)
            if (sub != null) Txt(sub, 12f, color = T.muted)
        }
        Toggle(on)
    }
}

/** A target with two ways to change it: the step buttons, or a typed number. */
@Composable
private fun GoalRow(label: String, color: Color?, value: String, unit: String, onStep: (Int) -> Unit, decimal: Boolean = false, onType: (Double) -> Unit) {
    val T = LocalT.current
    var text by remember(value) { mutableStateOf(value) }
    var focused by remember { mutableStateOf(false) }
    Divider()
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (color != null) Dot(color)
            Txt(label, 16f, 650)
        }
        StepBtn("remove", { onStep(-1) }, desc = "Lower $label")
        Row(
            Modifier.widthIn(min = 76.dp).height(48.dp).border(1.5.dp, if (focused) T.ring else Color.Transparent, RoundedCornerShape(12.dp)).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
        ) {
            Box {
                if (text.isEmpty() && !focused) Txt("Set", 16f, 750, T.muted)
                NumField(
                    text, { text = it }, textStyle(16f, 750, T.ink, tnum = true), "$label in $unit", decimal = decimal,
                    onFocus = { on ->
                        focused = on
                        if (!on) {
                            val v = text.toDoubleOrNull()
                            text = value
                            if (v != null && v != value.toDoubleOrNull()) onType(v)
                        }
                    },
                )
            }
            if (text.isNotEmpty()) Txt(unit, 14f, 600, T.muted)
        }
        StepBtn("add", { onStep(1) }, desc = "Raise $label")
    }
}
