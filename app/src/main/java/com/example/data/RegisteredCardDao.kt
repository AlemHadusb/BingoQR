package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface RegisteredCardDao {
  @Query("SELECT * FROM registered_cards ORDER BY registered_at DESC, card_number ASC")
  fun observeAllCards(): Flow<List<RegisteredCardEntity>>

  @Query("SELECT * FROM registered_cards ORDER BY card_number ASC")
  suspend fun getAllCardsSorted(): List<RegisteredCardEntity>

  @Query("SELECT COUNT(*) FROM registered_cards")
  fun observeTotalCount(): Flow<Int>

  @Query("SELECT COUNT(*) FROM registered_cards")
  suspend fun getTotalCount(): Int

  @Query(
    """
    SELECT registrar_name, COUNT(*) AS card_count, MAX(registered_at) AS last_registered_at
    FROM registered_cards
    GROUP BY registrar_name
    ORDER BY card_count DESC, registrar_name ASC
    """
  )
  fun observeRegistrarBreakdowns(): Flow<List<RegistrarBreakdown>>

  @Query(
    """
    SELECT * FROM registered_cards
    WHERE registrar_name = :registrarName
    ORDER BY registered_at DESC, card_number ASC
    """
  )
  fun observeCardsByRegistrar(registrarName: String): Flow<List<RegisteredCardEntity>>

  @Query(
    """
    SELECT * FROM registered_cards
    WHERE registrar_name = :registrarName
    ORDER BY registered_at DESC, card_number ASC
    """
  )
  suspend fun getCardsByRegistrar(registrarName: String): List<RegisteredCardEntity>

  @Query("SELECT * FROM registered_cards WHERE card_number = :cardNumber LIMIT 1")
  suspend fun findCardByNumber(cardNumber: Int): RegisteredCardEntity?

  @Query("SELECT * FROM registered_cards WHERE card_number = :cardNumber LIMIT 1")
  fun observeCardByNumber(cardNumber: Int): Flow<RegisteredCardEntity?>

  @Query("SELECT * FROM registered_cards WHERE card_number IN (:cardNumbers)")
  suspend fun findExistingCards(cardNumbers: List<Int>): List<RegisteredCardEntity>

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertCardsIgnore(cards: List<RegisteredCardEntity>): List<Long>

  @Query("DELETE FROM registered_cards")
  suspend fun clearAllCards()

  @Transaction
  suspend fun registerCardsAtomically(
    cardNumbers: List<Int>,
    registrarName: String,
    timestamp: Long,
    sourceMode: String,
  ): AtomicRegistrationOutcome {
    val cleanName = registrarName.trim()
    val uniqueValid = cardNumbers.filter { it in 1..20_000 }.distinct()
    if (uniqueValid.isEmpty() || cleanName.isEmpty()) {
      return AtomicRegistrationOutcome(
        isFullSuccess = false,
        savedCards = emptyList(),
        duplicateCards = emptyList(),
        serverTimestamp = timestamp,
      )
    }

    val existingMap = mutableMapOf<Int, RegisteredCardEntity>()
    for (chunk in uniqueValid.chunked(500)) {
      findExistingCards(chunk).forEach { entity ->
        existingMap[entity.cardNumber] = entity
      }
    }

    val duplicates = mutableListOf<DuplicateCardDetail>()
    val toInsert = mutableListOf<RegisteredCardEntity>()

    for (num in uniqueValid) {
      val existing = existingMap[num]
      if (existing != null) {
        duplicates.add(
          DuplicateCardDetail(
            cardNumber = num,
            existingRegistrar = existing.registrarName,
            registeredAt = existing.registeredAt,
          )
        )
      } else {
        toInsert.add(
          RegisteredCardEntity(
            cardNumber = num,
            registrarName = cleanName,
            registeredAt = timestamp,
            sourceMode = sourceMode,
          )
        )
      }
    }

    val saved = mutableListOf<Int>()
    if (toInsert.isNotEmpty()) {
      val rowIds = insertCardsIgnore(toInsert)
      for (idx in toInsert.indices) {
        val cardNum = toInsert[idx].cardNumber
        if (rowIds[idx] != -1L) {
          saved.add(cardNum)
        } else {
          // Extra guard if a concurrent writer inserted between check and insert
          val winner = findCardByNumber(cardNum)
          duplicates.add(
            DuplicateCardDetail(
              cardNumber = cardNum,
              existingRegistrar = winner?.registrarName ?: "Unknown",
              registeredAt = winner?.registeredAt ?: timestamp,
            )
          )
        }
      }
    }

    return AtomicRegistrationOutcome(
      isFullSuccess = duplicates.isEmpty() && saved.isNotEmpty(),
      savedCards = saved,
      duplicateCards = duplicates,
      serverTimestamp = timestamp,
    )
  }
}
