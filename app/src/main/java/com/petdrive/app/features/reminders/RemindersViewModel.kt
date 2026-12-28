package com.petdrive.app.features.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.petdrive.app.core.model.CreateReminderRequest
import com.petdrive.app.core.model.Reminder
import com.petdrive.app.core.network.ApiClient
import com.petdrive.app.core.network.ApiEndpoints
import com.petdrive.app.core.network.ApiError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface CreateReminderUiState {
    data object Idle : CreateReminderUiState
    data object Loading : CreateReminderUiState
    data class Success(val reminder: Reminder) : CreateReminderUiState
    data class Error(val message: String) : CreateReminderUiState
}

sealed interface RecordatoriosListUiState {
    data object Loading : RecordatoriosListUiState
    data class Loaded(val reminders: List<Reminder>) : RecordatoriosListUiState
    data class Error(val message: String) : RecordatoriosListUiState
}

sealed interface RecordatorioDetailUiState {
    data object Loading : RecordatorioDetailUiState
    data class Loaded(val reminder: Reminder) : RecordatorioDetailUiState
    data class Error(val message: String) : RecordatorioDetailUiState
}

sealed interface DeleteReminderUiState {
    data object Idle : DeleteReminderUiState
    data object Loading : DeleteReminderUiState
    data object Success : DeleteReminderUiState
    data class Error(val message: String) : DeleteReminderUiState
}

class RemindersViewModel : ViewModel() {
    private val _createState = MutableStateFlow<CreateReminderUiState>(CreateReminderUiState.Idle)
    val createState: StateFlow<CreateReminderUiState> = _createState.asStateFlow()

    private val _listState = MutableStateFlow<RecordatoriosListUiState>(RecordatoriosListUiState.Loading)
    val listState: StateFlow<RecordatoriosListUiState> = _listState.asStateFlow()

    private val _detailState = MutableStateFlow<RecordatorioDetailUiState>(RecordatorioDetailUiState.Loading)
    val detailState: StateFlow<RecordatorioDetailUiState> = _detailState.asStateFlow()

    private val _deleteState = MutableStateFlow<DeleteReminderUiState>(DeleteReminderUiState.Idle)
    val deleteState: StateFlow<DeleteReminderUiState> = _deleteState.asStateFlow()

    // Tracks whether the cross-pet list has already been fetched once, so fetchRecordatorios
    // can skip a redundant network call when nothing has changed -- see that function.
    private var hasFetchedReminders = false

    fun fetchRecordatorioDetail(petId: String, reminderId: String) {
        _detailState.value = RecordatorioDetailUiState.Loading
        viewModelScope.launch {
            try {
                val reminder: Reminder = ApiClient.get(ApiEndpoints.petReminderDetail(petId, reminderId))
                _detailState.value = RecordatorioDetailUiState.Loaded(reminder)
            } catch (e: ApiError.ServerError) {
                _detailState.value = RecordatorioDetailUiState.Error(e.errorMessage)
            } catch (e: ApiError) {
                _detailState.value = RecordatorioDetailUiState.Error(e.message ?: "No se pudo cargar el recordatorio.")
            }
        }
    }

    // Soft-delete: DELETE flips the row's `deleted` flag on the backend rather than
    // removing it, scoped to this one reminder -- other reminders/pets are untouched.
    fun deleteRecordatorio(petId: String, reminderId: String) {
        _deleteState.value = DeleteReminderUiState.Loading
        viewModelScope.launch {
            try {
                ApiClient.delete(ApiEndpoints.petReminderDetail(petId, reminderId))
                _deleteState.value = DeleteReminderUiState.Success
                // Updates just this block locally instead of refetching the whole list.
                (_listState.value as? RecordatoriosListUiState.Loaded)?.let {
                    _listState.value = RecordatoriosListUiState.Loaded(it.reminders.filterNot { r -> r.id == reminderId })
                }
            } catch (e: ApiError.ServerError) {
                _deleteState.value = DeleteReminderUiState.Error(e.errorMessage)
            } catch (e: ApiError) {
                _deleteState.value = DeleteReminderUiState.Error(e.message ?: "No se pudo eliminar el recordatorio.")
            }
        }
    }

    fun resetDeleteState() {
        _deleteState.value = DeleteReminderUiState.Idle
    }

    // Shows every reminder across every pet the tutor owns or has view access to --
    // not just whichever pet is currently selected on the device. Blocks not affected
    // by an unrelated navigation shouldn't refetch: if the list is already loaded,
    // re-entering the screen is a no-op instead of a fresh network round-trip.
    // createRecordatorio/deleteRecordatorio keep this list in sync locally on success,
    // so a real change is reflected without invalidating the cache.
    fun fetchRecordatorios(forceRefresh: Boolean = false) {
        if (!forceRefresh && hasFetchedReminders && _listState.value is RecordatoriosListUiState.Loaded) {
            return
        }
        hasFetchedReminders = true
        if (_listState.value !is RecordatoriosListUiState.Loaded) {
            _listState.value = RecordatoriosListUiState.Loading
        }
        viewModelScope.launch {
            try {
                val reminders: List<Reminder> = ApiClient.get(ApiEndpoints.REMINDERS_ALL)
                _listState.value = RecordatoriosListUiState.Loaded(reminders)
            } catch (e: ApiError.ServerError) {
                _listState.value = RecordatoriosListUiState.Error(e.errorMessage)
            } catch (e: ApiError) {
                _listState.value = RecordatoriosListUiState.Error(e.message ?: "No se pudieron cargar los recordatorios.")
            }
        }
    }

    fun createRecordatorio(
        petId: String,
        petName: String,
        category: String,
        title: String,
        dueDateIso: String,
        frequency: String,
        customDays: Int?,
        notifyPush: Boolean,
    ) {
        _createState.value = CreateReminderUiState.Loading
        viewModelScope.launch {
            try {
                val request = CreateReminderRequest(
                    category = category,
                    title = title,
                    dueDate = dueDateIso,
                    frequency = frequency,
                    customDays = customDays,
                    notifyPush = notifyPush,
                )
                val created: Reminder = ApiClient.post(ApiEndpoints.petReminders(petId), request)
                // The per-pet create endpoint's response doesn't carry pet_id/pet_name/pet_can_edit
                // (those only come from the cross-pet GET /pets/reminders/ endpoint) -- filled in
                // here from what the caller already knows, so the optimistic prepend below stays
                // consistent with rows fetched by fetchRecordatorios().
                val reminder = created.copy(petId = petId, petName = petName, petCanEdit = true)
                _createState.value = CreateReminderUiState.Success(reminder)
                // Updates just this block locally instead of refetching the whole list.
                (_listState.value as? RecordatoriosListUiState.Loaded)?.let {
                    _listState.value = RecordatoriosListUiState.Loaded(listOf(reminder) + it.reminders)
                }
            } catch (e: ApiError.ServerError) {
                _createState.value = CreateReminderUiState.Error(e.errorMessage)
            } catch (e: ApiError) {
                _createState.value = CreateReminderUiState.Error(e.message ?: "No se pudo guardar el recordatorio.")
            }
        }
    }

    fun resetCreateState() {
        _createState.value = CreateReminderUiState.Idle
    }
}
