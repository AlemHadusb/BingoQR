package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AdminConnectionCodec
import com.example.network.CardDto
import com.example.ui.ConnectionState
import com.example.ui.RegistrarUiState
import com.example.ui.ScanOverlayState
import com.example.ui.components.QrScannerView
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.AlertRedDark
import com.example.ui.theme.AlertRedOnContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldOnContainer
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenDark
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrarScreen(
  uiState: RegistrarUiState,
  onSaveAndConnect: (String, String, Int) -> Unit,
  onSetEditingSetup: (Boolean) -> Unit,
  onTestConnection: () -> Unit,
  onToggleTorch: () -> Unit,
  onQrScanned: (String) -> Unit,
  onManualCardsSubmit: (String) -> Unit,
  onDismissOverlay: () -> Unit,
  onRefreshMyScans: () -> Unit,
  onMyScansSearchChange: (String) -> Unit,
  onSwitchRole: () -> Unit,
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  var showManualDialog by remember { mutableStateOf(false) }
  var showSwitchRoleDialog by remember { mutableStateOf(false) }

  if (uiState.isEditingSetup || !uiState.isConfigured) {
    RegistrarSetupView(
      initialName = uiState.registrarName,
      initialIp = uiState.serverIp.ifBlank { "192.168.43.1" },
      initialPort = uiState.serverPort,
      errorMessage = uiState.connectionError,
      canCancel = uiState.isConfigured,
      onConnect = onSaveAndConnect,
      onCancel = { onSetEditingSetup(false) },
      onSwitchRole = { showSwitchRoleDialog = true },
    )
    if (showSwitchRoleDialog) {
      SwitchRoleConfirmDialog(
        onConfirm = {
          showSwitchRoleDialog = false
          onSwitchRole()
        },
        onDismiss = { showSwitchRoleDialog = false },
      )
    }
    return
  }

  BackHandler {
    when {
      uiState.overlayState != ScanOverlayState.None -> onDismissOverlay()
      showManualDialog -> showManualDialog = false
      selectedTab != 0 -> selectedTab = 0
      else -> showSwitchRoleDialog = true
    }
  }

  val navItems =
    listOf(
      Triple(0, "ስካን አድርግ", Icons.Rounded.QrCodeScanner),
      Triple(1, "የእኔ ስካኖች (${uiState.myScans.size})", Icons.Rounded.FormatListNumbered),
    )

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 700.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      topBar = {
        TopAppBar(
          title = {
            Column {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = uiState.registrarName,
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.width(8.dp))
                ConnectionBadge(
                  state = uiState.connectionState,
                  onClick = onTestConnection,
                )
              }
              Text(
                text = "Round #${uiState.serverRoundNumber} • ${uiState.serverIp}:${uiState.serverPort}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          },
          actions = {
            IconButton(
              onClick = { onSetEditingSetup(true) },
              modifier = Modifier.testTag("registrar_settings_button"),
            ) {
              Icon(Icons.Rounded.Settings, contentDescription = "Connection settings")
            }
            IconButton(
              onClick = { showSwitchRoleDialog = true },
              modifier = Modifier.testTag("registrar_switch_role_button"),
            ) {
              Icon(Icons.Rounded.SwapHoriz, contentDescription = "Switch device role")
            }
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.surface,
            ),
        )
      },
      bottomBar = {
        if (!useRail) {
          NavigationBar {
            navItems.forEach { (idx, label, icon) ->
              NavigationBarItem(
                selected = selectedTab == idx,
                onClick = {
                  selectedTab = idx
                  if (idx == 1) onRefreshMyScans()
                },
                icon = { Icon(imageVector = icon, contentDescription = label) },
                label = { Text(label) },
                modifier = Modifier.testTag("registrar_nav_$idx"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useRail) {
          NavigationRail(modifier = Modifier.fillMaxHeight()) {
            navItems.forEach { (idx, label, icon) ->
              NavigationRailItem(
                selected = selectedTab == idx,
                onClick = {
                  selectedTab = idx
                  if (idx == 1) onRefreshMyScans()
                },
                icon = { Icon(imageVector = icon, contentDescription = label) },
                label = { Text(label) },
                modifier = Modifier.testTag("registrar_nav_$idx"),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          if (selectedTab == 0) {
            RegistrarScannerTab(
              uiState = uiState,
              onToggleTorch = onToggleTorch,
              onOpenManualDialog = { showManualDialog = true },
              onQrScanned = onQrScanned,
              onDismissOverlay = onDismissOverlay,
            )
          } else {
            RegistrarMyScansTab(
              uiState = uiState,
              onRefresh = onRefreshMyScans,
              onSearchChange = onMyScansSearchChange,
            )
          }
        }
      }
    }
  }

  if (showManualDialog) {
    ManualCardEntryDialog(
      onSubmit = { raw ->
        showManualDialog = false
        onManualCardsSubmit(raw)
      },
      onDismiss = { showManualDialog = false },
    )
  }

  if (showSwitchRoleDialog) {
    SwitchRoleConfirmDialog(
      onConfirm = {
        showSwitchRoleDialog = false
        onSwitchRole()
      },
      onDismiss = { showSwitchRoleDialog = false },
    )
  }
}

@Composable
private fun ConnectionBadge(
  state: ConnectionState,
  onClick: () -> Unit,
) {
  val (bg, fg, label, icon) =
    when (state) {
      ConnectionState.ONLINE ->
        Quadruple(EmeraldContainer, EmeraldOnContainer, "ONLINE", Icons.Rounded.Wifi)
      ConnectionState.OFFLINE ->
        Quadruple(AlertRedContainer, AlertRedOnContainer, "OFFLINE", Icons.Rounded.WifiOff)
      ConnectionState.CHECKING,
      ConnectionState.UNKNOWN ->
        Quadruple(GoldContainer, GoldOnContainer, "SYNC...", Icons.Rounded.Refresh)
    }

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color = bg,
    modifier = Modifier.testTag("registrar_connection_badge"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = fg,
        modifier = Modifier.size(13.dp),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = fg,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

private data class Quadruple<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
private fun RegistrarSetupView(
  initialName: String,
  initialIp: String,
  initialPort: Int,
  errorMessage: String?,
  canCancel: Boolean,
  onConnect: (String, String, Int) -> Unit,
  onCancel: () -> Unit,
  onSwitchRole: () -> Unit,
) {
  var name by remember { mutableStateOf(initialName) }
  var ip by remember { mutableStateOf(initialIp) }
  var portText by remember { mutableStateOf(initialPort.toString()) }
  var scanningConnectionQr by remember { mutableStateOf(false) }
  var localError by remember { mutableStateOf<String?>(null) }

  BackHandler(enabled = scanningConnectionQr || canCancel) {
    if (scanningConnectionQr) {
      scanningConnectionQr = false
    } else if (canCancel) {
      onCancel()
    }
  }

  if (scanningConnectionQr) {
    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
      Box(modifier = Modifier.fillMaxSize().padding(padding)) {
        QrScannerView(
          modifier = Modifier.fillMaxSize(),
          isScanningActive = true,
          onQrDetected = { raw ->
            val info = AdminConnectionCodec.decode(raw)
            if (info != null) {
              ip = info.ip
              portText = info.port.toString()
              localError = null
              scanningConnectionQr = false
            } else {
              localError = "Not a valid Admin Connection QR."
            }
          },
        )
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color.Black.copy(alpha = 0.72f),
          modifier = Modifier.align(Alignment.TopCenter).padding(16.dp),
        ) {
          Text(
            text = "Point camera at Admin's Connection QR",
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
          )
        }
        Button(
          onClick = { scanningConnectionQr = false },
          colors = ButtonDefaults.buttonColors(containerColor = AlertRed),
          modifier =
            Modifier
              .align(Alignment.BottomCenter)
              .padding(24.dp)
              .testTag("cancel_scan_admin_qr_button"),
        ) {
          Icon(Icons.Rounded.Close, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Cancel • ተመለስ")
        }
      }
    }
    return
  }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    containerColor = MaterialTheme.colorScheme.background,
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier
            .widthIn(max = 560.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column {
            Text(
              text = stringResource(R.string.role_registrar),
              style = MaterialTheme.typography.headlineMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Link to Admin's Wi-Fi Hotspot Server",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(onClick = onSwitchRole) {
            Icon(Icons.Rounded.SwapHoriz, contentDescription = "Switch device role")
          }
        }

        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            OutlinedTextField(
              value = name,
              onValueChange = {
                name = it
                localError = null
              },
              label = { Text("Registrar Name • የመዝጋቢ ስም") },
              placeholder = { Text("e.g. አለም or Dawit") },
              leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("registrar_name_input"),
            )

            Button(
              onClick = { scanningConnectionQr = true },
              colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
              modifier = Modifier.fillMaxWidth().height(52.dp).testTag("scan_admin_qr_button"),
            ) {
              Icon(Icons.Rounded.QrCodeScanner, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Scan Admin Connection QR • የአድሚን QR ስካን")
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedTextField(
                value = ip,
                onValueChange = {
                  ip = it
                  localError = null
                },
                label = { Text("Admin IP") },
                placeholder = { Text("192.168.43.1") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.weight(2f).testTag("admin_ip_input"),
              )
              OutlinedTextField(
                value = portText,
                onValueChange = { portText = it.filter { ch -> ch.isDigit() }.take(5) },
                label = { Text("Port") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f).testTag("admin_port_input"),
              )
            }

            val displayError = localError ?: errorMessage
            if (!displayError.isNullOrBlank()) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = AlertRedContainer,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = displayError,
                  color = AlertRedOnContainer,
                  style = MaterialTheme.typography.bodyMedium,
                  modifier = Modifier.padding(12.dp),
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (canCancel) {
                OutlinedButton(
                  onClick = onCancel,
                  modifier = Modifier.weight(1f).height(50.dp),
                ) {
                  Text("Back")
                }
              }
              Button(
                onClick = {
                  val port = portText.toIntOrNull() ?: 8080
                  onConnect(name, ip, port)
                },
                modifier = Modifier.weight(1.5f).height(50.dp).testTag("registrar_connect_button"),
              ) {
                Text("Connect & Scan • ተገናኝ", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun RegistrarScannerTab(
  uiState: RegistrarUiState,
  onToggleTorch: () -> Unit,
  onOpenManualDialog: () -> Unit,
  onQrScanned: (String) -> Unit,
  onDismissOverlay: () -> Unit,
) {
  val isCameraActive =
    uiState.overlayState !is ScanOverlayState.DuplicateAlert && !uiState.isSubmitting

  Box(modifier = Modifier.fillMaxSize()) {
    QrScannerView(
      modifier = Modifier.fillMaxSize(),
      torchEnabled = uiState.torchEnabled,
      isScanningActive = isCameraActive,
      frameTintColor =
        if (uiState.connectionState == ConnectionState.ONLINE) Color(0xFF4ADE80)
        else Color(0xFFFBBF24),
      onQrDetected = onQrScanned,
    )

    // Top Scanner Status Pill
    Column(
      modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp, start = 16.dp, end = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Surface(
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.68f),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (uiState.isSubmitting) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              color = Color(0xFF4ADE80),
              strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Verifying with Admin...",
              color = Color.White,
              style = MaterialTheme.typography.labelLarge,
            )
          } else {
            Box(
              modifier =
                Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(
                    if (uiState.connectionState == ConnectionState.ONLINE) Color(0xFF4ADE80)
                    else Color(0xFFFBBF24)
                  )
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "ስካን አድርግ • Continuous Scan (2s Cooldown)",
              color = Color.White,
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }

      if (uiState.connectionState == ConnectionState.OFFLINE) {
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = AlertRed.copy(alpha = 0.92f),
        ) {
          Text(
            text = "Admin Offline • Check Wi-Fi Hotspot (${uiState.serverIp})",
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }
    }

    // Bottom Controls Bar: Torch + Manual Fallback
    Row(
      modifier =
        Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 20.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FilledTonalButton(
        onClick = onToggleTorch,
        colors =
          ButtonDefaults.filledTonalButtonColors(
            containerColor =
              if (uiState.torchEnabled) Color(0xFFFDE047) else Color.Black.copy(alpha = 0.72f),
            contentColor = if (uiState.torchEnabled) Color.Black else Color.White,
          ),
        modifier = Modifier.weight(1f).height(54.dp).testTag("scanner_torch_button"),
      ) {
        Icon(
          imageVector =
            if (uiState.torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
          contentDescription = stringResource(R.string.flashlight_label),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (uiState.torchEnabled) "ፍላሽ ON" else "ፍላሽ ላይት",
          fontWeight = FontWeight.Bold,
        )
      }

      Button(
        onClick = onOpenManualDialog,
        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
        modifier = Modifier.weight(1.2f).height(54.dp).testTag("scanner_manual_entry_button"),
      ) {
        Icon(Icons.Rounded.Keyboard, contentDescription = "Manual card entry")
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Manual • በእጅ አስገባ",
          fontWeight = FontWeight.Bold,
        )
      }
    }

    // Prominent Full-Screen / Overlay Confirmation & Duplicate Guard
    AnimatedVisibility(
      visible = uiState.overlayState !is ScanOverlayState.None,
      enter = fadeIn() + scaleIn(initialScale = 0.94f),
      exit = fadeOut() + scaleOut(targetScale = 0.94f),
      modifier = Modifier.fillMaxSize(),
    ) {
      when (val overlay = uiState.overlayState) {
        is ScanOverlayState.Success ->
          SuccessConfirmationOverlay(
            overlay = overlay,
            onDismiss = onDismissOverlay,
          )
        is ScanOverlayState.DuplicateAlert ->
          DuplicateAlertOverlay(
            overlay = overlay,
            onDismiss = onDismissOverlay,
          )
        is ScanOverlayState.ErrorMessage ->
          GenericErrorOverlay(
            title = overlay.title,
            detail = overlay.detail,
            onDismiss = onDismissOverlay,
          )
        ScanOverlayState.None -> Unit
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuccessConfirmationOverlay(
  overlay: ScanOverlayState.Success,
  onDismiss: () -> Unit,
) {
  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(SuccessGreenDark.copy(alpha = 0.94f))
        .clickable(onClick = onDismiss)
        .padding(24.dp)
        .testTag("scan_success_overlay"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 460.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = Icons.Rounded.CheckCircle,
        contentDescription = "Success",
        tint = Color(0xFFA7F3D0),
        modifier = Modifier.size(84.dp),
      )
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = "ተመዝግቧል! • REGISTERED",
        style = MaterialTheme.typography.headlineMedium,
        color = Color.White,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "${overlay.savedCards.size} card(s) saved via ${overlay.sourceMode}",
        style = MaterialTheme.typography.titleMedium,
        color = Color(0xFFD1FAE5),
      )
      Spacer(modifier = Modifier.height(18.dp))

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        overlay.savedCards.forEach { cardNum ->
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
          ) {
            Text(
              text = "#$cardNum",
              fontFamily = MonoFontFamily,
              style = MaterialTheme.typography.titleLarge,
              color = SuccessGreenDark,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
          }
        }
      }

      if (overlay.rejectedOutOfRange.isNotEmpty()) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = "Ignored out-of-range: ${overlay.rejectedOutOfRange.joinToString(", ")}",
          style = MaterialTheme.typography.bodyMedium,
          color = Color(0xFFFDE68A),
          textAlign = TextAlign.Center,
        )
      }

      Spacer(modifier = Modifier.height(24.dp))
      Button(
        onClick = onDismiss,
        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = SuccessGreenDark),
        modifier = Modifier.height(50.dp),
      ) {
        Text("Next Scan • ቀጣይ ስካን", fontWeight = FontWeight.Bold)
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DuplicateAlertOverlay(
  overlay: ScanOverlayState.DuplicateAlert,
  onDismiss: () -> Unit,
) {
  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(AlertRedDark.copy(alpha = 0.96f))
        .padding(20.dp)
        .testTag("scan_duplicate_overlay"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 500.dp)
          .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = Icons.Rounded.ReportProblem,
        contentDescription = "Duplicate Blocked",
        tint = Color(0xFFFDE047),
        modifier = Modifier.size(76.dp),
      )
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = stringResource(R.string.duplicate_status),
        style = MaterialTheme.typography.headlineMedium,
        color = Color.White,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(12.dp))

      // Blocked Duplicate Cards with exact required Amharic message
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        overlay.duplicateCards.forEach { dup ->
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Text(
                text =
                  "ዲፕሊኬት ተገኝቷል! ካርቴላ ቁጥር ${dup.cardNumber} ቀድሞውኑ በ${dup.existingRegistrar} ተመዝግቧል!",
                style = MaterialTheme.typography.titleMedium,
                color = AlertRedDark,
                fontWeight = FontWeight.Bold,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text =
                  "BLOCKED • Card #${dup.cardNumber} already registered by ${dup.existingRegistrar} at ${formatTime(dup.registeredAt)}",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF4B5563),
              )
            }
          }
        }
      }

      // If multi-card QR also contained valid non-duplicate cards, show them clearly!
      if (overlay.savedCards.isNotEmpty()) {
        Spacer(modifier = Modifier.height(16.dp))
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = SuccessGreenDark,
          border = BorderStroke(1.5.dp, Color(0xFF86EFAC)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = "Newly Saved Non-Duplicate Cards (${overlay.savedCards.size}) • አዲስ የተመዘገቡ",
              style = MaterialTheme.typography.labelLarge,
              color = Color(0xFFD1FAE5),
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              overlay.savedCards.forEach { cardNum ->
                Surface(shape = RoundedCornerShape(10.dp), color = Color.White) {
                  Text(
                    text = "#$cardNum",
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.titleMedium,
                    color = SuccessGreenDark,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(22.dp))
      Button(
        onClick = onDismiss,
        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = AlertRedDark),
        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("dismiss_duplicate_alert_button"),
      ) {
        Text("Acknowledge • እሺ (ቀጥል)", fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
private fun GenericErrorOverlay(
  title: String,
  detail: String,
  onDismiss: () -> Unit,
) {
  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(Color(0xFF1F2937).copy(alpha = 0.94f))
        .clickable(onClick = onDismiss)
        .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier.widthIn(max = 420.dp),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Icon(
          imageVector = Icons.Rounded.ReportProblem,
          contentDescription = null,
          tint = AlertRed,
          modifier = Modifier.size(52.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = detail,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(18.dp))
        Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
          Text("OK • እሺ")
        }
      }
    }
  }
}

@Composable
private fun RegistrarMyScansTab(
  uiState: RegistrarUiState,
  onRefresh: () -> Unit,
  onSearchChange: (String) -> Unit,
) {
  val filtered =
    remember(uiState.myScans, uiState.myScansSearchQuery) {
      if (uiState.myScansSearchQuery.isBlank()) uiState.myScans
      else uiState.myScans.filter { it.cardNumber.toString().contains(uiState.myScansSearchQuery) }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = EmeraldPrimary,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(18.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column {
            Text(
              text = "My Registered Cards • የእኔ ካርቴላዎች",
              style = MaterialTheme.typography.labelLarge,
              color = Color(0xFFA7F3D0),
            )
            Text(
              text = "${uiState.myScans.size} Cards",
              style = MaterialTheme.typography.headlineLarge,
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Round #${uiState.serverRoundNumber} • ${uiState.registrarName}",
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White.copy(alpha = 0.85f),
            )
          }
          IconButton(
            onClick = onRefresh,
            modifier = Modifier.testTag("refresh_my_scans_button"),
          ) {
            if (uiState.isRefreshingScans) {
              CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.dp,
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Refresh my scans",
                tint = Color.White,
              )
            }
          }
        }
      }
    }

    item {
      OutlinedTextField(
        value = uiState.myScansSearchQuery,
        onValueChange = onSearchChange,
        label = { Text("Search card number • ካርቴላ ፈልግ") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth().testTag("my_scans_search_input"),
      )
    }

    if (filtered.isEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Rounded.QrCodeScanner,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(36.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "No matching cards registered by you in this round yet.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      }
    } else {
      items(filtered, key = { it.cardNumber }) { card ->
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Surface(shape = RoundedCornerShape(10.dp), color = EmeraldContainer) {
                Text(
                  text = "#${card.cardNumber}",
                  fontFamily = MonoFontFamily,
                  style = MaterialTheme.typography.titleMedium,
                  color = EmeraldOnContainer,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Text(
                text = formatTime(card.registeredAt),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
              Text(
                text = card.sourceMode,
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ManualCardEntryDialog(
  onSubmit: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var text by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Manual Card Entry • በእጅ አስገባ") },
    text = {
      Column {
        Text(
          "Type a single card number or comma-separated list (1–20,000), e.g. 558, 1204, 3400."
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
          value = text,
          onValueChange = { text = it },
          label = { Text("Card Numbers") },
          placeholder = { Text("558, 1204, 3400") },
          leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
          modifier = Modifier.fillMaxWidth().testTag("manual_cards_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSubmit(text) },
        enabled = text.isNotBlank(),
        modifier = Modifier.testTag("submit_manual_cards_button"),
      ) {
        Text("Register • መዝግብ")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
private fun SwitchRoleConfirmDialog(
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Switch Device Role?") },
    text = { Text("Return to the Role Selection screen?") },
    confirmButton = {
      Button(onClick = onConfirm) { Text("Switch") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

private fun formatTime(ms: Long): String {
  return SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(ms))
}
