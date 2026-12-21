package de.unserauto.app.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import de.unserauto.app.R
import de.unserauto.app.data.HaError
import de.unserauto.app.data.Schedule
import de.unserauto.app.ui.theme.AppColors
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.Locale

private val Shape = RoundedCornerShape(20.dp)

private fun clock(t: LocalTime): String = String.format(Locale.ROOT, "%d:%02d", t.hour, t.minute)

@StringRes
private fun dayLabel(d: DayOfWeek): Int = when (d) {
    DayOfWeek.MONDAY -> R.string.day_mo
    DayOfWeek.TUESDAY -> R.string.day_di
    DayOfWeek.WEDNESDAY -> R.string.day_mi
    DayOfWeek.THURSDAY -> R.string.day_do
    DayOfWeek.FRIDAY -> R.string.day_fr
    DayOfWeek.SATURDAY -> R.string.day_sa
    DayOfWeek.SUNDAY -> R.string.day_so
}

@Composable
private fun daysText(s: Schedule): String {
    val weekdays = Schedule.DAY_KEYS.keys.take(5).toSet()
    val weekend = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
    val base = when (s.days) {
        Schedule.DAY_KEYS.keys -> stringResource(R.string.sched_every_day)
        weekdays -> stringResource(R.string.sched_weekdays)
        weekend -> stringResource(R.string.sched_weekend)
        else -> Schedule.DAY_KEYS.keys.filter { it in s.days }.map { stringResource(dayLabel(it)) }.joinToString(", ")
    }
    return if (s.once) "$base · ${stringResource(R.string.sched_once_label)}" else base
}

@Composable
private fun TopBar(@StringRes title: Int, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
        IconButton(onClick = onBack) {
            Icon(painterResource(R.drawable.ms_arrow_back), stringResource(R.string.action_back), tint = AppColors.Text)
        }
        Spacer(Modifier.width(4.dp))
        Text(
            stringResource(title),
            style = MaterialTheme.typography.titleLarge,
            color = AppColors.Text,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
private fun ErrorText(error: HaError?) {
    if (error == null) return
    Text(
        stringResource(if (error is HaError.Unauthorized) R.string.sched_error_rights else R.string.sched_error),
        style = MaterialTheme.typography.bodyLarge,
        color = AppColors.StatusError,
        modifier = Modifier.fillMaxWidth().background(AppColors.ErrorSurface, RoundedCornerShape(14.dp)).padding(14.dp),
    )
}

@Composable
private fun accentSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = AppColors.OnAccent,
    checkedTrackColor = AppColors.Accent,
    uncheckedThumbColor = AppColors.TextMuted,
    uncheckedTrackColor = AppColors.SurfaceRaised,
    uncheckedBorderColor = AppColors.BorderStrong,
)

// ---- List -------------------------------------------------------------------------------

@Composable
fun ScheduleListScreen(
    schedules: List<Schedule>?,
    freeSlot: Int?,
    busy: Boolean,
    error: HaError?,
    onBack: () -> Unit,
    onNew: () -> Unit,
    onEdit: (Schedule) -> Unit,
    onToggle: (Schedule, Boolean) -> Unit,
) {
    Column(
        Modifier.fillMaxSize().background(AppColors.Background).safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TopBar(R.string.sched_title, onBack)
        Text(
            stringResource(R.string.sched_lead_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = AppColors.TextMuted,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        ErrorText(error)
        when {
            schedules == null -> Text(stringResource(R.string.sched_unsupported), color = AppColors.TextMuted)
            schedules.isEmpty() -> Text(
                stringResource(R.string.sched_none),
                style = MaterialTheme.typography.bodyLarge,
                color = AppColors.TextMuted,
                modifier = Modifier.padding(4.dp),
            )
            else -> schedules.forEach { s -> ScheduleRow(s, enabled = !busy, onEdit = { onEdit(s) }, onToggle = { onToggle(s, it) }) }
        }
        if (schedules != null) {
            if (freeSlot != null) {
                Button(
                    onClick = onNew,
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Accent, contentColor = AppColors.OnAccent),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Icon(painterResource(R.drawable.ms_add), null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.sched_new), style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Text(stringResource(R.string.sched_full), style = MaterialTheme.typography.bodyMedium, color = AppColors.TextMuted)
            }
        }
    }
}

@Composable
private fun ScheduleRow(s: Schedule, enabled: Boolean, onEdit: () -> Unit, onToggle: (Boolean) -> Unit) {
    Surface(onClick = onEdit, enabled = enabled, shape = Shape, color = AppColors.Surface, border = BorderStroke(1.dp, AppColors.Border)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    clock(s.departure),
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (s.active) AppColors.Text else AppColors.TextMuted,
                )
                Text(
                    s.name.ifBlank { stringResource(R.string.sched_name_default) } + " · " + daysText(s),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.Text,
                )
                Text(
                    if (s.active) stringResource(R.string.sched_times, clock(s.departure), clock(s.start)) else stringResource(R.string.sched_paused),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextMuted,
                )
            }
            Switch(checked = s.active, onCheckedChange = onToggle, enabled = enabled, colors = accentSwitchColors())
        }
    }
}

// ---- Editor -----------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleEditScreen(
    initial: Schedule,
    isNew: Boolean,
    busy: Boolean,
    error: HaError?,
    onBack: () -> Unit,
    onSave: (Schedule) -> Unit,
    onDelete: (Schedule) -> Unit,
) {
    var name by remember(initial.slot) { mutableStateOf(initial.name) }
    var departure by remember(initial.slot) { mutableStateOf(initial.departure) }
    var days by remember(initial.slot) { mutableStateOf(initial.days) }
    var once by remember(initial.slot) { mutableStateOf(initial.once) }
    var pickTime by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val defaultName = stringResource(R.string.sched_name_default)

    Column(
        Modifier.fillMaxSize().background(AppColors.Background).safeDrawingPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TopBar(if (isNew) R.string.sched_new else R.string.sched_edit_title, onBack)

        // Departure time
        Surface(
            onClick = { pickTime = true },
            shape = Shape,
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.Border),
        ) {
            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                Text(stringResource(R.string.sched_departure), style = MaterialTheme.typography.bodySmall, color = AppColors.TextMuted)
                Text(clock(departure), style = MaterialTheme.typography.displayLarge, color = AppColors.Text)
                Text(
                    stringResource(R.string.sched_starts, clock(departure.minusMinutes(Schedule.LEAD_MINUTES))),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.TextMuted,
                )
            }
        }

        // Days
        Text(stringResource(R.string.sched_days), style = MaterialTheme.typography.bodyMedium, color = AppColors.Text)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Schedule.DAY_KEYS.keys.forEach { d ->
                val on = d in days
                Text(
                    stringResource(dayLabel(d)),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (on) AppColors.OnAccent else AppColors.Text,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (on) AppColors.Accent else AppColors.SurfaceRaised)
                        .clickable(role = Role.Checkbox) { days = if (on) days - d else days + d }
                        .padding(top = 12.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        if (days.isEmpty()) {
            Text(stringResource(R.string.sched_need_day), style = MaterialTheme.typography.bodySmall, color = AppColors.StatusError)
        }

        // Once
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.sched_once), style = MaterialTheme.typography.bodyLarge, color = AppColors.Text)
                Text(stringResource(R.string.sched_once_sub), style = MaterialTheme.typography.bodySmall, color = AppColors.TextMuted)
            }
            Switch(checked = once, onCheckedChange = { once = it }, colors = accentSwitchColors())
        }

        // Name
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(Schedule.MAX_NAME) },
            label = { Text(stringResource(R.string.sched_name)) },
            placeholder = { Text(defaultName) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = AppColors.Text,
                unfocusedTextColor = AppColors.Text,
                focusedBorderColor = AppColors.Accent,
                unfocusedBorderColor = AppColors.BorderStrong,
                focusedLabelColor = AppColors.Accent,
                unfocusedLabelColor = AppColors.TextMuted,
                cursorColor = AppColors.Accent,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        ErrorText(error)

        Button(
            onClick = {
                onSave(
                    initial.copy(
                        name = name.trim().ifBlank { defaultName },
                        departure = departure,
                        days = days,
                        once = once,
                        active = if (isNew) true else initial.active,
                    ),
                )
            },
            enabled = !busy && days.isNotEmpty(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Accent, contentColor = AppColors.OnAccent),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            if (busy) {
                CircularProgressIndicator(color = AppColors.OnAccent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
                Text(stringResource(R.string.setup_save), style = MaterialTheme.typography.labelLarge)
            }
        }

        if (!isNew) {
            TextButton(onClick = { confirmDelete = true }, enabled = !busy, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Icon(painterResource(R.drawable.ms_delete), null, tint = AppColors.StatusError, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.sched_delete), color = AppColors.StatusError)
            }
        }
    }

    if (pickTime) {
        val state = rememberTimePickerState(initialHour = departure.hour, initialMinute = departure.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickTime = false },
            containerColor = AppColors.Surface,
            title = { Text(stringResource(R.string.sched_departure), color = AppColors.Text) },
            text = {
                TimePicker(
                    state = state,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = AppColors.SurfaceRaised,
                        selectorColor = AppColors.Accent,
                        clockDialSelectedContentColor = AppColors.OnAccent,
                        clockDialUnselectedContentColor = AppColors.Text,
                        timeSelectorSelectedContainerColor = AppColors.Accent,
                        timeSelectorSelectedContentColor = AppColors.OnAccent,
                        timeSelectorUnselectedContainerColor = AppColors.SurfaceRaised,
                        timeSelectorUnselectedContentColor = AppColors.Text,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    departure = LocalTime.of(state.hour, state.minute)
                    pickTime = false
                }) { Text(stringResource(R.string.action_ok), color = AppColors.Accent) }
            },
            dismissButton = {
                TextButton(onClick = { pickTime = false }) { Text(stringResource(R.string.action_cancel), color = AppColors.Text) }
            },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = AppColors.Surface,
            title = { Text(stringResource(R.string.sched_delete), color = AppColors.Text) },
            text = { Text(initial.name.ifBlank { defaultName } + " · " + clock(initial.departure), color = AppColors.TextMuted) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete(initial)
                }) { Text(stringResource(R.string.sched_delete), color = AppColors.StatusError) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel), color = AppColors.Text) }
            },
        )
    }
}
