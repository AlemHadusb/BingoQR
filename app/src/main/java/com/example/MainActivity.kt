package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppRole
import com.example.ui.BingoGuardViewModel
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.RegistrarScreen
import com.example.ui.screens.RoleSelectionScreen
import com.example.ui.theme.BingoGuardTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      BingoGuardTheme {
        val viewModel: BingoGuardViewModel = viewModel(factory = BingoGuardViewModel.Factory)
        val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
        val adminState by viewModel.adminUiState.collectAsStateWithLifecycle()
        val registrarState by viewModel.registrarUiState.collectAsStateWithLifecycle()

        when (prefs.role) {
          AppRole.UNSELECTED -> {
            RoleSelectionScreen(
              onSelectRole = { role -> viewModel.selectRole(role) },
            )
          }

          AppRole.ADMIN -> {
            AdminDashboardScreen(
              uiState = adminState,
              onToggleServer = viewModel::toggleAdminServer,
              onRefreshIp = viewModel::refreshLocalIp,
              onOpenRegistrarDetail = viewModel::openRegistrarDetail,
              onLookupQueryChange = viewModel::updateLookupQuery,
              onVerifyPinAndReset = viewModel::verifyPinAndResetRound,
              onChangePin = viewModel::changeAdminPin,
              onExportRound = viewModel::exportRound,
              onClearBanner = viewModel::clearAdminBanner,
              onSwitchRole = { viewModel.selectRole(AppRole.UNSELECTED) },
            )
          }

          AppRole.REGISTRAR -> {
            RegistrarScreen(
              uiState = registrarState,
              onSaveAndConnect = viewModel::saveAndConnectRegistrar,
              onSetEditingSetup = viewModel::setEditingSetup,
              onTestConnection = viewModel::testRegistrarConnection,
              onToggleTorch = viewModel::toggleTorch,
              onQrScanned = viewModel::onQrCodeScanned,
              onManualCardsSubmit = viewModel::submitManualCards,
              onDismissOverlay = viewModel::dismissOverlay,
              onRefreshMyScans = viewModel::refreshMyScans,
              onMyScansSearchChange = viewModel::updateMyScansSearch,
              onSwitchRole = { viewModel.selectRole(AppRole.UNSELECTED) },
            )
          }
        }
      }
    }
  }
}
