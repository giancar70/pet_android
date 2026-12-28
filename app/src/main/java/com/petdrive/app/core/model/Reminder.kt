package com.petdrive.app.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CreateReminderRequest(
    val category: String,
    val title: String,
    @SerialName("due_date") val dueDate: String,
    val frequency: String = "none",
    @SerialName("custom_days") val customDays: Int? = null,
    @SerialName("notify_push") val notifyPush: Boolean = true,
    @SerialName("notify_email") val notifyEmail: Boolean = false,
)

@Serializable
data class Reminder(
    val id: String,
    val category: String,
    val title: String,
    @SerialName("due_date") val dueDate: String,
    val frequency: String,
    @SerialName("custom_days") val customDays: Int? = null,
    @SerialName("notify_push") val notifyPush: Boolean = true,
    @SerialName("notify_email") val notifyEmail: Boolean = false,
    val status: String,
    @SerialName("created_at") val createdAt: String,
    // Only populated by the cross-pet GET /pets/reminders/ endpoint (ApiEndpoints.REMINDERS_ALL) --
    // null when fetched via the per-pet GET /pets/{petId}/reminders/ endpoint, where the pet is
    // already implicit in the request. The list screen uses these to route each row's detail/delete
    // to the reminder's own pet rather than whichever pet is currently selected on the device.
    @SerialName("pet_id") val petId: String? = null,
    @SerialName("pet_name") val petName: String? = null,
    @SerialName("pet_can_edit") val petCanEdit: Boolean? = null,
)

enum class ReminderCategory(val apiValue: String, val label: String) {
    VACCINE("vaccine", "Vacuna"),
    DEWORMING("deworming", "Desparasitación"),
    MEDICATION("medication", "Medicación"),
    CONSULTATION("consultation", "Consulta"),
    OTHER("other", "Otro"),
}

enum class ReminderFrequency(val apiValue: String, val label: String) {
    NONE("none", "No se repite"),
    WEEKLY("weekly", "Semanal"),
    MONTHLY("monthly", "Mensual"),
    YEARLY("yearly", "Anual"),
    CUSTOM_DAYS("custom_days", "Cada N días"),
}
