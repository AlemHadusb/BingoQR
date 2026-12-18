package com.example.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "registered_cards",
  indices = [
    Index(value = ["registrar_name"]),
    Index(value = ["registered_at"]),
  ],
)
data class RegisteredCardEntity(
  @PrimaryKey
  @ColumnInfo(name = "card_number")
  val cardNumber: Int,
  @ColumnInfo(name = "registrar_name")
  val registrarName: String,
  @ColumnInfo(name = "registered_at")
  val registeredAt: Long,
  @ColumnInfo(name = "source_mode")
  val sourceMode: String = "QR",
)

data class RegistrarBreakdown(
  @ColumnInfo(name = "registrar_name")
  val registrarName: String,
  @ColumnInfo(name = "card_count")
  val cardCount: Int,
  @ColumnInfo(name = "last_registered_at")
  val lastRegisteredAt: Long,
)

data class DuplicateCardDetail(
  val cardNumber: Int,
  val existingRegistrar: String,
  val registeredAt: Long,
)

data class AtomicRegistrationOutcome(
  val isFullSuccess: Boolean,
  val savedCards: List<Int>,
  val duplicateCards: List<DuplicateCardDetail>,
  val serverTimestamp: Long,
)
