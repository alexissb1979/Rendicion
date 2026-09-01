package com.example.ui

import android.Manifest
import android.app.DatePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.ExpenseItemEntity
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.StatusGreen
import com.example.utils.ImageUtils
import com.example.utils.ReceiptScanner
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseItemDialog(
    itemToEdit: ExpenseItemEntity? = null,
    categoriesList: List<String> = listOf("Alimentación", "Transporte", "Combustible", "Alojamiento", "Peajes", "Materiales", "Otros"),
    docTypesList: List<String> = listOf("Boleta", "Factura", "Voucher", "Otro"),
    onDismiss: () -> Unit,
    onSave: (
        category: String,
        supplier: String,
        docType: String,
        docNumber: String,
        amount: Double,
        taxAmount: Double,
        imageUri: String?,
        notes: String,
        dateMillis: Long
    ) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val categories = categoriesList.ifEmpty { listOf("Alimentación", "Transporte", "Combustible", "Alojamiento", "Peajes", "Materiales", "Otros") }
    val docTypes = docTypesList.ifEmpty { listOf("Boleta", "Factura", "Voucher", "Otro") }

    var category by remember { mutableStateOf(itemToEdit?.category ?: categories[0]) }
    var supplier by remember { mutableStateOf(itemToEdit?.supplier ?: "") }
    var docType by remember { mutableStateOf(itemToEdit?.docType ?: docTypes[0]) }
    var docNumber by remember { mutableStateOf(itemToEdit?.docNumber ?: "") }
    var amountText by remember { mutableStateOf(itemToEdit?.amount?.toInt()?.toString() ?: "") }
    var imageUri by remember { mutableStateOf(itemToEdit?.imageUri) }
    var notes by remember { mutableStateOf(itemToEdit?.notes ?: "") }
    var dateMillis by remember { mutableStateOf(itemToEdit?.dateMillis ?: System.currentTimeMillis()) }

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

    var categoryExpanded by remember { mutableStateOf(false) }
    var isScanning by remember { mutableStateOf(false) }
    var scanStatusMessage by remember { mutableStateOf<String?>(null) }

    var tempCameraPath by remember { mutableStateOf<String?>(null) }

    fun processReceiptImage(path: String) {
        imageUri = path
        coroutineScope.launch {
            isScanning = true
            scanStatusMessage = "Escaneando comprobante y analizando datos..."
            try {
                val scanned = ReceiptScanner.scanReceipt(context, path)

                var detectedCount = 0
                scanned.supplier?.let {
                    supplier = it
                    detectedCount++
                }
                scanned.docType?.let {
                    if (docTypes.contains(it)) {
                        docType = it
                        detectedCount++
                    }
                }
                scanned.docNumber?.let {
                    docNumber = it
                    detectedCount++
                }
                scanned.amount?.let {
                    amountText = it.toInt().toString()
                    detectedCount++
                }
                scanned.category?.let {
                    if (categories.contains(it)) {
                        category = it
                        detectedCount++
                    }
                }
                scanned.dateMillis?.let {
                    dateMillis = it
                    detectedCount++
                }
                scanned.notes?.let { detectedNotes ->
                    if (detectedNotes.isNotBlank()) {
                        notes = detectedNotes
                        detectedCount++
                    }
                }

                if (detectedCount > 0) {
                    scanStatusMessage = "✨ ¡$detectedCount campos detectados e ingresados automáticamente!"
                } else {
                    scanStatusMessage = "Documento adjuntado correctamente."
                }
            } catch (e: Exception) {
                scanStatusMessage = "Foto adjuntada correctamente."
            } finally {
                isScanning = false
            }
        }
    }

    // Camera launcher via FileProvider Uri (Full Resolution)
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success) {
            tempCameraPath?.let { path ->
                if (File(path).exists() && File(path).length() > 0) {
                    processReceiptImage(path)
                }
            }
        } else {
            Log.d("Camera", "Captura de foto cancelada")
        }
    }

    // Fallback Camera launcher via Bitmap Preview
    val takePicturePreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            val savedPath = ImageUtils.saveBitmapToInternalStorage(context, bitmap)
            if (savedPath != null) {
                processReceiptImage(savedPath)
            }
        }
    }

    // Gallery launcher
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = ImageUtils.saveUriToInternalStorage(context, uri)
            if (savedPath != null) {
                processReceiptImage(savedPath)
            }
        }
    }

    fun launchCameraSafe() {
        try {
            val cacheDir = context.cacheDir
            if (!cacheDir.exists()) {
                cacheDir.mkdirs()
            }
            val photoFile = File(cacheDir, "camera_receipt_${System.currentTimeMillis()}.jpg")
            if (!photoFile.exists()) {
                photoFile.createNewFile()
            }
            tempCameraPath = photoFile.absolutePath

            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, photoFile)

            takePictureLauncher.launch(uri)
        } catch (t: Throwable) {
            Log.e("CameraLaunch", "Error launching camera with FileProvider, trying preview fallback: ${t.message}", t)
            try {
                takePicturePreviewLauncher.launch(null)
            } catch (t2: Throwable) {
                Log.e("CameraLaunch", "Error launching preview camera: ${t2.message}", t2)
                Toast.makeText(
                    context,
                    "No se pudo abrir la cámara en este dispositivo. Puedes seleccionar una foto de la Galería o usar la Boleta de Ejemplo.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // Camera Permission request launcher
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            launchCameraSafe()
        } else {
            Toast.makeText(
                context,
                "Se requiere permiso de cámara para tomar fotos. Puedes seleccionar un archivo desde la Galería.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun requestAndLaunchCamera() {
        try {
            val permissionCheck = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
            if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
                launchCameraSafe()
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        } catch (t: Throwable) {
            Log.e("CameraPermission", "Error requesting camera permission: ${t.message}", t)
            Toast.makeText(context, "Puedes seleccionar una foto desde la Galería.", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchGallerySafe() {
        try {
            galleryLauncher.launch("image/*")
        } catch (t: Throwable) {
            Log.e("GalleryLaunch", "Error launching gallery: ${t.message}", t)
            Toast.makeText(context, "No se pudo abrir la galería de imágenes.", Toast.LENGTH_SHORT).show()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (itemToEdit == null) "Adjuntar Nueva Boleta / Gasto" else "Editar Documento de Gasto",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = PrimaryBlue
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // =========================================================================
                // 1. TOP ATTACHMENT SECTION (HERO CARDS - UBICADOS ARRIBA DE TODO)
                // =========================================================================
                val currentImageUri = imageUri

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = PrimaryBlue.copy(alpha = 0.08f)
                    ),
                    border = BorderStroke(1.5.dp, PrimaryBlue.copy(alpha = 0.40f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(PrimaryBlue, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "1. Adjuntar Documento de Respaldo *",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryBlue
                                )
                                Text(
                                    text = "Fotografía o sube la boleta/factura para rellenar datos automáticamente",
                                    fontSize = 11.sp,
                                    color = Slate700
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (currentImageUri.isNullOrEmpty()) {
                            // High Visibility Prominent Buttons Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // 1. CÁMARA BUTTON - BOLD & EYE-CATCHING
                                Button(
                                    onClick = { requestAndLaunchCamera() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(56.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CameraAlt,
                                            contentDescription = "Cámara",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "CÁMARA",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Black,
                                                color = Color.White
                                            )
                                            Text(
                                                text = "Tomar Foto",
                                                fontSize = 10.sp,
                                                color = Color.White.copy(alpha = 0.9f)
                                            )
                                        }
                                    }
                                }

                                // 2. GALERÍA BUTTON - BOLD DARK SLATE
                                Button(
                                    onClick = { launchGallerySafe() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(56.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Slate800),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Image,
                                            contentDescription = "Galería",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "GALERÍA",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Black,
                                                color = Color.White
                                            )
                                            Text(
                                                text = "Subir Imagen",
                                                fontSize = 10.sp,
                                                color = Color.White.copy(alpha = 0.9f)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // 3. SAMPLE DIGITAL RECEIPT FOR TESTING
                            OutlinedButton(
                                onClick = {
                                    val sampleFile1 = File(context.filesDir, "sample_receipt_1.png")
                                    if (sampleFile1.exists()) {
                                        processReceiptImage(sampleFile1.absolutePath)
                                    } else {
                                        val sampleFile2 = File(context.filesDir, "sample_receipt_2.png")
                                        if (sampleFile2.exists()) {
                                            processReceiptImage(sampleFile2.absolutePath)
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.5.dp, PrimaryBlue)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Receipt,
                                    contentDescription = null,
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Usar Boleta de Ejemplo (Escanear IA)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryBlue
                                )
                            }
                        } else {
                            // ATTACHED IMAGE PREVIEW CARD
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Slate200)
                                ) {
                                    val file = File(currentImageUri)
                                    val model = if (file.exists()) file else currentImageUri

                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(model)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = "Foto Boleta",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )

                                    // Badge "✔ Documento Adjuntado"
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(10.dp)
                                            .background(StatusGreen, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Documento Adjuntado",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    // Remove button
                                    IconButton(
                                        onClick = {
                                            imageUri = null
                                            scanStatusMessage = null
                                        },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(10.dp)
                                            .background(Color.Black.copy(alpha = 0.70f), CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Quitar Foto",
                                            tint = Color.White
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { requestAndLaunchCamera() },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Cambiar Foto", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }

                                    OutlinedButton(
                                        onClick = { processReceiptImage(currentImageUri) },
                                        enabled = !isScanning,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Re-escanear IA", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }

                // AI Scan Status Banner
                val currentStatusMessage = scanStatusMessage
                if (!currentStatusMessage.isNullOrEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = currentStatusMessage,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                // =========================================================================
                // 2. FORM DATA FIELDS SECTION (INGRESO DE DATOS DEL COMPROBANTE)
                // =========================================================================
                Text(
                    text = "2. Datos del Comprobante",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate900,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                // Category Dropdown
                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Categoría de Gasto") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    category = cat
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Supplier / Merchant Name
                OutlinedTextField(
                    value = supplier,
                    onValueChange = { supplier = it },
                    label = { Text("Proveedor / Establecimiento *") },
                    placeholder = { Text("Ej. Copec, Restaurante El Faro, Servipag") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Document Type Segmented Button
                Text(
                    text = "Tipo de Documento",
                    fontSize = 12.sp,
                    color = Slate700,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    docTypes.forEachIndexed { index, type ->
                        SegmentedButton(
                            selected = docType == type,
                            onClick = { docType = type },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = docTypes.size)
                        ) {
                            Text(text = type, fontSize = 11.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Document Number
                OutlinedTextField(
                    value = docNumber,
                    onValueChange = { docNumber = it },
                    label = { Text("N° Documento / Folio *") },
                    placeholder = { Text("Ej. B-88392") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Date of Document Field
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
                            contentDescription = "Fecha del Documento",
                            tint = PrimaryBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Fecha del Documento *", fontSize = 11.sp, color = Slate600)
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

                // Amount Total Field
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Monto Total ($) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Notes field
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observaciones / Detalle") },
                    placeholder = { Text("Ej. Almuerzo corporativo o compra insumos") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            val validAmount = (amountText.toDoubleOrNull() ?: 0.0) > 0
            val validSupplier = supplier.isNotBlank()
            val validDocNo = docNumber.isNotBlank()

            Button(
                onClick = {
                    val amountVal = amountText.toDoubleOrNull() ?: 0.0
                    onSave(
                        category,
                        supplier,
                        docType,
                        docNumber,
                        amountVal,
                        0.0,
                        imageUri,
                        notes,
                        dateMillis
                    )
                },
                enabled = validAmount && validSupplier && validDocNo && !isScanning
            ) {
                Text(if (itemToEdit == null) "Agregar a Rendición" else "Guardar Cambios")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
