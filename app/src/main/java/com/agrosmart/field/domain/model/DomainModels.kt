package com.agrosmart.field.domain.model

enum class UserRole {
    PRODUCER,
    TECHNICIAN
}

enum class CropType(val displayName: String) {
    MANGO_KENT("Mango Kent"),
    MANGO_EDWARD("Mango Edward")
}

enum class IrrigationType(val displayName: String) {
    DRIP("Riego por Goteo"),
    GRAVITY("Riego por Gravedad")
}

enum class SensorStatus {
    ACTIVE,
    DISCONNECTED
}

enum class AlertSeverity {
    INFO,
    WARNING,
    CRITICAL
}

enum class AlertStatus {
    PENDING,
    REVIEWED,
    DISMISSED
}

enum class ActionType(val label: String) {
    IRRIGATED("Regué"),
    NOT_IRRIGATED("No regué"),
    PENDING_REVIEW("Pendiente de revisión")
}

enum class DiscardReason(val label: String) {
    WATER_STRESS("Estrés hídrico"),
    FRUIT_CRACKING("Rajado de fruto"),
    OTHER("Otras causas")
}

data class DemoUser(
    val id: String,
    val name: String,
    val role: UserRole,
    val organization: String,
    val assignedPlotIds: List<String>
)

