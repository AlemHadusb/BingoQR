package com.example.core

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import org.json.JSONObject

data class AdminConnectionInfo(
  val ip: String,
  val port: Int,
  val roundNumber: Int? = null,
)

object AdminConnectionCodec {
  private const val TYPE_VALUE = "bingo_guard_server"

  fun encode(ip: String, port: Int, roundNumber: Int): String {
    return JSONObject()
      .put("type", TYPE_VALUE)
      .put("ip", ip)
      .put("port", port)
      .put("round", roundNumber)
      .toString()
  }

  fun decode(raw: String): AdminConnectionInfo? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null

    if (trimmed.startsWith("{")) {
      return try {
        val json = JSONObject(trimmed)
        val ip = json.optString("ip", "").trim()
        val port = json.optInt("port", 8080)
        val round = if (json.has("round")) json.optInt("round") else null
        if (isValidIpv4OrHost(ip) && port in 1..65535) {
          AdminConnectionInfo(ip = ip, port = port, roundNumber = round)
        } else {
          null
        }
      } catch (_: Exception) {
        null
      }
    }

    val normalized =
      trimmed
        .removePrefix("http://")
        .removePrefix("https://")
        .substringBefore("/")
        .trim()

    val host = normalized.substringBefore(":").trim()
    val port = normalized.substringAfter(":", "8080").toIntOrNull() ?: 8080
    return if (isValidIpv4OrHost(host) && port in 1..65535) {
      AdminConnectionInfo(ip = host, port = port)
    } else {
      null
    }
  }

  fun isValidIpv4OrHost(host: String): Boolean {
    if (host.isBlank()) return false
    val ipv4Regex = Regex("""^(\d{1,3}\.){3}\d{1,3}$""")
    if (ipv4Regex.matches(host)) {
      return host.split('.').all { part ->
        val num = part.toIntOrNull() ?: return@all false
        num in 0..255
      }
    }
    return host.equals("localhost", ignoreCase = true)
  }
}

object QrBitmapGenerator {
  fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
    return try {
      val hints = mapOf(EncodeHintType.MARGIN to 1)
      val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
      val width = bitMatrix.width
      val height = bitMatrix.height
      val pixels = IntArray(width * height)
      for (y in 0 until height) {
        val offset = y * width
        for (x in 0 until width) {
          pixels[offset + x] = if (bitMatrix[x, y]) Color.parseColor("#0B6E4F") else Color.WHITE
        }
      }
      Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
        setPixels(pixels, 0, width, 0, 0, width, height)
      }
    } catch (_: Exception) {
      null
    }
  }
}
