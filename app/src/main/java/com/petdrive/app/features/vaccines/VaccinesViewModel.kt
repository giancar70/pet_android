package com.petdrive.app.features.vaccines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.petdrive.app.core.model.CreateVaccineDoseRequest
import com.petdrive.app.core.model.RegisterVaccinesFromDocumentRequest
import com.petdrive.app.core.model.UpdateVaccineDoseRequest
import com.petdrive.app.core.model.VaccineDose
import com.petdrive.app.core.network.ApiClient
import com.petdrive.app.core.network.ApiEndpoints
import com.petdrive.app.core.network.ApiError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface CreateVaccineDoseUiState {
    data object Idle : CreateVaccineDoseUiState
    data object Loading : CreateVaccineDoseUiState
    data class Success(val dose: VaccineDose) : CreateVaccineDoseUiState
    // isDuplicate: true when this came from the backend's 409 "ya registraste esta
    // vacuna" response -- lets the screen show a confirm/cancel dialog instead of a
    // plain red error, and retry with confirmDuplicate=true on confirmation.
    data class Error(val message: String, val isDuplicate: Boolean = false) : CreateVaccineDoseUiState
}

sealed interface VaccinesListUiState {
    data object Loading : VaccinesListUiState
    data class Loaded(val doses: List<VaccineDose>) : VaccinesListUiState
    data class Error(val message: String) : VaccinesListUiState
}

sealed interface VaccineDoseDetailUiState {
    data object Loading : VaccineDoseDetailUiState
    data class Loaded(val dose: VaccineDose) : VaccineDoseDetailUiState
    data class Error(val message: String) : VaccineDoseDetailUiState
}

sealed interface DeleteVaccineDoseUiState {
    data object Idle : DeleteVaccineDoseUiState
    data object Loading : DeleteVaccineDoseUiState
    data object Success : DeleteVaccineDoseUiState
    data class Error(val message: String) : DeleteVaccineDoseUiState
}

sealed interface RegisterVaccinesUiState {
    data object Idle : RegisterVaccinesUiState
    data object Loading : RegisterVaccinesUiState
    data class Success(val doses: List<VaccineDose>) : RegisterVaccinesUiState
    // Mirrors CreateVaccineDoseUiState.Error.isDuplicate -- see that type.
    data class Error(val message: String, val isDuplicate: Boolean = false) : RegisterVaccinesUiState
}

sealed interface UpdateVaccineDoseUiState {
    data object Idle : UpdateVaccineDoseUiState
    data object Loading : UpdateVaccineDoseUiState
    data class Success(val dose: VaccineDose) : UpdateVaccineDoseUiState
    data class Error(val message: String) : UpdateVaccineDoseUiState
}

class VaccinesViewModel : ViewModel() {
    private val _createState = MutableStateFlow<CreateVaccineDoseUiState>(CreateVaccineDoseUiState.Idle)
    val createState: StateFlow<CreateVaccineDoseUiState> = _createState.asStateFlow()

    private val _listState = MutableStateFlow<VaccinesListUiState>(VaccinesListUiState.Loading)
    val listState: StateFlow<VaccinesListUiState> = _listState.asStateFlow()

    private val _detailState = MutableStateFlow<VaccineDoseDetailUiState>(VaccineDoseDetailUiState.Loading)
    val detailState: StateFlow<VaccineDoseDetailUiState> = _detailState.asStateFlow()

    private val _deleteState = MutableStateFlow<DeleteVaccineDoseUiState>(DeleteVaccineDoseUiState.Idle)
    val deleteState: StateFlow<DeleteVaccineDoseUiState> = _deleteState.asStateFlow()

    private val _registerFromDocumentState = MutableStateFlow<RegisterVaccinesUiState>(RegisterVaccinesUiState.Idle)
    val registerFromDocumentState: StateFlow<RegisterVaccinesUiState> = _registerFromDocumentState.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateVaccineDoseUiState>(UpdateVaccineDoseUiState.Idle)
    val updateState: StateFlow<UpdateVaccineDoseUiState> = _updateState.asStateFlow()

    // Tracks which pet's list is currently held in _listState so fetchVacunas can skip
    // a redundant network call when nothing has changed (e.g. re-entering Inicio after
    // navigating to an unrelated screen) -- see fetchVacunas.
    private var lastFetchedPetId: String? = null

    fun fetchVacunaDetail(petId: String, doseId: String) {
        _detailState.value = VaccineDoseDetailUiState.Loading
        viewModelScope.launch {
            try {
                val dose: VaccineDose = ApiClient.get(ApiEndpoints.petVaccineDoseDetail(petId, doseId))
                _detailState.value = VaccineDoseDetailUiState.Loaded(dose)
            } catch (e: ApiError.ServerError) {
                _detailState.value = VaccineDoseDetailUiState.Error(e.errorMessage)
            } catch (e: ApiError) {
                _detailState.value = VaccineDoseDetailUiState.Error(e.message ?: "No se pudo cargar la vacuna.")
            }
        }
    }

    // Blocks not affected by an unrelated navigation shouldn't refetch: if this pet's
    // list is already loaded, re-entering the screen is a no-op instead of a fresh
    // network round-trip. createVacuna/deleteVacuna keep this list in sync locally on
    // success, so a real change is reflected without needing to invalidate the cache.
    fun fetchVacunas(petId: String, forceRefresh: Boolean = false) {
        if (!forceRefresh && petId == lastFetchedPetId && _listState.value is VaccinesListUiState.Loaded) {
            return
        }
        lastFetchedPetId = petId
        if (_listState.value !is VaccinesListUiState.Loaded) {
            _listState.value = VaccinesListUiState.Loading
        }
        viewModelScope.launch {
            try {
                val doses: List<VaccineDose> = ApiClient.get(ApiEndpoints.petVaccineDoses(petId))
                _listState.value = VaccinesListUiState.Loaded(doses)
            } catch (e: ApiError.ServerError) {
                _listState.value = VaccinesListUiState.Error(e.errorMessage)
            } catch (e: ApiError) {
                _listState.value = VaccinesListUiState.Error(e.message ?: "No se pudieron cargar las vacunas.")
            }
        }
    }

    fun createVacuna(
        petId: String,
        vaccineName: String,
        appliedOnIso: String,
        nextDueOnIso: String?,
        lotNumber: String?,
        vetName: String? = null,
        notes: String?,
        markCompleted: Boolean = false,
        confirmDuplicate: Boolean = false,
    ) {
        _createState.value = CreateVaccineDoseUiState.Loading
        viewModelScope.launch {
            try {
                val request = CreateVaccineDoseRequest(
                    vaccineName = vaccineName,
                    appliedOn = appliedOnIso,
                    nextDueOn = nextDueOnIso,
                    lotNumber = lotNumber?.takeIf { it.isNotBlank() },
                    vetName = vetName?.takeIf { it.isNotBlank() },
                    notes = notes?.takeIf { it.isNotBlank() },
                    markCompleted = markCompleted,
                    confirmDuplicate = confirmDuplicate,
                )
                val dose: VaccineDose = ApiClient.post(ApiEndpoints.petVaccineDoses(petId), request)
                _createState.value = CreateVaccineDoseUiState.Success(dose)
                // Updates just this block locally instead of refetching the whole list.
                (_listState.value as? VaccinesListUiState.Loaded)?.let {
                    _listState.value = VaccinesListUiState.Loaded(listOf(dose) + it.doses)
                }
            } catch (e: ApiError.ServerError) {
                _createState.value = CreateVaccineDoseUiState.Error(e.errorMessage, isDuplicate = e.code == 409)
            } catch (e: ApiError) {
                _createState.value = CreateVaccineDoseUiState.Error(e.message ?: "No se pudo guardar la vacuna.")
            }
        }
    }

    fun resetCreateState() {
        _createState.value = CreateVaccineDoseUiState.Idle
    }

    // Soft-delete: DELETE flips the row's `deleted` flag on the backend rather than
    // removing it, scoped to this one dose -- other vaccines/pets are untouched.
    fun deleteVacuna(petId: String, doseId: String) {
        _deleteState.value = DeleteVaccineDoseUiState.Loading
        viewModelScope.launch {
            try {
                ApiClient.delete(ApiEndpoints.petVaccineDoseDetail(petId, doseId))
                _deleteState.value = DeleteVaccineDoseUiState.Success
                // Updates just this block locally instead of refetching the whole list.
                (_listState.value as? VaccinesListUiState.Loaded)?.let {
                    _listState.value = VaccinesListUiState.Loaded(it.doses.filterNot { dose -> dose.id == doseId })
                }
            } catch (e: ApiError.ServerError) {
                _deleteState.value = DeleteVaccineDoseUiState.Error(e.errorMessage)
            } catch (e: ApiError) {
                _deleteState.value = DeleteVaccineDoseUiState.Error(e.message ?: "No se pudo eliminar la vacuna.")
            }
        }
    }

    fun resetDeleteState() {
        _deleteState.value = DeleteVaccineDoseUiState.Idle
    }

    // Confirms the (possibly user-edited) list of vaccines detected on a
    // document_type=vaccine_card Document, creating one VaccineDose per entry in a
    // single request -- see VaccineDoseBulkCreateFromDocumentView (apps/pet/views.py).
    fun registerFromDocument(
        petId: String,
        documentId: String,
        vaccines: List<CreateVaccineDoseRequest>,
        confirmDuplicate: Boolean = false,
    ) {
        _registerFromDocumentState.value = RegisterVaccinesUiState.Loading
        viewModelScope.launch {
            try {
                val entries = if (confirmDuplicate) vaccines.map { it.copy(confirmDuplicate = true) } else vaccines
                val doses: List<VaccineDose> = ApiClient.post(
                    ApiEndpoints.petDocumentRegisterVaccines(petId, documentId),
                    RegisterVaccinesFromDocumentRequest(vaccines = entries),
                )
                _registerFromDocumentState.value = RegisterVaccinesUiState.Success(doses)
                // Updates just this block locally instead of refetching the whole list.
                (_listState.value as? VaccinesListUiState.Loaded)?.let {
                    _listState.value = VaccinesListUiState.Loaded(doses + it.doses)
                }
            } catch (e: ApiError.ServerError) {
                _registerFromDocumentState.value = RegisterVaccinesUiState.Error(e.errorMessage, isDuplicate = e.code == 409)
            } catch (e: ApiError) {
                _registerFromDocumentState.value = RegisterVaccinesUiState.Error(e.message ?: "No se pudieron registrar las vacunas.")
            }
        }
    }

    fun resetRegisterFromDocumentState() {
        _registerFromDocumentState.value = RegisterVaccinesUiState.Idle
    }

    // Full edit of an existing dose in place (VacunaDetailScreen's "Editar", via
    // RegistrarVacunaScreen pre-filled) -- unlike "Registrar nueva aplicación", which
    // creates a brand new dose via VaccineDoseSerializer.create() (auto-replacing any
    // prior active dose of the same vaccine).
    fun updateVacuna(
        petId: String,
        doseId: String,
        vaccineName: String,
        appliedOnIso: String,
        nextDueOnIso: String?,
        lotNumber: String?,
        vetName: String? = null,
        notes: String?,
        markCompleted: Boolean = false,
    ) {
        _updateState.value = UpdateVaccineDoseUiState.Loading
        viewModelScope.launch {
            try {
                val dose: VaccineDose = ApiClient.patch(
                    ApiEndpoints.petVaccineDoseDetail(petId, doseId),
                    UpdateVaccineDoseRequest(
                        vaccineName = vaccineName,
                        appliedOn = appliedOnIso,
                        nextDueOn = nextDueOnIso,
                        lotNumber = lotNumber?.takeIf { it.isNotBlank() },
                        vetName = vetName?.takeIf { it.isNotBlank() },
                        notes = notes?.takeIf { it.isNotBlank() },
                        markCompleted = markCompleted,
                    ),
                )
                _updateState.value = UpdateVaccineDoseUiState.Success(dose)
                if (_detailState.value is VaccineDoseDetailUiState.Loaded) {
                    _detailState.value = VaccineDoseDetailUiState.Loaded(dose)
                }
                (_listState.value as? VaccinesListUiState.Loaded)?.let {
                    _listState.value = VaccinesListUiState.Loaded(it.doses.map { d -> if (d.id == dose.id) dose else d })
                }
            } catch (e: ApiError.ServerError) {
                _updateState.value = UpdateVaccineDoseUiState.Error(e.errorMessage)
            } catch (e: ApiError) {
                _updateState.value = UpdateVaccineDoseUiState.Error(e.message ?: "No se pudo actualizar la vacuna.")
            }
        }
    }

    fun resetUpdateState() {
        _updateState.value = UpdateVaccineDoseUiState.Idle
    }
}
