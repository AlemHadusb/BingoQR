package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.BingoDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AtomicRegistrationRobolectricTest {

  private lateinit var db: BingoDatabase

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, BingoDatabase::class.java)
      .allowMainThreadQueries()
      .build()
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `atomic registration blocks duplicates without overwriting first registrar`() = runBlocking {
    val dao = db.registeredCardDao()

    val first = dao.registerCardsAtomically(
      cardNumbers = listOf(558, 1204, 3400),
      registrarName = "አለም",
      timestamp = 1000L,
      sourceMode = "QR",
    )
    assertTrue(first.isFullSuccess)
    assertEquals(listOf(558, 1204, 3400), first.savedCards)
    assertTrue(first.duplicateCards.isEmpty())

    // Second registrar scans a mixed QR containing duplicate 1204 and new 4500
    val second = dao.registerCardsAtomically(
      cardNumbers = listOf(1204, 4500),
      registrarName = "ዳዊት",
      timestamp = 2000L,
      sourceMode = "QR",
    )
    assertFalse(second.isFullSuccess)
    assertEquals(listOf(4500), second.savedCards)
    assertEquals(1, second.duplicateCards.size)
    assertEquals(1204, second.duplicateCards.first().cardNumber)
    assertEquals("አለም", second.duplicateCards.first().existingRegistrar)

    // Verify original owner of 1204 was never overwritten
    val owner1204 = dao.findCardByNumber(1204)
    assertEquals("አለም", owner1204?.registrarName)
    assertEquals(4, dao.getTotalCount())

    // Verify round clear removes all registrations
    dao.clearAllCards()
    assertEquals(0, dao.getTotalCount())
  }
}
