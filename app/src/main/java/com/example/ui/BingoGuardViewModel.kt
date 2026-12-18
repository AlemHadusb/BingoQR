package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.AppContainer
import com.example.BingoGuardApp
import com.example.core.AdminConnectionCodec
import com.example.core.LocalNetworkStatus
import com.example.core.LocalNetworkUtils
import com.example.core.QrBitmapGenerator
import com.example.core.QrCardParser
import com.example.data.AppRole
import com.example.data.ExportFormat
import com.example.data.ExportedFileResult
import com.example.data.RegisteredCardEntity
import com.example.data.RegistrarBreakdown
import com.example.data.UserPreferencesState
import com.example.network.AdminServerStatus
import com.example.network.CardDto
import com.example.network.ConnectedRegistrarInfo
import com.example.network.DuplicateCardDto
import com.example.network.RegisterRequest
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class ConnectionState {
  UNKNOWN,
  CHECKING,
  ONLINE,
  OFFLINE,
}

sealed interface ScanOverlayState {
  data object None : ScanOverlayState

  data class Success(
    val savedCards: List<Int>,
    val rejectedOutOfRange: List<Long>,
    val timestampMs: Long,
    val sourceMode: String,
  ) : ScanOverlayState

  data class DuplicateAlert(
    val duplicateCards: List<DuplicateCardDto>,
    val savedCards: List<Int>,
    val rejectedOutOfRange: List<Long>,
    val timestampMs: Long,
  ) : ScanOverlayState

  data class ErrorMessage(
    val title: String,
    val detail: String,
  ) : ScanOverlayState
}

data class AdminDashboardUiState(
  val serverStatus: AdminServerStatus = AdminServerStatus(),
  val networkStatus: LocalNetworkStatus = LocalNetworkUtils.detectLocalIpAddresses(),
  val connectionQrBitmap: Bitmap? = null,
  val connectionQrPayload: String = "",
  val connectedRegistrars: List<ConnectedRegistrarInfo> = emptyList(),
  val totalRegistered: Int = 0,
  val roundNumber: Int = 1,
  val registrarBreakdowns: List<RegistrarBreakdown> = emptyList(),
  val recentCards: List<RegisteredCardEntity> = emptyList(),
  val selectedRegistrarName: String? = null,
  val selectedRegistrarCards: List<RegisteredCardEntity> = emptyList(),
  val lookupQuery: String = "",
  val lookupResult: RegisteredCardEntity? = null,
  val lookupSearchedNumber: Int? = null,
  val lastExportResult: ExportedFileResult? = null,
  val statusBannerMessage: String? = null,
)

data class RegistrarUiState(
  val registrarName: String = "",
  val serverIp: String = "",
  val serverPort: Int = 8080,
  val isConfigured: Boolean = false,
  val isEditingSetup: Boolean = false,
  val connectionState: ConnectionState = ConnectionState.UNKNOWN,
  val connectionError: String? = null,
  val serverRoundNumber: Int = 1,
  val serverTotalRegistered: Int = 0,
  val torchEnabled: Boolean = false,
  val isSubmitting: Boolean = false,
  val overlayState: ScanOverlayState = ScanOverlayState.None,
  val myScans: List<CardDto> = emptyList(),
  val myScansSearchQuery: String = "",
  val isRefreshingScans: Boolean = false,
)

class BingoGuardViewModel(
  application: Application,
  private val container: AppContainer,
) : AndroidViewModel(application) {

  private val repository = container.repository
  private val preferences = repository.preferences
  private val adminServer = container.adminHttpServer
  private val apiClient = container.registrarApiClient
  private val feedback = container.feedbackController

  val userPreferences: StateFlow<UserPreferencesState> =
    preferences.preferencesFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = UserPreferencesState(),
    )

  private val _networkStatus = MutableStateFlow(LocalNetworkUtils.detectLocalIpAddresses())
  private val _selectedRegistrar = MutableStateFlow<String?>(null)
  private val _selectedRegistrarCards = MutableStateFlow<List<RegisteredCardEntity>>(emptyList())
  private val _lookupQuery = MutableStateFlow("")
  private val _lookupResult = MutableStateFlow<RegisteredCardEntity?>(null)
  private val _lookupSearchedNumber = MutableStateFlow<Int?>(null)
  private val _lastExport = MutableStateFlow<ExportedFileResult?>(null)
  private val _adminBanner = MutableStateFlow<String?>(null)

  private var registrarCardsJob: Job? = null
  private var heartbeatJob: Job? = null
  private var autoDismissJob: Job? = null

  private var lastQrString: String = ""
  private var lastQrTimestampMs: Long = 0L

  private val _registrarState = MutableStateFlow(RegistrarUiState())
  val registrarUiState: StateFlow<RegistrarUiState> = _registrarState.asStateFlow()

  val adminUiState: StateFlow<AdminDashboardUiState> =
    combine(
        adminServer.serverStatus,
        _networkStatus,
        adminServer.connectedRegistrars,
        repository.totalCountFlow,
        repository.registrarBreakdownsFlow,
        repository.allCardsFlow,
        userPreferences,
        _selectedRegistrar,
        _selectedRegistrarCards,
        _lookupQuery,
        _lookupResult,
        _lookupSearchedNumber,
        _lastExport,
        _adminBanner,
      ) { values ->
        val serverStatus = values[0] as AdminServerStatus
        val netStatus = values[1] as LocalNetworkStatus
        @Suppress("UNCHECKED_CAST")
        val connected = values[2] as List<ConnectedRegistrarInfo>
        val total = values[3] as Int
        @Suppress("UNCHECKED_CAST")
        val breakdowns = values[4] as List<RegistrarBreakdown>
        @Suppress("UNCHECKED_CAST")
        val allCards = values[5] as List<RegisteredCardEntity>
        val prefs = values[6] as UserPreferencesState
        val selectedReg = values[7] as String?
        @Suppress("UNCHECKED_CAST")
        val selectedCards = values[8] as List<RegisteredCardEntity>
        val lookupQ = values[9] as String
        val lookupRes = values[10] as RegisteredCardEntity?
        val lookupNum = values[11] as Int?
        val exportRes = values[12] as ExportedFileResult?
        val banner = values[13] as String?

        val qrPayload =
          AdminConnectionCodec.encode(
            ip = netStatus.primaryIp,
            port = serverStatus.port,
            roundNumber = prefs.roundNumber,
          )
        val qrBitmap = QrBitmapGenerator.generateQrBitmap(qrPayload, 512)

        AdminDashboardUiState(
          serverStatus = serverStatus,
          networkStatus = netStatus,
          connectionQrBitmap = qrBitmap,
          connectionQrPayload = qrPayload,
          connectedRegistrars = connected,
          totalRegistered = total,
          roundNumber = prefs.roundNumber,
          registrarBreakdowns = breakdowns,
          recentCards = allCards.take(100),
          selectedRegistrarName = selectedReg,
          selectedRegistrarCards = selectedCards,
          lookupQuery = lookupQ,
          lookupResult = lookupRes,
          lookupSearchedNumber = lookupNum,
          lastExportResult = exportRes,
          statusBannerMessage = banner,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AdminDashboardUiState(),
      )

  init {
    viewModelScope.launch {
      val initialPrefs = preferences.preferencesFlow.first()
      _registrarState.update {
        val configured =
          initialPrefs.registrarName.isNotBlank() && initialPrefs.serverIp.isNotBlank()
        it.copy(
          registrarName = initialPrefs.registrarName,
          serverIp = initialPrefs.serverIp,
          serverPort = initialPrefs.serverPort,
          isConfigured = configured,
          isEditingSetup = !configured,
        )
      }
      when (initialPrefs.role) {
        AppRole.ADMIN -> startAdminServices()
        AppRole.REGISTRAR -> startRegistrarHeartbeat()
        AppRole.UNSELECTED -> Unit
      }
    }
  }

  fun selectRole(role: AppRole) {
    viewModelScope.launch {
      preferences.setRole(role)
      when (role) {
        AppRole.ADMIN -> {
          stopRegistrarHeartbeat()
          startAdminServices()
        }
        AppRole.REGISTRAR -> {
          adminServer.stop()
          val prefs = preferences.preferencesFlow.first()
          val configured = prefs.registrarName.isNotBlank() && prefs.serverIp.isNotBlank()
          _registrarState.update {
            it.copy(
              registrarName = prefs.registrarName,
              serverIp = prefs.serverIp,
              serverPort = prefs.serverPort,
              isConfigured = configured,
              isEditingSetup = !configured,
              overlayState = ScanOverlayState.None,
            )
          }
          startRegistrarHeartbeat()
        }
        AppRole.UNSELECTED -> {
          adminServer.stop()
          stopRegistrarHeartbeat()
        }
      }
    }
  }

  // --- ADMIN ACTIONS ---

  private fun startAdminServices() {
    refreshLocalIp()
    adminServer.start(8080)
  }

  fun refreshLocalIp() {
    _networkStatus.value = LocalNetworkUtils.detectLocalIpAddresses()
  }

  fun toggleAdminServer() {
    val current = adminServer.serverStatus.value
    if (current.isRunning) {
      adminServer.stop()
    } else {
      refreshLocalIp()
      adminServer.start(current.port)
    }
  }

  fun openRegistrarDetail(registrarName: String?) {
    _selectedRegistrar.value = registrarName
    registrarCardsJob?.cancel()
    if (registrarName == null) {
      _selectedRegistrarCards.value = emptyList()
      return
    }
    registrarCardsJob =
      viewModelScope.launch {
        repository.observeCardsForRegistrar(registrarName).collect { cards ->
          _selectedRegistrarCards.value = cards
        }
      }
  }

  fun updateLookupQuery(query: String) {
    val filtered = query.filter { it.isDigit() }.take(5)
    _lookupQuery.value = filtered
    val num = filtered.toIntOrNull()
    if (num == null || num !in 1..20_000) {
      _lookupSearchedNumber.value = null
      _lookupResult.value = null
      return
    }
    _lookupSearchedNumber.value = num
    viewModelScope.launch {
      _lookupResult.value = repository.lookupCard(num)
    }
  }

  fun verifyPinAndResetRound(pinAttempt: String): Boolean {
    val expectedPin = userPreferences.value.adminPin
    if (pinAttempt.trim() != expectedPin) {
      return false
    }
    viewModelScope.launch {
      val nextRound = repository.startNewRound()
      _lookupResult.value = null
      _selectedRegistrar.value = null
      _selectedRegistrarCards.value = emptyList()
      _adminBanner.value = "Round #$nextRound started • ዙር #$nextRound ተጀምሯል"
    }
    return true
  }

  fun changeAdminPin(currentPin: String, newPin: String): Boolean {
    if (currentPin.trim() != userPreferences.value.adminPin) return false
    val cleanNew = newPin.trim()
    if (cleanNew.length < 4) return false
    viewModelScope.launch {
      preferences.updateAdminPin(cleanNew)
      _adminBanner.value = "Admin PIN updated • የአድሚን ፒን ተቀይሯል"
    }
    return true
  }

  fun exportRound(format: ExportFormat, onReady: (ExportedFileResult) -> Unit) {
    viewModelScope.launch {
      val result = repository.exportCurrentRound(format)
      _lastExport.value = result
      onReady(result)
    }
  }

  fun clearAdminBanner() {
    _adminBanner.value = null
  }

  // --- REGISTRAR ACTIONS ---

  fun setEditingSetup(editing: Boolean) {
    _registrarState.update { it.copy(isEditingSetup = editing) }
  }

  fun toggleTorch() {
    _registrarState.update { it.copy(torchEnabled = !it.torchEnabled) }
  }

  fun dismissOverlay() {
    autoDismissJob?.cancel()
    _registrarState.update { it.copy(overlayState = ScanOverlayState.None) }
  }

  fun updateMyScansSearch(query: String) {
    _registrarState.update { it.copy(myScansSearchQuery = query.filter { ch -> ch.isDigit() }) }
  }

  fun saveAndConnectRegistrar(
    name: String,
    ip: String,
    port: Int,
  ) {
    val cleanName = name.trim()
    val cleanIp = ip.trim()
    if (cleanName.isEmpty()) {
      _registrarState.update { it.copy(connectionError = "Enter Registrar Name • የመዝጋቢ ስም ያስገቡ") }
      return
    }
    if (!AdminConnectionCodec.isValidIpv4OrHost(cleanIp)) {
      _registrarState.update {
        it.copy(connectionError = "Invalid Admin IP address • ትክክለኛ የአድሚን IP አስገባ")
      }
      return
    }

    viewModelScope.launch {
      preferences.saveRegistrarConfig(cleanName, cleanIp, port)
      _registrarState.update {
        it.copy(
          registrarName = cleanName,
          serverIp = cleanIp,
          serverPort = port,
          isConfigured = true,
          isEditingSetup = false,
          connectionState = ConnectionState.CHECKING,
          connectionError = null,
        )
      }
      pingAndRefreshInternal()
    }
  }

  fun testRegistrarConnection() {
    viewModelScope.launch {
      _registrarState.update { it.copy(connectionState = ConnectionState.CHECKING) }
      pingAndRefreshInternal()
    }
  }

  fun refreshMyScans() {
    val state = _registrarState.value
    if (!state.isConfigured) return
    viewModelScope.launch {
      _registrarState.update { it.copy(isRefreshingScans = true) }
      val result =
        apiClient.fetchMyCards(state.serverIp, state.serverPort, state.registrarName)
      result.fold(
        onSuccess = { resp ->
          _registrarState.update {
            it.copy(
              myScans = resp.cards,
              serverRoundNumber = resp.roundNumber,
              connectionState = ConnectionState.ONLINE,
              connectionError = null,
              isRefreshingScans = false,
            )
          }
        },
        onFailure = { err ->
          _registrarState.update {
            it.copy(
              connectionState = ConnectionState.OFFLINE,
              connectionError = err.message ?: "Connection failed",
              isRefreshingScans = false,
            )
          }
        },
      )
    }
  }

  fun onQrCodeScanned(rawQr: String) {
    val state = _registrarState.value
    if (!state.isConfigured || state.isSubmitting) return
    // Keep duplicate alerts locked until acknowledged; allow immediate scanning if no blocking overlay
    if (state.overlayState is ScanOverlayState.DuplicateAlert) return

    val now = System.currentTimeMillis()
    // 2-second scan cooldown (debounce) on the exact same QR string
    if (rawQr == lastQrString && (now - lastQrTimestampMs) < 2000L) {
      return
    }
    lastQrString = rawQr
    lastQrTimestampMs = now

    val parseResult = QrCardParser.parse(rawQr)
    if (parseResult.validCards.isEmpty()) {
      feedback.playDuplicateErrorFeedback()
      _registrarState.update {
        it.copy(
          overlayState =
            ScanOverlayState.ErrorMessage(
              title = "Invalid QR • ትክክለኛ ካርቴላ አልተገኘም",
              detail =
                if (parseResult.rejectedNumbers.isNotEmpty()) {
                  "Out of range (1–20,000): ${parseResult.rejectedNumbers.joinToString(", ")}"
                } else {
                  "No valid card numbers (1–20,000) found in this QR code."
                },
            )
        )
      }
      return
    }

    submitCardsToServer(
      cards = parseResult.validCards,
      rejectedOutOfRange = parseResult.rejectedNumbers,
      sourceMode = "QR",
    )
  }

  fun submitManualCards(rawInput: String) {
    val parseResult = QrCardParser.parse(rawInput)
    if (parseResult.validCards.isEmpty()) {
      feedback.playDuplicateErrorFeedback()
      _registrarState.update {
        it.copy(
          overlayState =
            ScanOverlayState.ErrorMessage(
              title = "Invalid Input • የተሳሳተ ቁጥር",
              detail = "Enter card numbers between 1 and 20,000 (e.g. 558, 1204).",
            )
        )
      }
      return
    }
    submitCardsToServer(
      cards = parseResult.validCards,
      rejectedOutOfRange = parseResult.rejectedNumbers,
      sourceMode = "MANUAL",
    )
  }

  private fun submitCardsToServer(
    cards: List<Int>,
    rejectedOutOfRange: List<Long>,
    sourceMode: String,
  ) {
    val state = _registrarState.value
    if (state.isSubmitting) return

    viewModelScope.launch {
      _registrarState.update { it.copy(isSubmitting = true) }
      val request =
        RegisterRequest(
          registrarName = state.registrarName,
          cardNumbers = cards,
          clientTimestamp = System.currentTimeMillis(),
          sourceMode = sourceMode,
        )

      val responseResult =
        apiClient.registerCards(
          ip = state.serverIp,
          port = state.serverPort,
          payload = request,
        )

      responseResult.fold(
        onSuccess = { resp ->
          if (resp.status == "SUCCESS") {
            feedback.playSuccessFeedback()
            val newEntries =
              resp.savedCards.map { cardNum ->
                CardDto(
                  cardNumber = cardNum,
                  registrarName = state.registrarName,
                  registeredAt = resp.serverTimestamp,
                  sourceMode = sourceMode,
                )
              }
            _registrarState.update { current ->
              val merged = (newEntries + current.myScans).distinctBy { it.cardNumber }
              current.copy(
                isSubmitting = false,
                connectionState = ConnectionState.ONLINE,
                connectionError = null,
                serverRoundNumber = resp.roundNumber,
                myScans = merged,
                overlayState =
                  ScanOverlayState.Success(
                    savedCards = resp.savedCards,
                    rejectedOutOfRange = rejectedOutOfRange,
                    timestampMs = resp.serverTimestamp,
                    sourceMode = sourceMode,
                  ),
              )
            }
            scheduleSuccessAutoDismiss()
          } else if (resp.status == "DUPLICATE") {
            feedback.playDuplicateErrorFeedback()
            val newEntries =
              resp.savedCards.map { cardNum ->
                CardDto(
                  cardNumber = cardNum,
                  registrarName = state.registrarName,
                  registeredAt = resp.serverTimestamp,
                  sourceMode = sourceMode,
                )
              }
            _registrarState.update { current ->
              val merged = (newEntries + current.myScans).distinctBy { it.cardNumber }
              current.copy(
                isSubmitting = false,
                connectionState = ConnectionState.ONLINE,
                connectionError = null,
                serverRoundNumber = resp.roundNumber,
                myScans = merged,
                overlayState =
                  ScanOverlayState.DuplicateAlert(
                    duplicateCards = resp.duplicateCards,
                    savedCards = resp.savedCards,
                    rejectedOutOfRange = rejectedOutOfRange,
                    timestampMs = resp.serverTimestamp,
                  ),
              )
            }
          } else {
            feedback.playDuplicateErrorFeedback()
            _registrarState.update {
              it.copy(
                isSubmitting = false,
                overlayState =
                  ScanOverlayState.ErrorMessage(
                    title = "Rejected • ተቀባይነት አላገኘም",
                    detail = resp.message,
                  ),
              )
            }
          }
        },
        onFailure = { err ->
          feedback.playDuplicateErrorFeedback()
          _registrarState.update {
            it.copy(
              isSubmitting = false,
              connectionState = ConnectionState.OFFLINE,
              connectionError = err.message ?: "Admin server unreachable",
              overlayState =
                ScanOverlayState.ErrorMessage(
                  title = "Server Offline • ከአድሚን ጋር ግንኙነት የለም",
                  detail =
                    "Could not reach Admin at ${state.serverIp}:${state.serverPort}. Check Wi-Fi Hotspot connection.",
                ),
            )
          }
        },
      )
    }
  }

  private fun scheduleSuccessAutoDismiss() {
    autoDismissJob?.cancel()
    autoDismissJob =
      viewModelScope.launch {
        delay(2200L)
        _registrarState.update { current ->
          if (current.overlayState is ScanOverlayState.Success) {
            current.copy(overlayState = ScanOverlayState.None)
          } else {
            current
          }
        }
      }
  }

  private fun startRegistrarHeartbeat() {
    heartbeatJob?.cancel()
    heartbeatJob =
      viewModelScope.launch {
        while (isActive) {
          val state = _registrarState.value
          if (state.isConfigured && !state.isEditingSetup) {
            pingAndRefreshInternal(syncCards = state.myScans.isEmpty())
          }
          delay(5000L)
        }
      }
  }

  private fun stopRegistrarHeartbeat() {
    heartbeatJob?.cancel()
    heartbeatJob = null
  }

  private suspend fun pingAndRefreshInternal(syncCards: Boolean = true) {
    val state = _registrarState.value
    if (!state.isConfigured) return
    val healthResult =
      apiClient.pingHealth(state.serverIp, state.serverPort, state.registrarName)
    healthResult.fold(
      onSuccess = { health ->
        val roundChanged = health.roundNumber != state.serverRoundNumber
        _registrarState.update {
          it.copy(
            connectionState = ConnectionState.ONLINE,
            connectionError = null,
            serverRoundNumber = health.roundNumber,
            serverTotalRegistered = health.totalRegistered,
          )
        }
        if (syncCards || roundChanged) {
          apiClient.fetchMyCards(state.serverIp, state.serverPort, state.registrarName).onSuccess {
            cardsResp ->
            _registrarState.update { it.copy(myScans = cardsResp.cards) }
          }
        }
      },
      onFailure = { err ->
        _registrarState.update {
          it.copy(
            connectionState = ConnectionState.OFFLINE,
            connectionError = err.message ?: "Admin server offline",
          )
        }
      },
    )
  }

  override fun onCleared() {
    super.onCleared()
    heartbeatJob?.cancel()
    autoDismissJob?.cancel()
  }

  companion object {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
      initializer {
        val app =
          (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as BingoGuardApp)
        BingoGuardViewModel(app, app.container)
      }
    }
  }
}
