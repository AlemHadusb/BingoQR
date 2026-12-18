package com.example.network

import com.example.data.BingoRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.util.concurrent.ConcurrentHashMap

data class ConnectedRegistrarInfo(
  val registrarName: String,
  val remoteIp: String,
  val lastSeenMs: Long,
  val requestCount: Int,
)

data class AdminServerStatus(
  val isRunning: Boolean = false,
  val port: Int = 8080,
  val errorMessage: String? = null,
)

class AdminHttpServer(
  private val repository: BingoRepository,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

  private val registerRequestAdapter = moshi.adapter(RegisterRequest::class.java)
  private val registerResponseAdapter = moshi.adapter(RegisterResponse::class.java)
  private val healthResponseAdapter = moshi.adapter(HealthResponse::class.java)
  private val registrarCardsAdapter = moshi.adapter(RegistrarCardsResponse::class.java)
  private val lookupResponseAdapter = moshi.adapter(LookupResponse::class.java)

  private val registrarTracker = ConcurrentHashMap<String, ConnectedRegistrarInfo>()

  private val _serverStatus = MutableStateFlow(AdminServerStatus())
  val serverStatus: StateFlow<AdminServerStatus> = _serverStatus.asStateFlow()

  private val _connectedRegistrars = MutableStateFlow<List<ConnectedRegistrarInfo>>(emptyList())
  val connectedRegistrars: StateFlow<List<ConnectedRegistrarInfo>> =
    _connectedRegistrars.asStateFlow()

  @Volatile private var serverSocket: ServerSocket? = null
  private var acceptJob: Job? = null

  @Synchronized
  fun start(port: Int = 8080) {
    if (_serverStatus.value.isRunning && _serverStatus.value.port == port) return
    stop()

    try {
      val socket = ServerSocket()
      socket.reuseAddress = true
      socket.bind(InetSocketAddress("0.0.0.0", port))
      serverSocket = socket
      _serverStatus.value = AdminServerStatus(isRunning = true, port = port, errorMessage = null)

      acceptJob =
        scope.launch {
          while (isActive && !socket.isClosed) {
            try {
              val client = socket.accept()
              launch { handleClient(client) }
            } catch (_: Exception) {
              if (socket.isClosed) break
            }
          }
        }
    } catch (e: Exception) {
      _serverStatus.value =
        AdminServerStatus(
          isRunning = false,
          port = port,
          errorMessage = e.message ?: "Failed to bind port $port",
        )
    }
  }

  @Synchronized
  fun stop() {
    acceptJob?.cancel()
    acceptJob = null
    try {
      serverSocket?.close()
    } catch (_: Exception) {
    }
    serverSocket = null
    _serverStatus.value = _serverStatus.value.copy(isRunning = false)
  }

  fun clearConnectedRegistrars() {
    registrarTracker.clear()
    _connectedRegistrars.value = emptyList()
  }

  private suspend fun handleClient(socket: Socket) {
    socket.use { client ->
      client.soTimeout = 5000
      val input = BufferedInputStream(client.getInputStream())
      val output = client.getOutputStream()

      try {
        val request = readHttpRequest(input) ?: return
        val remoteIp = client.inetAddress?.hostAddress ?: "unknown"
        val (path, queryParams) = splitTarget(request.target)

        val (statusCode, statusText, responseBody) =
          when {
            request.method == "GET" && path == "/health" -> {
              val registrar = queryParams["registrar"]?.trim().orEmpty()
              if (registrar.isNotEmpty()) {
                recordRegistrarSeen(registrar, remoteIp)
              }
              val total = repository.getTotalCount()
              val round = repository.preferences.preferencesFlow.first().roundNumber
              val now = System.currentTimeMillis()
              val activeCount =
                registrarTracker.values.count { now - it.lastSeenMs <= 30_000L }
              val payload =
                HealthResponse(
                  status = "OK",
                  app = "Bingo Guard QR",
                  roundNumber = round,
                  totalRegistered = total,
                  activeRegistrars = activeCount,
                  serverTime = now,
                )
              Triple(200, "OK", healthResponseAdapter.toJson(payload))
            }

            request.method == "POST" && path == "/register" -> {
              val bodyObj =
                try {
                  registerRequestAdapter.fromJson(request.body)
                } catch (_: Exception) {
                  null
                }
              if (bodyObj == null || bodyObj.registrarName.isBlank()) {
                val err =
                  RegisterResponse(
                    status = "INVALID",
                    savedCards = emptyList(),
                    duplicateCards = emptyList(),
                    serverTimestamp = System.currentTimeMillis(),
                    roundNumber = repository.preferences.preferencesFlow.first().roundNumber,
                    message = "Registrar name and card numbers are required.",
                  )
                Triple(400, "Bad Request", registerResponseAdapter.toJson(err))
              } else {
                recordRegistrarSeen(bodyObj.registrarName.trim(), remoteIp)
                val outcome =
                  repository.registerCardsAtomically(
                    cardNumbers = bodyObj.cardNumbers,
                    registrarName = bodyObj.registrarName,
                    sourceMode = bodyObj.sourceMode,
                  )
                val round = repository.preferences.preferencesFlow.first().roundNumber
                val status =
                  when {
                    outcome.savedCards.isEmpty() && outcome.duplicateCards.isEmpty() -> "INVALID"
                    outcome.duplicateCards.isNotEmpty() -> "DUPLICATE"
                    else -> "SUCCESS"
                  }
                val message =
                  when (status) {
                    "SUCCESS" -> "${outcome.savedCards.size} card(s) registered"
                    "DUPLICATE" ->
                      "Duplicate detected on ${outcome.duplicateCards.size} card(s)"
                    else -> "No valid card numbers (1-20,000)"
                  }
                val resp =
                  RegisterResponse(
                    status = status,
                    savedCards = outcome.savedCards,
                    duplicateCards =
                      outcome.duplicateCards.map {
                        DuplicateCardDto(
                          cardNumber = it.cardNumber,
                          existingRegistrar = it.existingRegistrar,
                          registeredAt = it.registeredAt,
                        )
                      },
                    serverTimestamp = outcome.serverTimestamp,
                    roundNumber = round,
                    message = message,
                  )
                Triple(200, "OK", registerResponseAdapter.toJson(resp))
              }
            }

            request.method == "GET" && path == "/my-cards" -> {
              val registrar = queryParams["registrar"]?.trim().orEmpty()
              if (registrar.isNotEmpty()) {
                recordRegistrarSeen(registrar, remoteIp)
              }
              val round = repository.preferences.preferencesFlow.first().roundNumber
              val cards =
                if (registrar.isNotEmpty()) {
                  repository.getCardsForRegistrar(registrar).map {
                    CardDto(
                      cardNumber = it.cardNumber,
                      registrarName = it.registrarName,
                      registeredAt = it.registeredAt,
                      sourceMode = it.sourceMode,
                    )
                  }
                } else {
                  emptyList()
                }
              val resp =
                RegistrarCardsResponse(
                  registrarName = registrar,
                  roundNumber = round,
                  cards = cards,
                )
              Triple(200, "OK", registrarCardsAdapter.toJson(resp))
            }

            request.method == "GET" && path == "/lookup" -> {
              val cardNum = queryParams["card"]?.toIntOrNull()
              val found = if (cardNum != null) repository.lookupCard(cardNum) else null
              val resp =
                LookupResponse(
                  found = found != null,
                  cardNumber = cardNum ?: 0,
                  registrarName = found?.registrarName,
                  registeredAt = found?.registeredAt,
                )
              Triple(200, "OK", lookupResponseAdapter.toJson(resp))
            }

            else -> Triple(404, "Not Found", """{"error":"Endpoint not found"}""")
          }

        val bodyBytes = responseBody.toByteArray(Charsets.UTF_8)
        val headers =
          buildString {
            append("HTTP/1.1 $statusCode $statusText\r\n")
            append("Content-Type: application/json; charset=utf-8\r\n")
            append("Content-Length: ${bodyBytes.size}\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Connection: close\r\n\r\n")
          }
        output.write(headers.toByteArray(Charsets.US_ASCII))
        output.write(bodyBytes)
        output.flush()
      } catch (_: Exception) {
      }
    }
  }

  private fun recordRegistrarSeen(name: String, remoteIp: String) {
    val now = System.currentTimeMillis()
    registrarTracker.compute(name) { _, existing ->
      ConnectedRegistrarInfo(
        registrarName = name,
        remoteIp = remoteIp,
        lastSeenMs = now,
        requestCount = (existing?.requestCount ?: 0) + 1,
      )
    }
    _connectedRegistrars.value =
      registrarTracker.values.sortedByDescending { it.lastSeenMs }
  }

  private data class RawHttpRequest(
    val method: String,
    val target: String,
    val body: String,
  )

  private fun readHttpRequest(input: BufferedInputStream): RawHttpRequest? {
    val headerBytes = ByteArrayOutputStream()
    var prev3 = -1
    var prev2 = -1
    var prev1 = -1
    var totalRead = 0
    while (totalRead < 32 * 1024) {
      val b = input.read()
      if (b == -1) break
      headerBytes.write(b)
      totalRead++
      if (prev3 == '\r'.code && prev2 == '\n'.code && prev1 == '\r'.code && b == '\n'.code) {
        break
      }
      prev3 = prev2
      prev2 = prev1
      prev1 = b
    }

    val headerText = headerBytes.toString("UTF-8")
    val lines = headerText.split("\r\n")
    val requestLine = lines.firstOrNull()?.trim() ?: return null
    if (requestLine.isEmpty()) return null
    val parts = requestLine.split(" ")
    if (parts.size < 2) return null
    val method = parts[0].uppercase()
    val target = parts[1]

    var contentLength = 0
    for (line in lines.drop(1)) {
      val idx = line.indexOf(':')
      if (idx > 0) {
        val key = line.substring(0, idx).trim()
        if (key.equals("Content-Length", ignoreCase = true)) {
          contentLength = line.substring(idx + 1).trim().toIntOrNull() ?: 0
        }
      }
    }

    val body =
      if (contentLength > 0 && contentLength <= 1024 * 1024) {
        val buf = ByteArray(contentLength)
        var offset = 0
        while (offset < contentLength) {
          val read = input.read(buf, offset, contentLength - offset)
          if (read == -1) break
          offset += read
        }
        String(buf, 0, offset, Charsets.UTF_8)
      } else {
        ""
      }

    return RawHttpRequest(method = method, target = target, body = body)
  }

  private fun splitTarget(target: String): Pair<String, Map<String, String>> {
    val qIndex = target.indexOf('?')
    if (qIndex < 0) return target to emptyMap()
    val path = target.substring(0, qIndex)
    val query = target.substring(qIndex + 1)
    val map = mutableMapOf<String, String>()
    for (pair in query.split('&')) {
      if (pair.isBlank()) continue
      val eq = pair.indexOf('=')
      if (eq > 0) {
        val k = URLDecoder.decode(pair.substring(0, eq), "UTF-8")
        val v = URLDecoder.decode(pair.substring(eq + 1), "UTF-8")
        map[k] = v
      }
    }
    return path to map
  }
}
