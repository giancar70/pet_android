package com.petdrive.app.features.vaccines

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.SelectableDates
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
import com.petdrive.app.core.model.Pet
import com.petdrive.app.core.model.VaccineDose
import com.petdrive.app.features.files.VaccineDraft
import com.petdrive.app.features.incidents.SuccessCheckmark
import com.petdrive.app.features.incidents.spanishDate
import com.petdrive.app.features.main.GreetingHeader
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private val BrandGreen = Color(0xFF406E5F)
private val SubtitleGray = Color(0xFF666666)
private val CardBorder = Color(0xFFEFEFF4)

private data class SavedVacuna(val name: String, val dateDisplay: String)

private sealed interface VacunaStep {
    data object Form : VacunaStep
    data class Success(val vacuna: SavedVacuna) : VacunaStep
}

@Composable
fun RegistrarVacunaScreen(
    selectedPet: Pet?,
    userFullName: String?,
    // Set only when opened from paso5 (RevisarInformacionDetectadaScreen) to verify/edit
    // an AI-detected vaccine: prefills the form and, on Guardar, hands the edited values
    // back via onDraftSaved instead of calling the network -- nothing is registered until
    // paso5's own "Guardar registros".
    draft: VaccineDraft? = null,
    onDraftSaved: ((VaccineDraft) -> Unit)? = null,
    onRemoveDraft: (() -> Unit)? = null,
    // Set only when opened from VacunaDetailScreen's "Editar": prefills every field from
    // this already-saved dose and, on Guardar, PATCHes it in place instead of creating a
    // new one -- onBack (not the Success step) is the completion signal, same as the
    // detail screen's old inline renewal-date editor this supersedes.
    existingVacuna: VaccineDose? = null,
    onBack: () -> Unit,
    onFinish: () -> Unit = {},
    onViewActivity: () -> Unit = {},
    viewModel: VaccinesViewModel = viewModel(),
) {
    var step by remember { mutableStateOf<VacunaStep>(VacunaStep.Form) }

    when (val current = step) {
        is VacunaStep.Form -> VacunaFormContent(
            selectedPet = selectedPet,
            userFullName = userFullName,
            draft = draft,
            onDraftSaved = onDraftSaved,
            onRemoveDraft = onRemoveDraft,
            existingVacuna = existingVacuna,
            onBack = onBack,
            onSaved = { step = VacunaStep.Success(it) },
            viewModel = viewModel,
        )
        is VacunaStep.Success -> VacunaSuccessContent(
            selectedPet = selectedPet,
            userFullName = userFullName,
            onViewActivity = onViewActivity,
            onFinish = onFinish,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VacunaFormContent(
    selectedPet: Pet?,
    userFullName: String?,
    draft: VaccineDraft? = null,
    onDraftSaved: ((VaccineDraft) -> Unit)? = null,
    onRemoveDraft: (() -> Unit)? = null,
    existingVacuna: VaccineDose? = null,
    onBack: () -> Unit,
    onSaved: (SavedVacuna) -> Unit,
    viewModel: VaccinesViewModel,
) {
    val createState by viewModel.createState.collectAsState()
    val updateState by viewModel.updateState.collectAsState()

    var vacunaAplicada by remember { mutableStateOf(existingVacuna?.vaccine ?: draft?.vaccineName ?: "") }
    var date by remember {
        mutableStateOf(
            existingVacuna?.appliedOn?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?: draft?.appliedOn?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?: LocalDate.now(),
        )
    }
    var nextDueDate by remember {
        mutableStateOf(
            (existingVacuna?.nextDueOn ?: draft?.nextDueOn)?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        )
    }
    var lote by remember { mutableStateOf(existingVacuna?.lotNumber ?: draft?.lotNumber ?: "") }
    var veterinario by remember { mutableStateOf(existingVacuna?.vetName ?: "") }
    var observaciones by remember { mutableStateOf(existingVacuna?.notes ?: draft?.notes ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showNextDueDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    // Only meaningful for a brand-new dose (not edit/draft) whose "Próxima vacunación"
    // was backdated into the past -- asks for confirmation before creating it, since the
    // dose will otherwise silently show up as "Vencido" (computed from this same date vs
    // today, see PetActivityContent.kt's dueStatus()) the moment it's saved. "Sí" (still
    // pending) saves normally; "No" (not pending anymore) saves with markCompleted so the
    // dose is stored as COMPLETED instead of ACTIVE (shown as "Completada").
    var pendingOverdueConfirmDate by remember { mutableStateOf<LocalDate?>(null) }
    // Set when a create attempt gets back a 409 "ya registraste esta vacuna" -- shows a
    // confirm/cancel dialog instead of the plain red error text; "Continuar" retries the
    // same save with confirmDuplicate=true. Tracks the markCompleted used in that failed
    // attempt so the retry preserves it.
    var pendingDuplicateMessage by remember { mutableStateOf<String?>(null) }
    var lastMarkCompletedAttempt by remember { mutableStateOf(false) }

    // Recomputed every recomposition (cheap) so it reacts immediately to either date
    // picker without a separate effect -- próxima vacunación is optional, so there's
    // nothing to validate while it's unset.
    val nextDueError = nextDueDate?.let { nextDue ->
        if (!nextDue.isAfter(date)) {
            "La próxima vacunación debe ser posterior a la fecha de aplicación."
        } else {
            null
        }
    }

    // VaccinesViewModel is Activity-scoped (no Navigation-Compose back stack), so a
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
            existingVacuna != null -> viewModel.resetUpdateState()
            onDraftSaved == null -> viewModel.resetCreateState()
        }
    }
    var consumedInitialState by remember { mutableStateOf(false) }
    LaunchedEffect(createState) {
        if (existingVacuna != null || onDraftSaved != null) return@LaunchedEffect
        if (!consumedInitialState) {
            consumedInitialState = true
            return@LaunchedEffect
        }
        val state = createState
        if (state is CreateVaccineDoseUiState.Success) {
            onSaved(SavedVacuna(name = state.dose.vaccine, dateDisplay = spanishDate(date)))
        }
    }
    LaunchedEffect(createState) {
        val state = createState
        if (state is CreateVaccineDoseUiState.Error && state.isDuplicate) {
            pendingDuplicateMessage = state.message
        }
    }
    // Editing goes straight back to the detail screen on success rather than through the
    // Success step -- matches how the detail screen's old inline renewal-date editor
    // behaved, and avoids a "¡Vacuna registrada!" message that reads wrong for an edit.
    var consumedInitialUpdateState by remember { mutableStateOf(false) }
    LaunchedEffect(updateState) {
        if (existingVacuna == null) return@LaunchedEffect
        if (!consumedInitialUpdateState) {
            consumedInitialUpdateState = true
            return@LaunchedEffect
        }
        if (updateState is UpdateVaccineDoseUiState.Success) onBack()
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= System.currentTimeMillis()
                }
            }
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
            initialSelectedDateMillis = (nextDueDate ?: date)
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showNextDueDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = nextDueDatePickerState.selectedDateMillis
                    if (millis != null) {
                        nextDueDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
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

    // Shared by the main Guardar button's immediate-save path and the overdue-date
    // dialog's two buttons below -- markCompleted is only ever true from that dialog's
    // "No". existingVacuna selects PATCH (edit) vs POST (create); the draft-save path
    // never reaches here (it returns straight from the button's own onClick).
    fun saveVacuna(markCompleted: Boolean, confirmDuplicate: Boolean = false) {
        val petId = selectedPet!!.id
        if (existingVacuna != null) {
            viewModel.updateVacuna(
                petId = petId,
                doseId = existingVacuna.id,
                vaccineName = vacunaAplicada,
                appliedOnIso = date.toString(),
                nextDueOnIso = nextDueDate?.toString(),
                lotNumber = lote,
                vetName = veterinario,
                notes = observaciones,
                markCompleted = markCompleted,
            )
        } else {
            lastMarkCompletedAttempt = markCompleted
            viewModel.createVacuna(
                petId = petId,
                vaccineName = vacunaAplicada,
                appliedOnIso = date.toString(),
                nextDueOnIso = nextDueDate?.toString(),
                lotNumber = lote,
                vetName = veterinario,
                notes = observaciones,
                markCompleted = markCompleted,
                confirmDuplicate = confirmDuplicate,
            )
        }
    }

    pendingOverdueConfirmDate?.let { confirmDate ->
        AlertDialog(
            onDismissRequest = { pendingOverdueConfirmDate = null },
            title = { Text("Vacuna vencida") },
            text = { Text("La dosis prevista para el ${spanishDate(confirmDate)} ¿sigue pendiente?") },
            confirmButton = {
                TextButton(onClick = {
                    pendingOverdueConfirmDate = null
                    saveVacuna(markCompleted = false)
                }) { Text("Sí") }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingOverdueConfirmDate = null
                    saveVacuna(markCompleted = true)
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
                    saveVacuna(markCompleted = lastMarkCompletedAttempt, confirmDuplicate = true)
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
                text = if (existingVacuna != null) "Editar vacuna" else "Registrar Vacuna",
                color = BrandGreen,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(20.dp))

            FormCard {
                Text(text = "Vacuna aplicada*", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = vacunaAplicada,
                    onValueChange = { vacunaAplicada = it },
                    placeholder = { Text("Ej: Rabia, Óctuple, Leishmania...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = CardBorder,
                        focusedBorderColor = BrandGreen,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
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
                Text(text = "Próxima vacunación", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(text = "  (opcional)", color = SubtitleGray, fontSize = 10.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = nextDueDate?.let { spanishDate(it) } ?: "",
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            placeholder = { Text("Selecciona una fecha") },
                            isError = nextDueError != null,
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
                if (nextDueError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = nextDueError, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            FormCard {
                Text(text = "N° de lote", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(text = "  (opcional)", color = SubtitleGray, fontSize = 10.sp)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = lote,
                    onValueChange = { lote = it },
                    placeholder = { Text("Ej: A123845") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = CardBorder,
                        focusedBorderColor = BrandGreen,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            FormCard {
                Text(text = "Veterinario / Clínica", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(text = "  (opcional)", color = SubtitleGray, fontSize = 10.sp)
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
                Text(text = "  (opcional)", color = SubtitleGray, fontSize = 10.sp)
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
            val apiErrorMessage = (createState as? CreateVaccineDoseUiState.Error)?.takeIf { !it.isDuplicate }?.message
                ?: (updateState as? UpdateVaccineDoseUiState.Error)?.message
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
            val isLoading = createState is CreateVaccineDoseUiState.Loading || updateState is UpdateVaccineDoseUiState.Loading
            Button(
                onClick = {
                    val petId = selectedPet?.id
                    when {
                        vacunaAplicada.isBlank() -> validationError = "Ingresa el nombre de la vacuna aplicada."
                        existingVacuna == null && onDraftSaved == null && petId == null -> validationError = "Agrega una mascota primero."
                        onDraftSaved == null && nextDueDate != null && nextDueDate!!.isBefore(LocalDate.now()) -> {
                            validationError = null
                            pendingOverdueConfirmDate = nextDueDate
                        }
                        else -> {
                            validationError = null
                            if (onDraftSaved != null) {
                                onDraftSaved(
                                    VaccineDraft(
                                        vaccineName = vacunaAplicada,
                                        appliedOn = date.toString(),
                                        nextDueOn = nextDueDate?.toString(),
                                        lotNumber = lote.takeIf { it.isNotBlank() },
                                        notes = observaciones.takeIf { it.isNotBlank() },
                                    ),
                                )
                                onBack()
                            } else {
                                saveVacuna(markCompleted = false)
                            }
                        }
                    }
                },
                enabled = !isLoading && nextDueError == null,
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
                        existingVacuna != null -> "Guardar"
                        onDraftSaved != null -> "Verificar información"
                        else -> "Guardar vacuna"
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
                Text(text = "Tu información está protegida y encriptada", color = SubtitleGray, fontSize = 10.sp)
            }
            Spacer(modifier = Modifier.height(32.dp))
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
private fun VacunaSuccessContent(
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
            Text(text = "¡Vacuna registrada!", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Hemos guardado correctamente la vacuna aplicada.",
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
