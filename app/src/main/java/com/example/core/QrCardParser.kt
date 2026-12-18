package com.example.core

import org.json.JSONArray
import org.json.JSONObject

data class QrParseResult(
  val validCards: List<Int>,
  val rejectedNumbers: List<Long>,
  val rawInput: String,
)

object QrCardParser {
  const val MIN_CARD_NUMBER = 1
  const val MAX_CARD_NUMBER = 20_000

  private val preferredJsonKeys =
    listOf(
      "cards",
      "card_numbers",
      "cardNumbers",
      "numbers",
      "cartelas",
      "cartela",
      "card",
      "cardNumber",
      "card_number",
      "ids",
      "id",
    )

  private val numberRegex = Regex("""-?\d+""")

  fun parse(rawInput: String): QrParseResult {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) {
      return QrParseResult(emptyList(), emptyList(), rawInput)
    }

    val validSet = linkedSetOf<Int>()
    val rejectedSet = linkedSetOf<Long>()

    if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
      val parsedJson = tryParseJson(trimmed, validSet, rejectedSet)
      if (parsedJson) {
        return QrParseResult(validSet.toList(), rejectedSet.toList(), rawInput)
      }
    }

    // Also handle URL query parameters such as https://.../bingo?cards=558,1204,3400
    val queryTarget =
      if (trimmed.contains("cards=", ignoreCase = true) || trimmed.contains("card=", ignoreCase = true)) {
        trimmed.substringAfter("?").substringAfter("=")
      } else {
        trimmed
      }

    extractNumbersFromText(queryTarget, validSet, rejectedSet)
    return QrParseResult(validSet.toList(), rejectedSet.toList(), rawInput)
  }

  private fun tryParseJson(
    raw: String,
    validSet: MutableSet<Int>,
    rejectedSet: MutableSet<Long>,
  ): Boolean {
    return try {
      if (raw.startsWith("[")) {
        val array = JSONArray(raw)
        collectFromJsonArray(array, validSet, rejectedSet)
        true
      } else {
        val obj = JSONObject(raw)
        var foundPreferred = false
        for (key in preferredJsonKeys) {
          if (obj.has(key)) {
            foundPreferred = true
            collectFromJsonValue(obj.get(key), validSet, rejectedSet)
          }
        }
        if (!foundPreferred) {
          collectFromJsonObjectFallback(obj, validSet, rejectedSet)
        }
        true
      }
    } catch (_: Exception) {
      false
    }
  }

  private fun collectFromJsonArray(
    array: JSONArray,
    validSet: MutableSet<Int>,
    rejectedSet: MutableSet<Long>,
  ) {
    for (i in 0 until array.length()) {
      collectFromJsonValue(array.opt(i), validSet, rejectedSet)
    }
  }

  private fun collectFromJsonObjectFallback(
    obj: JSONObject,
    validSet: MutableSet<Int>,
    rejectedSet: MutableSet<Long>,
  ) {
    val keys = obj.keys()
    while (keys.hasNext()) {
      val key = keys.next()
      val lower = key.lowercase()
      if (lower.contains("time") || lower.contains("date") || lower.contains("port") || lower == "round") {
        continue
      }
      collectFromJsonValue(obj.opt(key), validSet, rejectedSet)
    }
  }

  private fun collectFromJsonValue(
    value: Any?,
    validSet: MutableSet<Int>,
    rejectedSet: MutableSet<Long>,
  ) {
    when (value) {
      is Int -> recordCandidate(value.toLong(), validSet, rejectedSet)
      is Long -> recordCandidate(value, validSet, rejectedSet)
      is Number -> {
        val asLong = value.toLong()
        if (value.toDouble() == asLong.toDouble()) {
          recordCandidate(asLong, validSet, rejectedSet)
        }
      }
      is String -> extractNumbersFromText(value, validSet, rejectedSet)
      is JSONArray -> collectFromJsonArray(value, validSet, rejectedSet)
      is JSONObject -> {
        var matchedPreferred = false
        for (key in preferredJsonKeys) {
          if (value.has(key)) {
            matchedPreferred = true
            collectFromJsonValue(value.opt(key), validSet, rejectedSet)
          }
        }
        if (!matchedPreferred) {
          collectFromJsonObjectFallback(value, validSet, rejectedSet)
        }
      }
    }
  }

  private fun extractNumbersFromText(
    text: String,
    validSet: MutableSet<Int>,
    rejectedSet: MutableSet<Long>,
  ) {
    // Strip ISO timestamps like 2026-12-17T21:19:13 or 12:30:45 so headers with times don't pollute card IDs
    val sanitized =
      text
        .replace(Regex("""\b\d{4}-\d{2}-\d{2}(?:[T\s]\d{2}:\d{2}(?::\d{2})?)?\b"""), " ")
        .replace(Regex("""\b\d{1,2}:\d{2}(?::\d{2})?\b"""), " ")

    // Split on common QR delimiters first, then inspect numeric tokens cleanly
    val tokens = sanitized.split(',', ';', '|', '\n', '\r', '\t', ' ')
    for (token in tokens) {
      val clean = token.trim()
      if (clean.isEmpty()) continue
      val exactInt = clean.toLongOrNull()
      if (exactInt != null) {
        recordCandidate(exactInt, validSet, rejectedSet)
      } else {
        // Handle prefixes like "#558" or "No:558" or "Card558" while skipping words without digits
        numberRegex.findAll(clean).forEach { match ->
          match.value.toLongOrNull()?.let { num ->
            recordCandidate(num, validSet, rejectedSet)
          }
        }
      }
    }
  }

  private fun recordCandidate(
    candidate: Long,
    validSet: MutableSet<Int>,
    rejectedSet: MutableSet<Long>,
  ) {
    if (candidate in MIN_CARD_NUMBER..MAX_CARD_NUMBER) {
      validSet.add(candidate.toInt())
    } else {
      rejectedSet.add(candidate)
    }
  }
}
