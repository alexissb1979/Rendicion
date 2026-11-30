package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ClaimDao {

    @Transaction
    @Query("SELECT * FROM rendiciones ORDER BY dateMillis DESC")
    fun getAllClaimsWithItems(): Flow<List<ClaimWithItems>>

    @Transaction
    @Query("SELECT * FROM rendiciones WHERE id = :id")
    fun getClaimWithItemsById(id: Long): Flow<ClaimWithItems?>

    @Transaction
    @Query("SELECT * FROM rendiciones WHERE id = :id")
    suspend fun getClaimWithItemsByIdSuspend(id: Long): ClaimWithItems?

    @Transaction
    @Query("SELECT * FROM rendiciones")
    suspend fun getAllClaimsWithItemsSuspend(): List<ClaimWithItems>

    @Query("SELECT * FROM rendiciones WHERE claimNumber = :claimNumber LIMIT 1")
    suspend fun getClaimByNumberSuspend(claimNumber: String): ClaimEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClaim(claim: ClaimEntity): Long

    @Update
    suspend fun updateClaim(claim: ClaimEntity)

    @Delete
    suspend fun deleteClaim(claim: ClaimEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenseItem(item: ExpenseItemEntity): Long

    @Update
    suspend fun updateExpenseItem(item: ExpenseItemEntity)

    @Delete
    suspend fun deleteExpenseItem(item: ExpenseItemEntity)

    @Query("DELETE FROM gastos WHERE id = :itemId")
    suspend fun deleteExpenseItemById(itemId: Long)

    @Query("SELECT COUNT(*) FROM rendiciones")
    suspend fun getClaimCount(): Int

    @Query("SELECT COUNT(*) FROM rendiciones WHERE LOWER(TRIM(employeeName)) = LOWER(TRIM(:employeeName))")
    suspend fun getClaimCountByEmployee(employeeName: String): Int

    @Query("SELECT COUNT(*) FROM rendiciones WHERE LOWER(TRIM(employeeName)) = LOWER(TRIM(:employeeName)) AND LOWER(TRIM(costCenter)) = LOWER(TRIM(:costCenter))")
    suspend fun getClaimCountByEmployeeAndCompany(employeeName: String, costCenter: String): Int

    @Query("SELECT claimNumber FROM rendiciones WHERE claimNumber LIKE :prefix || '%'")
    suspend fun getClaimNumbersWithPrefix(prefix: String): List<String>
}
