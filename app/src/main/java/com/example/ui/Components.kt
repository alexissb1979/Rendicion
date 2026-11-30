package com.example.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusBlueBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusOrange
import com.example.ui.theme.StatusOrangeBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun StatusChip(status: String, modifier: Modifier = Modifier) {
    val cleanStatus = status.replace("_", " ").uppercase(Locale.ROOT)
    val (bgColor, textColor) = when (cleanStatus) {
        "APROBADA", "APROBADO" -> StatusGreenBg to StatusGreen
        "CON OBSERVACIONES", "OBSERVADO" -> StatusRedBg to StatusRed
        "ENVIADA", "ENVIADO" -> StatusBlueBg to StatusBlue
        "EN REVISIÓN", "EN REVISION" -> StatusOrangeBg to StatusOrange
        "ACEPTADO POR RENDIDOR" -> Slate100 to Slate700
        "SUBSANADO" -> StatusBlueBg to StatusBlue
        "RECHAZADA", "RECHAZADO" -> StatusRedBg to StatusRed
        "BORRADOR", "REGISTRADA", "REGISTRADO" -> Slate100 to Slate700
        else -> StatusBlueBg to StatusBlue
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = cleanStatus,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    iconBgColor: Color,
    iconColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(iconBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate700,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Slate900
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Slate700
            )
        }
    }
}

@Composable
fun ReceiptImageViewerDialog(
    imageUri: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black.copy(alpha = 0.92f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val file = File(imageUri)
                val model = if (file.exists()) file else imageUri

                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(model)
                        .crossfade(true)
                        .build(),
                    contentDescription = "Comprobante de Boleta",
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center)
                        .padding(16.dp),
                    contentScale = ContentScale.Fit
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(24.dp)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

fun formatCurrency(amount: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("es", "CL")).apply {
        maximumFractionDigits = 0
    }
    return formatter.format(amount)
}

fun formatDateDisplay(dateMillis: Long): String {
    return SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(dateMillis))
}

fun parseManualDate(input: String): Long? {
    val normalized = input.trim().replace('-', '/').replace('.', '/')
    if (normalized.isEmpty()) return null

    val sdf = when {
        normalized.matches(Regex("^\\d{8}$")) ->
            SimpleDateFormat("ddMMyyyy", Locale.getDefault())
        normalized.matches(Regex("^\\d{1,2}/\\d{1,2}/\\d{4}$")) ->
            SimpleDateFormat("d/M/yyyy", Locale.getDefault())
        else -> return null
    }
    sdf.isLenient = false

    return try {
        val parsed = sdf.parse(normalized) ?: return null
        val cal = Calendar.getInstance().apply {
            time = parsed
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val year = cal.get(Calendar.YEAR)
        if (year in 1900..2100) cal.timeInMillis else null
    } catch (_: Exception) {
        null
    }
}

@Composable
fun ManualDateInputField(
    dateMillis: Long,
    onDateMillisChange: (Long) -> Unit,
    onValidationChange: (Boolean) -> Unit = {},
    label: String = "Fecha *",
    modifier: Modifier = Modifier,
    testTag: String = "date_input_field"
) {
    val context = LocalContext.current
    var lastSyncedMillis by remember { mutableStateOf(dateMillis) }
    var textFieldValue by remember {
        val initialText = formatDateDisplay(dateMillis)
        mutableStateOf(TextFieldValue(text = initialText, selection = TextRange(initialText.length)))
    }
    var isError by remember { mutableStateOf(false) }

    LaunchedEffect(dateMillis) {
        if (dateMillis != lastSyncedMillis) {
            val formatted = formatDateDisplay(dateMillis)
            textFieldValue = TextFieldValue(text = formatted, selection = TextRange(formatted.length))
            lastSyncedMillis = dateMillis
            isError = false
            onValidationChange(true)
        }
    }

    OutlinedTextField(
        value = textFieldValue,
        onValueChange = { newValue ->
            val oldText = textFieldValue.text
            val filtered = newValue.text.filter { it.isDigit() || it == '/' || it == '-' || it == '.' }
            if (filtered.length > 10) return@OutlinedTextField

            val isAppendingAtEnd = filtered.length > oldText.length &&
                newValue.selection.start == filtered.length

            val finalText = if (isAppendingAtEnd) {
                when {
                    filtered.length == 8 && filtered.all { it.isDigit() } -> {
                        "${filtered.substring(0, 2)}/${filtered.substring(2, 4)}/${filtered.substring(4, 8)}"
                    }
                    (filtered.length == 2 || filtered.length == 5) && filtered.last().isDigit() -> {
                        "$filtered/"
                    }
                    else -> filtered
                }
            } else {
                filtered
            }

            val newCursor = if (finalText.length != filtered.length) {
                finalText.length
            } else {
                newValue.selection.start.coerceIn(0, finalText.length)
            }

            textFieldValue = TextFieldValue(text = finalText, selection = TextRange(newCursor))

            val parsedMillis = parseManualDate(finalText)
            if (parsedMillis != null) {
                isError = false
                lastSyncedMillis = parsedMillis
                onDateMillisChange(parsedMillis)
                onValidationChange(true)
            } else {
                isError = true
                onValidationChange(false)
            }
        },
        label = { Text(label) },
        placeholder = { Text("dd/mm/aaaa") },
        isError = isError,
        supportingText = if (isError) {
            { Text("Ingresa una fecha válida (dd/mm/aaaa)", fontSize = 11.sp) }
        } else null,
        trailingIcon = {
            IconButton(
                onClick = {
                    val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
                    DatePickerDialog(
                        context,
                        { _, year, month, dayOfMonth ->
                            val pickedCal = Calendar.getInstance().apply {
                                set(Calendar.YEAR, year)
                                set(Calendar.MONTH, month)
                                set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                set(Calendar.HOUR_OF_DAY, 12)
                                set(Calendar.MINUTE, 0)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            val pickedMillis = pickedCal.timeInMillis
                            val formatted = formatDateDisplay(pickedMillis)
                            textFieldValue = TextFieldValue(
                                text = formatted,
                                selection = TextRange(formatted.length)
                            )
                            lastSyncedMillis = pickedMillis
                            isError = false
                            onDateMillisChange(pickedMillis)
                            onValidationChange(true)
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    ).show()
                },
                modifier = Modifier.testTag("${testTag}_calendar_button")
            ) {
                Icon(
                    imageVector = Icons.Default.DateRange,
                    contentDescription = "Seleccionar fecha en calendario",
                    tint = PrimaryBlue
                )
            }
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Next
        ),
        singleLine = true,
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp)
    )
}
