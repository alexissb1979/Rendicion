package com.example.ui

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.example.data.ClaimEntity
import com.example.data.ExpenseItemEntity
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusBlueBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClaimDetailScreen(
    viewModel: ClaimViewModel,
    onBackClick: () -> Unit,
    onViewPdfClick: () -> Unit
) {
    val context = LocalContext.current
    val claimWithItems by viewModel.selectedClaim.collectAsStateWithLifecycle()

    val categoriesList by viewModel.categories.collectAsStateWithLifecycle()
    val docTypesList by viewModel.docTypes.collectAsStateWithLifecycle()

    var showAddItemDialog by remember { mutableStateOf(false) }
    var itemToEdit by remember { mutableStateOf<ExpenseItemEntity?>(null) }
    var previewImageUri by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showEditClaimDialog by remember { mutableStateOf(false) }

    val currentClaimWithItems = claimWithItems
    if (currentClaimWithItems == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text("No se seleccionó ninguna rendición.")
        }
        return
    }

    val claim = currentClaimWithItems.claim
    val items = currentClaimWithItems.items
    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = claim.claimNumber,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = claim.title,
                            fontSize = 12.sp,
                            color = Slate600
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { showEditClaimDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar Rendición",
                            tint = PrimaryBlue
                        )
                    }
                    IconButton(onClick = { showDeleteConfirmDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Eliminar Rendición",
                            tint = StatusRed
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Header Claim Information Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusChip(status = "REGISTRADA")
                            Text(
                                text = dateFormat.format(Date(claim.dateMillis)),
                                fontSize = 12.sp,
                                color = Slate600,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = claim.title,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate900
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Empresa / Proyecto:", fontSize = 11.sp, color = Slate600)
                                Text(claim.costCenter, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Slate900)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Solicitante:", fontSize = 11.sp, color = Slate600)
                                Text(claim.employeeName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Slate900)
                            }
                        }

                        if (claim.hasAdvance || claim.advanceAmount > 0) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = StatusBlueBg,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Fondo Asignado por Rendir: ${formatCurrency(claim.advanceAmount)}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = StatusBlue,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (claim.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = Slate200)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Notas / Observaciones:", fontSize = 11.sp, color = Slate600)
                            Text(claim.notes, fontSize = 12.sp, color = Slate700)
                        }
                    }
                }
            }

            // Financial Summary Card (Total Gastos, Fondo Entregado, Saldo a Favor)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Slate900),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Text(
                            text = "TOTAL GASTOS REALIZADOS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                        Text(
                            text = formatCurrency(currentClaimWithItems.totalAmount),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.15f))
                        Spacer(modifier = Modifier.height(12.dp))

                        if (claim.hasAdvance || claim.advanceAmount > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Fondo Entregado", fontSize = 10.sp, color = Color.White.copy(alpha = 0.7f))
                                    Text(
                                        formatCurrency(claim.advanceAmount),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }

                                val diff = currentClaimWithItems.totalAmount - claim.advanceAmount
                                Column(horizontalAlignment = Alignment.End) {
                                    if (diff > 0) {
                                        Text("Saldo a Favor Trabajador", fontSize = 10.sp, color = Color.White.copy(alpha = 0.7f))
                                        Text(
                                            "+${formatCurrency(diff)}",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF4ADE80) // Vibrant green
                                        )
                                    } else if (diff < 0) {
                                        Text("Saldo a Favor Empresa", fontSize = 10.sp, color = Color.White.copy(alpha = 0.7f))
                                        Text(
                                            "-${formatCurrency(-diff)}",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFF87171) // Light red
                                        )
                                    } else {
                                        Text("Saldo Final", fontSize = 10.sp, color = Color.White.copy(alpha = 0.7f))
                                        Text(
                                            "$0 (Calzado)",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Fondo Entregado", fontSize = 10.sp, color = Color.White.copy(alpha = 0.7f))
                                    Text(
                                        "Sin Anticipo",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Saldo a Favor Trabajador", fontSize = 10.sp, color = Color.White.copy(alpha = 0.7f))
                                    Text(
                                        formatCurrency(currentClaimWithItems.totalAmount),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF4ADE80)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Major Action Buttons: PDF Report (View & Share) & Add Receipt
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.viewPdfReport(context, currentClaimWithItems) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Visualizar PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { viewModel.sharePdfReport(context, currentClaimWithItems) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StatusGreen)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Compartir PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = {
                            itemToEdit = null
                            showAddItemDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Slate800)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Adjuntar Boleta", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Section Header: Detalle de Boletas y Comprobantes
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Boletas y Comprobantes Adjuntos (${items.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Slate900
                    )
                }
            }

            // Attached Expense Items List
            if (items.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Slate100)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Receipt,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = Slate600
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Sin boletas ni documentos adjuntos",
                                fontWeight = FontWeight.Bold,
                                color = Slate700
                            )
                            Text(
                                text = "Presiona 'Adjuntar Boleta' para tomar una foto o seleccionar comprobante.",
                                fontSize = 12.sp,
                                color = Slate600
                            )
                        }
                    }
                }
            } else {
                items(items) { item ->
                    ExpenseItemCard(
                        item = item,
                        onImageClick = { uri -> previewImageUri = uri },
                        onEdit = {
                            itemToEdit = item
                            showAddItemDialog = true
                        },
                        onDelete = { viewModel.deleteExpenseItem(item) }
                    )
                }
            }
        }
    }

    // Add / Edit Expense Item Dialog
    if (showAddItemDialog) {
        ExpenseItemDialog(
            itemToEdit = itemToEdit,
            categoriesList = categoriesList,
            docTypesList = docTypesList,
            onDismiss = { showAddItemDialog = false },
            onSave = { category, supplier, docType, docNumber, amount, taxAmount, imageUri, notes, dateMillis ->
                val currentEdit = itemToEdit
                if (currentEdit != null) {
                    viewModel.updateExpenseItem(
                        currentEdit.copy(
                            category = category,
                            supplier = supplier,
                            docType = docType,
                            docNumber = docNumber,
                            amount = amount,
                            taxAmount = taxAmount,
                            imageUri = imageUri ?: currentEdit.imageUri,
                            notes = notes,
                            dateMillis = dateMillis
                        )
                    )
                } else {
                    viewModel.addExpenseItem(
                        claimId = claim.id,
                        category = category,
                        supplier = supplier,
                        docType = docType,
                        docNumber = docNumber,
                        amount = amount,
                        taxAmount = taxAmount,
                        imageUri = imageUri,
                        notes = notes,
                        dateMillis = dateMillis
                    )
                }
                showAddItemDialog = false
            }
        )
    }

    // Full Screen Image Preview Dialog
    val imageToPreview = previewImageUri
    if (imageToPreview != null) {
        ImagePreviewDialog(
            imageUri = imageToPreview,
            onDismiss = { previewImageUri = null }
        )
    }

    // Edit Claim Header & Advance Funds Dialog
    if (showEditClaimDialog) {
        val companiesList by viewModel.companies.collectAsStateWithLifecycle()
        EditClaimDialog(
            claim = claim,
            companiesList = companiesList,
            onDismiss = { showEditClaimDialog = false },
            onSave = { updatedTitle, updatedEmployee, updatedCompany, updatedDept, updatedNotes, updatedHasAdvance, updatedAdvanceAmount, updatedDateMillis ->
                viewModel.updateClaim(
                    claim.copy(
                        title = updatedTitle,
                        employeeName = updatedEmployee,
                        costCenter = updatedCompany,
                        department = updatedDept,
                        notes = updatedNotes,
                        hasAdvance = updatedHasAdvance,
                        advanceAmount = updatedAdvanceAmount,
                        dateMillis = updatedDateMillis
                    )
                )
                showEditClaimDialog = false
            }
        )
    }

    // Delete Claim Confirmation
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Eliminar Rendición") },
            text = { Text("¿Estás seguro de que deseas eliminar esta rendición y todos sus gastos adjuntos? Esta acción no se puede deshacer.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteClaim(claim)
                        showDeleteConfirmDialog = false
                        onBackClick()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancelar", color = Slate700)
                }
            }
        )
    }
}

@Composable
fun ExpenseItemCard(
    item: ExpenseItemEntity,
    onImageClick: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, Slate200),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(modifier = Modifier.weight(1f)) {
                    // Image thumbnail box
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Slate100)
                            .clickable {
                                val uriToUse = item.replacementImageUri ?: item.imageUri
                                if (!uriToUse.isNullOrEmpty()) {
                                    onImageClick(uriToUse)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val imagePath = item.replacementImageUri ?: item.imageUri
                        if (!imagePath.isNullOrEmpty()) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(if (imagePath.startsWith("/")) File(imagePath) else imagePath)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "Comprobante",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = "Sin Imagen",
                                tint = Slate600
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = item.category,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Slate900
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "(${item.docType} N° ${item.docNumber})",
                                fontSize = 11.sp,
                                color = Slate600
                            )
                        }

                        Text(
                            text = item.supplier.ifBlank { "Proveedor no especificado" },
                            fontSize = 12.sp,
                            color = Slate700
                        )

                        Text(
                            text = dateFormat.format(Date(item.dateMillis)),
                            fontSize = 11.sp,
                            color = Slate600
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatCurrency(item.amount),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = PrimaryBlue
                    )
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar", tint = Slate700, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = StatusRed, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (item.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Nota: ${item.notes}",
                    fontSize = 11.sp,
                    color = Slate600
                )
            }
        }
    }
}

@Composable
fun ImagePreviewDialog(
    imageUri: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(if (imageUri.startsWith("/")) File(imageUri) else imageUri)
                        .crossfade(true)
                        .build(),
                    contentDescription = "Visualización Comprobante",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditClaimDialog(
    claim: ClaimEntity,
    companiesList: List<String>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        employee: String,
        companyName: String,
        department: String,
        notes: String,
        hasAdvance: Boolean,
        advanceAmount: Double,
        dateMillis: Long
    ) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(claim.title) }
    var employeeName by remember { mutableStateOf(claim.employeeName) }
    var selectedCompany by remember { mutableStateOf(claim.costCenter) }
    var companyDropdownExpanded by remember { mutableStateOf(false) }
    var department by remember { mutableStateOf(claim.department) }
    var notes by remember { mutableStateOf(claim.notes) }
    var hasAdvance by remember { mutableStateOf(claim.hasAdvance) }
    var advanceAmountText by remember {
        mutableStateOf(if (claim.advanceAmount > 0) claim.advanceAmount.toInt().toString() else "")
    }
    var dateMillis by remember { mutableStateOf(claim.dateMillis) }

    val calendar = Calendar.getInstance().apply { timeInMillis = dateMillis }
    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, dayOfMonth)
            }
            dateMillis = cal.timeInMillis
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar Rendición", fontWeight = FontWeight.Bold, color = Slate900) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título / Motivo *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedCard(
                    onClick = { datePickerDialog.show() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = "Fecha de la Rendición",
                            tint = PrimaryBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Fecha de la Rendición *", fontSize = 11.sp, color = Slate600)
                            Text(
                                text = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(dateMillis)),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Slate900
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text("Cambiar", fontSize = 12.sp, color = PrimaryBlue, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                ExposedDropdownMenuBox(
                    expanded = companyDropdownExpanded,
                    onExpandedChange = { companyDropdownExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedCompany,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Empresa *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = companyDropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    ExposedDropdownMenu(
                        expanded = companyDropdownExpanded,
                        onDismissRequest = { companyDropdownExpanded = false }
                    ) {
                        companiesList.forEach { company ->
                            DropdownMenuItem(
                                text = { Text(company) },
                                onClick = {
                                    selectedCompany = company
                                    companyDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it },
                    label = { Text("Departamento") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = employeeName,
                    onValueChange = { employeeName = it },
                    label = { Text("Rendidor / Solicitante *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "¿Asignaron dinero por rendir?",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Slate900
                                )
                                Text(
                                    text = "Fondo entregado / Anticipo otorgado",
                                    fontSize = 11.sp,
                                    color = Slate700
                                )
                            }
                            Switch(
                                checked = hasAdvance,
                                onCheckedChange = { hasAdvance = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = PrimaryBlue)
                            )
                        }

                        if (hasAdvance) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = advanceAmountText,
                                onValueChange = { input ->
                                    if (input.all { it.isDigit() }) {
                                        advanceAmountText = input
                                    }
                                },
                                label = { Text("Monto Fondo Entregado ($) *") },
                                placeholder = { Text("Ej. 100000") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observaciones / Notas") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        val parsedAdvance = if (hasAdvance) advanceAmountText.toDoubleOrNull() ?: 0.0 else 0.0
                        onSave(title, employeeName, selectedCompany, department, notes, hasAdvance, parsedAdvance, dateMillis)
                    }
                },
                enabled = title.isNotBlank() && selectedCompany.isNotBlank() && employeeName.isNotBlank() && (!hasAdvance || advanceAmountText.isNotBlank())
            ) {
                Text("Guardar Cambios")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
