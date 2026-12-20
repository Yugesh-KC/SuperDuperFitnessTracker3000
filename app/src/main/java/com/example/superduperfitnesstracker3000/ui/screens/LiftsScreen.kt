package com.example.superduperfitnesstracker3000.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.superduperfitnesstracker3000.data.Exercise
import com.example.superduperfitnesstracker3000.data.ExerciseSet
import com.example.superduperfitnesstracker3000.data.LiftSession
import com.example.superduperfitnesstracker3000.data.Stats
import com.example.superduperfitnesstracker3000.ui.components.ChartPoint
import com.example.superduperfitnesstracker3000.ui.components.DateNavigator
import com.example.superduperfitnesstracker3000.ui.components.EmptyHint
import com.example.superduperfitnesstracker3000.ui.components.SectionCard
import com.example.superduperfitnesstracker3000.ui.components.StatTile
import com.example.superduperfitnesstracker3000.ui.components.TrendLineChart
import com.example.superduperfitnesstracker3000.ui.components.fmt0
import com.example.superduperfitnesstracker3000.ui.components.fmt1
import com.example.superduperfitnesstracker3000.ui.components.fmtSigned
import com.example.superduperfitnesstracker3000.ui.components.pretty
import com.example.superduperfitnesstracker3000.ui.components.toNumberOrNull
import com.example.superduperfitnesstracker3000.ui.theme.Accent
import java.time.LocalDate

@Composable
fun LiftsScreen(
    exercises: List<Exercise>,
    sets: List<ExerciseSet>,
    onAddExercise: (String) -> Unit,
    onRenameExercise: (Long, String) -> Unit,
    onDeleteExercise: (Long) -> Unit,
    onAddSet: (Long, LocalDate, Double, Int) -> Unit,
    onDeleteSet: (Long) -> Unit,
    contentPadding: PaddingValues,
) {
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    val selected = exercises.firstOrNull { it.id == selectedId }
    BackHandler(enabled = selected != null) { selectedId = null }

    if (selected != null) {
        ExerciseDetail(
            exercise = selected,
            sets = sets.filter { it.exerciseId == selected.id },
            onBack = { selectedId = null },
            onRename = { onRenameExercise(selected.id, it) },
            onDelete = { onDeleteExercise(selected.id); selectedId = null },
            onAddSet = { date, kg, reps -> onAddSet(selected.id, date, kg, reps) },
            onDeleteSet = onDeleteSet,
            contentPadding = contentPadding,
        )
    } else {
        LiftsOverview(exercises, sets, onAddExercise, onOpen = { selectedId = it }, contentPadding)
    }
}

@Composable
private fun LiftsOverview(
    exercises: List<Exercise>,
    sets: List<ExerciseSet>,
    onAddExercise: (String) -> Unit,
    onOpen: (Long) -> Unit,
    contentPadding: PaddingValues,
) {
    var adding by remember { mutableStateOf(false) }
    val today = LocalDate.now()
    val index = Stats.strengthIndex(sets)
    val weekStart = Stats.weekStart(today)
    val thisWeek = sets.filter { it.date >= weekStart }
    val setsByExercise = sets.groupBy { it.exerciseId }

    LazyColumn(
        contentPadding = screenPadding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (index.isNotEmpty()) {
            item {
                val latest = index.last().second
                val monthAgo = index.lastOrNull { it.first <= today.minusDays(30) }?.second
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Strength", fmt0(latest), Modifier.weight(1f), accent = Accent.strength,
                        sub = monthAgo?.let { "${fmtSigned(latest - it, 0)} in 30 days" } ?: "100 = your start")
                    StatTile("This week", "${thisWeek.map { it.date }.distinct().size} days", Modifier.weight(1f),
                        sub = "${thisWeek.size} sets")
                    StatTile("Volume", "${fmt0(thisWeek.sumOf { it.weightKg * it.reps })} kg", Modifier.weight(1f),
                        accent = Accent.water, sub = "this week")
                }
            }
            item {
                SectionCard(title = "Overall strength") {
                    Text(
                        "Each exercise's latest estimated 1RM vs its first session, averaged. 100 = where you started.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TrendLineChart(
                        points = index.map { ChartPoint(it.first, it.second) },
                        label = { "index ${fmt0(it)}" },
                        color = Accent.strength,
                        baseline = 100.0,
                    )
                }
            }
        }

        item {
            Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Exercises", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                FilledTonalButton(onClick = { adding = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("New exercise")
                }
            }
        }
        if (exercises.isEmpty()) {
            item { EmptyHint("No exercises yet. Add one (e.g. “Bench press”) and start logging sets.") }
        }
        items(exercises, key = { it.id }) { ex ->
            val exSets = setsByExercise[ex.id].orEmpty()
            val sessions = Stats.liftSessions(exSets)
            val bw = Stats.isBodyweight(exSets)
            Column {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(ex.id) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(ex.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            sessions.lastOrNull()?.let { "Last: ${it.date.pretty()} · ${setsSummary(it, bw)}" } ?: "No sets yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (sessions.isNotEmpty()) {
                        Text(
                            if (bw) "${sessions.maxOf { it.bestReps }} reps" else "${fmt1(sessions.maxOf { it.bestE1rm })} kg",
                            style = MaterialTheme.typography.titleMedium,
                            color = Accent.strength,
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
                HorizontalDivider()
            }
        }
    }

    if (adding) {
        NameDialog(title = "New exercise", initial = "", confirm = "Add", onDismiss = { adding = false }) {
            onAddExercise(it)
            adding = false
        }
    }
}

private enum class LiftMetric(val title: String) {
    E1rm("Est. 1RM"), TopWeight("Top weight"), Volume("Volume"), Reps("Best reps"), TotalReps("Total reps")
}

@Composable
private fun ExerciseDetail(
    exercise: Exercise,
    sets: List<ExerciseSet>,
    onBack: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onAddSet: (LocalDate, Double, Int) -> Unit,
    onDeleteSet: (Long) -> Unit,
    contentPadding: PaddingValues,
) {
    var date by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var weightInput by rememberSaveable(exercise.id) { mutableStateOf("") }
    var repsInput by rememberSaveable(exercise.id) { mutableStateOf("") }
    var renaming by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current

    val sessions = Stats.liftSessions(sets)
    val bw = Stats.isBodyweight(sets)
    val metrics = if (bw) listOf(LiftMetric.Reps, LiftMetric.TotalReps) else listOf(LiftMetric.E1rm, LiftMetric.TopWeight, LiftMetric.Volume)
    var chosenMetric by rememberSaveable(exercise.id) { mutableStateOf(LiftMetric.E1rm) }
    val metric = if (chosenMetric in metrics) chosenMetric else metrics.first()

    val daySets = sets.filter { it.date == date }
    val lastSet = sets.lastOrNull()
    val kg = weightInput.ifBlank { "0" }.toNumberOrNull()
    val reps = repsInput.toIntOrNull()
    val valid = kg != null && kg in 0.0..1000.0 && reps != null && reps in 1..999

    fun add() {
        if (!valid) return
        onAddSet(date, kg!!, reps!!)
        focus.clearFocus()
    }

    LazyColumn(
        contentPadding = screenPadding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "All exercises") }
                Text(exercise.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = { renaming = true }) { Icon(Icons.Filled.Edit, contentDescription = "Rename") }
                IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, contentDescription = "Delete exercise") }
            }
        }

        item {
            SectionCard(title = "Log a set") {
                DateNavigator(date, onDateChange = { date = it })
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weightInput,
                        onValueChange = { v -> weightInput = v.filter { it.isDigit() || it == '.' || it == ',' }.take(6) },
                        label = { Text("Weight (kg)") },
                        placeholder = { Text(lastSet?.let { fmt1(it.weightKg) } ?: "0") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    )
                    OutlinedTextField(
                        value = repsInput,
                        onValueChange = { v -> repsInput = v.filter { it.isDigit() }.take(3) },
                        label = { Text("Reps") },
                        placeholder = { lastSet?.let { Text(it.reps.toString()) } },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { add() }),
                    )
                    Button(onClick = ::add, enabled = valid) { Text("Add") }
                }
                Text(
                    "Leave weight empty or 0 for bodyweight exercises.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                daySets.forEachIndexed { i, s ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Set ${i + 1}", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        Text(setLabel(s), style = MaterialTheme.typography.titleSmall)
                        IconButton(onClick = { onDeleteSet(s.id) }) { Icon(Icons.Filled.Close, contentDescription = "Delete set") }
                    }
                }
            }
        }

        if (sessions.isNotEmpty()) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (bw) {
                        StatTile("Best reps", "${sessions.maxOf { it.bestReps }}", Modifier.weight(1f), accent = Accent.strength)
                    } else {
                        val best = sessions.maxBy { it.bestE1rm }
                        StatTile("Best e1RM", "${fmt1(best.bestE1rm)} kg", Modifier.weight(1f), accent = Accent.strength, sub = best.date.pretty())
                        StatTile("Top weight", "${fmt1(sessions.maxOf { it.topWeight })} kg", Modifier.weight(1f))
                    }
                    StatTile("Sessions", "${sessions.size}", Modifier.weight(1f), accent = Accent.water, sub = "${sets.size} sets")
                }
            }
            item {
                SectionCard(title = "Progress") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        metrics.forEach { m ->
                            FilterChip(selected = m == metric, onClick = { chosenMetric = m }, label = { Text(m.title) })
                        }
                    }
                    TrendLineChart(
                        points = sessions.map { s ->
                            ChartPoint(s.date, when (metric) {
                                LiftMetric.E1rm -> s.bestE1rm
                                LiftMetric.TopWeight -> s.topWeight
                                LiftMetric.Volume -> s.volume
                                LiftMetric.Reps -> s.bestReps.toDouble()
                                LiftMetric.TotalReps -> s.totalReps.toDouble()
                            })
                        },
                        label = { v -> if (bw) "${fmt0(v)} reps" else "${fmt1(v)} kg" },
                        color = Accent.strength,
                    )
                }
            }
        }

        item { Text("History", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp)) }
        if (sessions.isEmpty()) {
            item { EmptyHint("No sets yet. Log your first set above.") }
        }
        items(sessions.asReversed(), key = { it.date.toEpochDay() }) { s ->
            Column {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable { date = s.date }
                        .padding(vertical = 8.dp),
                ) {
                    Row {
                        Text(s.date.pretty(), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(
                            if (bw) "${s.totalReps} reps" else "e1RM ${fmt1(s.bestE1rm)} kg",
                            style = MaterialTheme.typography.titleSmall,
                            color = Accent.strength,
                        )
                    }
                    Text(
                        setsSummary(s, bw) + if (bw) "" else " · ${fmt0(s.volume)} kg volume",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider()
            }
        }
    }

    if (renaming) {
        NameDialog(title = "Rename exercise", initial = exercise.name, confirm = "Save", onDismiss = { renaming = false }) {
            onRename(it)
            renaming = false
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${exercise.name}?") },
            text = { Text("This also deletes all ${sets.size} logged set(s). It can't be undone.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun NameDialog(title: String, initial: String, confirm: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(60) },
                label = { Text("Exercise name") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (text.isNotBlank()) onConfirm(text) }),
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(text) }, enabled = text.isNotBlank()) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun setLabel(s: ExerciseSet) = if (s.weightKg == 0.0) "${s.reps} reps" else "${fmt1(s.weightKg)} kg × ${s.reps}"

/** e.g. "80×5, 80×5, 85×3" (or "12, 10, 8 reps" for bodyweight). */
private fun setsSummary(s: LiftSession, bodyweight: Boolean) =
    if (bodyweight) s.sets.joinToString(", ") { "${it.reps}" } + " reps"
    else s.sets.joinToString(", ") { "${fmt1(it.weightKg).removeSuffix(".0")}×${it.reps}" }

private fun screenPadding(contentPadding: PaddingValues) = PaddingValues(
    start = 16.dp, end = 16.dp,
    top = contentPadding.calculateTopPadding() + 8.dp,
    bottom = contentPadding.calculateBottomPadding() + 16.dp,
)
