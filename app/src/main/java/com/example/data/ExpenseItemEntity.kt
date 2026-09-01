package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "gastos",
    foreignKeys = [
        ForeignKey(
            entity = ClaimEntity::class,
            parentColumns = ["id"],
            childColumns = ["claimId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["claimId"])]
)
data class ExpenseItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val claimId: Long,
    val category: String, // Alimentación, Transporte, Combustible, Alojamiento, Peajes, Materiales, Otros
    val supplier: String,
    val docType: String, // Boleta, Factura, Voucher, Otro
    val docNumber: String,
    val dateMillis: Long = System.currentTimeMillis(),
    val amount: Double,
    val taxAmount: Double = 0.0,
    val imageUri: String? = null,
    val notes: String = "",
    val status: String = "PENDIENTE", // PENDIENTE, APROBADO, OBSERVADO, ACEPTADO_POR_RENDIDOR, SUBSANADO
    val rejectionReason: String = "",
    val submitterResponse: String = "",
    val replacementImageUri: String? = null
)
