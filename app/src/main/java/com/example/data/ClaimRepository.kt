package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

sealed class SyncState {
    object Idle : SyncState()
    object Syncing : SyncState()
    object Success : SyncState()
    data class Error(val message: String, val detailedError: String? = null) : SyncState()
}

class ClaimRepository(private val claimDao: ClaimDao, private val context: Context) {

    companion object {
        private val _syncState = MutableStateFlow<SyncState>(SyncState.Success)
        val syncState = _syncState.asStateFlow()

        fun updateSyncState(state: SyncState) {
            _syncState.value = state
        }
    }

    val allClaims: Flow<List<ClaimWithItems>> = claimDao.getAllClaimsWithItems()

    fun getClaimById(id: Long): Flow<ClaimWithItems?> = claimDao.getClaimWithItemsById(id)

    suspend fun insertClaim(claim: ClaimEntity): Long {
        return claimDao.insertClaim(claim)
    }

    suspend fun updateClaim(claim: ClaimEntity) {
        claimDao.updateClaim(claim)
    }

    suspend fun deleteClaim(claim: ClaimEntity) {
        claimDao.deleteClaim(claim)
    }

    suspend fun insertExpenseItem(item: ExpenseItemEntity): Long {
        return claimDao.insertExpenseItem(item)
    }

    suspend fun updateExpenseItem(item: ExpenseItemEntity) {
        claimDao.updateExpenseItem(item)
    }

    suspend fun deleteExpenseItem(item: ExpenseItemEntity) {
        claimDao.deleteExpenseItem(item)
    }

    suspend fun deleteExpenseItemById(itemId: Long) {
        claimDao.deleteExpenseItemById(itemId)
    }

    suspend fun getClaimCountByEmployee(employeeName: String): Int {
        return claimDao.getClaimCountByEmployee(employeeName)
    }

    suspend fun getClaimCountByEmployeeAndCompany(employeeName: String, costCenter: String): Int {
        return claimDao.getClaimCountByEmployeeAndCompany(employeeName, costCenter)
    }

    suspend fun getClaimNumbersWithPrefix(prefix: String): List<String> {
        return claimDao.getClaimNumbersWithPrefix(prefix)
    }

    suspend fun getClaimByNumber(claimNumber: String): ClaimEntity? {
        return claimDao.getClaimByNumberSuspend(claimNumber)
    }

    suspend fun populateSampleDataIfNeeded() = withContext(Dispatchers.IO) {
        if (claimDao.getClaimCount() == 0) {
            // Generate sample receipt images on disk
            val receiptImage1 = createSampleReceiptImage(
                title = "BOLETA DE VENTA",
                merchant = "Restaurante El Navegante",
                amountStr = "$34.500 CLP",
                docNo = "B-88392",
                dateStr = "05/08/2026",
                filename = "sample_receipt_1.png"
            )
            val receiptImage2 = createSampleReceiptImage(
                title = "VOUCHER COMBUSTIBLE",
                merchant = "Estación Copec Central",
                amountStr = "$45.000 CLP",
                docNo = "V-40112",
                dateStr = "06/08/2026",
                filename = "sample_receipt_2.png"
            )
            val receiptImage3 = createSampleReceiptImage(
                title = "FACTURA DE COMPRA",
                merchant = "Librería & Oficina Express",
                amountStr = "$18.900 CLP",
                docNo = "F-10294",
                dateStr = "04/08/2026",
                filename = "sample_receipt_3.png"
            )

            val claim1Id = claimDao.insertClaim(
                ClaimEntity(
                    claimNumber = "REND-CM-ANTKO-001",
                    title = "Gira Comercial Zona Sur - Puerto Montt",
                    employeeName = "Carlos Mendoza",
                    costCenter = "Antko",
                    department = "Gerencia Comercial",
                    currency = "CLP",
                    dateMillis = System.currentTimeMillis() - 86400000L * 2,
                    status = "REGISTRADA",
                    notes = "Gastos de viaje por reuniones con clientes clave y presentación de propuesta."
                )
            )

            claimDao.insertExpenseItem(
                ExpenseItemEntity(
                    claimId = claim1Id,
                    category = "Alimentación",
                    supplier = "Restaurante El Navegante",
                    docType = "Boleta",
                    docNumber = "B-88392",
                    dateMillis = System.currentTimeMillis() - 86400000L * 2,
                    amount = 34500.0,
                    taxAmount = 5508.0,
                    imageUri = receiptImage1,
                    notes = "Almuerzo de trabajo con cliente distribuidor."
                )
            )

            claimDao.insertExpenseItem(
                ExpenseItemEntity(
                    claimId = claim1Id,
                    category = "Combustible",
                    supplier = "Estación Copec Central",
                    docType = "Voucher",
                    docNumber = "V-40112",
                    dateMillis = System.currentTimeMillis() - 86400000L * 2 + 3600000L,
                    amount = 45000.0,
                    taxAmount = 7185.0,
                    imageUri = receiptImage2,
                    notes = "Carga de combustible vehículo corporativo."
                )
            )

            val claim2Id = claimDao.insertClaim(
                ClaimEntity(
                    claimNumber = "REND-AMS-WATERFLOW-001",
                    title = "Insumos Oficina y Materiales Taller",
                    employeeName = "Ana María Silva",
                    costCenter = "Waterflow",
                    department = "Administración",
                    currency = "CLP",
                    dateMillis = System.currentTimeMillis() - 86400000L * 5,
                    status = "REGISTRADA",
                    notes = "Compra urgente de insumos de impresión y carpetas corporativas."
                )
            )

            claimDao.insertExpenseItem(
                ExpenseItemEntity(
                    claimId = claim2Id,
                    category = "Materiales",
                    supplier = "Librería & Oficina Express",
                    docType = "Factura",
                    docNumber = "F-10294",
                    dateMillis = System.currentTimeMillis() - 86400000L * 5,
                    amount = 18900.0,
                    taxAmount = 3017.0,
                    imageUri = receiptImage3,
                    notes = "Respaldo digital adjunto."
                )
            )
        }
    }

    private fun createSampleReceiptImage(
        title: String,
        merchant: String,
        amountStr: String,
        docNo: String,
        dateStr: String,
        filename: String
    ): String {
        return try {
            val file = File(context.filesDir, filename)
            if (file.exists()) return file.absolutePath

            val width = 600
            val height = 800
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // Background
            canvas.drawColor(Color.parseColor("#F8FAFC"))

            val paint = Paint().apply { isAntiAlias = true }

            // Receipt paper background
            paint.color = Color.WHITE
            canvas.drawRoundRect(RectF(40f, 40f, width - 40f, height - 40f), 24f, 24f, paint)

            // Border
            paint.color = Color.parseColor("#CBD5E1")
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f
            canvas.drawRoundRect(RectF(40f, 40f, width - 40f, height - 40f), 24f, 24f, paint)

            // Header Banner
            paint.style = Paint.Style.FILL
            paint.color = Color.parseColor("#0F172A")
            canvas.drawRoundRect(RectF(40f, 40f, width - 40f, 160f), 24f, 24f, paint)

            // Header text
            paint.color = Color.WHITE
            paint.textSize = 32f
            paint.isFakeBoldText = true
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("DOCUMENTO DE RESPALDO", width / 2f, 110f, paint)

            // Title
            paint.color = Color.parseColor("#0284C7")
            paint.textSize = 34f
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(title, width / 2f, 220f, paint)

            // Merchant
            paint.color = Color.parseColor("#1E293B")
            paint.textSize = 30f
            paint.isFakeBoldText = true
            canvas.drawText(merchant, width / 2f, 270f, paint)

            // Dashed separator
            paint.color = Color.parseColor("#94A3B8")
            paint.strokeWidth = 4f
            var x = 60f
            while (x < width - 60f) {
                canvas.drawLine(x, 320f, x + 15f, 320f, paint)
                x += 25f
            }

            // Details table
            paint.textAlign = Paint.Align.LEFT
            paint.textSize = 26f
            paint.isFakeBoldText = false
            paint.color = Color.parseColor("#475569")

            canvas.drawText("N° Documento:", 70f, 380f, paint)
            paint.isFakeBoldText = true
            paint.color = Color.parseColor("#0F172A")
            canvas.drawText(docNo, 320f, 380f, paint)

            paint.isFakeBoldText = false
            paint.color = Color.parseColor("#475569")
            canvas.drawText("Fecha Emisión:", 70f, 430f, paint)
            paint.isFakeBoldText = true
            paint.color = Color.parseColor("#0F172A")
            canvas.drawText(dateStr, 320f, 430f, paint)

            paint.isFakeBoldText = false
            paint.color = Color.parseColor("#475569")
            canvas.drawText("Estado Pago:", 70f, 480f, paint)
            paint.isFakeBoldText = true
            paint.color = Color.parseColor("#16A34A")
            canvas.drawText("PAGADO / REGISTRADO", 320f, 480f, paint)

            // Total box
            paint.style = Paint.Style.FILL
            paint.color = Color.parseColor("#F1F5F9")
            canvas.drawRoundRect(RectF(70f, 530f, width - 70f, 650f), 16f, 16f, paint)

            paint.color = Color.parseColor("#334155")
            paint.textSize = 24f
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("MONTO TOTAL RENDIDO", width / 2f, 570f, paint)

            paint.color = Color.parseColor("#0F172A")
            paint.textSize = 42f
            paint.isFakeBoldText = true
            canvas.drawText(amountStr, width / 2f, 625f, paint)

            // Stamp watermark
            paint.color = Color.parseColor("#22C55E")
            paint.textSize = 38f
            paint.isFakeBoldText = true
            canvas.drawText("✔ VERIFICADO", width / 2f, 720f, paint)

            val out = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
            out.close()

            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            ""
        }
    }
}
