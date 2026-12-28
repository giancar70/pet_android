package com.petdrive.app.features.incidents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.petdrive.app.core.model.CreatePetEventRequest
import com.petdrive.app.core.model.Document
import com.petdrive.app.core.model.PetEvent
import com.petdrive.app.core.network.ApiClient
import com.petdrive.app.core.network.ApiEndpoints
import com.petdrive.app.core.network.ApiError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class EvidenceFile(val bytes: ByteArray, val fileName: String, val mimeType: String)

sealed interface CreateEventUiState {
    data object Idle : CreateEventUiState
    data object Loading : CreateEventUiState
    data class Success(val event: PetEvent) : CreateEventUiState
    data class Error(val message: String) : CreateEventUiState
}

sealed interface IncidenciasListUiState {
    data object Loading : IncidenciasListUiState
    data class Loaded(val events: List<PetEvent>) : IncidenciasListUiState
    data class Error(val message: String) : IncidenciasListUiState
}

sealed interface IncidenciaDetailUiState {
    data object Loading : IncidenciaDetailUiState
    data class Loaded(val event: PetEvent) : IncidenciaDetailUiState
    data class Error(val message: String) : IncidenciaDetailUiState
}

sealed interface IncidenciaDocumentsUiState {
    data object Loading : IncidenciaDocumentsUiState
    data class Loaded(val documents: List<Document>) : IncidenciaDocumentsUiState
    data class Error(val message: String) : IncidenciaDocumentsUiState
}

sealed interface DeleteIncidenciaUiState {
    data object Idle : DeleteIncidenciaUiState
    data object Loading : DeleteIncidenciaUiState
    data object Success : DeleteIncidenciaUiState
    data class Error(val message: String) : DeleteIncidenciaUiState
}

class IncidentsViewModel : ViewModel() {
    private val _createState = MutableStateFlow<CreateEventUiState>(CreateEventUiState.Idle)
    val createState: StateFlow<CreateEventUiState> = _createState.asStateFlow()

    private val _listState = MutableStateFlow<IncidenciasListUiState>(IncidenciasListUiState.Loading)
    val listState: StateFlow<IncidenciasListUiState> = _listState.asStateFlow()

    private val _detailState = MutableStateFlow<IncidenciaDetailUiState>(IncidenciaDetailUiState.Loading)
    val detailState: StateFlow<IncidenciaDetailUiState> = _detailState.asStateFlow()

    private val _documentsState = MutableStateFlow<IncidenciaDocumentsUiState>(IncidenciaDocumentsUiState.Loading)
    val documentsState: StateFlow<IncidenciaDocumentsUiState> = _documentsState.asStateFlow()

    private val _deleteState = MutableStateFlow<DeleteIncidenciaUiState>(DeleteIncidenciaUiState.Idle)
    val deleteState: StateFlow<DeleteIncidenciaUiState> = _deleteState.asStateFlow()

    // Tracks which pet's list is currently held in _listState so fetchIncidencias can
    // skip a redundant network call when nothing has changed -- see that function.
    private var lastFetchedPetId: String? = null

    fun fetchIncidenciaDetail(petId: String, eventId: String) {
        _detailState.value = IncidenciaDetailUiState.Loading
        viewModelScope.launch {
            try {
                val event: PetEvent = ApiClient.get(ApiEndpoints.petEventDetail(petId, eventId))
                _detailState.value = IncidenciaDetailUiState.Loaded(event)
            } catch (e: ApiError.ServerError) {
                _detailState.value = IncidenciaDetailUiState.Error(e.errorMessage)
            } catch (e: ApiError) {
                _detailState.value = IncidenciaDetailUiState.Error(e.message ?: "No se pudo cargar la incidencia.")
            }
        }
    }

    fun fetchIncidenciaDocuments(petId: String, eventId: String) {
        _documentsState.value = IncidenciaDocumentsUiState.Loading
        viewModelScope.launch {
            try {
                val documents: List<Document> = ApiClient.get(ApiEndpoints.petEventDocuments(petId, eventId))
                _documentsState.value = IncidenciaDocumentsUiState.Loaded(documents)
            } catch (e: ApiError.ServerError) {
                _documentsState.value = IncidenciaDocumentsUiState.Error(e.errorMessage)
            } catch (e: ApiError) {
                _documentsState.value = IncidenciaDocumentsUiState.Error(e.message ?: "No se pudieron cargar los archivos.")
            }
        }
    }

    // Blocks not affected by an unrelated navigation shouldn't refetch: if this pet's
    // list is already loaded, re-entering the screen is a no-op instead of a fresh
    // network round-trip. createIncidencia/deleteIncidencia keep this list in sync
    // locally on success, so a real change is reflected without invalidating the cache.
    fun fetchIncidencias(petId: String, forceRefresh: Boolean = false) {
        if (!forceRefresh && petId == lastFetchedPetId && _listState.value is IncidenciasListUiState.Loaded) {
            return
        }
        lastFetchedPetId = petId
        if (_listState.value !is IncidenciasListUiState.Loaded) {
            _listState.value = IncidenciasListUiState.Loading
        }
        viewModelScope.launch {
            try {
                val events: List<PetEvent> = ApiClient.get(ApiEndpoints.petEvents(petId))
                _listState.value = IncidenciasListUiState.Loaded(events)
            } catch (e: ApiError.ServerError) {
                _listState.value = IncidenciasListUiState.Error(e.errorMessage)
            } catch (e: ApiError) {
                _listState.value = IncidenciasListUiState.Error(e.message ?: "No se pudieron cargar las incidencias.")
            }
        }
    }

    fun createIncidencia(
        petId: String,
        title: String,
        description: String?,
        eventDateIso: String,
        veterinaria: String? = null,
        photo: EvidenceFile? = null,
        document: EvidenceFile? = null,
    ) {
        _createState.value = CreateEventUiState.Loading
        viewModelScope.launch {
            try {
                val issuerName = veterinaria?.takeIf { it.isNotBlank() }
                val request = CreatePetEventRequest(
                    title = title,
                    description = description?.takeIf { it.isNotBlank() },
                    eventDate = eventDateIso,
                    issuerName = issuerName,
                    issuerType = if (issuerName != null) "veterinary" else null,
                )
                val event: PetEvent = ApiClient.post(ApiEndpoints.petEvents(petId), request)
                listOfNotNull(photo, document).forEach { evidence -> uploadEvidence(petId, event.id, evidence) }
                _createState.value = CreateEventUiState.Success(event)
                // Updates just this block locally instead of refetching the whole list.
                (_listState.value as? IncidenciasListUiState.Loaded)?.let {
                    _listState.value = IncidenciasListUiState.Loaded(listOf(event) + it.events)
                }
            } catch (e: ApiError.ServerError) {
                _createState.value = CreateEventUiState.Error(e.errorMessage)
            } catch (e: ApiError) {
                _createState.value = CreateEventUiState.Error(e.message ?: "No se pudo guardar la incidencia.")
            }
        }
    }

    // The incidencia itself is already saved by the time this runs, so a failed evidence
    // upload is swallowed rather than surfaced as an error for the whole save.
    private suspend fun uploadEvidence(petId: String, eventId: String, evidence: EvidenceFile) {
        try {
            ApiClient.postMultipartFile<Document>(
                path = ApiEndpoints.petDocuments(petId),
                fields = mapOf("event" to eventId),
                fileBytes = evidence.bytes,
                fileName = evidence.fileName,
                mimeType = evidence.mimeType,
            )
        } catch (e: ApiError) {
            // ignore: evidence is a best-effort attachment
        }
    }

    fun resetCreateState() {
        _createState.value = CreateEventUiState.Idle
    }

    // Soft-delete: DELETE flips the row's `deleted` flag on the backend rather than
    // removing it, scoped to this one incidencia -- other records/pets are untouched.
    fun deleteIncidencia(petId: String, eventId: String) {
        _deleteState.value = DeleteIncidenciaUiState.Loading
        viewModelScope.launch {
            try {
                ApiClient.delete(ApiEndpoints.petEventDetail(petId, eventId))
                _deleteState.value = DeleteIncidenciaUiState.Success
                // Updates just this block locally instead of refetching the whole list.
                (_listState.value as? IncidenciasListUiState.Loaded)?.let {
                    _listState.value = IncidenciasListUiState.Loaded(it.events.filterNot { event -> event.id == eventId })
                }
            } catch (e: ApiError.ServerError) {
                _deleteState.value = DeleteIncidenciaUiState.Error(e.errorMessage)
            } catch (e: ApiError) {
                _deleteState.value = DeleteIncidenciaUiState.Error(e.message ?: "No se pudo eliminar la incidencia.")
            }
        }
    }

    fun resetDeleteState() {
        _deleteState.value = DeleteIncidenciaUiState.Idle
    }
}
