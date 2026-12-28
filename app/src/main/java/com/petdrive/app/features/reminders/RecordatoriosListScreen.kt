package com.petdrive.app.features.reminders

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.petdrive.app.core.model.Pet
import com.petdrive.app.core.model.Reminder
import com.petdrive.app.core.model.ReminderCategory
import com.petdrive.app.core.util.relativeReminderDateTimeLabel
import com.petdrive.app.features.incidents.spanishDate
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private val BrandGreen = Color(0xFF406E5F)
private val SubtitleGray = Color(0xFF666666)
private val ContentBackground = Color.White
private val CardBorder = Color(0xFFEFEFF4)
private val IconCircleBg = Color(0xFFD9FEF2)

internal fun categoryFor(apiValue: String): ReminderCategory? =
    ReminderCategory.entries.firstOrNull { it.apiValue == apiValue }

internal fun formatReminderDate(iso: String): String = relativeReminderDateTimeLabel(iso)

// Mirrors relativeReminderDateTimeLabel's own parsing: Reminder.due_date's first 10 chars
// are treated as the local calendar day with no zone conversion, so the day a reminder is
// filed under here always matches the day shown in its row/detail.
private fun reminderDueLocalDate(iso: String): LocalDate? =
    runCatching { LocalDate.parse(iso.take(10)) }.getOrNull()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordatoriosListScreen(
    selectedPet: Pet?,
    onBack: () -> Unit,
    onOpenDetail: (Reminder) -> Unit,
    onAnadirRecordatorio: () -> Unit,
    viewModel: RemindersViewModel = viewModel(),
) {
    val listState by viewModel.listState.collectAsState()
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.fetchRecordatorios()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ContentBackground)
            .verticalScroll(rememberScrollState()),
    ) {
        BackHandler(onBack = onBack)
        IconButton(onClick = onBack, modifier = Modifier.padding(start = 12.dp, top = 12.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Recordatorios",
                color = BrandGreen,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Revisa y gestiona los recordatorios de todas tus mascotas.",
                color = SubtitleGray,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(20.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true },
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Event, contentDescription = null, tint = BrandGreen, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Buscar por fecha", color = SubtitleGray, fontSize = 12.sp)
                        Text(
                            text = selectedDate?.let { spanishDate(it) } ?: "Todas las fechas",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                    }
                    if (selectedDate != null) {
                        IconButton(onClick = { selectedDate = null }) {
                            Icon(Icons.Filled.Close, contentDescription = "Quitar filtro de fecha", tint = SubtitleGray)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            if (selectedPet?.canEdit != false) {
                Button(
                    onClick = onAnadirRecordatorio,
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Crear recordatorio", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            when (val state = listState) {
                is RecordatoriosListUiState.Loading -> LoadingBoxRecordatorios()
                is RecordatoriosListUiState.Error -> Text(
                    text = state.message,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 14.sp,
                )
                is RecordatoriosListUiState.Loaded -> {
                    val filterDate = selectedDate
                    val visibleReminders = if (filterDate != null) {
                        state.reminders.filter { it.status == "pending" && reminderDueLocalDate(it.dueDate) == filterDate }
                    } else {
                        state.reminders
                    }
                    if (visibleReminders.isEmpty()) {
                        Text(
                            text = if (filterDate != null) {
                                "No tienes recordatorios pendientes para esa fecha."
                            } else {
                                "Aún no tienes recordatorios."
                            },
                            color = SubtitleGray,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 24.dp),
                        )
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 24.dp),
                        ) {
                            visibleReminders.forEach { reminder ->
                                RecordatorioRowItem(reminder = reminder, onClick = { onOpenDetail(reminder) })
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = (selectedDate ?: LocalDate.now()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        selectedDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun RecordatorioRowItem(reminder: Reminder, onClick: () -> Unit) {
    val category = categoryFor(reminder.category)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(IconCircleBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = category?.let { iconFor(it) } ?: Icons.Filled.Notifications,
                    contentDescription = null,
                    tint = BrandGreen,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = reminder.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                reminder.petName?.let {
                    Text(text = it, color = BrandGreen, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
                Text(
                    text = "${category?.label ?: reminder.category} · ${formatReminderDate(reminder.dueDate)}",
                    color = SubtitleGray,
                    fontSize = 12.sp,
                )
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = SubtitleGray)
        }
    }
}

@Composable
private fun LoadingBoxRecordatorios() {
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = BrandGreen)
    }
}
