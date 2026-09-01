package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "rendiciones")
data class ClaimEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val claimNumber: String,
    val title: String,
    val employeeName: String,
    val costCenter: String,
    val department: String,
    val currency: String = "CLP",
    val dateMillis: Long = System.currentTimeMillis(),
    val status: String = "REGISTRADA", // REGISTRADA
    val notes: String = "",
    val hasAdvance: Boolean = false,
    val advanceAmount: Double = 0.0
)
