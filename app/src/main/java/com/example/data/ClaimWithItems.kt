package com.example.data

import androidx.room.Embedded
import androidx.room.Relation

data class ClaimWithItems(
    @Embedded val claim: ClaimEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "claimId"
    )
    val items: List<ExpenseItemEntity>
) {
    val totalAmount: Double
        get() = items.sumOf { it.amount }

    val totalTax: Double
        get() = items.sumOf { it.taxAmount }

    val itemCount: Int
        get() = items.size

    val approvedAmount: Double
        get() = items.filter { it.status.uppercase() == "APROBADO" || it.status.uppercase() == "ACEPTADO_POR_RENDIDOR" }.sumOf { it.amount }

    val approvedCount: Int
        get() = items.count { it.status.uppercase() == "APROBADO" || it.status.uppercase() == "ACEPTADO_POR_RENDIDOR" }

    val observedCount: Int
        get() = items.count { it.status.uppercase() == "OBSERVADO" || it.status.uppercase() == "RECHAZADO" }

    val subsanadoCount: Int
        get() = items.count { it.status.uppercase() == "SUBSANADO" }

    val hasObservations: Boolean
        get() = observedCount > 0

    val isFullyApprovedOrAccepted: Boolean
        get() = items.isNotEmpty() && items.all {
            it.status.uppercase() == "APROBADO" || it.status.uppercase() == "ACEPTADO_POR_RENDIDOR"
        }
}
