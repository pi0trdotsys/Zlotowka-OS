@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package pl.nullpointerstudio.zlotowka.ui.screens.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import kotlinx.coroutines.launch
import pl.nullpointerstudio.zlotowka.ZlotowkaApp
import pl.nullpointerstudio.zlotowka.domain.AppLanguage
import pl.nullpointerstudio.zlotowka.domain.minorToInput
import pl.nullpointerstudio.zlotowka.domain.parsePlnToMinor
import pl.nullpointerstudio.zlotowka.domain.tr
import pl.nullpointerstudio.zlotowka.ui.components.Pill
import pl.nullpointerstudio.zlotowka.ui.components.PrimaryPillButton
import pl.nullpointerstudio.zlotowka.ui.components.SectionLabel
import pl.nullpointerstudio.zlotowka.ui.theme.Coral
import pl.nullpointerstudio.zlotowka.ui.theme.Lime
import pl.nullpointerstudio.zlotowka.ui.theme.Surface
import pl.nullpointerstudio.zlotowka.ui.theme.TextMuted
import pl.nullpointerstudio.zlotowka.ui.theme.TextPrimary

/** Domyślny termin nowego celu — 6 miesięcy od dziś. */
private fun defaultDeadline(): Long {
    val cal = Calendar.getInstance()
    cal.add(Calendar.MONTH, 6)
    return cal.timeInMillis
}

/** Start dzisiejszego dnia w UTC — DatePickerDialog przekazuje daty w SelectableDates jako UTC millis. */
private fun startOfTodayUtc(): Long {
    val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

/**
 * Material3 DatePicker reprezentuje dzień jako północ UTC, a nasz `deadline` to zwykły
 * epoch millis w lokalnej strefie (jak wszędzie indziej w aplikacji, np. `formatDeadline`).
 * Te dwie konwersje zamieniają dzień kalendarzowy między reprezentacjami, żeby data pokazywana
 * w pickerze i data zapisywana w `GoalEntity.deadline` zawsze wskazywały ten sam dzień.
 */
private fun localMillisToUtcPickerMillis(localMillis: Long): Long {
    val local = Calendar.getInstance()
    local.timeInMillis = localMillis
    val utc = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
    utc.clear()
    utc.set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
    return utc.timeInMillis
}

private fun utcPickerMillisToLocalMillis(utcMillis: Long): Long {
    val utc = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
    utc.timeInMillis = utcMillis
    val local = Calendar.getInstance()
    local.clear()
    local.set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH))
    return local.timeInMillis
}

private fun formatDeadline(epochMillis: Long): String =
    SimpleDateFormat(tr("dd.MM.yyyy", "d MMM yyyy"), AppLanguage.locale).format(Date(epochMillis))

@Composable
fun GoalFormScreen(goalId: String? = null, onDone: () -> Unit) {
    val context = LocalContext.current
    val app = remember(context) { ZlotowkaApp.from(context) }
    val viewModel: GoalFormViewModel = viewModel(
        factory = viewModelFactory { initializer { GoalFormViewModel(app.repository, goalId) } },
    )
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    val isEditing = goalId != null

    var label by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("") }
    var monthlyContribText by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf(defaultDeadline()) }
    var makeMain by remember { mutableStateOf(false) }
    var prefilled by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.existingGoal, uiState.isFirstGoal, uiState.loading) {
        if (uiState.loading || prefilled) return@LaunchedEffect
        val goal = uiState.existingGoal
        if (goal != null) {
            label = goal.label
            targetText = minorToInput(goal.targetMinor)
            monthlyContribText = minorToInput(goal.monthlyContribMinor)
            deadline = goal.deadline
            prefilled = true
        } else if (!isEditing) {
            makeMain = uiState.isFirstGoal
            prefilled = true
        }
    }

    val targetMinor = parsePlnToMinor(targetText) ?: 0L
    val canSave = label.isNotBlank() && targetMinor > 0L

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) tr("Edytuj cel", "Edit goal") else tr("Nowy cel", "New goal"),
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Wstecz", "Back"), tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = TextPrimary,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 24.dp),
        ) {
            SectionLabel(text = tr("Nazwa celu", "Goal name"))
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                placeholder = { Text(tr("np. Wyjazd w Bieszczady", "e.g. A trip to the mountains"), color = TextMuted, fontSize = 13.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Lime,
                    unfocusedBorderColor = Lime.copy(alpha = 0.4f),
                    focusedContainerColor = Surface,
                    unfocusedContainerColor = Surface,
                ),
            )

            SectionLabel(text = tr("Kwota docelowa", "Target amount"), modifier = Modifier.padding(top = 20.dp))
            OutlinedTextField(
                value = targetText,
                onValueChange = { input ->
                    if (input.count { it == ',' || it == '.' } <= 1) targetText = input
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                placeholder = { Text("0,00", fontSize = 24.sp, color = TextMuted) },
                textStyle = TextStyle(fontSize = 24.sp, color = TextPrimary),
                suffix = { Text("zł", color = Lime, fontSize = 14.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Lime,
                    unfocusedBorderColor = Lime.copy(alpha = 0.4f),
                    focusedContainerColor = Surface,
                    unfocusedContainerColor = Surface,
                ),
            )

            SectionLabel(text = tr("Termin", "Deadline"), modifier = Modifier.padding(top = 20.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = formatDeadline(deadline), color = TextPrimary, fontSize = 14.sp)
                Pill(
                    text = tr("Wybierz", "Choose"),
                    accent = Lime,
                    filled = true,
                    modifier = Modifier.clickable { showDatePicker = true },
                )
            }

            SectionLabel(text = tr("Miesięczna wpłata (opcjonalnie)", "Monthly deposit (optional)"), modifier = Modifier.padding(top = 20.dp))
            OutlinedTextField(
                value = monthlyContribText,
                onValueChange = { input ->
                    if (input.count { it == ',' || it == '.' } <= 1) monthlyContribText = input
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                placeholder = { Text("0,00", fontSize = 18.sp, color = TextMuted) },
                textStyle = TextStyle(fontSize = 18.sp, color = TextPrimary),
                suffix = { Text(tr("zł/mies.", "zł/month"), color = TextMuted, fontSize = 12.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Lime,
                    unfocusedBorderColor = Lime.copy(alpha = 0.4f),
                    focusedContainerColor = Surface,
                    unfocusedContainerColor = Surface,
                ),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = tr("Ustaw jako cel główny", "Make it the main goal"), color = TextPrimary, fontSize = 13.sp)
                Switch(
                    checked = makeMain,
                    onCheckedChange = { makeMain = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = Lime, checkedThumbColor = Surface),
                )
            }

            PrimaryPillButton(
                text = if (isEditing) tr("Zapisz zmiany", "Save changes") else tr("Zapisz cel", "Save goal"),
                modifier = Modifier.padding(top = 24.dp),
                onClick = {
                    if (!canSave) return@PrimaryPillButton
                    val monthlyMinor = parsePlnToMinor(monthlyContribText) ?: 0L
                    scope.launch {
                        viewModel.save(
                            label = label.trim(),
                            targetMinor = targetMinor,
                            deadline = deadline,
                            monthlyContribMinor = monthlyMinor,
                            makeMain = makeMain,
                        )
                        onDone()
                    }
                },
            )

            if (isEditing) {
                TextButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                ) {
                    Text(text = tr("Usuń cel", "Delete goal"), color = Coral, fontSize = 14.sp)
                }
            }
        }
    }

    if (showDatePicker) {
        val today = startOfTodayUtc()
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = localMillisToUtcPickerMillis(deadline),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= today
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { deadline = utcPickerMillisToLocalMillis(it) }
                    showDatePicker = false
                }) {
                    Text("OK", color = Lime)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(tr("Anuluj", "Cancel"), color = TextMuted)
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(tr("Usunąć cel?", "Delete the goal?")) },
            text = { Text(tr("Na pewno usunąć ten cel? Historia wpłat też zostanie usunięta.", "Delete this goal? Its deposit history will be deleted too.")) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    scope.launch {
                        viewModel.delete()
                        onDone()
                    }
                }) {
                    Text(tr("Usuń", "Delete"), color = Coral)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(tr("Anuluj", "Cancel"))
                }
            },
        )
    }
}
