package com.example

import com.example.core.AdminConnectionCodec
import com.example.core.QrCardParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QrCardParserTest {

  @Test
  fun `parses comma separated cards`() {
    val result = QrCardParser.parse("558,1204,3400")
    assertEquals(listOf(558, 1204, 3400), result.validCards)
  }

  @Test
  fun `parses newline and space separated cards`() {
    val result = QrCardParser.parse("12\n450  19999\r\n20000")
    assertEquals(listOf(12, 450, 19999, 20000), result.validCards)
  }

  @Test
  fun `parses json array and object formats`() {
    val arrResult = QrCardParser.parse("[101, 202, 303]")
    assertEquals(listOf(101, 202, 303), arrResult.validCards)

    val objResult = QrCardParser.parse("""{"player":"Zemen","cards":[558,1204,3400]}""")
    assertEquals(listOf(558, 1204, 3400), objResult.validCards)
  }

  @Test
  fun `ignores non numeric headers timestamps and rejects out of range numbers`() {
    val result = QrCardParser.parse("ZEMEN BINGO 2026-12-17 21:19:13\nCards: 0, 558, 20001, -4, 558, 1204")
    assertEquals(listOf(558, 1204), result.validCards)
    assertEquals(listOf(0L, 20001L, -4L), result.rejectedNumbers)
  }

  @Test
  fun `encodes and decodes admin connection qr payload`() {
    val encoded = AdminConnectionCodec.encode(ip = "192.168.43.1", port = 8080, roundNumber = 3)
    val decoded = AdminConnectionCodec.decode(encoded)
    assertNotNull(decoded)
    assertEquals("192.168.43.1", decoded?.ip)
    assertEquals(8080, decoded?.port)
    assertEquals(3, decoded?.roundNumber)
  }
}
