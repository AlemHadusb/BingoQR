package com.example.network

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class RegisterRequest(
  val registrarName: String,
  val cardNumbers: List<Int>,
  val clientTimestamp: Long,
  val sourceMode: String = "QR",
)

@JsonClass(generateAdapter = true)
data class DuplicateCardDto(
  val cardNumber: Int,
  val existingRegistrar: String,
  val registeredAt: Long,
)

@JsonClass(generateAdapter = true)
data class RegisterResponse(
  val status: String, // "SUCCESS", "DUPLICATE", "INVALID"
  val savedCards: List<Int>,
  val duplicateCards: List<DuplicateCardDto>,
  val serverTimestamp: Long,
  val roundNumber: Int,
  val message: String,
)

@JsonClass(generateAdapter = true)
data class HealthResponse(
  val status: String,
  val app: String,
  val roundNumber: Int,
  val totalRegistered: Int,
  val maxCards: Int = 20_000,
  val activeRegistrars: Int,
  val serverTime: Long,
)

@JsonClass(generateAdapter = true)
data class CardDto(
  val cardNumber: Int,
  val registrarName: String,
  val registeredAt: Long,
  val sourceMode: String,
)

@JsonClass(generateAdapter = true)
data class RegistrarCardsResponse(
  val registrarName: String,
  val roundNumber: Int,
  val cards: List<CardDto>,
)

@JsonClass(generateAdapter = true)
data class LookupResponse(
  val found: Boolean,
  val cardNumber: Int,
  val registrarName: String? = null,
  val registeredAt: Long? = null,
)
