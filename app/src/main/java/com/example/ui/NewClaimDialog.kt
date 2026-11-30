package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate900

private const val TOTAL_CLAIM_STEPS = 5

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewClaimDialog(
    viewModel: ClaimViewModel,
    onDismiss: () -> Unit,
    onCreate: (title: String, employee: String, companyName: String, department: String, notes: String, hasAdvance: Boolean, advanceAmount: Double, dateMillis: Long) -> Unit
) {
    val companiesList by viewModel.companies.collectAsStateWithLifecycle()
    val latestClaim by viewModel.latestClaim.collectAsStateWithLifecycle()
    val savedLastEmployee = remember { viewModel.settingsManager.getLastEmployeeName() }

    val currentLatest = latestClaim
    val initialEmployee = currentLatest?.employeeName?.takeIf { it.isNotBlank() }
        ?: savedLastEmployee.takeIf { it.isNotBlank() }
        ?: ""
    val initialCompany = currentLatest?.costCenter?.takeIf { it.isNotBlank() }
        ?: companiesList.firstOrNull()
        ?: "Antko"
    val initialDept = currentLatest?.department?.takeIf { it.isNotBlank() }
        ?: "Ventas"

    var currentStep by remember { mutableIntStateOf(0) }

    var title by remember { mutableStateOf("") }
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var isDateValid by remember { mutableStateOf(true) }

    var selectedCompany by remember { mutableStateOf(initialCompany) }
    var companyDropdownExpanded by remember { mutableStateOf(false) }
    var department by remember { mutableStateOf(initialDept) }

    var employeeName by remember { mutableStateOf(initialEmployee) }
    var notes by remember { mutableStateOf("") }
    var hasAdvance by remember { mutableStateOf(currentLatest?.hasAdvance ?: false) }
    var advanceAmountText by remember {
        mutableStateOf(
            if (currentLatest?.hasAdvance == true && currentLatest.advanceAmount > 0) {
                currentLatest.advanceAmount.toInt().toString()
            } else ""
        )
    }

    var employeeTouched by remember { mutableStateOf(false) }
    var companyTouched by remember { mutableStateOf(false) }
    var deptTouched by remember { mutableStateOf(false) }
    var advanceTouched by remember { mutableStateOf(false) }

    LaunchedEffect(latestClaim) {
        val claim = latestClaim ?: return@LaunchedEffect
        if (!employeeTouched && claim.employeeName.isNotBlank()) {
            employeeName = claim.employeeName
        }
        if (!companyTouched && claim.costCenter.isNotBlank()) {
            selectedCompany = claim.costCenter
        }
        if (!deptTouched && claim.department.isNotBlank()) {
            department = claim.department
        }
        if (!advanceTouched) {
            hasAdvance = claim.hasAdvance
            advanceAmountText = if (claim.hasAdvance && claim.advanceAmount > 0) {
                claim.advanceAmount.toInt().toString()
            } else ""
        }
    }

    val isCurrentStepValid = when (currentStep) {
        0 -> title.isNotBlank()
        1 -> isDateValid
        2 -> selectedCompany.isNotBlank()
        3 -> employeeName.isNotBlank()
        4 -> !hasAdvance || advanceAmountText.isNotBlank()
        else -> false
    }

    val stepTitles = listOf(
        "Título de la Rendición",
        "Fecha de la Rendición",
        "Empresa y Departamento",
        "Rendidor / Solicitante",
        "Fondo Asignado y Notas"
    )

    val stepSubtitles = listOf(
        "Ingresa un motivo claro para identificar esta rendición.",
        "Escribe la fecha manualmente o selecciónala en el calendario.",
        "Confirma la empresa (sus siglas irán en el folio) y el área.",
        "Se sugiere el nombre de la rendición anterior; edítalo solo si cambia.",
        "Indica si recibiste anticipo, agrega notas y confirma."
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Nueva Rendición",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Slate900
                        )
                        Text(
                            text = "Paso ${currentStep + 1} de $TOTAL_CLAIM_STEPS",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryBlue
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_new_claim_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar diálogo",
                            tint = Slate600
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Segmented step progress indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(TOTAL_CLAIM_STEPS) { index ->
                        val active = index <= currentStep
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (active) PrimaryBlue else Slate200)
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stepTitles[currentStep],
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Slate900
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stepSubtitles[currentStep],
                    fontSize = 12.sp,
                    color = Slate600
                )

                Spacer(modifier = Modifier.height(14.dp))

                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        val direction = if (targetState > initialState) 1 else -1
                        (slideInHorizontally(animationSpec = tween(220)) { width -> direction * width / 3 } +
                            fadeIn(animationSpec = tween(220)))
                            .togetherWith(
                                slideOutHorizontally(animationSpec = tween(180)) { width -> -direction * width / 3 } +
                                    fadeOut(animationSpec = tween(180))
                            )
                    },
                    label = "NewClaimStepTransition"
                ) { step ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        when (step) {
                            // STEP 1: SOLO TÍTULO
                            0 -> {
                                OutlinedTextField(
                                    value = title,
                                    onValueChange = { title = it },
                                    label = { Text("Título / Motivo de Gastos *") },
                                    placeholder = {
                                        Text(
                                            latestClaim?.title?.let { "Ej. $it" }
                                                ?: "Ej. Viaje Cliente Concepción"
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences,
                                        imeAction = ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onNext = {
                                            if (title.isNotBlank()) currentStep = 1
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("claim_title_input"),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }

                            // STEP 2: FECHA
                            1 -> {
                                ManualDateInputField(
                                    dateMillis = dateMillis,
                                    onDateMillisChange = { dateMillis = it },
                                    onValidationChange = { isDateValid = it },
                                    label = "Fecha de la Rendición *",
                                    testTag = "new_claim_date_input"
                                )
                            }

                            // STEP 3: EMPRESA Y DEPARTAMENTO
                            2 -> {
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
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Business,
                                                contentDescription = null,
                                                tint = PrimaryBlue
                                            )
                                        },
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(
                                                expanded = companyDropdownExpanded
                                            )
                                        },
                                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                                        modifier = Modifier
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                            .fillMaxWidth()
                                            .testTag("claim_company_dropdown"),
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
                                                    companyTouched = true
                                                    companyDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = department,
                                    onValueChange = {
                                        department = it
                                        deptTouched = true
                                    },
                                    label = { Text("Departamento") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("claim_department_input"),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }

                            // STEP 4: RENDIDOR / SOLICITANTE
                            3 -> {
                                OutlinedTextField(
                                    value = employeeName,
                                    onValueChange = {
                                        employeeName = it
                                        employeeTouched = true
                                    },
                                    label = { Text("Rendidor / Solicitante *") },
                                    placeholder = { Text("Ej. Alexis Silva") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = null,
                                            tint = PrimaryBlue
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onNext = {
                                            if (employeeName.isNotBlank()) currentStep = 4
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("claim_employee_input"),
                                    shape = RoundedCornerShape(12.dp)
                                )

                                val suggestedSource = latestClaim?.employeeName?.takeIf { it.isNotBlank() }
                                    ?: savedLastEmployee.takeIf { it.isNotBlank() }

                                if (suggestedSource != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Surface(
                                        color = PrimaryBlue.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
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
                                            Text(
                                                text = "Sugerido de la rendición anterior ($suggestedSource). Si eres el mismo usuario, solo presiona Siguiente.",
                                                fontSize = 11.sp,
                                                color = Slate700
                                            )
                                        }
                                    }
                                }
                            }

                            // STEP 5: FONDO POR RENDIR, OBSERVACIONES Y RESUMEN
                            4 -> {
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
                                                onCheckedChange = {
                                                    hasAdvance = it
                                                    advanceTouched = true
                                                },
                                                colors = SwitchDefaults.colors(checkedThumbColor = PrimaryBlue),
                                                modifier = Modifier.testTag("claim_advance_switch")
                                            )
                                        }

                                        if (hasAdvance) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            OutlinedTextField(
                                                value = advanceAmountText,
                                                onValueChange = { input ->
                                                    if (input.all { it.isDigit() }) {
                                                        advanceAmountText = input
                                                        advanceTouched = true
                                                    }
                                                },
                                                label = { Text("Monto Fondo Entregado ($) *") },
                                                placeholder = { Text("Ej. 100000") },
                                                keyboardOptions = KeyboardOptions(
                                                    keyboardType = KeyboardType.Number,
                                                    imeAction = ImeAction.Next
                                                ),
                                                singleLine = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("claim_advance_amount_input"),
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
                                    placeholder = { Text("Opcional: detalle adicional de la rendición") },
                                    maxLines = 2,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("claim_notes_input"),
                                    shape = RoundedCornerShape(12.dp)
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Summary preview card
                                Surface(
                                    color = Slate100,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "RESUMEN DE LA RENDICIÓN",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryBlue
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        SummaryRow("Motivo:", title)
                                        SummaryRow("Fecha:", formatDateDisplay(dateMillis))
                                        SummaryRow(
                                            "Empresa:",
                                            if (department.isNotBlank()) "$selectedCompany ($department)" else selectedCompany
                                        )
                                        SummaryRow("Rendidor:", employeeName)
                                        if (hasAdvance) {
                                            val advVal = advanceAmountText.toDoubleOrNull() ?: 0.0
                                            SummaryRow("Anticipo:", formatCurrency(advVal))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (currentStep < TOTAL_CLAIM_STEPS - 1) {
                Button(
                    onClick = { currentStep++ },
                    enabled = isCurrentStepValid,
                    modifier = Modifier.testTag("next_step_button")
                ) {
                    Text("Siguiente")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            val parsedAdvance = if (hasAdvance) advanceAmountText.toDoubleOrNull() ?: 0.0 else 0.0
                            onCreate(
                                title,
                                employeeName,
                                selectedCompany,
                                department,
                                notes,
                                hasAdvance,
                                parsedAdvance,
                                dateMillis
                            )
                        }
                    },
                    enabled = title.isNotBlank() &&
                        selectedCompany.isNotBlank() &&
                        employeeName.isNotBlank() &&
                        isDateValid &&
                        (!hasAdvance || advanceAmountText.isNotBlank()),
                    modifier = Modifier.testTag("create_claim_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Crear Rendición")
                }
            }
        },
        dismissButton = {
            if (currentStep == 0) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("cancel_dialog_button")
                ) {
                    Text("Cancelar")
                }
            } else {
                TextButton(
                    onClick = { currentStep-- },
                    modifier = Modifier.testTag("prev_step_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Anterior")
                }
            }
        }
    )
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 11.sp, color = Slate600, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            fontSize = 11.sp,
            color = Slate900,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
