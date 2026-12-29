package com.petdrive.app.features.deworming

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.petdrive.app.core.model.DewormingApplication
import com.petdrive.app.core.model.DewormingType
import com.petdrive.app.core.model.Pet
import com.petdrive.app.features.files.DewormingDraft
import com.petdrive.app.features.incidents.SuccessCheckmark
import com.petdrive.app.features.incidents.spanishDate
import com.petdrive.app.features.main.GreetingHeader
import com.petdrive.app.features.main.dueStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private val BrandGreen = Color(0xFF406E5F)
private val SubtitleGray = Color(0xFF666666)
private val CardBorder = Color(0xFFEFEFF4)

private fun formatDdMmYyyy(date: LocalDate): String =
    "%02d/%02d/%04d".format(date.dayOfMonth, date.monthValue, date.year)

private sealed interface DesparasitacionStep {
    data object Form : DesparasitacionStep
    data object Success : DesparasitacionStep
}

@Composable
fun RegistrarDesparasitacionScreen(
    selectedPet: Pet?,
    userFullName: String?,
    // Set only when opened from paso5 (RevisarInformacionDetectadaScreen) to verify/edit
    // an AI-detected deworming application: prefills the form and, on Guardar, hands the
    // edited values back via onDraftSaved instead of calling the network -- nothing is
    // registered until paso5's own "Guardar registros".
    draft: DewormingDraft? = null,
    onDraftSaved: ((DewormingDraft) -> Unit)? = null,
    onRemoveDraft: (() -> Unit)? = null,
    // Set only when opened from DesparasitacionDetailScreen's "Editar": prefills every
    // field from this already-saved application and, on Guardar, PATCHes it in place
    // instead of creating a new one -- onBack (not the Success step) is the completion
    // signal, same as the detail screen's old inline renewal-date editor this supersedes.
    existingDesparasitacion: DewormingApplication? = null,
    onBack: () -> Unit,
    onFinish: () -> Unit = {},
    onViewActivity: () -> Unit = {},
    viewModel: DewormingViewModel = viewModel(),
) {
    var step by remember { mutableStateOf<DesparasitacionStep>(DesparasitacionStep.Form) }

    when (step) {
        is DesparasitacionStep.Form -> DesparasitacionFormContent(
            selectedPet = selectedPet,
            userFullName = userFullName,
            draft = draft,
            onDraftSaved = onDraftSaved,
            onRemoveDraft = onRemoveDraft,
            existingDesparasitacion = existingDesparasitacion,
            onBack = onBack,
            onSaved = { step = DesparasitacionStep.Success },
            viewModel = viewModel,
        )
        is DesparasitacionStep.Success -> DesparasitacionSuccessContent(
            selectedPet = selectedPet,
            userFullName = userFullName,
            onViewActivity = onViewActivity,
            onFinish = onFinish,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DesparasitacionFormContent(
    selectedPet: Pet?,
    userFullName: String?,
    draft: DewormingDraft? = null,
    onDraftSaved: ((DewormingDraft) -> Unit)? = null,
    onRemoveDraft: (() -> Unit)? = null,
    existingDesparasitacion: DewormingApplication? = null,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: DewormingViewModel,
) {
    val createState by viewModel.createState.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val listState by viewModel.listState.collectAsState()

    var tipo by remember {
        mutableStateOf(
            DewormingType.entries.firstOrNull { it.apiValue == (existingDesparasitacion?.dewormingType ?: draft?.dewormingType) }
                ?: DewormingType.INTERNAL,
        )
    }
    var date by remember {
        mutableStateOf(
            (existingDesparasitacion?.appliedOn ?: draft?.appliedOn)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?: LocalDate.now(),
        )
    }
    var producto by remember { mutableStateOf(existingDesparasitacion?.productName ?: draft?.productName ?: "") }
    var nextDueOn by remember {
        mutableStateOf(
            (existingDesparasitacion?.nextDueOn ?: draft?.nextDueOn)?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        )
    }
    var veterinario by remember { mutableStateOf(existingDesparasitacion?.clinicName ?: "") }
    var observaciones by remember { mutableStateOf(existingDesparasitacion?.notes ?: draft?.notes ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showNextDueDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var pendingWarningDate by remember { mutableStateOf<LocalDate?>(null) }
    // Only meaningful for a brand-new application (not edit/draft) whose "Próxima
    // aplicación prevista" was backdated into the past -- asks for confirmation before
    // creating it, since the application will otherwise silently show up as "Vencido"
    // (computed from this same date vs today, see PetActivityContent.kt's dueStatus())
    // the moment it's saved. Mutually exclusive with pendingWarningDate above: that one
    // only fires once this one doesn't (see the submit button's when-branch ordering).
    var pendingOverdueConfirmDate by remember { mutableStateOf<LocalDate?>(null) }
    // Set when a create attempt gets back a 409 "ya registraste esta desparasitación" --
    // shows a confirm/cancel dialog instead of the plain red error text; "Continuar"
    // retries the same save with confirmDuplicate=true. Tracks the markCompleted used in
    // that failed attempt so the retry preserves it.
    var pendingDuplicateMessage by remember { mutableStateOf<String?>(null) }
    var lastMarkCompletedAttempt by remember { mutableStateOf(false) }

    LaunchedEffect(selectedPet?.id) {
        if (onDraftSaved == null && existingDesparasitacion == null) selectedPet?.id?.let { viewModel.fetchDesparasitaciones(it) }
    }

    // The nearest not-yet-due "próxima desparasitación" already on record, regardless of
    // type -- the backend doesn't expose deworming_type on read, so this can't be scoped
    // to the same type as the one being registered. Used to warn before creating a second
    // one ahead of schedule (see the confirmation dialog below).
    // Not relevant while editing an existing application in place -- the warning is
    // about creating a *second* one ahead of schedule, which doesn't apply here.
    val upcomingDueDate: LocalDate? = if (existingDesparasitacion != null) null else {
        (listState as? DewormingListUiState.Loaded)?.applications
            ?.filter { it.status == "active" }
            ?.mapNotNull { app ->
                val nextDueOn = app.nextDueOn ?: return@mapNotNull null
                val info = dueStatus(nextDueOn) ?: return@mapNotNull null
                if (info.isOverdue) null else runCatching { LocalDate.parse(nextDueOn) }.getOrNull()
            }
            ?.minOrNull()
    }

    // Shared by the main Guardar button's immediate-save path and the overdue-date
    // dialog's two buttons below -- markCompleted is only ever true from that dialog's
    // "No". existingDesparasitacion selects PATCH (edit) vs POST (create); the
    // draft-save path never reaches here (it returns straight from the button's own
    // onClick).
    fun submit(markCompleted: Boolean, confirmDuplicate: Boolean = false) {
        val petId = selectedPet?.id ?: return
        if (existingDesparasitacion != null) {
            viewModel.updateDesparasitacion(
                petId = petId,
                applicationId = existingDesparasitacion.id,
                dewormingType = tipo.apiValue,
                appliedOnIso = date.toString(),
                nextDueOnIso = nextDueOn?.toString(),
                durationMonths = null,
                productName = producto,
                clinicName = veterinario,
                notes = observaciones,
                markCompleted = markCompleted,
            )
        } else {
            lastMarkCompletedAttempt = markCompleted
            viewModel.createDesparasitacion(
                petId = petId,
                dewormingType = tipo.apiValue,
                appliedOnIso = date.toString(),
                nextDueOnIso = nextDueOn?.toString(),
                durationMonths = null,
                productName = producto,
                clinicName = veterinario,
                notes = observaciones,
                markCompleted = markCompleted,
                confirmDuplicate = confirmDuplicate,
            )
        }
    }

    // DewormingViewModel is Activity-scoped (no Navigation-Compose back stack), so a
    // prior success can still be sitting in createState when this screen re-enters —
    // resetting it here races the LaunchedEffect(createState) below (collectAsState's
    // initial value may already have latched onto the stale Success before the reset's
    // StateFlow emission propagates), which could bounce straight to the success step.
    // Guarding with consumedInitialState sidesteps the race entirely: the first firing
    // of LaunchedEffect(createState) is always ignored regardless of what it sees, and
    // only a later, genuine transition (Loading -> Success from this screen's own save)
    // triggers onSaved.
    LaunchedEffect(Unit) {
        when {
            existingDesparasitacion != null -> viewModel.resetUpdateState()
            onDraftSaved == null -> viewModel.resetCreateState()
        }
    }
    var consumedInitialState by remember { mutableStateOf(false) }
    LaunchedEffect(createState) {
        if (existingDesparasitacion != null || onDraftSaved != null) return@LaunchedEffect
        if (!consumedInitialState) {
            consumedInitialState = true
            return@LaunchedEffect
        }
        if (createState is CreateDewormingUiState.Success) {
            onSaved()
        }
    }
    LaunchedEffect(createState) {
        val state = createState
        if (state is CreateDewormingUiState.Error && state.isDuplicate) {
            pendingDuplicateMessage = state.message
        }
    }
    // Editing goes straight back to the detail screen on success rather than through the
    // Success step -- matches how the detail screen's old inline renewal-date editor
    // behaved, and avoids a "¡Desparasitación registrada!" message that reads wrong for
    // an edit.
    var consumedInitialUpdateState by remember { mutableStateOf(false) }
    LaunchedEffect(updateState) {
        if (existingDesparasitacion == null) return@LaunchedEffect
        if (!consumedInitialUpdateState) {
            consumedInitialUpdateState = true
            return@LaunchedEffect
        }
        if (updateState is UpdateDewormingUiState.Success) onBack()
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= System.currentTimeMillis()
                }
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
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

    if (showNextDueDatePicker) {
        val nextDueDatePickerState = rememberDatePickerState(
            initialSelectedDateMillis = (nextDueOn ?: date).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showNextDueDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = nextDueDatePickerState.selectedDateMillis
                    if (millis != null) {
                        nextDueOn = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showNextDueDatePicker = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { showNextDueDatePicker = false }) { Text("Cancelar") }
            },
        ) {
            DatePicker(state = nextDueDatePickerState)
        }
    }

    pendingWarningDate?.let { warningDate ->
        AlertDialog(
            onDismissRequest = { pendingWarningDate = null },
            title = { Text("Desparasitación programada") },
            text = {
                Text(
                    "La próxima desparasitación está prevista para ${formatDdMmYyyy(warningDate)}. " +
                        "¿Quieres registrar una nueva desparasitación igualmente?",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingWarningDate = null
                    submit(markCompleted = false)
                }) { Text("Registrar igualmente") }
            },
            dismissButton = {
                TextButton(onClick = { pendingWarningDate = null }) { Text("Cancelar") }
            },
        )
    }

    pendingOverdueConfirmDate?.let { confirmDate ->
        AlertDialog(
            onDismissRequest = { pendingOverdueConfirmDate = null },
            title = { Text("Desparasitación vencida") },
            text = { Text("La desparasitación prevista para el ${spanishDate(confirmDate)} ¿sigue pendiente?") },
            confirmButton = {
                TextButton(onClick = {
                    pendingOverdueConfirmDate = null
                    submit(markCompleted = false)
                }) { Text("Sí") }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingOverdueConfirmDate = null
                    submit(markCompleted = true)
                }) { Text("No") }
            },
        )
    }

    pendingDuplicateMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { pendingDuplicateMessage = null; viewModel.resetCreateState() },
            title = { Text("Registro duplicado") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = {
                    pendingDuplicateMessage = null
                    submit(markCompleted = lastMarkCompletedAttempt, confirmDuplicate = true)
                }) { Text("Continuar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDuplicateMessage = null; viewModel.resetCreateState() }) { Text("Cancelar") }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState()),
    ) {
        BackHandler(onBack = onBack)
        IconButton(onClick = onBack, modifier = Modifier.padding(start = 12.dp, top = 12.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
        }
        GreetingHeader(
            selectedPet = selectedPet,
            userFullName = userFullName,
            hasPets = selectedPet != null,
            onSwitchPetClick = {},
            canSwitchPet = false,
        )

        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (existingDesparasitacion != null) "Editar desparasitación" else "Registrar Desparasitación",
                color = BrandGreen,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(20.dp))

            FormCard {
                Text(text = "Tipo*", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DewormingType.entries.forEach { option ->
                        TypeChip(
                            label = option.label,
                            selected = tipo == option,
                            onClick = { tipo = option },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(text = "Fecha de aplicación*", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = spanishDate(date),
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = CardBorder,
                                focusedBorderColor = BrandGreen,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { showDatePicker = true },
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .background(BrandGreen, RoundedCornerShape(12.dp))
                            .clickable { showDatePicker = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(text = "Producto", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(text = "  (Recomendado)", color = SubtitleGray, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = producto,
                    onValueChange = { producto = it },
                    placeholder = { Text("Ej: Bravecto") },
                    singleLine = true,
                    trailingIcon = { Icon(Icons.Filled.ChevronRight, contentDescription = null) },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = CardBorder,
                        focusedBorderColor = BrandGreen,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(16.dp))
                Text(text = "Próxima aplicación prevista*", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = nextDueOn?.let { spanishDate(it) } ?: "",
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            placeholder = { Text("Selecciona una fecha") },
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = CardBorder,
                                focusedBorderColor = BrandGreen,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { showNextDueDatePicker = true },
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .background(BrandGreen, RoundedCornerShape(12.dp))
                            .clickable { showNextDueDatePicker = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            FormCard {
                Text(text = "Veterinario / Clínica", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(text = "  (opcional)", color = SubtitleGray, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = veterinario,
                    onValueChange = { veterinario = it },
                    placeholder = { Text("Clínica Vetra") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = CardBorder,
                        focusedBorderColor = BrandGreen,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(text = "Observaciones", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(text = "  (opcional)", color = SubtitleGray, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = observaciones,
                    onValueChange = { if (it.length <= 300) observaciones = it },
                    placeholder = { Text("Ej: Estado general, reacciones, notas...") },
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = CardBorder,
                        focusedBorderColor = BrandGreen,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "${observaciones.length}/300",
                    color = SubtitleGray,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End,
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            val apiErrorMessage = (createState as? CreateDewormingUiState.Error)?.takeIf { !it.isDuplicate }?.message
                ?: (updateState as? UpdateDewormingUiState.Error)?.message
            if (validationError != null || apiErrorMessage != null) {
                Text(
                    text = validationError ?: apiErrorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
            val isLoading = createState is CreateDewormingUiState.Loading || updateState is UpdateDewormingUiState.Loading
            Button(
                onClick = {
                    when {
                        existingDesparasitacion == null && onDraftSaved == null && selectedPet?.id == null ->
                            validationError = "Agrega una mascota primero."
                        nextDueOn == null ->
                            validationError = "Selecciona la próxima fecha prevista."
                        onDraftSaved != null -> {
                            validationError = null
                            onDraftSaved(
                                DewormingDraft(
                                    dewormingType = tipo.apiValue,
                                    productName = producto.takeIf { it.isNotBlank() },
                                    appliedOn = date.toString(),
                                    nextDueOn = nextDueOn?.toString(),
                                    durationMonths = null,
                                    notes = observaciones.takeIf { it.isNotBlank() },
                                ),
                            )
                            onBack()
                        }
                        nextDueOn!!.isBefore(LocalDate.now()) -> {
                            validationError = null
                            pendingOverdueConfirmDate = nextDueOn
                        }
                        existingDesparasitacion != null -> {
                            validationError = null
                            submit(markCompleted = false)
                        }
                        upcomingDueDate != null -> {
                            validationError = null
                            pendingWarningDate = upcomingDueDate
                        }
                        else -> {
                            validationError = null
                            submit(markCompleted = false)
                        }
                    }
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.height(20.dp))
                } else {
                    val label = when {
                        existingDesparasitacion != null -> "Guardar"
                        onDraftSaved != null -> "Verificar información"
                        else -> "Guardar desparasitación"
                    }
                    Text(text = label, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (onRemoveDraft != null) {
                Spacer(modifier = Modifier.height(10.dp))
                TextButton(onClick = { onRemoveDraft(); onBack() }, modifier = Modifier.fillMaxWidth()) {
                    Text(text = "Quitar de la lista", color = Color(0xFFC0392B), fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = SubtitleGray, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "Tu información está protegida y encriptada", color = SubtitleGray, fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun TypeChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    if (selected) {
        Button(
            onClick = onClick,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
            modifier = modifier,
        ) {
            Text(text = label, fontSize = 13.sp, maxLines = 1)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = SubtitleGray),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
            modifier = modifier,
        ) {
            Text(text = label, fontSize = 13.sp, maxLines = 1)
        }
    }
}

@Composable
private fun FormCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun DesparasitacionSuccessContent(
    selectedPet: Pet?,
    userFullName: String?,
    onViewActivity: () -> Unit,
    onFinish: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
    ) {
        GreetingHeader(
            selectedPet = selectedPet,
            userFullName = userFullName,
            hasPets = selectedPet != null,
            onSwitchPetClick = {},
            canSwitchPet = false,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SuccessCheckmark()
            Spacer(modifier = Modifier.height(20.dp))
            Text(text = "¡Desparasitación registrada!", fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Hemos guardado correctamente la desparasitación aplicada.",
                color = SubtitleGray,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            Button(
                onClick = onViewActivity,
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text(text = "Ver en Actividad", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onFinish,
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandGreen),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text(text = "Finalizar", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
