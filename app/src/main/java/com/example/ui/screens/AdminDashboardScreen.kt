package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.ExportFormat
import com.example.data.RegisteredCardEntity
import com.example.data.RegistrarBreakdown
import com.example.ui.AdminDashboardUiState
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.AlertRedOnContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SuccessGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
  uiState: AdminDashboardUiState,
  onToggleServer: () -> Unit,
  onRefreshIp: () -> Unit,
  onOpenRegistrarDetail: (String?) -> Unit,
  onLookupQueryChange: (String) -> Unit,
  onVerifyPinAndReset: (String) -> Boolean,
  onChangePin: (String, String) -> Boolean,
  onExportRound: (ExportFormat, (com.example.data.ExportedFileResult) -> Unit) -> Unit,
  onClearBanner: () -> Unit,
  onSwitchRole: () -> Unit,
) {
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }

  var selectedTab by remember { mutableIntStateOf(0) }
  var showQrZoomDialog by remember { mutableStateOf(false) }
  var showResetPinDialog by remember { mutableStateOf(false) }
  var showChangePinDialog by remember { mutableStateOf(false) }
  var showSwitchRoleDialog by remember { mutableStateOf(false) }
  var pendingSaveContent by remember { mutableStateOf<String?>(null) }

  val saveDocumentLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
      val content = pendingSaveContent
      pendingSaveContent = null
      if (uri != null && content != null) {
        runCatching {
          context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
          }
        }
      }
    }

  LaunchedEffect(uiState.statusBannerMessage) {
    val msg = uiState.statusBannerMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      onClearBanner()
    }
  }

  BackHandler {
    when {
      uiState.selectedRegistrarName != null -> onOpenRegistrarDetail(null)
      showQrZoomDialog -> showQrZoomDialog = false
      selectedTab != 0 -> selectedTab = 0
      else -> showSwitchRoleDialog = true
    }
  }

  val navItems =
    listOf(
      Triple(0, "Dashboard", Icons.Rounded.Dashboard),
      Triple(1, "Lookup", Icons.Rounded.Search),
      Triple(2, "Round & Export", Icons.Rounded.Tune),
    )

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 700.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      topBar = {
        TopAppBar(
          title = {
            Column {
              Text(
                text = "Admin (አድሚን)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Round #${uiState.roundNumber} • ${uiState.totalRegistered} / 20,000",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          },
          actions = {
            Surface(
              shape = RoundedCornerShape(50),
              color =
                if (uiState.serverStatus.isRunning) EmeraldContainer else AlertRedContainer,
              modifier = Modifier.padding(end = 6.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    Modifier
                      .size(8.dp)
                      .clip(CircleShape)
                      .background(
                        if (uiState.serverStatus.isRunning) SuccessGreen else AlertRed
                      )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (uiState.serverStatus.isRunning) "LIVE" else "OFF",
                  style = MaterialTheme.typography.labelMedium,
                  color =
                    if (uiState.serverStatus.isRunning) EmeraldOnContainer else AlertRedOnContainer,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
            IconButton(
              onClick = { showSwitchRoleDialog = true },
              modifier = Modifier.testTag("admin_switch_role_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.SwapHoriz,
                contentDescription = "Switch device role",
              )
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
                onClick = { selectedTab = idx },
                icon = { Icon(imageVector = icon, contentDescription = label) },
                label = { Text(label) },
                modifier = Modifier.testTag("admin_nav_$idx"),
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
                onClick = { selectedTab = idx },
                icon = { Icon(imageVector = icon, contentDescription = label) },
                label = { Text(label) },
                modifier = Modifier.testTag("admin_nav_$idx"),
              )
            }
          }
        }

        Box(
          modifier = Modifier.weight(1f).fillMaxSize(),
          contentAlignment = Alignment.TopCenter,
        ) {
          when (selectedTab) {
            0 ->
              AdminOverviewTab(
                uiState = uiState,
                onToggleServer = onToggleServer,
                onRefreshIp = onRefreshIp,
                onZoomQr = { showQrZoomDialog = true },
                onSelectRegistrar = onOpenRegistrarDetail,
              )

            1 ->
              AdminLookupTab(
                uiState = uiState,
                onLookupQueryChange = onLookupQueryChange,
              )

            2 ->
              AdminRoundExportTab(
                uiState = uiState,
                onShareExport = { format ->
                  onExportRound(format) { exported ->
                    val shareIntent =
                      Intent(Intent.ACTION_SEND).apply {
                        type = exported.format.mimeType
                        putExtra(Intent.EXTRA_STREAM, exported.contentUri)
                        putExtra(
                          Intent.EXTRA_SUBJECT,
                          "Bingo Guard QR - Round #${uiState.roundNumber}",
                        )
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                      }
                    context.startActivity(
                      Intent.createChooser(shareIntent, "Export Round Data")
                    )
                  }
                },
                onSaveExport = { format ->
                  onExportRound(format) { exported ->
                    pendingSaveContent = exported.contentString
                    saveDocumentLauncher.launch(exported.file.name)
                  }
                },
                onRequestReset = { showResetPinDialog = true },
                onRequestChangePin = { showChangePinDialog = true },
              )
          }
        }
      }
    }
  }

  // Registrar detail bottom sheet
  if (uiState.selectedRegistrarName != null) {
    RegistrarDetailSheet(
      registrarName = uiState.selectedRegistrarName,
      cards = uiState.selectedRegistrarCards,
      onDismiss = { onOpenRegistrarDetail(null) },
    )
  }

  // Enlarged Connection QR Dialog
  if (showQrZoomDialog && uiState.connectionQrBitmap != null) {
    Dialog(onDismissRequest = { showQrZoomDialog = false }) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        tonalElevation = 8.dp,
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = "Scan from Registrar • በመዝጋቢ ስካን አድርግ",
            style = MaterialTheme.typography.titleMedium,
            color = EmeraldPrimary,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(16.dp))
          Image(
            bitmap = uiState.connectionQrBitmap.asImageBitmap(),
            contentDescription = "Admin Connection QR Code",
            modifier = Modifier.size(260.dp),
          )
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = "${uiState.networkStatus.primaryIp}:${uiState.serverStatus.port}",
            fontFamily = MonoFontFamily,
            style = MaterialTheme.typography.titleLarge,
            color = Color(0xFF111827),
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(16.dp))
          Button(onClick = { showQrZoomDialog = false }) {
            Text("Close • ዝጋ")
          }
        }
      }
    }
  }

  if (showResetPinDialog) {
    PinResetDialog(
      roundNumber = uiState.roundNumber,
      onConfirmPin = onVerifyPinAndReset,
      onDismiss = { showResetPinDialog = false },
    )
  }

  if (showChangePinDialog) {
    ChangePinDialog(
      onConfirmChange = onChangePin,
      onDismiss = { showChangePinDialog = false },
    )
  }

  if (showSwitchRoleDialog) {
    AlertDialog(
      onDismissRequest = { showSwitchRoleDialog = false },
      title = { Text("Switch Device Role?") },
      text = {
        Text(
          "Switching away from Admin stops the local Wi-Fi Hotspot server. Registrars will go offline until Admin is reopened."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showSwitchRoleDialog = false
            onSwitchRole()
          },
          colors = ButtonDefaults.buttonColors(containerColor = AlertRed),
        ) {
          Text("Switch Role")
        }
      },
      dismissButton = {
        TextButton(onClick = { showSwitchRoleDialog = false }) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
private fun AdminOverviewTab(
  uiState: AdminDashboardUiState,
  onToggleServer: () -> Unit,
  onRefreshIp: () -> Unit,
  onZoomQr: () -> Unit,
  onSelectRegistrar: (String) -> Unit,
) {
  val now = remember(uiState.connectedRegistrars, uiState.totalRegistered) {
    System.currentTimeMillis()
  }

  LazyColumn(
    modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Live Metrics Hero Card
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = EmeraldPrimary,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Text(
            text = stringResource(R.string.registered_cards_label),
            style = MaterialTheme.typography.labelLarge,
            color = Color(0xFFA7F3D0),
          )
          Spacer(modifier = Modifier.height(6.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.Bottom) {
              Text(
                text = uiState.totalRegistered.toString(),
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.displayLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "/ 20,000",
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White.copy(alpha = 0.78f),
                modifier = Modifier.padding(bottom = 4.dp),
              )
            }
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = Color.White.copy(alpha = 0.16f),
            ) {
              Text(
                text = "${uiState.registrarBreakdowns.size} Registrars",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }
          Spacer(modifier = Modifier.height(12.dp))
          val progress = (uiState.totalRegistered / 20_000f).coerceIn(0f, 1f)
          LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = Color(0xFF4ADE80),
            trackColor = Color.White.copy(alpha = 0.22f),
          )
        }
      }
    }

    // 2. Server Status & Connection QR Card
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.WifiTethering,
                contentDescription = null,
                tint = EmeraldPrimary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text(
                  text = "Hotspot Server • ሆትስፖት ሰርቨር",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text =
                    if (uiState.serverStatus.isRunning) {
                      "Listening on port ${uiState.serverStatus.port}"
                    } else {
                      uiState.serverStatus.errorMessage ?: "Server stopped"
                    },
                  style = MaterialTheme.typography.bodyMedium,
                  color =
                    if (uiState.serverStatus.isRunning) SuccessGreen else AlertRed,
                )
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = onRefreshIp,
                modifier = Modifier.testTag("admin_refresh_ip_button"),
              ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh local IP")
              }
              IconButton(
                onClick = onToggleServer,
                modifier = Modifier.testTag("admin_toggle_server_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.PowerSettingsNew,
                  contentDescription = "Toggle server",
                  tint = if (uiState.serverStatus.isRunning) SuccessGreen else AlertRed,
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (uiState.connectionQrBitmap != null) {
              Surface(
                onClick = onZoomQr,
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.5.dp, EmeraldPrimary.copy(alpha = 0.3f)),
                modifier = Modifier.testTag("admin_qr_zoom_button"),
              ) {
                Column(
                  modifier = Modifier.padding(8.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Image(
                    bitmap = uiState.connectionQrBitmap.asImageBitmap(),
                    contentDescription = "Tap to enlarge Admin Connection QR",
                    modifier = Modifier.size(116.dp),
                  )
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      imageVector = Icons.Rounded.QrCode2,
                      contentDescription = null,
                      tint = EmeraldPrimary,
                      modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = "Tap to zoom",
                      style = MaterialTheme.typography.labelMedium,
                      color = EmeraldPrimary,
                    )
                  }
                }
              }
              Spacer(modifier = Modifier.width(14.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Local Server IP",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "${uiState.networkStatus.primaryIp}:${uiState.serverStatus.port}",
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              if (uiState.networkStatus.allLocalIps.size > 1) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Other IPs: ${uiState.networkStatus.allLocalIps.drop(1).joinToString(", ")}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text =
                  if (uiState.networkStatus.isHotspotLikely) {
                    "Hotspot network detected. Registrars can scan QR to pair."
                  } else {
                    "Enable Android Wi-Fi Hotspot, then tap Refresh IP."
                  },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
          Spacer(modifier = Modifier.height(12.dp))

          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.People,
              contentDescription = null,
              tint = EmeraldPrimary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            val activeNow =
              uiState.connectedRegistrars.count { now - it.lastSeenMs <= 30_000L }
            Text(
              text = "Connected Registrars ($activeNow active / ${uiState.connectedRegistrars.size} seen)",
              style = MaterialTheme.typography.labelLarge,
            )
          }
          Spacer(modifier = Modifier.height(8.dp))

          if (uiState.connectedRegistrars.isEmpty()) {
            Text(
              text = "No registrars connected yet. Have registrars scan the QR above.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              uiState.connectedRegistrars.forEach { reg ->
                val online = (now - reg.lastSeenMs) <= 30_000L
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Box(
                        modifier =
                          Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (online) SuccessGreen else AlertRed)
                      )
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(
                        text = reg.registrarName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                    Text(
                      text = reg.remoteIp,
                      fontFamily = MonoFontFamily,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // 3. Registrar Breakdown Header
    item {
      Text(
        text = "Registrar Breakdown • የመዝጋቢዎች ዝርዝር",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    }

    if (uiState.registrarBreakdowns.isEmpty()) {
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
              imageVector = Icons.Rounded.QrCode2,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(36.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "No cards registered in Round #${uiState.roundNumber} yet.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      }
    } else {
      items(uiState.registrarBreakdowns, key = { it.registrarName }) { breakdown ->
        RegistrarBreakdownCard(
          breakdown = breakdown,
          onClick = { onSelectRegistrar(breakdown.registrarName) },
        )
      }
    }
  }
}

@Composable
private fun RegistrarBreakdownCard(
  breakdown: RegistrarBreakdown,
  onClick: () -> Unit,
) {
  Card(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth().testTag("registrar_breakdown_${breakdown.registrarName}"),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = breakdown.registrarName,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Last scan: ${formatTimestamp(breakdown.lastRegisteredAt)}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = EmeraldContainer,
      ) {
        Text(
          text = "${breakdown.cardCount} cards",
          style = MaterialTheme.typography.labelLarge,
          color = EmeraldOnContainer,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
        contentDescription = "Open registrar cards",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}

@Composable
private fun AdminLookupTab(
  uiState: AdminDashboardUiState,
  onLookupQueryChange: (String) -> Unit,
) {
  LazyColumn(
    modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text(
            text = "Card Lookup (1–20,000) • ካርቴላ ፍለጋ",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedTextField(
            value = uiState.lookupQuery,
            onValueChange = onLookupQueryChange,
            label = { Text("Enter Cartela Number • የካርቴላ ቁጥር") },
            placeholder = { Text("e.g. 558") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("admin_lookup_input"),
          )

          val searched = uiState.lookupSearchedNumber
          if (searched != null) {
            Spacer(modifier = Modifier.height(12.dp))
            val found = uiState.lookupResult
            if (found != null) {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = AlertRedContainer,
                border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = AlertRed,
                    modifier = Modifier.size(28.dp),
                  )
                  Spacer(modifier = Modifier.width(12.dp))
                  Column {
                    Text(
                      text = "Card #$searched — TAKEN • ተይዟል",
                      style = MaterialTheme.typography.titleMedium,
                      color = AlertRedOnContainer,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = "Registered by: ${found.registrarName}",
                      style = MaterialTheme.typography.bodyMedium,
                      color = AlertRedOnContainer,
                      fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                      text = "Time: ${formatTimestamp(found.registeredAt)} (${found.sourceMode})",
                      style = MaterialTheme.typography.bodyMedium,
                      color = AlertRedOnContainer.copy(alpha = 0.85f),
                    )
                  }
                }
              }
            } else {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = EmeraldContainer,
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(28.dp),
                  )
                  Spacer(modifier = Modifier.width(12.dp))
                  Column {
                    Text(
                      text = "Card #$searched — AVAILABLE • ነፃ ነው",
                      style = MaterialTheme.typography.titleMedium,
                      color = EmeraldOnContainer,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = "Not registered yet in Round #${uiState.roundNumber}.",
                      style = MaterialTheme.typography.bodyMedium,
                      color = EmeraldOnContainer,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    item {
      Text(
        text = "Recent Registrations • የቅርብ ጊዜ ምዝገባዎች (${uiState.recentCards.size})",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    }

    if (uiState.recentCards.isEmpty()) {
      item {
        Text(
          text = "No cards recorded yet.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      items(uiState.recentCards, key = { it.cardNumber }) { card ->
        CardRowItem(card = card)
      }
    }
  }
}

@Composable
private fun AdminRoundExportTab(
  uiState: AdminDashboardUiState,
  onShareExport: (ExportFormat) -> Unit,
  onSaveExport: (ExportFormat) -> Unit,
  onRequestReset: () -> Unit,
  onRequestChangePin: () -> Unit,
) {
  LazyColumn(
    modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Text(
            text = "Export Round #${uiState.roundNumber} Data • ውሂብ አውጣ",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text =
              "Export all ${uiState.totalRegistered} registered cards with Registrar Name and timestamps as CSV or JSON.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(14.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = { onShareExport(ExportFormat.CSV) },
              modifier = Modifier.weight(1f).testTag("export_csv_share_button"),
            ) {
              Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Share CSV")
            }
            OutlinedButton(
              onClick = { onSaveExport(ExportFormat.CSV) },
              modifier = Modifier.weight(1f).testTag("export_csv_save_button"),
            ) {
              Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Save CSV")
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = { onShareExport(ExportFormat.JSON) },
              modifier = Modifier.weight(1f).testTag("export_json_share_button"),
            ) {
              Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Share JSON")
            }
            OutlinedButton(
              onClick = { onSaveExport(ExportFormat.JSON) },
              modifier = Modifier.weight(1f).testTag("export_json_save_button"),
            ) {
              Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Save JSON")
            }
          }
        }
      }
    }

    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, AlertRed.copy(alpha = 0.35f)),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.DeleteForever,
              contentDescription = null,
              tint = AlertRed,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Round Management • አዲስ ዙር ጀምር",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text =
              "Clears all registered cards for the next Bingo game round. Protected by Admin PIN (default: 1234).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(14.dp))
          Button(
            onClick = onRequestReset,
            colors = ButtonDefaults.buttonColors(containerColor = AlertRed),
            modifier = Modifier.fillMaxWidth().testTag("start_new_round_button"),
          ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Start New Round / Clear All")
          }
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedButton(
            onClick = onRequestChangePin,
            modifier = Modifier.fillMaxWidth().testTag("change_admin_pin_button"),
          ) {
            Text("Change Admin PIN • የአድሚን ፒን ቀይር")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RegistrarDetailSheet(
  registrarName: String,
  cards: List<RegisteredCardEntity>,
  onDismiss: () -> Unit,
) {
  var filter by remember { mutableStateOf("") }
  val filtered =
    remember(cards, filter) {
      if (filter.isBlank()) cards
      else cards.filter { it.cardNumber.toString().contains(filter.trim()) }
    }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
      Text(
        text = "$registrarName • ${cards.size} cards",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      Spacer(modifier = Modifier.height(10.dp))
      OutlinedTextField(
        value = filter,
        onValueChange = { filter = it.filter { ch -> ch.isDigit() } },
        label = { Text("Filter card number") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
      )
      Spacer(modifier = Modifier.height(12.dp))
      LazyColumn(
        modifier = Modifier.fillMaxWidth().height(340.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(filtered, key = { it.cardNumber }) { card ->
          CardRowItem(card = card)
        }
      }
      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

@Composable
private fun CardRowItem(card: RegisteredCardEntity) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = EmeraldContainer,
        ) {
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
        Column {
          Text(
            text = card.registrarName,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = formatTimestamp(card.registeredAt),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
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

@Composable
private fun PinResetDialog(
  roundNumber: Int,
  onConfirmPin: (String) -> Boolean,
  onDismiss: () -> Unit,
) {
  var pin by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Start New Round • Clear Round #$roundNumber?") },
    text = {
      Column {
        Text(
          "This permanently clears all registered cards for Round #$roundNumber. Enter Admin PIN to confirm."
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
          value = pin,
          onValueChange = {
            pin = it
            errorText = null
          },
          label = { Text("Admin PIN") },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          isError = errorText != null,
          supportingText = errorText?.let { err -> { Text(err) } },
          modifier = Modifier.fillMaxWidth().testTag("reset_round_pin_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (onConfirmPin(pin)) {
            onDismiss()
          } else {
            errorText = "Incorrect PIN • የተሳሳተ ፒን"
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = AlertRed),
        modifier = Modifier.testTag("confirm_reset_round_button"),
      ) {
        Text("Clear & Start")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
private fun ChangePinDialog(
  onConfirmChange: (String, String) -> Boolean,
  onDismiss: () -> Unit,
) {
  var currentPin by remember { mutableStateOf("") }
  var newPin by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Change Admin PIN") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = currentPin,
          onValueChange = {
            currentPin = it
            errorText = null
          },
          label = { Text("Current PIN") },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = newPin,
          onValueChange = {
            newPin = it
            errorText = null
          },
          label = { Text("New PIN (min 4 digits)") },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          isError = errorText != null,
          supportingText = errorText?.let { err -> { Text(err) } },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (onConfirmChange(currentPin, newPin)) {
            onDismiss()
          } else {
            errorText = "Check current PIN and ensure new PIN is 4+ digits."
          }
        }
      ) {
        Text("Update PIN")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

private fun formatTimestamp(ms: Long): String {
  return SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(ms))
}
