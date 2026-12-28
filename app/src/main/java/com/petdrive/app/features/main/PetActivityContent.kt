package com.petdrive.app.features.main

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.petdrive.app.core.model.Consultation
import com.petdrive.app.core.model.DewormingApplication
import com.petdrive.app.core.model.Document
import com.petdrive.app.core.model.documentTypeLabel
import com.petdrive.app.core.model.PetEvent
import com.petdrive.app.core.model.Reminder
import com.petdrive.app.core.model.ReminderFrequency
import com.petdrive.app.core.model.VaccineDose
import com.petdrive.app.features.consultations.ConsultasListUiState
import com.petdrive.app.features.consultations.ConsultationsViewModel
import com.petdrive.app.features.deworming.DewormingListUiState
import com.petdrive.app.features.deworming.DewormingViewModel
import com.petdrive.app.features.files.DocumentsListUiState
import com.petdrive.app.features.files.FilesViewModel
import com.petdrive.app.core.util.relativeDateLabel
import com.petdrive.app.core.util.relativeDateTimeLabel
import com.petdrive.app.features.incidents.IncidenciasListUiState
import com.petdrive.app.features.incidents.IncidentsViewModel
import com.petdrive.app.features.reminders.RecordatoriosListUiState
import com.petdrive.app.features.reminders.RemindersViewModel
import com.petdrive.app.features.vaccines.VaccinesListUiState
import com.petdrive.app.features.vaccines.VaccinesViewModel
import com.petdrive.app.ui.theme.PetProjectTheme
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private val BrandGreen = Color(0xFF406E5F)
private val SubtitleGray = Color(0xFF666666)
private val CardBorder = Color(0xFFEFEFF4)
private val PlaceholderIconBg = Color(0xFFE3E3E3)
private val ButtonBackground = Color(0xFFF3F3F3)
private val RecordIconBg = Color(0xFFD9FEF2)
private val IncidentRed = Color(0xFFC0392B)
private val IncidentIconBg = Color(0xFFF8D7D3)

@Composable
fun PetActivityContent(
    petId: String?,
    modifier: Modifier = Modifier,
    vaccinesViewModel: VaccinesViewModel = viewModel(),
    dewormingViewModel: DewormingViewModel = viewModel(),
    consultationsViewModel: ConsultationsViewModel = viewModel(),
    incidentsViewModel: IncidentsViewModel = viewModel(),
    remindersViewModel: RemindersViewModel = viewModel(),
    filesViewModel: FilesViewModel = viewModel(),
    onAnadirVacuna: () -> Unit = {},
    onAnadirDesparasitacion: () -> Unit = {},
    onRegistrarConsulta: () -> Unit = {},
    onRegistrarIncidencia: () -> Unit = {},
    onAnadirRecordatorio: () -> Unit = {},
    onCapturarDocumento: () -> Unit = {},
    onSubirArchivo: () -> Unit = {},
    onVerVacunas: () -> Unit = {},
    onVerDesparasitacion: () -> Unit = {},
    onVerConsultas: () -> Unit = {},
    onVerIncidencias: () -> Unit = {},
    onVerDocumentos: () -> Unit = {},
    onItemClick: (ActivityCategory, String) -> Unit = { _, _ -> },
    canEdit: Boolean = true,
    canUploadDocuments: Boolean = true,
) {
    LaunchedEffect(petId) {
        if (petId != null) {
            vaccinesViewModel.fetchVacunas(petId)
            dewormingViewModel.fetchDesparasitaciones(petId)
            consultationsViewModel.fetchConsultas(petId)
            incidentsViewModel.fetchIncidencias(petId)
            // Recordatorios' own section below is commented out (dead), and the list is no
            // longer per-pet anyway (see RemindersViewModel.fetchRecordatorios) -- no fetch here.
            filesViewModel.fetchDocuments(petId)
        }
    }

    val vacunasState by vaccinesViewModel.listState.collectAsState()
    val dewormingState by dewormingViewModel.listState.collectAsState()
    val consultasState by consultationsViewModel.listState.collectAsState()
    val incidenciasState by incidentsViewModel.listState.collectAsState()
    val recordatoriosState by remindersViewModel.listState.collectAsState()
    val documentsState by filesViewModel.listState.collectAsState()

    Column(modifier = modifier.padding(horizontal = 24.dp)) {
        SectionHeader(icon = Icons.Filled.Vaccines, title = "Vacunas", onVerTodo = onVerVacunas)
        Spacer(modifier = Modifier.height(10.dp))
        VaccinesSection(vacunasState, onAnadirVacuna, onCapturarDocumento, canEdit, canUploadDocuments) { id -> onItemClick(ActivityCategory.VACCINE, id) }

        Spacer(modifier = Modifier.height(28.dp))

        SectionHeader(icon = Icons.Filled.Medication, title = "Desparasitación", onVerTodo = onVerDesparasitacion)
        Spacer(modifier = Modifier.height(10.dp))
        DewormingSection(dewormingState, onAnadirDesparasitacion, canEdit) { id -> onItemClick(ActivityCategory.DEWORMING, id) }

        Spacer(modifier = Modifier.height(28.dp))

        SectionHeader(icon = Icons.Filled.MedicalServices, title = "Consultas", onVerTodo = onVerConsultas)
        Spacer(modifier = Modifier.height(10.dp))
        ConsultasSection(consultasState, onRegistrarConsulta, canEdit) { id -> onItemClick(ActivityCategory.CONSULTA, id) }

        Spacer(modifier = Modifier.height(28.dp))

        SectionHeader(icon = Icons.Filled.ReportProblem, title = "Incidencias", onVerTodo = onVerIncidencias)
        Spacer(modifier = Modifier.height(10.dp))
        IncidenciasSection(incidenciasState, onRegistrarIncidencia, canEdit) { id -> onItemClick(ActivityCategory.INCIDENCIA, id) }

        Spacer(modifier = Modifier.height(28.dp))

        //SectionHeader(icon = Icons.Filled.CalendarMonth, title = "Recordatorios")
        // Spacer(modifier = Modifier.height(10.dp))
        // RecordatoriosSection(recordatoriosState, onAnadirRecordatorio)

        // Spacer(modifier = Modifier.height(28.dp))

        SectionHeader(icon = Icons.Filled.Description, title = "Documentos", onVerTodo = onVerDocumentos)
        Spacer(modifier = Modifier.height(10.dp))
        DocumentsSection(documentsState, onSubirArchivo, canEdit || canUploadDocuments) { id -> onItemClick(ActivityCategory.DOCUMENT, id) }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

// Home only ever shows the most recent few records per section -- the full list lives
// behind "Ver todo" (Actividad tab). Records already arrive newest-first (backend orders
// by -created_at), so "last 3" is just the first 3 of the list.
private const val HOME_SECTION_LIMIT = 3

// Overdue items must never hide behind "Ver todo" -- when any exist, show all of them
// regardless of count; only fall back to HOME_SECTION_LIMIT when nothing is overdue.
// Callers pass an already overdue-first-sorted list (see latestPerVaccine/latestPerProduct),
// so "take the first N" still surfaces the right records either way.
private fun <T> homeLimit(items: List<T>, isOverdue: (T) -> Boolean): Int {
    val overdueCount = items.count(isOverdue)
    return if (overdueCount > 0) overdueCount else HOME_SECTION_LIMIT
}

// True for a vaccine dose whose own row is no longer "live" for due-status purposes --
// superseded by a newer dose (REPLACED, shown as "Renovado") or explicitly marked not
// pending via the overdue-confirmation dialog's "No" (COMPLETED, shown as "Completada").
// Neither ever counts as overdue/al día. Vaccine-only: DewormingApplication has no
// COMPLETED status.
internal fun isVaccineDoseFinal(status: String): Boolean = status == "replaced" || status == "completed"

// Deworming counterpart of isVaccineDoseFinal -- "completed" is shown as "Completada"
// here too, set via the overdue-confirmation dialog's "No"
// (DewormingApplicationSerializer's mark_completed handling).
internal fun isDewormingFinal(status: String): Boolean = status == "replaced" || status == "completed"

private fun isVaccineOverdue(dose: VaccineDose): Boolean =
    !isVaccineDoseFinal(dose.status) && dueStatus(dose.nextDueOn)?.isOverdue == true

private fun isDewormingOverdue(application: DewormingApplication): Boolean =
    !isDewormingFinal(application.status) && dueStatus(application.nextDueOn)?.isOverdue == true

@Composable
private fun VaccinesSection(
    state: VaccinesListUiState,
    onAnadirVacuna: () -> Unit,
    onCapturarDocumento: () -> Unit,
    canEdit: Boolean,
    canUploadDocuments: Boolean,
    onOpen: (String) -> Unit,
) {
    when (state) {
        is VaccinesListUiState.Loading -> LoadingRow()
        is VaccinesListUiState.Error -> ErrorRow(state.message)
        is VaccinesListUiState.Loaded -> {
            val activeDoses = latestPerVaccine(state.doses)
            if (activeDoses.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Filled.Vaccines,
                    title = "No hay vacunas registradas",
                    description = "Sube una cartilla o registra la última vacuna aplicada.",
                    primaryLabel = if (canUploadDocuments) "Capturar documento" else null,
                    primarySublabel = if (canUploadDocuments) "Escanear, subir PDF o foto" else null,
                    secondaryLabel = if (canEdit) "Añadir manualmente" else null,
                    secondarySublabel = if (canEdit) "Registrar vacuna" else null,
                    onPrimaryClick = onCapturarDocumento,
                    onSecondaryClick = onAnadirVacuna,
                )
            } else {
                RecordList {
                    activeDoses.take(homeLimit(activeDoses, ::isVaccineOverdue)).forEach { dose -> VaccineRow(dose, onClick = { onOpen(dose.id) }) }
                }
            }
        }
    }
}

@Composable
private fun VaccineRow(dose: VaccineDose, onClick: () -> Unit) {
    // latestPerVaccine() picks one record per vaccine regardless of status, so the one
    // picked can itself be "replaced" -- e.g. edited in place (Guardar) with no newer
    // dose ever created, or the newer dose that superseded it has since been deleted.
    // Computing Vencido/Al día from such a record's date is wrong (nothing is actually
    // pending); show it as Renovado/Completada instead, same labels Actividad's full
    // history uses.
    if (isVaccineDoseFinal(dose.status)) {
        RecordRow(
            icon = Icons.Filled.Vaccines,
            title = dose.vaccine,
            subtitle = formatIsoDate(dose.appliedOn),
            onClick = onClick,
            trailing = { if (dose.status == "completed") CompletadaPill() else RenovadoPill() },
        )
        return
    }
    val dueInfo = dueStatus(dose.nextDueOn)
    if (dueInfo == null) {
        RecordRow(icon = Icons.Filled.Vaccines, title = dose.vaccine, subtitle = formatIsoDate(dose.appliedOn), onClick = onClick)
    } else {
        RecordRow(
            icon = Icons.Filled.Vaccines,
            title = dose.vaccine,
            subtitle = dueInfo.subtitle,
            onClick = onClick,
            trailing = {
                DueStatusPill(
                    label = dueInfo.pillLabel,
                    color = if (dueInfo.isOverdue) IncidentRed else BrandGreen,
                )
            },
        )
    }
}

@Composable
private fun RenovadoPill() {
    DueStatusPill(label = "Renovado", color = Color(0xFF666666))
}

@Composable
private fun CompletadaPill() {
    DueStatusPill(label = "Completada", color = Color(0xFF666666))
}

private val pillBaseFontSize = 12.sp
private val pillHorizontalPadding = 14.dp

@Composable
private fun DueStatusPill(label: String, color: Color) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val style = TextStyle(fontWeight = FontWeight.Bold, fontSize = pillBaseFontSize)
    // Fixed pill width, sized to fit "Vencido"/"Al día" -- the two states that actually
    // drive the due-date UI. "Renovado" (a longer word, shown only for superseded
    // records) shrinks its font to fit this same width instead of stretching the pill
    // past the other two states.
    val targetTextWidthPx = remember {
        maxOf(
            textMeasurer.measure(AnnotatedString("Vencido"), style).size.width,
            textMeasurer.measure(AnnotatedString("Al día"), style).size.width,
        )
    }
    val labelWidthPx = remember(label) { textMeasurer.measure(AnnotatedString(label), style).size.width }
    val fontSize = if (labelWidthPx > targetTextWidthPx) {
        pillBaseFontSize * (targetTextWidthPx.toFloat() / labelWidthPx.toFloat())
    } else {
        pillBaseFontSize
    }
    val pillWidth = with(density) { targetTextWidthPx.toDp() } + pillHorizontalPadding * 2

    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White,
        border = BorderStroke(1.5.dp, color),
    ) {
        Box(
            modifier = Modifier.width(pillWidth).padding(vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                color = color,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}

internal data class DueInfo(val subtitle: String, val pillLabel: String, val isOverdue: Boolean, val daysUntil: Long)

// "Vence en N días" while there's still time, "Venció hace N días" once the date has
// passed -- null when there's no próxima vacunación / próxima dosis set (nothing to
// show). Shared by vaccines and deworming, both of which track a next-due date.
internal fun dueStatus(nextDueOnIso: String?): DueInfo? {
    if (nextDueOnIso.isNullOrBlank()) return null
    val dueDate = try {
        LocalDate.parse(nextDueOnIso)
    } catch (e: Exception) {
        return null
    }
    val daysUntil = ChronoUnit.DAYS.between(LocalDate.now(), dueDate)
    return if (daysUntil < 0) {
        DueInfo(subtitle = "Venció hace ${-daysUntil} días", pillLabel = "Vencido", isOverdue = true, daysUntil = daysUntil)
    } else {
        DueInfo(subtitle = "Vence en $daysUntil días", pillLabel = "Al día", isOverdue = false, daysUntil = daysUntil)
    }
}

// Renewal (the "Registrar nueva aplicación" button, and the "Reemplaza a" checklist
// offered when registering a new dose/application) is offered earlier than the "Vencido"
// pill -- once something is due within a week, not only once it's actually overdue.
internal fun needsRenewal(nextDueOnIso: String?): Boolean = (dueStatus(nextDueOnIso)?.daysUntil ?: Long.MAX_VALUE) <= 7

// Dedupes to one record per vaccine, keeping the most recently created one. Status alone
// can't drive this: editing a dose's renewal date in place (VacunaDetailScreen's
// "Guardar") also sets status to "replaced", same as a genuinely new dose superseding an
// old one -- but there's no newer record to fall back to in that case, so filtering by
// status alone made the dose the user just updated vanish entirely instead of showing its
// new date. Picking the latest-created record per vaccine name handles both cases.
// Shared by VaccinesSection and InicioTab's TodoAlDiaBadge below -- both need "what's the
// one current record per vaccine" for the same reason.
// Ordered overdue-first (so what needs attention surfaces at the top of Inicio -- a
// "replaced" record is never treated as overdue here, same rule as its own pill), then by
// most-recently-created within each group.
internal fun latestPerVaccine(doses: List<VaccineDose>): List<VaccineDose> = doses
    .groupBy { it.vaccine }
    .values
    .map { group -> group.maxBy { dose -> Instant.parse(dose.createdAt) } }
    .sortedWith(
        compareByDescending<VaccineDose> { !isVaccineDoseFinal(it.status) && dueStatus(it.nextDueOn)?.isOverdue == true }
            .thenByDescending { Instant.parse(it.createdAt) }
    )

// Deworming counterpart of latestPerVaccine, deduped by product name instead.
internal fun latestPerProduct(applications: List<DewormingApplication>): List<DewormingApplication> = applications
    .groupBy { it.productName }
    .values
    .map { group -> group.maxBy { application -> Instant.parse(application.createdAt) } }
    .sortedWith(
        compareByDescending<DewormingApplication> { !isDewormingFinal(it.status) && dueStatus(it.nextDueOn)?.isOverdue == true }
            .thenByDescending { Instant.parse(it.createdAt) }
    )

@Composable
private fun DewormingSection(state: DewormingListUiState, onAnadirDesparasitacion: () -> Unit, canEdit: Boolean, onOpen: (String) -> Unit) {
    when (state) {
        is DewormingListUiState.Loading -> LoadingRow()
        is DewormingListUiState.Error -> ErrorRow(state.message)
        is DewormingListUiState.Loaded -> {
            val activeApplications = latestPerProduct(state.applications)
            if (activeApplications.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Filled.Medication,
                    title = "Sin registros de desparasitación",
                    description = "Añade una desparasitación o sube una foto del producto.",
                    primaryLabel = null,
                    primarySublabel = null,
                    secondaryLabel = if (canEdit) "Añadir manualmente" else null,
                    secondarySublabel = if (canEdit) "Registrar desparasitación" else null,
                    onSecondaryClick = onAnadirDesparasitacion,
                )
            } else {
                RecordList {
                    activeApplications.take(homeLimit(activeApplications, ::isDewormingOverdue)).forEach { application -> DewormingRow(application, onClick = { onOpen(application.id) }) }
                }
            }
        }
    }
}

@Composable
private fun DewormingRow(application: DewormingApplication, onClick: () -> Unit) {
    val title = application.productName?.takeIf { it.isNotBlank() } ?: "Desparasitación"
    // See VaccineRow's identical check above.
    if (isDewormingFinal(application.status)) {
        RecordRow(
            icon = Icons.Filled.Medication,
            title = title,
            subtitle = formatIsoDate(application.appliedOn),
            onClick = onClick,
            trailing = { if (application.status == "completed") CompletadaPill() else RenovadoPill() },
        )
        return
    }
    val dueInfo = dueStatus(application.nextDueOn)
    if (dueInfo == null) {
        RecordRow(icon = Icons.Filled.Medication, title = title, subtitle = formatIsoDate(application.appliedOn), onClick = onClick)
    } else {
        RecordRow(
            icon = Icons.Filled.Medication,
            title = title,
            subtitle = dueInfo.subtitle,
            onClick = onClick,
            trailing = {
                DueStatusPill(
                    label = dueInfo.pillLabel,
                    color = if (dueInfo.isOverdue) IncidentRed else BrandGreen,
                )
            },
        )
    }
}

@Composable
private fun ConsultasSection(state: ConsultasListUiState, onRegistrarConsulta: () -> Unit, canEdit: Boolean, onOpen: (String) -> Unit) {
    when (state) {
        is ConsultasListUiState.Loading -> LoadingRow()
        is ConsultasListUiState.Error -> ErrorRow(state.message)
        is ConsultasListUiState.Loaded -> {
            if (state.consultations.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Filled.MedicalServices,
                    title = "No hay consultas registradas",
                    description = "Registra el motivo, diagnóstico y tratamiento de la última visita al veterinario.",
                    primaryLabel = null,
                    primarySublabel = null,
                    secondaryLabel = if (canEdit) "Añadir manualmente" else null,
                    secondarySublabel = if (canEdit) "Registrar consulta" else null,
                    onSecondaryClick = onRegistrarConsulta,
                )
            } else {
                RecordList {
                    state.consultations.take(HOME_SECTION_LIMIT).forEach { consultation -> ConsultaRow(consultation, onClick = { onOpen(consultation.id) }) }
                }
            }
        }
    }
}

@Composable
private fun ConsultaRow(consultation: Consultation, onClick: () -> Unit) {
    val subtitle = buildString {
        append(formatIsoDate(consultation.consultDate))
        consultation.diagnosis?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
    }
    RecordRow(icon = Icons.Filled.MedicalServices, title = consultation.reason, subtitle = subtitle, onClick = onClick)
}

@Composable
private fun IncidenciasSection(state: IncidenciasListUiState, onRegistrarIncidencia: () -> Unit, canEdit: Boolean, onOpen: (String) -> Unit) {
    when (state) {
        is IncidenciasListUiState.Loading -> LoadingRow()
        is IncidenciasListUiState.Error -> ErrorRow(state.message)
        is IncidenciasListUiState.Loaded -> {
            if (state.events.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Filled.ReportProblem,
                    title = "No hay incidencias registradas",
                    description = "Registra algo que le haya pasado a tu mascota para llevar un mejor historial.",
                    primaryLabel = null,
                    primarySublabel = null,
                    secondaryLabel = if (canEdit) "Añadir manualmente" else null,
                    secondarySublabel = if (canEdit) "Registrar incidencia" else null,
                    onSecondaryClick = onRegistrarIncidencia,
                )
            } else {
                RecordList {
                    state.events.take(HOME_SECTION_LIMIT).forEach { event -> IncidenciaRow(event, onClick = { onOpen(event.id) }) }
                }
            }
        }
    }
}

@Composable
private fun IncidenciaRow(event: PetEvent, onClick: () -> Unit) {
    RecordRow(icon = Icons.Filled.ReportProblem, title = event.title, subtitle = formatIsoDateTime(event.eventDate), onClick = onClick)
}

@Composable
private fun DocumentsSection(state: DocumentsListUiState, onSubirArchivo: () -> Unit, canUpload: Boolean, onOpen: (String) -> Unit) {
    when (state) {
        is DocumentsListUiState.Loading -> LoadingRow()
        is DocumentsListUiState.Error -> ErrorRow(state.message)
        is DocumentsListUiState.Loaded -> {
            if (state.documents.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Filled.Description,
                    title = "Aún no hay documentos",
                    description = "Guarda análisis, estudios, cartillas o cualquier documento importante.",
                    primaryLabel = if (canUpload) "Subir Archivo" else null,
                    primarySublabel = if (canUpload) "Sube un PDF o imagen" else null,
                    primaryIcon = Icons.Filled.CloudUpload,
                    secondaryLabel = null,
                    secondarySublabel = null,
                    onPrimaryClick = onSubirArchivo,
                )
            } else {
                RecordList {
                    state.documents.take(HOME_SECTION_LIMIT).forEach { document -> DocumentRow(document, onClick = { onOpen(document.id) }) }
                }
            }
        }
    }
}

@Composable
private fun DocumentRow(document: Document, onClick: () -> Unit) {
    // A document uploaded as evidence for an incidencia shows that incidencia's title
    // and icon instead of the generic document ones, so it reads as "the incident that
    // has a file attached" rather than an unrelated standalone document.
    val linkedIncidencia = document.eventTitle
    val title = linkedIncidencia ?: (document.title?.takeIf { it.isNotBlank() } ?: "Documento")
    val dateLabel = document.documentDate?.let { formatIsoDate(it) } ?: formatIsoDateTime(document.createdAt)
    val subtitle = "${documentTypeLabel(document.documentType)} · $dateLabel"
    RecordRow(
        icon = if (linkedIncidencia != null) Icons.Filled.ReportProblem else Icons.Filled.Description,
        title = title,
        subtitle = subtitle,
        iconBg = if (linkedIncidencia != null) IncidentIconBg else RecordIconBg,
        iconTint = if (linkedIncidencia != null) IncidentRed else BrandGreen,
        onClick = onClick,
    )
}

@Composable
private fun RecordatoriosSection(state: RecordatoriosListUiState, onAnadirRecordatorio: () -> Unit) {
    when (state) {
        is RecordatoriosListUiState.Loading -> LoadingRow()
        is RecordatoriosListUiState.Error -> ErrorRow(state.message)
        is RecordatoriosListUiState.Loaded -> {
            if (state.reminders.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Filled.CalendarMonth,
                    title = "No hay recordatorios",
                    description = "Añade un recordatorio para no olvidar vacunas, desparasitaciones o controles.",
                    primaryLabel = null,
                    primarySublabel = null,
                    secondaryLabel = "Añadir manualmente",
                    secondarySublabel = "Añadir recordatorio",
                    onSecondaryClick = onAnadirRecordatorio,
                )
            } else {
                RecordList {
                    state.reminders.forEach { reminder -> RecordatorioRow(reminder) }
                }
            }
        }
    }
}

@Composable
private fun RecordatorioRow(reminder: Reminder) {
    val frequencyLabel = ReminderFrequency.entries.find { it.apiValue == reminder.frequency }?.label ?: reminder.frequency
    val subtitle = "${formatIsoDate(reminder.dueDate)} · $frequencyLabel"
    RecordRow(icon = Icons.Filled.CalendarMonth, title = reminder.title, subtitle = subtitle)
}

@Composable
private fun RecordList(content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        content()
    }
}

@Composable
private fun RecordRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconBg: Color = RecordIconBg,
    iconTint: Color = BrandGreen,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit = {},
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(text = subtitle, color = SubtitleGray, fontSize = 12.sp)
            }
            if (trailing != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailing()
            }
        }
    }
}

// Shows the shape of the eventual content (icon + two text lines, like RecordRow) with a
// pulsing shimmer instead of a spinner + "Cargando…" label, so the section's layout
// doesn't jump once the real data arrives.
@Composable
private fun LoadingRow() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SkeletonRecordRow()
        SkeletonRecordRow()
    }
}

@Composable
private fun SkeletonRecordRow() {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeletonAlpha",
    )
    val shimmerColor = PlaceholderIconBg.copy(alpha = alpha)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(shimmerColor))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(shimmerColor),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.35f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(shimmerColor),
                )
            }
        }
    }
}

@Composable
private fun ErrorRow(message: String) {
    Text(text = message, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
}

private fun formatIsoDate(iso: String): String = relativeDateLabel(iso)

private fun formatIsoDateTime(iso: String): String = relativeDateTimeLabel(iso)

@Composable
private fun SectionHeader(icon: ImageVector, title: String, onVerTodo: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(BrandGreen),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(text = title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        if (onVerTodo != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(onClick = onVerTodo),
            ) {
                Text(text = "Ver todo", color = BrandGreen, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = BrandGreen,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    primaryLabel: String?,
    primarySublabel: String?,
    secondaryLabel: String?,
    secondarySublabel: String?,
    primaryIcon: ImageVector = Icons.Filled.AddAPhoto,
    secondaryIcon: ImageVector = Icons.Filled.Edit,
    onPrimaryClick: () -> Unit = {},
    onSecondaryClick: () -> Unit = {},
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(PlaceholderIconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(text = title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = description, color = SubtitleGray, fontSize = 11.sp, lineHeight = 16.sp)
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            ) {
                if (primaryLabel != null && primarySublabel != null) {
                    ActionChip(
                        icon = primaryIcon,
                        label = primaryLabel,
                        sublabel = primarySublabel,
                        onClick = onPrimaryClick,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                if (secondaryLabel != null && secondarySublabel != null) {
                    ActionChip(
                        icon = secondaryIcon,
                        label = secondaryLabel,
                        sublabel = secondarySublabel,
                        onClick = onSecondaryClick,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionChip(icon: ImageVector, label: String, sublabel: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = ButtonBackground,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Icon(icon, contentDescription = null, tint = BrandGreen, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = label, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            Text(text = sublabel, color = SubtitleGray, fontSize = 10.sp)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EmptyStateCardPreview() {
    PetProjectTheme {
        Box(modifier = Modifier.padding(24.dp)) {
            EmptyStateCard(
                icon = Icons.Filled.Vaccines,
                title = "No hay vacunas registradas",
                description = "Sube una cartilla o registra la última vacuna aplicada.",
                primaryLabel = "Capturar documento",
                primarySublabel = "Escanear, subir PDF o foto",
                secondaryLabel = "Añadir manualmente",
                secondarySublabel = "Registrar vacuna",
            )
        }
    }
}
