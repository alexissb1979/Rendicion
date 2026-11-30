package com.example.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewClaimDialog(
    viewModel: ClaimViewModel,
    onDismiss: () -> Unit,
    onCreate: (title: String, employee: String, companyName: String, department: String, notes: String, hasAdvance: Boolean, advanceAmount: Double, dateMillis: Long) -> Unit
) {
    val companiesList by viewModel.companies.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val claimsList by viewModel.claimsList.collectAsStateWithLifecycle()

    // Get the latest entered claim (if any) to consider its parameter values
    val latestClaim = remember(claimsList) {
        claimsList.maxByOrNull { it.claim.id }?.claim
    }

    val employeeDefault = currentUser?.name ?: latestClaim?.employeeName ?: "Carlos Mendoza"
    val companyDefault = latestClaim?.costCenter ?: currentUser?.company ?: companiesList.firstOrNull() ?: "Antko"
    val deptDefault = latestClaim?.department ?: currentUser?.department ?: "Ventas"

    var title by remember { mutableStateOf("") }
    var employeeName by remember { mutableStateOf(employeeDefault) }
    var selectedCompany by remember { mutableStateOf(companyDefault) }
    var companyDropdownExpanded by remember { mutableStateOf(false) }
    var department by remember { mutableStateOf(deptDefault) }
    var notes by remember { mutableStateOf("") }
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var isDateValid by remember { mutableStateOf(true) }

    var hasAdvance by remember { mutableStateOf(latestClaim?.hasAdvance ?: false) }
    var advanceAmountText by remember {
        mutableStateOf(if (latestClaim?.hasAdvance == true && latestClaim.advanceAmount > 0) latestClaim.advanceAmount.toInt().toString() else "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Nueva Rendición de Fondos",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Slate900
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Banner showing that values are pre-filled based on the latest entered claim
                if (latestClaim != null) {
                    Surface(
                        color = PrimaryBlue.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = PrimaryBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Basado en la última rendición ingresada (${latestClaim.claimNumber})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryBlue
                                )
                                Text(
                                    text = "Empresa: ${latestClaim.costCenter} | Depto: ${latestClaim.department}",
                                    fontSize = 10.sp,
                                    color = Slate700
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título / Motivo de Gastos *") },
                    placeholder = { Text(latestClaim?.title?.let { "Ej. $it" } ?: "Ej. Viaje Cliente Concepción") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                ManualDateInputField(
                    dateMillis = dateMillis,
                    onDateMillisChange = { dateMillis = it },
                    onValidationChange = { isDateValid = it },
                    label = "Fecha de la Rendición *",
                    testTag = "new_claim_date_input"
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Empresa Selector Dropdown
                ExposedDropdownMenuBox(
                    expanded = companyDropdownExpanded,
                    onExpandedChange = { companyDropdownExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedCompany,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Empresa / Sociedad *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = companyDropdownExpanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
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

                // Opción Fondo Entregado por Rendir / Anticipo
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
                        onCreate(title, employeeName, selectedCompany, department, notes, hasAdvance, parsedAdvance, dateMillis)
                    }
                },
                enabled = title.isNotBlank() && selectedCompany.isNotBlank() && employeeName.isNotBlank() && isDateValid && (!hasAdvance || advanceAmountText.isNotBlank()),
                modifier = Modifier.testTag("create_claim_button")
            ) {
                Text("Crear Rendición")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
