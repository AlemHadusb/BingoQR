package com.example.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ExportFormat(val extension: String, val mimeType: String) {
  CSV("csv", "text/csv"),
  JSON("json", "application/json"),
}

data class ExportedFileResult(
  val file: File,
  val contentUri: Uri,
  val contentString: String,
  val format: ExportFormat,
)

class BingoRepository(
  private val context: Context,
  private val dao: RegisteredCardDao,
  val preferences: LocalPreferences,
) {
  val allCardsFlow: Flow<List<RegisteredCardEntity>> = dao.observeAllCards()
  val totalCountFlow: Flow<Int> = dao.observeTotalCount()
  val registrarBreakdownsFlow: Flow<List<RegistrarBreakdown>> = dao.observeRegistrarBreakdowns()

  fun observeCardsForRegistrar(registrarName: String): Flow<List<RegisteredCardEntity>> =
    dao.observeCardsByRegistrar(registrarName)

  fun observeCardLookup(cardNumber: Int): Flow<RegisteredCardEntity?> =
    dao.observeCardByNumber(cardNumber)

  suspend fun lookupCard(cardNumber: Int): RegisteredCardEntity? =
    withContext(Dispatchers.IO) { dao.findCardByNumber(cardNumber) }

  suspend fun getTotalCount(): Int = withContext(Dispatchers.IO) { dao.getTotalCount() }

  suspend fun getCardsForRegistrar(registrarName: String): List<RegisteredCardEntity> =
    withContext(Dispatchers.IO) { dao.getCardsByRegistrar(registrarName) }

  suspend fun registerCardsAtomically(
    cardNumbers: List<Int>,
    registrarName: String,
    sourceMode: String = "QR",
  ): AtomicRegistrationOutcome =
    withContext(Dispatchers.IO) {
      val now = System.currentTimeMillis()
      dao.registerCardsAtomically(
        cardNumbers = cardNumbers,
        registrarName = registrarName,
        timestamp = now,
        sourceMode = sourceMode,
      )
    }

  suspend fun startNewRound(): Int =
    withContext(Dispatchers.IO) {
      dao.clearAllCards()
      preferences.incrementRoundNumber()
    }

  suspend fun exportCurrentRound(format: ExportFormat): ExportedFileResult =
    withContext(Dispatchers.IO) {
      val cards = dao.getAllCardsSorted()
      val prefs = preferences.preferencesFlow.first()
      val isoFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
      val fileStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

      val content =
        when (format) {
          ExportFormat.CSV -> buildString {
            appendLine("round_number,card_number,registrar_name,registered_at_iso,registered_at_ms,source_mode")
            for (card in cards) {
              val escapedName = "\"" + card.registrarName.replace("\"", "\"\"") + "\""
              val timeIso = isoFmt.format(Date(card.registeredAt))
              appendLine(
                "${prefs.roundNumber},${card.cardNumber},$escapedName,$timeIso,${card.registeredAt},${card.sourceMode}"
              )
            }
          }

          ExportFormat.JSON -> {
            val root = JSONObject()
            root.put("app", "Bingo Guard QR")
            root.put("roundNumber", prefs.roundNumber)
            root.put("exportedAt", isoFmt.format(Date()))
            root.put("totalCards", cards.size)
            val arr = JSONArray()
            for (card in cards) {
              arr.put(
                JSONObject()
                  .put("cardNumber", card.cardNumber)
                  .put("registrarName", card.registrarName)
                  .put("registeredAtMs", card.registeredAt)
                  .put("registeredAtIso", isoFmt.format(Date(card.registeredAt)))
                  .put("sourceMode", card.sourceMode)
              )
            }
            root.put("cards", arr)
            root.toString(2)
          }
        }

      val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
      val file = File(exportsDir, "bingo_guard_round_${prefs.roundNumber}_$fileStamp.${format.extension}")
      file.writeText(content, Charsets.UTF_8)

      val uri =
        FileProvider.getUriForFile(
          context,
          "${context.packageName}.fileprovider",
          file,
        )

      ExportedFileResult(
        file = file,
        contentUri = uri,
        contentString = content,
        format = format,
      )
    }
}
