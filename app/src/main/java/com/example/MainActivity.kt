package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.ClaimDetailScreen
import com.example.ui.ClaimViewModel
import com.example.ui.DashboardScreen
import com.example.ui.NewClaimDialog
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    RendicionApp()
                }
            }
        }
    }
}

enum class Screen {
    DASHBOARD,
    DETAIL
}

@Composable
fun RendicionApp(viewModel: ClaimViewModel = viewModel()) {
    var currentScreen by remember { mutableStateOf(Screen.DASHBOARD) }
    var showNewClaimDialog by remember { mutableStateOf(false) }

    Crossfade(targetState = currentScreen, label = "ScreenTransition") { screen ->
        when (screen) {
            Screen.DASHBOARD -> {
                DashboardScreen(
                    viewModel = viewModel,
                    onSelectClaim = { claimId ->
                        viewModel.selectClaim(claimId)
                        currentScreen = Screen.DETAIL
                    },
                    onNewClaimClick = { showNewClaimDialog = true },
                    onViewPdfClick = { claimWithItems ->
                        viewModel.selectClaim(claimWithItems.claim.id)
                        currentScreen = Screen.DETAIL
                    }
                )
            }
            Screen.DETAIL -> {
                ClaimDetailScreen(
                    viewModel = viewModel,
                    onBackClick = {
                        currentScreen = Screen.DASHBOARD
                    },
                    onViewPdfClick = {
                        // Action handled inside detail screen
                    }
                )
            }
        }
    }

    if (showNewClaimDialog) {
        NewClaimDialog(
            viewModel = viewModel,
            onDismiss = { showNewClaimDialog = false },
            onCreate = { title, employee, companyName, department, notes, hasAdvance, advanceAmount, dateMillis ->
                viewModel.createNewClaim(
                    title = title,
                    employeeName = employee,
                    costCenter = companyName,
                    department = department,
                    notes = notes,
                    hasAdvance = hasAdvance,
                    advanceAmount = advanceAmount,
                    dateMillis = dateMillis
                ) { newId ->
                    showNewClaimDialog = false
                    currentScreen = Screen.DETAIL
                }
            }
        )
    }
}
