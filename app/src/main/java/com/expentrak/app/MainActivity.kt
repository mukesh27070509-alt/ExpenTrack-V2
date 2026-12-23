package com.expentrak.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expentrak.app.ui.AppTab
import com.expentrak.app.ui.ExpentrakViewModel
import com.expentrak.app.ui.components.AmbientAuroraBackground
import com.expentrak.app.ui.components.ConnectPaymentsSheet
import com.expentrak.app.ui.components.FloatingLiquidNavBar
import com.expentrak.app.ui.screens.AnalysisScreen
import com.expentrak.app.ui.screens.HistoryScreen
import com.expentrak.app.ui.screens.HomeScreen
import com.expentrak.app.ui.theme.ExpentrakTheme
import com.expentrak.app.ui.theme.LocalGlassPalette

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: ExpentrakViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsState()

            ExpentrakTheme(darkTheme = uiState.darkTheme) {
                ExpentrakAppRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun ExpentrakAppRoot(viewModel: ExpentrakViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showPaymentsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.toastEvent.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    AmbientAuroraBackground(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    (slideInHorizontally { if (forward) it / 8 else -it / 8 } + fadeIn()) togetherWith
                        (slideOutHorizontally { if (forward) -it / 8 else it / 8 } + fadeOut())
                },
                label = "tabTransition"
            ) { tab ->
                when (tab) {
                    AppTab.HISTORY -> HistoryScreen(
                        uiState = uiState,
                        viewModel = viewModel
                    )
                    AppTab.HOME -> HomeScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        onOpenPaymentsSheet = { showPaymentsSheet = true }
                    )
                    AppTab.ANALYSIS -> AnalysisScreen(
                        uiState = uiState,
                        viewModel = viewModel
                    )
                }
            }

            // Floating Snackbar positioned above the floating Liquid Glass nav bar
            val glass = LocalGlassPalette.current
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 104.dp, start = 20.dp, end = 20.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(999.dp),
                    containerColor = if (glass.isDark) glass.glassFillStrong.copy(alpha = 0.92f) else glass.textPrimary,
                    contentColor = if (glass.isDark) glass.textPrimary else glass.background
                )
            }

            // Floating iOS 27 Liquid Glass Bottom Navigation Bar
            FloatingLiquidNavBar(
                selectedTab = selectedTab,
                onSelectTab = viewModel::selectTab,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        if (showPaymentsSheet) {
            ConnectPaymentsSheet(
                autoCaptureUpi = uiState.autoCaptureUpi,
                lastSyncNote = uiState.lastSyncNote,
                onToggleAutoCapture = viewModel::setAutoCaptureUpi,
                onScanBankSms = viewModel::scanBankSmsAlerts,
                onImportPastedAlert = viewModel::importPastedAlert,
                onDismiss = { showPaymentsSheet = false }
            )
        }
    }
}
