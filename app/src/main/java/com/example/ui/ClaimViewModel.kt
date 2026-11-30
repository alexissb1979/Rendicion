package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.ClaimEntity
import com.example.data.ClaimRepository
import com.example.data.ClaimWithItems
import com.example.data.SyncState
import com.example.data.ExpenseItemEntity
import com.example.utils.ExcelReportExporter
import com.example.utils.PdfReportExporter
import java.io.File
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import com.example.data.SettingsManager

import com.example.data.AuthRepository
import com.example.data.UserProfile
import com.example.data.UserRole

class ClaimViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ClaimRepository
    val syncState: StateFlow<SyncState> = ClaimRepository.syncState
    val settingsManager = SettingsManager(application)

    val currentUser: StateFlow<UserProfile?> = AuthRepository.currentUser

    val companies: StateFlow<List<String>> = settingsManager.companies
    val categories: StateFlow<List<String>> = settingsManager.categories
    val docTypes: StateFlow<List<String>> = settingsManager.docTypes

    val claimsList: StateFlow<List<ClaimWithItems>>

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _companyFilter = MutableStateFlow("TODAS")
    val companyFilter = _companyFilter.asStateFlow()
    val statusFilter = companyFilter // Alias for compatibility

    private val _selectedClaimId = MutableStateFlow<Long?>(null)
    val selectedClaimId = _selectedClaimId.asStateFlow()

    val selectedClaim: StateFlow<ClaimWithItems?>
    val latestClaim: StateFlow<ClaimEntity?>

    init {
        val dao = AppDatabase.getDatabase(application).claimDao()
        repository = ClaimRepository(dao, application)

        viewModelScope.launch {
            repository.populateSampleDataIfNeeded()
        }

        val rawClaims = repository.allClaims

        claimsList = combine(rawClaims, searchQuery, companyFilter) { list, query, filter ->
            list.filter { claimWithItems ->
                val claim = claimWithItems.claim

                val matchesQuery = query.isEmpty() ||
                        claim.title.contains(query, ignoreCase = true) ||
                        claim.claimNumber.contains(query, ignoreCase = true) ||
                        claim.employeeName.contains(query, ignoreCase = true) ||
                        claim.costCenter.contains(query, ignoreCase = true)

                val matchesCompanyOrStatus = filter == "TODAS" ||
                        claim.costCenter.equals(filter, ignoreCase = true) ||
                        claim.status.equals(filter, ignoreCase = true)

                matchesQuery && matchesCompanyOrStatus
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        selectedClaim = combine(rawClaims, _selectedClaimId) { list, id ->
            if (id == null) null else list.find { it.claim.id == id }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

        latestClaim = rawClaims
            .map { list -> list.maxByOrNull { it.claim.id }?.claim }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = null
            )
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun loginAs(userProfile: UserProfile) {
        AuthRepository.loginAs(userProfile)
    }

    fun logout() {
        AuthRepository.logout()
    }

    fun setCompanyFilter(filter: String) {
        _companyFilter.value = filter
    }

    fun setStatusFilter(filter: String) {
        _companyFilter.value = filter
    }

    fun selectClaim(id: Long?) {
        _selectedClaimId.value = id
    }

    private fun stripAccents(input: String): String {
        val normalized = java.text.Normalizer.normalize(input, java.text.Normalizer.Form.NFD)
        return normalized.replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
    }

    private fun getEmployeeInitials(name: String): String {
        val cleanName = stripAccents(name.trim())
        if (cleanName.isBlank()) return "XX"
        val words = cleanName.split("\\s+".toRegex()).filter { it.isNotBlank() }
        val initials = words.mapNotNull { word ->
            word.firstOrNull { it.isLetter() }?.uppercaseChar()
        }
        return when {
            initials.isEmpty() -> "XX"
            else -> initials.joinToString("")
        }
    }

    private fun getCompanyCode(company: String): String {
        val cleanCompany = stripAccents(company.trim())
        if (cleanCompany.isBlank()) return "EMP"
        val legalSuffixes = setOf("SA", "SPA", "LTDA", "SRL", "EIRL", "CIA", "INC", "LLC")
        val rawWords = cleanCompany.split("\\s+".toRegex())
            .map { it.replace("[^A-Za-z0-9]".toRegex(), "").uppercase(Locale.ROOT) }
            .filter { it.isNotBlank() }
        if (rawWords.isEmpty()) return "EMP"
        val meaningfulWords = rawWords.filterNot { it in legalSuffixes }.ifEmpty { rawWords }
        return if (meaningfulWords.size == 1) {
            meaningfulWords[0]
        } else {
            meaningfulWords.mapNotNull { it.firstOrNull() }.joinToString("")
        }
    }

    fun createNewClaim(
        title: String,
        employeeName: String,
        costCenter: String,
        department: String,
        notes: String = "",
        hasAdvance: Boolean = false,
        advanceAmount: Double = 0.0,
        dateMillis: Long = System.currentTimeMillis(),
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val empName = employeeName.ifBlank { "Solicitante" }
            val companyName = costCenter.ifBlank { "Antko" }
            val empInitials = getEmployeeInitials(empName)
            val companyCode = getCompanyCode(companyName)
            val prefix = "REND-$empInitials-$companyCode-"

            val count = repository.getClaimCountByEmployeeAndCompany(empName, companyName)
            val existingNumbers = repository.getClaimNumbersWithPrefix(prefix)
            val maxExistingSeq = existingNumbers.mapNotNull { number ->
                number.removePrefix(prefix).toIntOrNull()
            }.maxOrNull() ?: 0

            var seq = maxOf(count + 1, maxExistingSeq + 1)
            var candidateNumber = "$prefix${String.format(Locale.ROOT, "%03d", seq)}"
            while (repository.getClaimByNumber(candidateNumber) != null) {
                seq++
                candidateNumber = "$prefix${String.format(Locale.ROOT, "%03d", seq)}"
            }
            val newNumber = candidateNumber

            val claim = ClaimEntity(
                claimNumber = newNumber,
                title = title.ifBlank { "Rendición de Gastos" },
                employeeName = empName,
                costCenter = companyName,
                department = department.ifBlank { "Administración" },
                currency = "CLP",
                dateMillis = dateMillis,
                status = "REGISTRADA",
                notes = notes,
                hasAdvance = hasAdvance,
                advanceAmount = advanceAmount
            )
            val newId = repository.insertClaim(claim)
            settingsManager.setLastEmployeeName(empName)
            selectClaim(newId)
            onCreated(newId)
        }
    }

    fun updateClaim(claim: ClaimEntity) {
        viewModelScope.launch {
            repository.updateClaim(claim)
        }
    }

    fun updateClaimStatus(claim: ClaimEntity, newStatus: String) {
        viewModelScope.launch {
            repository.updateClaim(claim.copy(status = newStatus))
        }
    }

    fun deleteClaim(claim: ClaimEntity) {
        viewModelScope.launch {
            repository.deleteClaim(claim)
            if (_selectedClaimId.value == claim.id) {
                _selectedClaimId.value = null
            }
        }
    }

    fun addExpenseItem(
        claimId: Long,
        category: String,
        supplier: String,
        docType: String,
        docNumber: String,
        amount: Double,
        taxAmount: Double,
        imageUri: String?,
        notes: String,
        dateMillis: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            val item = ExpenseItemEntity(
                claimId = claimId,
                category = category,
                supplier = supplier,
                docType = docType,
                docNumber = docNumber,
                dateMillis = dateMillis,
                amount = amount,
                taxAmount = taxAmount,
                imageUri = imageUri,
                notes = notes,
                status = "PENDIENTE"
            )
            repository.insertExpenseItem(item)
        }
    }

    fun updateExpenseItem(item: ExpenseItemEntity) {
        viewModelScope.launch {
            repository.updateExpenseItem(item)
        }
    }

    fun deleteExpenseItem(item: ExpenseItemEntity) {
        viewModelScope.launch {
            repository.deleteExpenseItem(item)
        }
    }

    fun generatePdfReport(context: Context, claimWithItems: ClaimWithItems): File {
        return PdfReportExporter.generatePdfReport(context, claimWithItems)
    }

    fun viewPdfReport(context: Context, claimWithItems: ClaimWithItems) {
        try {
            val file = PdfReportExporter.generatePdfReport(context, claimWithItems)
            val uri = PdfReportExporter.getFileUri(context, file)

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Visualizar Reporte PDF"))
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error al abrir el PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun sharePdfReport(context: Context, claimWithItems: ClaimWithItems) {
        try {
            val file = PdfReportExporter.generatePdfReport(context, claimWithItems)
            val uri = PdfReportExporter.getFileUri(context, file)

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Rendición de Gastos - ${claimWithItems.claim.claimNumber}")
                putExtra(Intent.EXTRA_TEXT, "Adjunto reporte de rendición de gastos en PDF con imágenes de respaldos.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Compartir Reporte PDF"))
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error al generar o compartir PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun exportToExcel(context: Context, claims: List<ClaimWithItems>) {
        try {
            val file = ExcelReportExporter.exportToExcelCsv(context, claims, "Rendiciones_Excel_${System.currentTimeMillis()}.csv")
            val uri = ExcelReportExporter.getFileUri(context, file)

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/comma-separated-values"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Exportación Rendición de Gastos (Excel)")
                putExtra(Intent.EXTRA_TEXT, "Adjunto archivo CSV compatible con Excel con el detalle de rendiciones de gastos.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Exportar a Excel"))
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error al exportar a Excel: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}
